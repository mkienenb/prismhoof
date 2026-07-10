package org.gamenet.minecraft.robot.entity

import net.minecraft.entity.ai.NoPenaltyTargeting
import net.minecraft.entity.ai.goal.Goal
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
            range > AttackSelector.CHARGE_MAX_RANGE -> entity.navigation.startMovingTo(target, SPEED)
            range < AttackSelector.CHARGE_MIN_RANGE -> backAway(target)
            // In the band, wrong cone. Turn, and let the turn do the work.
            else -> entity.navigation.stop()
        }
    }

    /**
     * Open the range until a charge is legal again.
     *
     * [NoPenaltyTargeting] is what `FleeEntityGoal` uses: it picks a reachable point
     * away from a position rather than a bare vector, so a unicorn backed against a cliff
     * sidles along it instead of walking into the stone.
     */
    private fun backAway(target: net.minecraft.entity.LivingEntity) {
        val away = NoPenaltyTargeting.findFrom(entity, RETREAT_HORIZONTAL, RETREAT_VERTICAL, target.pos)
        if (away == null) {
            entity.navigation.stop()
            return
        }
        entity.navigation.startMovingTo(away.x, away.y, away.z, SPEED)
    }

    private companion object {
        /** A walk. Closing at a run would carry the unicorn straight through its band. */
        const val SPEED = 1.0
        const val LOOK_DEGREES_PER_TICK = 30.0f
        const val REPATH_INTERVAL_TICKS = 10

        /** Far enough to clear the 6-block minimum from anywhere inside the dead band. */
        const val RETREAT_HORIZONTAL = 10
        const val RETREAT_VERTICAL = 5
    }
}
