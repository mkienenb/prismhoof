package org.gamenet.minecraft.robot.entity

import net.minecraft.entity.ai.goal.Goal
import net.minecraft.util.math.MathHelper
import java.util.EnumSet

/**
 * Holds a horned entity still and aims its horn at its partner for as long as a
 * rainbow is running between them.
 *
 * A goal rather than code that reaches into the goal selector and disables things.
 * Claiming the MOVE, LOOK and JUMP controls at priority 0 is what preempts wandering
 * and look-around; that is precisely what the control flags are for, and the selector
 * restores the other goals on its own when this one stops.
 *
 * Freezing is not decoration. The arc is anchored to two horn tips, and under
 * WanderAroundFarGoal those anchors drift -- motes tolerate that, a quad strip
 * shears and snaps.
 */
class RainbowPoseGoal(private val entity: HornedEntity) : Goal() {

    init {
        controls = EnumSet.of(Control.MOVE, Control.LOOK, Control.JUMP)
    }

    override fun canStart(): Boolean = entity.isPosing && entity.partner() != null

    override fun shouldContinue(): Boolean = canStart()

    override fun start() {
        entity.navigation.stop()
    }

    override fun stop() {
        entity.navigation.stop()
    }

    override fun tick() {
        val partner = entity.partner() ?: return
        entity.navigation.stop()

        // Aim from our eyes rather than our own horn tip: the tip's position depends
        // on pitch, so aiming from it would feed this tick's output back into next
        // tick's input. Eye height does not move with pitch.
        val from = entity.eyePos
        val to = partner.hornTip(1.0f)
        val dx = to.x - from.x
        val dy = to.y - from.y
        val dz = to.z - from.z
        val horizontal = MathHelper.sqrt((dx * dx + dz * dz).toFloat()).toDouble()

        val targetYaw =
            (MathHelper.atan2(dz, dx) * MathHelper.DEGREES_PER_RADIAN).toFloat() - 90.0f
        // MC pitch grows downward, so a partner above us is a negative pitch.
        val targetPitch =
            -(MathHelper.atan2(dy, horizontal) * MathHelper.DEGREES_PER_RADIAN).toFloat()

        // Turn the head, and let the body follow it. MobEntity's body control runs
        // after the goals and swings bodyYaw toward headYaw on its own; driving
        // bodyYaw here as well would fight it.
        entity.headYaw = stepTowards(entity.headYaw, targetYaw, TURN_DEGREES_PER_TICK)
        entity.pitch = stepTowards(entity.pitch, targetPitch, TURN_DEGREES_PER_TICK)
    }

    /** Move [from] toward [to] the short way round, by at most [step] degrees. */
    private fun stepTowards(from: Float, to: Float, step: Float): Float =
        from + MathHelper.clamp(MathHelper.wrapDegrees(to - from), -step, step)

    private companion object {
        /** Slow enough to read as turning to look, not as snapping into place. */
        const val TURN_DEGREES_PER_TICK = 12.0f
    }
}
