package org.gamenet.minecraft.prismhoof.gametest

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest
import net.minecraft.block.Blocks
import net.minecraft.entity.EntityType
import net.minecraft.entity.mob.ZombieEntity
import net.minecraft.test.GameTest
import net.minecraft.test.TestContext
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.Vec3d
import org.gamenet.minecraft.prismhoof.PrismHoofMod
import org.gamenet.minecraft.prismhoof.entity.Charge
import org.gamenet.minecraft.prismhoof.entity.Pose
import org.gamenet.minecraft.prismhoof.entity.UnicornEntity

/**
 * The charge run through a **line** of mobs, ticked by the real server -- the one thing the
 * hand-driven `ChargeImpactGameTest` cannot show, and the shape of two in-client playtest
 * faults. It asserts two things, and is honest about which one it turns red on:
 *
 * - **The skewer runs the whole line.** All three collinear zombies are gored, and the run
 *   ticks every one of its thirty (so it was not cut short). This is a *positive* guard: the
 *   charge skewers a line and does not stop or slow on an entity hit. What it is **not** is a
 *   reproduction of the in-client "stops after one hit" -- that fault was theorised to be
 *   `stalled` mistaking launch/cramming pushback for a wall, and `ChargeAttackGoal`'s
 *   `STALL_STRIKE_GRACE` guards exactly that -- because a server-ticked charge **cannot**
 *   induce it: `run()` force-writes the unicorn's horizontal velocity to `Charge.SPEED` every
 *   tick, so `move()` carries it a full stride regardless of how the mobs jostle it, and the
 *   measured advance `stalled` reads never drops toward the floor. Verified: this test passes
 *   unchanged with `STALL_STRIKE_GRACE` forced to 0. So the grace is covered by code review
 *   and `ChargeAttackGoalSpec`-style reasoning, not by this test going red; this test only
 *   proves the behaviour it guards still *holds*.
 * - **The thrown victims land off the lane.** Thrown *straight* down the heading, a victim
 *   comes down on the very lane the unicorn overshoots to -- back in immediate re-attack
 *   range. `ChargeLaunch.ASIDE_RADIANS` rotates the throw off the heading, coherently to one
 *   side. **This** is the red/green half: with the aside cast the three victims land a lane
 *   to the -X side of the +Z run (mean signed offset well negative); force the angle to 0 and
 *   they land dead on the lane (mean 0) and this test fails.
 *
 * The setup is `ChargeGameTest.aChargeTickedByTheServerRunsItsFullLength`'s, for its reasons:
 * the AI stays on (a `NoAI` mob never reaches `travel`), and the unicorn is pinned to its
 * mark until the charge preempts the wander goal, so *when* it starts is not what is under
 * test. Each unstruck zombie is held on the lane in X so the collinear line stays collinear
 * until the horn reaches it; a struck one is released to fly its full launch arc.
 *
 * A gore is read as `zombie.attacker === unicorn` rather than as lost health: the horn
 * attributes its damage to the unicorn (`mobAttack`), while sunburn or a cramming shove does
 * not -- so the flag is true of a struck zombie and only a struck zombie, whatever daylight
 * does to its health meanwhile.
 *
 * What this cannot show is whether the skewer *reads* as a skewer. Only `runClient` does.
 */
