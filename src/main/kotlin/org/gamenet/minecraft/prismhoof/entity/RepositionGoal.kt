package org.gamenet.minecraft.prismhoof.entity

import net.minecraft.entity.ai.NoPenaltyTargeting
import net.minecraft.entity.ai.goal.Goal
import net.minecraft.util.math.Vec3d
import java.util.EnumSet

/**
 * What a unicorn with a target and no legal attack does instead of standing still.
 *
 * The dead bands in [AttackSelector] are deliberate -- nothing is legal between 4 and 6
 * blocks in front, nor between 3 and 6 behind -- and without this goal a unicorn that
 * wandered into one would simply freeze there, staring, for as long as the target stayed
 * put. Reposition is how it gets out.
 *
 * Below the attack goals in priority, so a legal attack always wins. It never runs
 * alongside one: the selector returning null is precisely the condition that no attack
 * goal can start.
 *
 * One behavior for now. The split by disposition -- territory may turn, step and back
 * away; anger may additionally pursue and strafe -- arrives in the `reposition` phase.
 * What is here is only enough that nothing stands paralysed.
 */
class RepositionGoal(private val entity: HornedEntity) : Goal() {

    init {
        controls = EnumSet.of(Control.MOVE, Control.LOOK)
    }

    /** Ticks until the next repath. A fresh A* every tick is a fresh A* wasted. */
    private var repathCooldown = 0

    override fun shouldRunEveryTick(): Boolean = true

    override fun canStart(): Boolean {
        if (entity.isPosing) return false
        val target = entity.target ?: return false
        if (!target.isAlive) return false
        return AttackSelector.select(
            horizontalRange(entity, target),
            relativeBearing(entity, target),
            entity.attackProfile.moves,
        ) == null
    }

    override fun shouldContinue(): Boolean = canStart()

    override fun start() {
        repathCooldown = 0
    }

    override fun stop() {
        entity.navigation.stop()
    }

    override fun tick() {
        val target = entity.target ?: return
        // Turning is free and happens every tick. It is also the only thing needed when
        // the target is at a good range but off to the flank: the body control swings the
        // body after the head, and a cone that was illegal becomes legal.
        entity.lookControl.lookAt(target, LOOK_DEGREES_PER_TICK, LOOK_DEGREES_PER_TICK)

        if (repathCooldown-- > 0) return
        repathCooldown = REPATH_INTERVAL_TICKS

        val range = horizontalRange(entity, target)
        when {
            range > AttackSelector.CHARGE_MAX_RANGE -> entity.navigation.startMovingTo(target, APPROACH_SPEED)
            range < AttackSelector.CHARGE_MIN_RANGE -> backAway(target)
            // In the band, wrong cone. Turn, and let the turn do the work.
            else -> entity.navigation.stop()
        }
    }

    /**
     * Open the range until a charge is legal again -- decisively, in one committed move.
     *
     * The earlier version handed [NoPenaltyTargeting] a bare "somewhere away" and re-rolled
     * it every repath. Each roll landed a random point within the retreat radius, often only
     * a block or two further out and off to the flank, so the unicorn shuffled sideways as
     * much as back and lost the race with a target walking straight in: move a little, get
     * hit, move a little, get hit. The fix aims at a committed point straight back from the
     * target -- out at [RETREAT_TARGET_RANGE], and further still when the target is closing
     * fast (see [retreatDestination]'s velocity-aware lead) -- so a single retreat clears the
     * whole 4-to-6 dead band with margin and ends where the charge is legal, at a calm pace.
     *
     * [NoPenaltyTargeting] stays as the fallback for the one case the straight line cannot
     * serve: a unicorn backed against a wall, whose retreat point is unreachable. It sidles
     * along the obstacle instead of grinding into the stone, exactly as `FleeEntityGoal` does.
     */
    private fun backAway(target: net.minecraft.entity.LivingEntity) {
        val dest = retreatDestination(entity.pos, target.pos, target.velocity)
        if (entity.navigation.startMovingTo(dest.x, dest.y, dest.z, RETREAT_SPEED)) return

        val away = NoPenaltyTargeting.findFrom(entity, RETREAT_HORIZONTAL, RETREAT_VERTICAL, target.pos)
        if (away == null) {
            entity.navigation.stop()
            return
        }
        entity.navigation.startMovingTo(away.x, away.y, away.z, RETREAT_SPEED)
    }

