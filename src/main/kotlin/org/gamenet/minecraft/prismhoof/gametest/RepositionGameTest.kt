package org.gamenet.minecraft.prismhoof.gametest

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest
import net.minecraft.block.Blocks
import net.minecraft.entity.EntityType
import net.minecraft.test.GameTest
import net.minecraft.test.TestContext
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.Vec3d
import org.gamenet.minecraft.prismhoof.PrismHoofMod
import org.gamenet.minecraft.prismhoof.entity.AttackSelector
import org.gamenet.minecraft.prismhoof.entity.UnicornEntity

/**
 * The back-away, in a world, ticked by the server.
 *
 * `RepositionGoal` moves the unicorn through the navigation and `travel` -- neither of
 * which a hand-driven `goal.tick()` exercises, since only the server ticks navigation and
 * only `travel` spends the velocity. So this test is run by the server, like the charge's
 * server-ticked test, and for the same reasons: the unicorn is held on its mark until the
 * goal takes over, and the chunks are force-loaded so it never leaves the ticked region
 * mid-retreat.
 *
 * What it proves: a unicorn stranded five blocks in front of a target -- deep in the
 * 4-to-6 dead band, where nothing is legal -- does not shuffle a block and get hit again.
 * It backs decisively clear of the 6-block minimum, into charge range. The earlier stub
 * re-rolled a random near point every repath and lost the race; this asserts a real escape.
 *
 * What it cannot show: whether the retreat *reads* as a unicorn backing off rather than
 * moonwalking. Only `runClient` does.
 */
class RepositionGameTest : FabricGameTest {

    /**
     * A unicorn stranded at five blocks, with the target *walking straight in* at a slow
     * pace, still opens the gap and clears the 6-block charge minimum.
     *
     * The creeping target is the whole point. Against a stationary target even a feeble
     * retreat eventually wanders clear, so it would not distinguish the fix from the stub
     * it replaced. The in-client complaint was a *race*: "move a little, get hit, move a
     * little, get hit," a retreat too slow and too undirected to out-pace a threat closing
     * on it. So the target here closes at [CREEP] blocks a tick, and the assertion is that
     * the unicorn nonetheless reaches charge range -- which a decisive straight-back retreat
     * does and a slow zig-zagging one does not.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 220)
    fun aStrandedUnicornOutrunsAClosingTargetOutOfTheDeadBand(context: TestContext) {
        buildRunway(context)
        val unicorn = context.spawnEntity(PrismHoofMod.UNICORN, BlockPos(2, 3, 2))
        val target = context.spawnEntity(EntityType.ARMOR_STAND, BlockPos(2, 3, 2))

        var maxRange = 0.0
        var asserted = false

        context.runAtTick(2) {
            // Five blocks dead ahead: inside the front dead band, nothing legal, so the
            // reposition goal -- and only it -- takes the move controls.
            target.setPosition(unicorn.x, unicorn.y, unicorn.z + 5.0)
            unicorn.target = target
            faceNorthOnGround(unicorn)
        }

        for (tick in 3L..215L) {
            context.runAtTick(tick) {
                if (asserted) return@runAtTick

                // Walk the target straight at the unicorn, but never on top of it -- a
                // threat closing in, not one that has already arrived.
                val dx = unicorn.x - target.x
                val dz = unicorn.z - target.z
                val gap = Math.sqrt(dx * dx + dz * dz)
                if (gap > 1.5) {
                    target.setPosition(
                        target.x + dx / gap * CREEP,
                        unicorn.y,
                        target.z + dz / gap * CREEP,
                    )
                }
                // With no active target goal (the FORCED flag is off) nothing else keeps the
                // unicorn's target set, so re-set it every tick.
                unicorn.target = target

                val range = horizontalDistance(unicorn.pos, target.pos)
                if (range > maxRange) maxRange = range

                if (tick >= 210L) {
                    asserted = true
                    // Clear of the 6-block minimum -- an escape into charge range, not a step
                    // that leaves the unicorn to be hit again. The retreat aims back to 14.5 (a
                    // standoff that now deliberately overshoots CHARGE_MAX_RANGE) at the *calmed*
                    // speed 1.2 (effective 0.48 x 1.2 = 0.576); against this teleported closer it
                    // opens a wider gap than the old 11.5 base did. A hand-teleported target
                    // carries no engine velocity, so the velocity-aware lead is inert here --
                    // this pins the base retreat geometry, and the live-velocity behaviour is
                    // proven separately in `RetreatLeadGameTest`. The assertion is a floor: the
                    // stub this replaced shuffled to 4.7 and was overrun, so +0.75 over the
                    // 6-block minimum already distinguishes an escape from a shuffle, and the
                    // larger standoff only widens the margin.
                    context.assertTrue(
                        maxRange >= AttackSelector.CHARGE_MIN_RANGE + 0.75,
                        "the target closed at $CREEP/tick and the unicorn only ever opened the " +
                            "gap to $maxRange; it must back clear of the " +
                            "${AttackSelector.CHARGE_MIN_RANGE}-block dead band into charge range, " +
                            "not shuffle and get hit again",
                    )
                    context.complete()
                }
            }
        }
    }

    private companion object {
        /**
         * A brisk walk-in -- a threat closing on the unicorn at a shade over player-sprint
         * pace, which is the race the retreat has to win. The old stub lost it, dragged down
         * to 4.7 blocks and overrun; the calmed retreat still peaks ~7.6. Slower than this and
         * even the stub eventually wanders clear, so the closing target is what makes this a
         * real test.
         */
        const val CREEP = 0.30
    }

    private fun horizontalDistance(from: Vec3d, to: Vec3d): Double {
        val dx = to.x - from.x
        val dz = to.z - from.z
        return Math.sqrt(dx * dx + dz * dz)
    }

    /** Yaw zero faces +Z, toward the target. The goal reads bodyYaw and requires the ground. */
    private fun faceNorthOnGround(unicorn: UnicornEntity) {
        unicorn.bodyYaw = 0.0f
        unicorn.headYaw = 0.0f
        unicorn.yaw = 0.0f
        unicorn.setOnGround(true)
    }

    /**
     * Stone under a wide corridor, its barrier shell cleared, and the chunks forced.
     *
     * The retreat walks the unicorn several blocks in -Z from the spawn, so -- exactly as
     * the charge's server test learned the hard way -- the floor must extend past where it
     * ends, the `StructureTestUtil` barrier shell must be cut out of the corridor, and the
     * neighbouring chunks must be force-loaded or an entity that walks out of the ticked
     * region simply stops being ticked mid-retreat.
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
