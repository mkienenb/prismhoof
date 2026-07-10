package org.gamenet.minecraft.robot.gametest

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest
import net.minecraft.entity.EntityType
import net.minecraft.test.GameTest
import net.minecraft.test.TestContext
import net.minecraft.util.math.Box
import net.minecraft.util.math.BlockPos
import org.gamenet.minecraft.robot.RobotMod
import org.gamenet.minecraft.robot.entity.Charge
import org.gamenet.minecraft.robot.entity.ChargeAttackGoal
import org.gamenet.minecraft.robot.entity.Pose
import org.gamenet.minecraft.robot.entity.UnicornEntity
import org.gamenet.minecraft.robot.entity.chargeHornBox

/**
 * One box, two callers.
 *
 * The whole value of the phase-03 debug overlay is that a visible mismatch between the drawn
 * box and where a target takes damage is a bug in the *attack*, not in the overlay -- and that
 * only holds if the overlay and the damage read the very same box. `HornBoxDebugRenderer` draws
 * `entity.hornBox(tickDelta)`; `charge-impact` will damage against `chargeHornBox(hornTip)`.
 * Both funnel through [UnicornEntity.hornTip] and `PartPlacement.place`, the one copy of the
 * pivot-and-tilt trigonometry, so they cannot disagree. This test pins that they do not.
 *
 * It needs a live entity because `hornTip` reads interpolated world position and rotation off a
 * spawned mob, which a Kotest spec (`HornBoxSpec`, `PartPlacementSpec`) cannot supply. Those
 * specs cover the box's shape from a synthetic tip; this covers that the two runtime callers
 * see one box, at a standstill and again mid-charge with the head dropped, where a stray second
 * copy of the trig would be most likely to drift.
 */
class HornBoxGameTest : FabricGameTest {

    /**
     * The box the overlay draws is, tick for tick, the box the charge will damage against --
     * before the charge, and again mid-run when the charging head-drop has swung the horn.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE)
    fun theDrawnBoxIsTheBoxTheChargeDamagesAgainst(context: TestContext) {
        val unicorn = context.spawnEntity(RobotMod.UNICORN, BlockPos(1, 1, 1))
        faceNorthOnGround(unicorn)

        // At a standstill: the box the overlay would draw equals the box damage would test.
        assertSameBox(context, unicorn, "standing")

        // Now drive a charge so the head drops and the horn -- and its box -- travels.
        val target = context.spawnEntity(EntityType.ARMOR_STAND, BlockPos(1, 1, 1))
        target.setPosition(unicorn.x, unicorn.y, unicorn.z + 8.0)
        unicorn.target = target

        val goal = ChargeAttackGoal(unicorn)
        context.assertTrue(goal.canStart(), "a target 8 blocks dead ahead is chargeable")
        goal.start()
        context.assertTrue(unicorn.pose == Pose.CHARGE, "start should enter the charge pose")

        // Windup, then the first run tick: the head has dropped and the horn is aimed level.
        repeat(Charge.WINDUP_TICKS) { goal.tick() }
        assertSameBox(context, unicorn, "at the run's first tick")

        // Deeper into the run, the horn is still swinging as the drop eases in.
        repeat(3) { goal.tick() }
        assertSameBox(context, unicorn, "mid-run")

        context.complete()
    }

    /**
     * The overlay draws `entity.hornBox(tickDelta)`; the damage will build
     * `chargeHornBox(entity.hornTip(tickDelta))`. Assert they are the same box, corner for
     * corner. `tickDelta = 1.0` -- both callers read the same delta on the tick they run.
     */
    private fun assertSameBox(context: TestContext, unicorn: UnicornEntity, phase: String) {
        val drawn: Box = unicorn.hornBox(1.0f)
        val damaged: Box = chargeHornBox(unicorn.hornTip(1.0f))
        context.assertTrue(
            drawn.minX == damaged.minX && drawn.minY == damaged.minY && drawn.minZ == damaged.minZ &&
                drawn.maxX == damaged.maxX && drawn.maxY == damaged.maxY && drawn.maxZ == damaged.maxZ,
            "the drawn box ($drawn) and the box charge damages against ($damaged) must be one " +
                "box $phase, or the overlay is lying about where the horn is",
        )
    }

    /** Yaw zero faces +Z. `canStart` reads bodyYaw, and requires the ground. */
    private fun faceNorthOnGround(unicorn: UnicornEntity) {
        unicorn.bodyYaw = 0.0f
        unicorn.headYaw = 0.0f
        unicorn.yaw = 0.0f
        unicorn.setOnGround(true)
    }
}
