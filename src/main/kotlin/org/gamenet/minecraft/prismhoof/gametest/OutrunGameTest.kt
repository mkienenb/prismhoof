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
import org.gamenet.minecraft.prismhoof.entity.UnicornEntity

/**
 * The outrun, in a world, ticked by the real server.
 *
 * The in-client complaint was that a unicorn could not shake a baby zombie: at the old
 * movement speed of 0.35 it was a near-tie with the ~0.345 a baby zombie effectively runs
 * (adult zombie 0.23 lifted +50% by [ZombieEntity.setBaby]), so it never opened the gap.
 * `OutrunSpec` pins the attribute arithmetic; this proves it in motion -- a fleeing unicorn
 * driven at the same navigation speed as a chasing baby zombie actually out-distances it,
 * which a 0.48 unicorn does and a 0.35 one does not.
 *
 * Both entities are driven by hand through the **navigation** each tick at the *same* speed
 * multiplier, so the only thing that differs between them is the movement-speed attribute --
 * exactly the quantity under test. Neither is given a target, so no attack or wander goal
 * takes the move controls out from under the hand-issued path (the wander goals only start on
 * an idle navigation, and a path re-issued every tick is never idle). The baby zombie is given
 * fire resistance so daylight burning cannot kill it mid-run and rob the test of its pursuer.
 *
 * What it cannot show is whether the escape *reads* right on screen. Only `runClient` does.
 */
class OutrunGameTest : FabricGameTest {

    /**
     * A unicorn fleeing straight down a corridor, with a baby zombie chasing at the same
     * navigation speed, opens the gap well past where it started -- it is not a near-tie.
     *
     * RED at the old 0.35 (the gap barely moves off its starting four blocks, the assertion's
     * growth threshold is not met); GREEN at 0.48 (the faster attribute pulls the unicorn
     * clear). The margin asserted is deliberately larger than the noise of a single accel ramp.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 200)
    fun aFleeingUnicornOutdistancesAChasingBabyZombie(context: TestContext) {
        buildRunway(context)
        val unicorn = context.spawnEntity(PrismHoofMod.UNICORN, BlockPos(2, 3, 20))
        val zombie = context.spawnEntity(EntityType.ZOMBIE, BlockPos(2, 3, 24)) as ZombieEntity

        var startGap = 0.0
        var maxGap = 0.0
        var fleeZ = 0.0
        var asserted = false

        context.runAtTick(2) {
            // The unicorn on its mark, the baby zombie START_GAP blocks behind it (both at +Z,
            // the unicorn nearer the -Z end it flees toward). A real baby: the +50% speed
            // modifier is what makes 0.35 a tie, so the flag must actually be set.
            unicorn.refreshPositionAndAngles(unicorn.x, unicorn.y, unicorn.z, 180.0f, 0.0f)
            unicorn.setOnGround(true)
            zombie.setBaby(true)
            zombie.setPersistent()
            zombie.setPosition(unicorn.x, unicorn.y, unicorn.z + START_GAP)
            zombie.addStatusEffect(StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 4000, 0))
            startGap = horizontalDistance(unicorn.pos, zombie.pos)
            maxGap = startGap
            // A fixed point far down the -Z corridor, in world coords, well inside the floor laid
            // by buildRunway -- far enough the flee never arrives and idles the navigation.
            fleeZ = unicorn.z - FLEE_DISTANCE
        }

        for (tick in 3L..195L) {
            context.runAtTick(tick) {
                if (asserted) return@runAtTick

                // The unicorn flees toward -Z, to a fixed far point down the corridor; the baby
                // zombie repaths to the unicorn's current position. Same speed multiplier, so the
                // race is settled by the movement-speed attribute alone.
                unicorn.navigation.startMovingTo(unicorn.x, unicorn.y, fleeZ, DRIVE_SPEED)
                zombie.navigation.startMovingTo(unicorn, DRIVE_SPEED)

                val gap = horizontalDistance(unicorn.pos, zombie.pos)
                if (gap > maxGap) maxGap = gap

                if (tick >= 190L) {
                    asserted = true
                    context.assertTrue(
                        zombie.isAlive,
                        "the pursuing baby zombie died before the test could conclude",
                    )
                    // The gap must open decisively past its start -- an escape, not a tie. At the
                    // old 0.35 the unicorn and the ~0.345 baby zombie ran neck and neck and this
                    // growth never materialised; at 0.48 the unicorn pulls a clear lead.
                    context.assertTrue(
                        maxGap >= startGap + REQUIRED_GROWTH,
                        "the unicorn must out-distance the baby zombie: started $startGap blocks " +
                            "ahead and only ever reached $maxGap (want >= ${startGap + REQUIRED_GROWTH}); " +
                            "at the old near-tie speed the gap does not open like this",
                    )
                    context.complete()
                }
            }
        }
    }

    private companion object {
        /** Where the pursuer starts, a few blocks behind the unicorn. */
        const val START_GAP = 4.0

        /** How far down the -Z corridor the flee point sits from the unicorn's spawn. Well inside the floor. */
        const val FLEE_DISTANCE = 44.0

        /** Both entities are driven at this one multiplier, so only the attribute differs. */
        const val DRIVE_SPEED = 1.0

        /**
         * Growth the gap must show over the run. Comfortably above the couple of blocks a single
         * acceleration ramp buys, and far above the ~0 a 0.35-vs-0.345 near-tie ever opened.
         */
        const val REQUIRED_GROWTH = 6.0
    }

    private fun horizontalDistance(from: Vec3d, to: Vec3d): Double {
        val dx = to.x - from.x
        val dz = to.z - from.z
        return Math.sqrt(dx * dx + dz * dz)
    }

    /**
     * Stone under a long corridor down -Z, its barrier shell cleared, and the chunks forced.
     * The flee walks the unicorn many blocks in -Z, so the floor must reach past where it ends
     * and the neighbouring chunks must stay ticked or the fleeing pair falls out of the sim.
     */
    private fun buildRunway(context: TestContext) {
        val origin = context.getAbsolutePos(BlockPos(0, 0, 0))
        for (cx in -2..3) {
            for (cz in -3..3) {
                context.world.setChunkForced((origin.x shr 4) + cx, (origin.z shr 4) + cz, true)
            }
        }
        for (x in -12..16) {
            for (z in -30..28) {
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