class ChargeLineGameTest : FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 220)
    fun aChargeSkewersALineAndThrowsEachVictimOffTheLane(context: TestContext) {
        buildRunway(context)
        val unicorn = context.spawnEntity(PrismHoofMod.UNICORN, BlockPos(2, 3, 2))
        // A far target dead ahead, only so the windup snapshots a +Z heading and the run
        // begins; the zombies are collateral the horn runs through on the way to it.
        val target = context.spawnEntity(EntityType.ARMOR_STAND, BlockPos(2, 3, 2))

        var mark: Vec3d? = null
        var chargeSeen = false
        val zombies = ArrayList<ZombieEntity>()
        val struck = BooleanArray(3)
        var sawLastRunTick = false
        var runEndedAt: Vec3d? = null

        // Landing separation: each struck zombie's *signed* lateral offset from the lane
        // (zombie X minus the unicorn's), captured the tick it first comes back to ground and
        // never overwritten -- a zombie that wanders (or dies) afterward must not erase where
        // it landed. Signed, and read as a mean, because the aside cast is *coherent* -- every
        // victim is thrown to the same (-X) side of the +Z lane -- whereas the cramming that a
        // straight throw would leave scatters victims symmetrically about it, averaging to ~0.
        // So a mean well to one side is the aside's fingerprint, and cramming cannot forge it.
        val airborne = BooleanArray(3)
        val NOT_LANDED = Double.NaN
        val landedLateral = DoubleArray(3) { NOT_LANDED }

        context.runAtTick(2) {
            target.setPosition(unicorn.x, unicorn.y, unicorn.z + 9.0)
            unicorn.target = target
            faceNorthOnGround(unicorn)
            mark = unicorn.pos
        }

        for (tick in 3L..215L) {
            context.runAtTick(tick) {
                // Every tick once the line exists, in whatever pose: catch each struck zombie's
                // airborne->grounded transition and freeze its lateral offset there. The lane's
                // X is the unicorn's (its heading is +Z, so it never gains X velocity).
                for (i in zombies.indices) {
                    val z = zombies[i]
                    if (!z.isAlive || !struck[i]) continue
                    if (!z.isOnGround) airborne[i] = true
                    if (airborne[i] && z.isOnGround && landedLateral[i].isNaN()) {
                        landedLateral[i] = z.x - unicorn.x
                    }
                }

                // Before the charge: undo the wander goal so `canStart` keeps seeing a target
                // dead ahead. Nothing here touches the charge once the pose is entered.
                if (!chargeSeen && unicorn.pose != Pose.CHARGE) {
                    val at = mark ?: return@runAtTick
                    unicorn.refreshPositionAndAngles(at.x, at.y, at.z, 0.0f, 0.0f)
                    unicorn.setVelocity(Vec3d.ZERO)
                    faceNorthOnGround(unicorn)
                    unicorn.target = target
                    return@runAtTick
                }

                if (unicorn.pose == Pose.CHARGE) {
                    chargeSeen = true
                    val elapsed = unicorn.poseTicks

                    // Spawn the line the instant the run begins: three zombies dead on the +Z
                    // lane, a block and a half apart, all inside the 13.5-block reach. Fresh, so
                    // they have not wandered off the narrow horn box before it reaches them.
                    if (elapsed == Charge.RUN_BEGINS && zombies.isEmpty()) {
                        for (i in 0 until 3) {
                            val z = context.spawnEntity(EntityType.ZOMBIE, BlockPos(2, 3, 2))
                            z.setPosition(unicorn.x, unicorn.y, unicorn.z + 4.0 + i * 1.5)
                            z.setPersistent()
                            zombies.add(z)
                        }
                    }

                    // A gore is attributed to the unicorn; sunburn and cramming are not.
                    for (i in zombies.indices) {
                        if (zombies[i].attacker === unicorn) struck[i] = true
                    }

                    // Hold each *un*struck zombie on the lane in X only -- the collinear line
                    // is the scenario, and a zombie left to wander idly off the narrow horn box
                    // in the ticks before the horn reaches it would make the skewer flaky for a
                    // reason that has nothing to do with the fix. A struck zombie is let go, so
                    // the launch (and its aside cast) plays out in full physics. Z and Y are
                    // never touched, so gravity, cramming and the throw are all real.
                    for (i in zombies.indices) {
                        if (!struck[i]) {
                            val z = zombies[i]
                            z.setPosition(unicorn.x, z.y, z.z)
                        }
                    }

                    // Only a run that ticks every one of its thirty ever takes this value; an
                    // early end (stall) jumps the counter past it. So it proves no stall.
                    if (elapsed == Charge.RECOVERY_BEGINS - 1) sawLastRunTick = true
                    if (elapsed == Charge.RECOVERY_BEGINS && runEndedAt == null) {
                        runEndedAt = unicorn.pos
                    }
                    return@runAtTick
                }
            }
        }

        context.runAtTick(216) {
            context.assertTrue(runEndedAt != null, "the charge never reached its run")
            // Bug 1: the skewer ran the whole line. RED (pre-fix) struck only zombie #0 and
            // stalled; GREEN gores all three and ticks the run to its last.
            context.assertTrue(
                struck[0] && struck[1] && struck[2],
                "the charge must skewer the whole collinear line, goring each zombie once: " +
                    "struck=[${struck[0]}, ${struck[1]}, ${struck[2]}]",
            )
            context.assertTrue(
                sawLastRunTick,
                "the run was cut short: it never ticked ${Charge.RECOVERY_BEGINS - 1}, so a " +
                    "stall ended the skewer before it finished the line",
            )
            // Bug 3: the thrown victims land off the unicorn's lane, all to one side of it,
            // not on its skid-stop. The heading is +Z, so the aside cast (its +90-degree
            // perpendicular, -X) shows up as a coherently negative X offset. RED (a straight
            // throw) lands them scattered symmetrically about the lane, mean ~0; GREEN lands
            // them a lane to the -X side, mean well negative. A block to one side is past melee.
            val landed = landedLateral.filter { !it.isNaN() }
            context.assertTrue(
                landed.isNotEmpty(),
                "no struck zombie ever landed, so its off-lane separation could not be read",
            )
            val meanLateral = landed.average()
            context.assertTrue(
                meanLateral < -1.0,
                "the thrown victims must land off the lane, to the aside side of it: their mean " +
                    "signed lateral offset from the unicorn was only $meanLateral (want < -1.0)",
            )
            context.complete()
        }
    }

    /**
     * Stone under the whole run, barriers cleared along the corridor, chunks forced. See
     * `ChargeGameTest.buildRunway` for why each of the three is load-bearing; the corridor
     * here is wider on +X because the aside throw carries victims that way.
     */
    private fun buildRunway(context: TestContext) {
        val origin = context.getAbsolutePos(BlockPos(0, 0, 0))
        for (cx in -3..3) {
            for (cz in -2..3) {
                context.world.setChunkForced((origin.x shr 4) + cx, (origin.z shr 4) + cz, true)
            }
        }
        for (x in -18..18) {
            for (z in -14..30) {
                context.world.setBlockState(origin.add(x, 2, z), Blocks.STONE.defaultState)
                for (y in 3..12) {
                    val pos = origin.add(x, y, z)
                    if (context.world.getBlockState(pos).isOf(Blocks.BARRIER)) {
                        context.world.setBlockState(pos, Blocks.AIR.defaultState)
                    }
                }
            }
        }
    }

    /** Yaw zero faces +Z. `canStart` reads bodyYaw, and requires the ground. */
    private fun faceNorthOnGround(unicorn: UnicornEntity) {
        unicorn.bodyYaw = 0.0f
        unicorn.headYaw = 0.0f
        unicorn.yaw = 0.0f
        unicorn.setOnGround(true)
    }
}
