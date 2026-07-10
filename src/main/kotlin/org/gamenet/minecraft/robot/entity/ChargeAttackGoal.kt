package org.gamenet.minecraft.robot.entity

import net.minecraft.entity.LivingEntity
import net.minecraft.entity.ai.goal.Goal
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

    override fun tick() {
        if (finished) return
        val elapsed = entity.poseTicks
        val next = when (Charge.phaseAt(elapsed)) {
            ChargePhase.WINDUP -> windup(elapsed)
            ChargePhase.RUN -> run(elapsed)
            ChargePhase.RECOVERY -> recover(elapsed)
            ChargePhase.DONE -> Charge.DURATION_TICKS
        }
        if (finished) return
        if (next >= Charge.DURATION_TICKS) {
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
        entity.navigation.stop()
        entity.bodyYaw = headingYaw
        entity.headYaw = headingYaw
        entity.yaw = headingYaw

        val velocity = entity.velocity
        entity.setVelocity(headingX * Charge.SPEED, velocity.y, headingZ * Charge.SPEED)
        entity.velocityDirty = true

        val end = runEnds()
        if (end != RunEnd.NONE) {
            // Kill the horizontal drive on the spot. Left running against a wall, the
            // per-tick velocity would grind the unicorn along it for the rest of the run.
            entity.setVelocity(0.0, entity.velocity.y, 0.0)
            entity.velocityDirty = true
            // The one thing an early end changes about the recovery: what it looks like.
            // A charge that hit a wall shakes its head off it; a charge that ran out, or
            // bogged down, or waded in, skids. The timing, the velocity kill, the lockout
            // and the cooldown are identical either way.
            entity.chargeBounced = end == RunEnd.IMPACT
            // Not a stop: fall into the recovery and out of it, so an early end runs the
            // same cleanup and earns the same lockout as a full run.
            return Charge.RECOVERY_BEGINS
        }
        return elapsed + 1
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
        return dx * dx + dz * dz < STALL_SPEED * STALL_SPEED
    }

    /**
     * Fifteen ticks in which the unicorn cannot turn and cannot start another attack.
     *
     * Neither is enforced by a flag. It cannot turn because this goal holds LOOK and
     * writes the snapshotted yaw back every tick; it cannot attack because the pose is
     * still CHARGE and every attack goal refuses to start on a posing entity.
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

        /** Horizontal velocity retained per recovery tick: fifteen of these ≈ a stop. */
        const val SKID_FRICTION = 0.80
    }
}
