package org.gamenet.minecraft.robot.entity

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
     * hit, move a little, get hit. The fix aims at a *fixed* point -- straight back from the
     * target, out at the middle of the charge band -- so a single retreat clears the whole
     * 4-to-6 dead band with margin and ends where the charge is legal, and does it at a brisk
     * pace rather than an amble.
     *
     * [NoPenaltyTargeting] stays as the fallback for the one case the straight line cannot
     * serve: a unicorn backed against a wall, whose retreat point is unreachable. It sidles
     * along the obstacle instead of grinding into the stone, exactly as `FleeEntityGoal` does.
     */
    private fun backAway(target: net.minecraft.entity.LivingEntity) {
        val dest = retreatDestination(entity.pos, target.pos)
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
         * at [RETREAT_TARGET_RANGE] from the target.
         *
         * Pure geometry, so the decisive-escape arithmetic can be checked without a world.
         * Aiming at a point a fixed distance from the *target* (not a fixed distance from the
         * unicorn) means the destination is past the 6-block minimum no matter where in the
         * dead band the unicorn started, and never past the 12-block maximum, so the retreat
         * ends in charge range rather than overshooting out of it.
         */
        fun retreatDestination(from: Vec3d, targetPos: Vec3d): Vec3d {
            val dx = from.x - targetPos.x
            val dz = from.z - targetPos.z
            val dist = Math.sqrt(dx * dx + dz * dz)
            // Degenerate only if the target is exactly underfoot; back off along +x then.
            val ux: Double
            val uz: Double
            if (dist < 1.0e-4) {
                ux = 1.0; uz = 0.0
            } else {
                ux = dx / dist; uz = dz / dist
            }
            return Vec3d(
                targetPos.x + ux * RETREAT_TARGET_RANGE,
                from.y,
                targetPos.z + uz * RETREAT_TARGET_RANGE,
            )
        }

        /**
         * How far back a retreat aims, measured from the target. **11.5, up from 9.0.**
         *
         * The in-client complaint was that the unicorn backed away too little and kept getting
         * caught inside melee range. Standing off at 11.5 (rather than the old 9) buys more
         * breathing room while staying inside the charge band -- it is deliberately below
         * [AttackSelector.CHARGE_MAX_RANGE] = 12, so the retreat still ends with the target in
         * charge range rather than sitting on the boundary or overshooting out of it and having
         * to close back in.
         */
        const val RETREAT_TARGET_RANGE = 11.5

        /** A walk. Closing at a run would carry the unicorn straight through its band. */
        const val APPROACH_SPEED = 1.0

        /**
         * Brisk, not a bolt. Faster than the amble so the retreat wins the race with a
         * target walking straight in; the fixed destination stops it on arrival, so the
         * extra speed only reaches charge range sooner, it does not overshoot. Eased back to
         * 1.7 (from 1.8) because the turn-and-go read as jerky in client -- halfway to the
         * old 1.6.
         */
        const val RETREAT_SPEED = 1.7

        const val LOOK_DEGREES_PER_TICK = 30.0f
        const val REPATH_INTERVAL_TICKS = 10

        /** The wall-hugging fallback's search box, when the straight retreat is blocked. */
        const val RETREAT_HORIZONTAL = 10
        const val RETREAT_VERTICAL = 5
    }
}
