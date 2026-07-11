package org.gamenet.minecraft.prismhoof.entity

import net.minecraft.entity.LivingEntity
import net.minecraft.entity.ai.goal.Goal
import net.minecraft.entity.attribute.EntityAttributes
import net.minecraft.sound.SoundEvents
import net.minecraft.util.math.MathHelper
import java.util.EnumSet

/**
 * Winds up, gallops along a heading it chose before it started, and skids.
 *
 * Claims MOVE and LOOK the way [RainbowPoseGoal] does, and for the same reason: the
 * heading is the whole move, and a wander goal steering underneath it would turn a
 * charge into a chase.
 *
 * The run **drives velocity directly** and stops the navigation for its duration. See
 * [Charge.SPEED] for why this is not pathfinding. The heading is snapshotted on the last
 * windup tick and never revised afterwards, so a target that steps aside is charged past
 * rather than tracked -- which is what makes the attack dodgeable, and what makes the
 * recovery something the unicorn has earned.
 *
 * There is no damage here. The horn passes through the target and nothing happens; the
 * hit volume arrives in the `charge-impact` phase.
 */
class ChargeAttackGoal(private val entity: HornedEntity) : Goal() {

    init {
        controls = EnumSet.of(Control.MOVE, Control.LOOK)
    }

    /** The snapshotted heading: a unit vector in the ground plane, and its yaw. */
    private var headingX = 0.0
    private var headingZ = 0.0
    private var headingYaw = 0.0f

    /**
     * Set by [finish], and the reason the pose can be torn down on the tick it ends
     * rather than on the next even one.
     *
     * `shouldContinue` is only consulted every other tick -- `MobEntity.tickNewAi` runs
     * the full goal selector on even ticks and only re-ticks the running goals on odd
     * ones. Waiting for it would leave one tick in which the pose is over, the counter
     * has run past its duration, and the goal is still holding MOVE.
     */
    private var finished = false

    /** Where the entity stood on the previous run tick, and how many have been seen. */
    private var lastRunX = 0.0
    private var lastRunZ = 0.0
    private var runSamples = 0

    /**
     * Run ticks left in which a stall must not end the charge, because a strike landed
     * recently. Set to [STALL_STRIKE_GRACE] every tick the horn gores a fresh victim, and
     * counted down in [stalled]. See [STALL_STRIKE_GRACE] for why a strike suspends the stall
     * detector but a wall (which sets `horizontalCollision`, short-circuited ahead of
     * [stalled]) still ends the run on the spot.
     */
    private var strikeGrace = 0

    /**
     * Everything this charge has already gored, so nothing is gored twice. Keyed per
     * entity; see [ChargeHitSet]. Cleared at [start] and again at [finish], so it never
     * carries a victim from one charge into the next.
     */
    private val hitSet = ChargeHitSet()

    /**
     * Every leg of this pose is exactly its authored length, so `tick` must run on every
     * tick and not on every other one. Without this the 65-tick charge takes 130.
     */
    override fun shouldRunEveryTick(): Boolean = true

    override fun canStart(): Boolean {
        // Any pose at all: a charge must not grow out of a rainbow, nor out of itself.
        if (entity.isPosing) return false
        // Feet on the ground. A charge launched off a ledge is a projectile.
        if (!entity.isOnGround) return false
        if (entity.attackLockout > 0) return false
        if (entity.attackCooldown(Attack.CHARGE) > 0) return false
        val target = entity.target ?: return false
        if (!target.isAlive) return false
        return legalAttack(target) == Attack.CHARGE
    }

    override fun shouldContinue(): Boolean =
        !finished && entity.isAlive && entity.pose == Pose.CHARGE

    override fun start() {
        finished = false
        runSamples = 0
        strikeGrace = 0
        hitSet.clear()
        // A charge that runs its length skids. Only a wall says otherwise, and it says so
        // during the run -- so the default has to be re-established here and not at the end
        // of the last charge, which may have been torn down by preemption without ever
        // reaching its own recovery.
        entity.chargeBounced = false
        entity.pose = Pose.CHARGE
        entity.poseTicks = 0
        // Starts when the pose starts, not when it ends. Most of it is spent running.
        entity.setAttackCooldown(Attack.CHARGE, Attack.CHARGE.cooldownTicks)
        entity.navigation.stop()
        entity.playSound(SoundEvents.ENTITY_HORSE_ANGRY, 1.2f, 0.7f)
    }

