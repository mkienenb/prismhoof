package org.gamenet.minecraft.prismhoof.gametest

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest
import net.minecraft.block.Blocks
import net.minecraft.entity.EntityType
import net.minecraft.entity.effect.StatusEffectInstance
import net.minecraft.entity.effect.StatusEffects
import net.minecraft.entity.mob.ZombieEntity
import net.minecraft.test.GameTest
import net.minecraft.test.TestContext
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.Vec3d
import org.gamenet.minecraft.prismhoof.PrismHoofMod
import org.gamenet.minecraft.prismhoof.entity.AttackSelector
import org.gamenet.minecraft.prismhoof.entity.UnicornEntity

/**
 * The velocity-aware retreat, against a *genuinely moving* pursuer, in a world.
 *
 * `RepositionGameTest` drives its threat by teleporting an armor stand -- which carries no
 * engine velocity, so the velocity-aware lead in
 * [org.gamenet.minecraft.prismhoof.entity.RepositionGoal.retreatDestination] never fires there
 * (`getVelocity()` is ~0); it pins the base retreat geometry only. This test's pursuer is a
 * real baby zombie that *navigates* into the unicorn every tick, so it carries a true closing
 * velocity -- the exact quantity the lead reads (`closingSpeed`). Running the retreat against
 * a live-velocity pursuer exercises that code path end to end, not just the zero-velocity case.
 *
 * It also pins the other half of this change: the calmed `RETREAT_SPEED` (1.7 -> 1.2, effective
 * 0.48 x 1.2 = 0.576) still out-distances a real baby zombie (~0.345), so the turn was calmed
 * without giving up the outrun. The unicorn is driven only by its own `RepositionGoal` (the
 * FORCED attack flag is off, so nothing else takes the move controls); it opens the gap well
 * clear of the 6-block dead band into charge range, reaching ~9.
 *
 * What this does NOT do is isolate the lead *term's magnitude* behaviourally: a pursuer fast
 * enough to make reverting the lead visibly collapse the gap also made the sim chaotic enough
 * that its peak swung run to run, so it could not be asserted on deterministically. The lead's
 * arithmetic is pinned instead by `RepositionSpec` (a closing target pushes the aim out by
 * `LEAD_TICKS * closingSpeed`, capped) plus code review -- as prior tests here have honestly
 * done. And whether the turn *reads* calm on screen only `runClient` shows.
 */
class RetreatLeadGameTest : FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 220)
    fun aGoalDrivenRetreatOutdistancesALiveVelocityBabyZombie(context: TestContext) {
        buildRunway(context)
        val unicorn = context.spawnEntity(PrismHoofMod.UNICORN, BlockPos(2, 3, 2))
        val zombie = context.spawnEntity(EntityType.ZOMBIE, BlockPos(2, 3, 7)) as ZombieEntity

        var maxRange = 0.0
        var asserted = false

        context.runAtTick(2) {
            // Five blocks dead ahead, deep in the front dead band: only RepositionGoal runs.
            unicorn.bodyYaw = 0.0f
            unicorn.headYaw = 0.0f
            unicorn.yaw = 0.0f
            unicorn.setOnGround(true)
            zombie.setBaby(true)
            zombie.setPersistent()
            zombie.setPosition(unicorn.x, unicorn.y, unicorn.z + 5.0)
            // Fire resistance so daylight cannot rob the test of its pursuer mid-run.
            zombie.addStatusEffect(StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 4000, 0))
        }

        for (tick in 3L..215L) {
            context.runAtTick(tick) {
                if (asserted) return@runAtTick

                // Real navigation, every tick, so the zombie carries a true closing velocity
                // (the quantity the velocity-aware aim reads) rather than a teleport's zero.
                zombie.navigation.startMovingTo(unicorn, DRIVE_SPEED)
                // Nothing else keeps the unicorn's target set with the attack flag off.
                unicorn.target = zombie

                val range = horizontalDistance(unicorn.pos, zombie.pos)
                if (range > maxRange) maxRange = range

                if (tick >= 210L) {
                    asserted = true
                    context.assertTrue(
                        zombie.isAlive,
                        "the pursuing baby zombie died before the test could conclude",
                    )
                    // Comfortably clear of the 6-block minimum against a real, live-velocity
                    // closing pursuer: the calmed-speed retreat out-distances a baby zombie. With
                    // the standoff now aimed at 14.5 (past CHARGE_MAX_RANGE, plus the velocity
                    // lead) the gap opens wider than the ~9 the old 11.5 base reached. The +1.75
                    // line is a floor with ample margin under that.
                    context.assertTrue(
                        maxRange >= AttackSelector.CHARGE_MIN_RANGE + 1.75,
                        "against a live-velocity baby zombie the unicorn only ever opened the gap " +
                            "to $maxRange; it must back clear of the ${AttackSelector.CHARGE_MIN_RANGE}-" +
                            "block dead band into charge range",
                    )
                    context.complete()
                }
            }
        }
    }

    private companion object {
        /** Hand-drive the zombie's navigation at the base multiplier; its attribute does the rest. */
        const val DRIVE_SPEED = 1.0
    }

    private fun horizontalDistance(from: Vec3d, to: Vec3d): Double {
        val dx = to.x - from.x
        val dz = to.z - from.z
        return Math.sqrt(dx * dx + dz * dz)
    }

    /**
     * Stone under a wide corridor, its barrier shell cleared, and the chunks forced -- so the
     * fleeing pair never walks out of the ticked region mid-retreat.
     */
    private fun buildRunway(context: TestContext) {
        val origin = context.getAbsolutePos(BlockPos(0, 0, 0))
        for (cx in -2..3) {
            for (cz in -2..3) {
                context.world.setChunkForced((origin.x shr 4) + cx, (origin.z shr 4) + cz, true)
            }
        }
        for (x in -14..18) {
            for (z in -20..24) {
                context.world.setBlockState(origin.add(x, 2, z), Blocks.STONE.defaultState)
                for (y in 3..8) {
                    val pos = origin.add(x, y, z)
                    if (context.world.getBlockState(pos).isOf(Blocks.BARRIER)) {
                        context.world.setBlockState(pos, Blocks.AIR.defaultState)
                    }
                }
            }
        }
    }
}