    companion object {
        /**
         * Where to retreat to: straight back from the target along the current bearing, out
         * at a *velocity-aware* range from the target.
         *
         * Pure geometry, so the decisive-escape arithmetic can be checked without a world.
         * Aiming at a point a distance from the *target* (not a fixed distance from the
         * unicorn) means the destination is past the 6-block minimum no matter where in the
         * dead band the unicorn started.
         *
         * The base standoff is [RETREAT_TARGET_RANGE], but a fast pursuer eats into the gap
         * between repaths ([REPATH_INTERVAL_TICKS] apart), so the aim leads the closing
         * threat: `effectiveRange = RETREAT_TARGET_RANGE + LEAD_TICKS * closingSpeed`, where
         * `closingSpeed` is the component of the target's horizontal velocity *along the flee
         * axis* -- how fast the target is running into the unicorn. Negatives (a fleeing or
         * idle target) clamp to 0 so they never shrink the range, and the whole thing caps at
         * [RETREAT_MAX_RANGE] so it never bolts to the horizon. A stationary target reproduces
         * the old fixed-range point exactly.
         */
        fun retreatDestination(from: Vec3d, targetPos: Vec3d, targetVel: Vec3d): Vec3d {
            val dx = from.x - targetPos.x
            val dz = from.z - targetPos.z
            val dist = Math.sqrt(dx * dx + dz * dz)
            // awayDir: horizontal unit vector from the target to the unicorn -- the way to run.
            // Degenerate only if the target is exactly underfoot; back off along +x then.
            val ux: Double
            val uz: Double
            if (dist < 1.0e-4) {
                ux = 1.0; uz = 0.0
            } else {
                ux = dx / dist; uz = dz / dist
            }
            // How fast the target is closing along the flee axis. Positive when it chases into
            // the unicorn (target velocity points the same way as awayDir); clamp negatives.
            val closingSpeed = Math.max(0.0, targetVel.x * ux + targetVel.z * uz)
            val effectiveRange =
                Math.min(RETREAT_MAX_RANGE, RETREAT_TARGET_RANGE + LEAD_TICKS * closingSpeed)
            return Vec3d(
                targetPos.x + ux * effectiveRange,
                from.y,
                targetPos.z + uz * effectiveRange,
            )
        }

        /**
         * How far back a retreat aims, measured from the target. **14.5, up from 11.5.**
         *
         * Bumped a further ~3 blocks on in-client feel: 11.5 still left the unicorn caught too
         * close. A retreat only fires once the target is inside [AttackSelector.CHARGE_MIN_RANGE]
         * (6), and a pursuer then eats the gap back down before the next one, so the *felt*
         * standoff was well under the aimed range.
         *
         * 14.5 deliberately overshoots [AttackSelector.CHARGE_MAX_RANGE] (12) -- a reversal of the
         * old "keep the retreat inside charge range" rule. A pursuing target (the common case)
         * closes that last ~2.5 blocks into charge range on its own, so the unicorn waits at a
         * comfortable distance and charges as the target arrives rather than backing only to the
         * edge of melee. Against an idle target, [RepositionGoal.tick]'s `range > CHARGE_MAX_RANGE`
         * branch walks it back in until a charge is legal; that brief approach is the price of the
         * larger standoff, and it reads as a predator holding ground, not fleeing.
         */
        const val RETREAT_TARGET_RANGE = 14.5

        /**
         * How many ticks of the target's closing speed the retreat aim leads by. Sized to the
         * gap between repaths ([REPATH_INTERVAL_TICKS] = 10): the aim is only refreshed that
         * often, so leading by that many ticks of closing motion keeps the destination ahead of
         * where a fast pursuer will actually be by the next repath, instead of behind it.
         * Kept numerically equal to [REPATH_INTERVAL_TICKS] (a `const val` cannot call
         * `.toDouble()`, so it is written as the literal 10.0).
         */
        const val LEAD_TICKS = 10.0

        /**
         * Cap on the velocity-led range, so a very fast closing target cannot fling the aim out
         * to the horizon and turn a back-away into a bolt. 19 sits ~4.5 blocks past the base
         * [RETREAT_TARGET_RANGE] (14.5) -- the same headroom the cap gave the old 11.5 base -- so
         * the lead still matters against a real pursuer (a baby zombie's ~0.345/tick closing leads
         * to ~18, just under) while still bounding it.
         */
        const val RETREAT_MAX_RANGE = 19.0

        /** A walk. Closing at a run would carry the unicorn straight through its band. */
        const val APPROACH_SPEED = 1.0

        /**
         * A walk-back multiplier, **1.2, down from 1.7.** The retreat's *effective* pace is
         * [UnicornEntity]'s `GENERIC_MOVEMENT_SPEED` (0.48) times this, so at 1.7 it ran
         * 0.48 x 1.7 = 0.816 -- and because the body turns at a roughly fixed rate, that speed
         * covered a lot of ground mid-turn and the turn-and-go read as jerky/whippy in client.
         *
         * 0.48 x 1.2 = 0.576 restores the *original* retreat pace (old attribute 0.35 x old
         * multiplier 1.6 ~= 0.56), so the turn-and-go feels like it did before the movement
         * attribute was bumped to outrun baby zombies. The raised attribute still tops out fast
         * enough that 0.576 clears a baby zombie's 0.345 with a comfortable margin -- the
         * outrun is preserved; only the retreat's turn is calmed. Reversing the multiplier, not
         * the attribute, is what keeps both true at once.
         */
        const val RETREAT_SPEED = 1.2

        const val LOOK_DEGREES_PER_TICK = 30.0f
        const val REPATH_INTERVAL_TICKS = 10

        /** The wall-hugging fallback's search box, when the straight retreat is blocked. */
        const val RETREAT_HORIZONTAL = 10
        const val RETREAT_VERTICAL = 5
    }
}