    /** Preemption lands here too, so this is the only teardown path. See [finish]. */
    override fun stop() {
        finish()
    }

    /**
     * The pose's length is not a constant: a charge that hit a wall owes a longer
     * recovery than one that ran out. [HornedEntity.chargeBounced] is set during the run
     * and read here from the tick after, so the counter it is compared against is already
     * the right one on the first recovery tick.
     */
    override fun tick() {
        if (finished) return
        val elapsed = entity.poseTicks
        val duration = Charge.durationTicks(entity.chargeBounced)
        val next = when (Charge.phaseAt(elapsed, entity.chargeBounced)) {
            ChargePhase.WINDUP -> windup(elapsed)
            ChargePhase.RUN -> run(elapsed)
            ChargePhase.RECOVERY -> recover(elapsed)
            ChargePhase.DONE -> duration
        }
        if (finished) return
        // Re-read: `run` may have set the flag this very tick, which lengthens the pose.
        if (next >= Charge.durationTicks(entity.chargeBounced)) {
            finish()
            return
        }
        entity.poseTicks = next
    }

    /**
     * The tell. Head down, one foreleg pawing, snorting, horn sparkling harder -- all of
     * which the model and [HornedEntity] read straight off the pose counter.
     *
     * Not rooted. The unicorn may turn under the usual clamp, and may step at walking
     * speed to keep a viable lane, because a target that walks four blocks during a
     * one-second tell would otherwise make every charge abort.
     */
    private fun windup(elapsed: Int): Int {
        val target = entity.target
        if (target == null || !target.isAlive) {
            finish()
            return elapsed
        }
        turnTowards(target)

        // Repath at 5 Hz. Every tick would be a fresh A* per charging unicorn, and the
        // path is only ever a few blocks of shuffling.
        if (horizontalRange(entity, target) > AttackSelector.CHARGE_MAX_RANGE) {
            if (elapsed % 4 == 0) entity.navigation.startMovingTo(target, WINDUP_SPEED)
        } else {
            entity.navigation.stop()
        }
        if (elapsed % 7 == 0) entity.playSound(SoundEvents.ENTITY_HORSE_BREATHE, 0.7f, 0.6f)

        if (elapsed == Charge.WINDUP_TICKS - 1) {
            // Revalidate on the last windup tick, against the same selector that let the
            // charge start. A target that walked out of the band during the tell earns
            // the lockout and a fresh selection, not a run into empty field.
            if (legalAttack(target) != Attack.CHARGE) {
                finish()
                return elapsed
            }
            if (!snapshotHeading(target)) {
                finish()
                return elapsed
            }
            entity.navigation.stop()
            entity.playSound(SoundEvents.ENTITY_HORSE_GALLOP, 1.0f, 0.9f)
        }
        return elapsed + 1
    }

    /**
     * Thirty ticks along the snapshotted heading at [Charge.SPEED], and nothing steers.
     *
     * Vertical velocity is left alone: gravity still applies, so a charge off a lip
     * still falls. Only the ground plane is driven.
     */
    private fun run(elapsed: Int): Int {
        // The horn earns its keep. Everything alive in the box takes damage once, and the
        // run does not so much as slow for it -- the hit set is consulted and updated, and
        // the velocity below is written regardless.
        strikeHornBox()

        entity.navigation.stop()
        entity.bodyYaw = headingYaw
        entity.headYaw = headingYaw
        entity.yaw = headingYaw

        val velocity = entity.velocity
        entity.setVelocity(headingX * Charge.SPEED, velocity.y, headingZ * Charge.SPEED)
        entity.velocityDirty = true

        val end = runEnds()
        if (end != RunEnd.NONE) {
            // What an early end changes about the recovery: what it looks like, and how
            // long it lasts. A charge that hit a wall lolls its head through a daze more
            // than twice the length of the skid a charge that ran out -- or bogged down,
            // or waded in -- owes. The pose's duration follows this flag, and `tick`
            // reads it to find that duration.
            entity.chargeBounced = end == RunEnd.IMPACT

            // Kill the horizontal drive on the spot -- left running against a wall, the
            // per-tick velocity would grind the unicorn along it for the rest of the run --
            // and, if it was a wall, throw the animal back off it.
            //
            // The recoil is not decoration. On impact the hitbox stops flush against the
            // stone, but the charging head is a lowered lance: the horn tip sits better
            // than a block ahead of the chest, which is to say *inside the block*. The
            // daze is drawn on the head, and the sparkles that draw its ring spawn at the
            // tip -- so with the unicorn left where it stopped, the entire animation plays
            // where no player can see it. Backing off the wall is what puts the head in the
            // open air, and it is also simply what a body that ran into a wall does.
            //
            // An impulse, not a fixed step: `recover` decays it against SKID_FRICTION, so
            // the unicorn drifts back about RECOIL_SPEED / (1 - SKID_FRICTION) blocks and
            // settles. Vertical velocity is untouched, as it is everywhere in this goal.
            val recoil = if (end == RunEnd.IMPACT) -RECOIL_SPEED else 0.0
            entity.setVelocity(headingX * recoil, entity.velocity.y, headingZ * recoil)
            entity.velocityDirty = true
            // Not a stop: fall into the recovery and out of it, so an early end runs the
            // same cleanup and earns the same lockout as a full run.
            return Charge.RECOVERY_BEGINS
        }
        return elapsed + 1
    }

    /**
     * Damage everything alive in the horn box that this charge has not already hit.
     *
     * The box is [HornedEntity.hornBox] -- the very box the debug overlay draws, so a
     * visible mismatch would be a bug in one place, not two. Every victim is tested against
     * the shared [AttackExemption] (a herd does not gore itself) and keyed into [hitSet] by
     * id, so each is struck at most once across the whole run however many ticks it sits in
     * the box.
     *
     * The damage is attributed to the unicorn through [Entity.getDamageSources]'s
     * `mobAttack`, so death messages, kill credit and the victim's own retaliation all work
     * -- collateral and target alike. Dealing it angers nothing: nothing here touches the
     * unicorn's target or awareness, and anger is a thing a unicorn acquires from damage it
     * *receives*, which arrives with the `undead-hostility-and-anger` phase.
     *
     * The amount is [AttackProfile.chargeDamage], read off the entity's profile -- six for
     * an adult, one for a foal -- never branched on its type.
     */
    private fun strikeHornBox() {
        val box = entity.hornBox(1.0f)
        val amount = entity.attackProfile.chargeDamage
        val source = entity.damageSources.mobAttack(entity)
        // The unicorn's actual horizontal speed at the tick of the hit -- read before `run`
        // rewrites it to Charge.SPEED below. A glancing early hit (velocity not yet up to
        // speed) shoves; a full-gallop hit launches. See ChargeLaunch.launchVelocity.
        val velocity = entity.velocity
        val impactSpeed = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z)
        val victims = entity.world.getEntitiesByClass(LivingEntity::class.java, box) {
            it !== entity
        }
        for (victim in victims) {
            if (hitSet.claim(victim.id, AttackExemption.isExempt(victim))) {
                // A fresh gore. Suspend the stall detector for a few ticks: the very act of
                // running a mob through -- and of launching it down the line into the next
                // one -- crams the lane and pushes back on the unicorn, and that pushback is
                // not the wall-or-terrain stop `stalled` exists to catch. A charge that is
                // still connecting is still charging, however much it is being jostled. The
                // genuine no-advance stall (a fence corner, a mob that will not move) fires
                // the instant this grace lapses, and a wall never reaches here at all.
                strikeGrace = STALL_STRIKE_GRACE
                // Launch only if the hit registered. `damage` returns false when a shield or
                // an invulnerability frame fully cancels it -- and a hit that dealt nothing
                // throws nothing. A hit that landed but was merely reduced returns true, and
                // still launches: the horn connected. The claim is spent either way, so a
                // fully-blocked victim is not re-struck later in the same run.
                if (victim.damage(source, amount)) {
                    launch(victim, impactSpeed)
                }
            }
        }
    }

    /**
     * Throw [victim] along the charge heading, up more than out.
     *
     * `takeKnockback` cannot do this: it clamps the vertical component to 0.4, which buys a
     * long slide and no arc. So the velocity is written directly with `setVelocity` (not
     * `addVelocity`, or a falling victim's downward arc would eat the launch) and
     * `velocityModified` is set -- the one of the two velocity flags that makes the tracker
     * send the packet, without which mobs fly and players stand there. See [ChargeLaunch] for
     * the geometry, and read the hoglin, which gets all of this right.
     *
     * Knockback resistance is applied by hand, in [ChargeLaunch.launchVelocity], because
     * leaving `takeKnockback` means nothing applies it for us -- so an armored player is
     * moved less. The heading is the snapshotted charge heading, so the throw is downrange
     * and never back toward the unicorn.
     */
    private fun launch(victim: LivingEntity, impactSpeed: Double) {
        val resistance = victim.getAttributeValue(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE)
        val v = ChargeLaunch.launchVelocity(headingX, headingZ, impactSpeed, resistance)
        victim.setVelocity(v.x, v.y, v.z)
        victim.velocityModified = true
    }

    /** How a run stopped before its thirty ticks were up, if it did. */
    private enum class RunEnd { NONE, IMPACT, WATER, STALL }

    /**
     * Something stopped the run short.
     *
     * Shallow water and brush do not qualify -- a unicorn should charge through a stream
     * and through a wheat field. Deep water does, because [HornedEntity.isAfloat] is the
     * same test that puts the animal into a paddle, and a paddling gallop is nonsense.
     *
     * Returns *which*, because the recovery is drawn from it. Only [RunEnd.IMPACT] is a
     * wall: a stall is a fence corner or a mob that would not push, and neither is
     * something to be dazed by. Note the ordering is load-bearing in one respect only --
     * [stalled] samples the position and must be called at most once per run tick, so it
     * comes last and behind the short-circuits, exactly as the boolean chain did.
     */
    private fun runEnds(): RunEnd {
        if (entity.horizontalCollision) return RunEnd.IMPACT
        if (entity.isAfloat() || entity.isSwimming) return RunEnd.WATER
        return if (stalled()) RunEnd.STALL else RunEnd.NONE
    }

    /**
     * Has the unicorn stopped advancing, without the collision flag noticing?
     *
     * A soul-sand slope, a fence corner, a mob it cannot push. The only honest measure is
     * how far it actually went, and that has to be sampled here rather than read off the
     * entity, because **`entity.prevX` is not last tick's position while a goal is
     * running**. `Entity.baseTick` copies `x` into `prevX` before the AI ticks, and
     * `travel` moves the entity after it -- so from inside this method `x - prevX` is
     * always exactly zero, and a stall check built on it fires on every tick. It did:
     * the run died three ticks in, at the grace period's end, and skidded 1.4 blocks
     * from where it started.
     *
     * So the goal remembers where the entity stood on the previous run tick. The value
     * read on run tick N is the ground covered during tick N-1, which is the last tick
     * this goal drove. The first two samples are discarded: on the opening run tick no
     * driven tick has happened yet, and the one before it was a windup shuffle.
     */
    private fun stalled(): Boolean {
        val dx = entity.x - lastRunX
        val dz = entity.z - lastRunZ
        lastRunX = entity.x
        lastRunZ = entity.z
        runSamples++
        if (runSamples <= STALL_GRACE_SAMPLES) return false
        // A strike landed within the last few ticks: the slowdown is cramming, not a stop.
        if (strikeGrace > 0) {
            strikeGrace--
            return false
        }
        return dx * dx + dz * dz < STALL_SPEED * STALL_SPEED
    }

    /**
     * Fifteen ticks in which the unicorn cannot turn and cannot start another attack --
     * or thirty-four of them, if it hit a wall. See [Charge.recoveryTicks].
     *
     * Neither is enforced by a flag. It cannot turn because this goal holds LOOK and
     * writes the snapshotted yaw back every tick; it cannot attack because the pose is
     * still CHARGE and every attack goal refuses to start on a posing entity.
     *
     * [SKID_FRICTION] is applied through both. After an impact the horizontal velocity is
     * already zero -- `run` killed it on the tick of the collision -- so the extra ticks
     * multiply nothing, and a dazed unicorn stands where it stopped.
     */
    private fun recover(elapsed: Int): Int {
        entity.navigation.stop()
        entity.bodyYaw = headingYaw
        entity.headYaw = headingYaw

        val velocity = entity.velocity
        entity.setVelocity(velocity.x * SKID_FRICTION, velocity.y, velocity.z * SKID_FRICTION)
        entity.velocityDirty = true
        return elapsed + 1
    }

    /**
     * End the pose, however it ended.
     *
     * Idempotent, because it is reached from three directions: the counter running out,
     * an aborted windup, and [stop] when a higher-priority goal takes MOVE away. All
     * three owe the same debts -- the pose cleared, the counter zeroed, the global
     * lockout charged, the navigation released.
     */
    private fun finish() {
        if (finished) return
        finished = true
        if (entity.pose == Pose.CHARGE) {
            entity.pose = Pose.NONE
            entity.poseTicks = 0
        }
        entity.attackLockout = AttackSelector.GLOBAL_LOCKOUT_TICKS
        entity.navigation.stop()
        // The set clears when the pose ends, so no victim is carried into the next charge.
        hitSet.clear()
    }

    /** True if a heading could be taken. A target standing inside us has no bearing. */
    private fun snapshotHeading(target: LivingEntity): Boolean {
        val dx = target.x - entity.x
        val dz = target.z - entity.z
        val length = Math.sqrt(dx * dx + dz * dz)
        if (length < 1.0e-4) return false
        headingX = dx / length
        headingZ = dz / length
        headingYaw =
            (MathHelper.atan2(dz, dx) * MathHelper.DEGREES_PER_RADIAN).toFloat() - 90.0f
        return true
    }

    /** Turn the head; the body control swings the body after it. As [RainbowPoseGoal]. */
    private fun turnTowards(target: LivingEntity) {
        val bearing = relativeBearing(entity, target) + entity.bodyYaw
        entity.headYaw = entity.headYaw +
            MathHelper.clamp(
                MathHelper.wrapDegrees(bearing - entity.headYaw),
                -TURN_DEGREES_PER_TICK,
                TURN_DEGREES_PER_TICK,
            )
    }

    private fun legalAttack(target: LivingEntity): Attack? = AttackSelector.select(
        horizontalRange(entity, target),
        relativeBearing(entity, target),
        entity.attackProfile.moves,
    )

    private companion object {
        /** The windup's shuffle. A walk, not a run: the charge has not started yet. */
        const val WINDUP_SPEED = 1.0

        /** The same clamp the rainbow turns under, so the two tells read alike. */
        const val TURN_DEGREES_PER_TICK = 12.0f

        /**
         * Below half the driven speed the unicorn has hit something the collision flag
         * did not catch -- a soul-sand slope, a fence corner, a mob it cannot push.
         */
        const val STALL_SPEED = Charge.SPEED * 0.5

        /** No advance has been driven yet on the first run tick, so do not read one. */
        const val STALL_GRACE_SAMPLES = 2

        /**
         * Run ticks a fresh gore buys before the stall detector may end the charge again.
         *
         * The bug this exists for: a charge skewering a line of mobs launches victim #1
         * forward along the heading into the rest of the line, the resulting cramming pushes
         * back on the unicorn hard enough to drop its measured advance under [STALL_SPEED],
         * and [stalled] -- which cannot tell that jostle from a wall the collision flag
         * missed -- ends the run one victim in. So a strike suspends the detector for this
         * many ticks; each further gore refreshes it (see [strikeHornBox], which re-arms it on
         * every fresh claim), so a run that keeps connecting never stalls, while a run that stops
         * connecting is back under the detector within this window.
         *
         * **Twenty ticks, up from eight.** In-client the skewer "worked once on three": eight ticks
         * bridges mobs a block or two apart in the clean case, but a real line is not evenly
         * spaced -- victim #1 launched into #2 crams the lane, the whole knot drifts, and the gap
         * before the horn reaches the next live body can run past eight ticks even though the run
         * is still plowing. Twenty ticks spans essentially the whole thirty-tick run once any gore
         * has landed, so a charge that connects at all carries through the full line; a run that
         * never connects (no gore, no re-arm) is unaffected and stalls exactly as before. This is
         * the width of the post-strike blind spot, not a floor on recovery: a wall is untouched by
         * any of it -- `horizontalCollision` is tested ahead of [stalled] in [runEnds] and ends the
         * run (and dazes) on the spot regardless of grace.
         */
        const val STALL_STRIKE_GRACE = 20

        /** Horizontal velocity retained per recovery tick: fifteen of these ≈ a stop. */
        const val SKID_FRICTION = 0.80

        /**
         * The bounce off a wall, in blocks per tick, backward along the run's heading.
         *
         * Decayed by [SKID_FRICTION] each recovery tick, so it carries the unicorn back
         * about `0.24 / (1 - 0.80)` = 1.2 blocks -- roughly the length of the lowered horn,
         * which is exactly how far inside the wall the tip was when the run stopped. Enough
         * to pull the head into open air, not enough to look like a knockback.
         */
        const val RECOIL_SPEED = 0.24
    }
}
