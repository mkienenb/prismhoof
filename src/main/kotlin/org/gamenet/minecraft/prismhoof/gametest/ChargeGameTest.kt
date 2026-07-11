package org.gamenet.minecraft.prismhoof.gametest

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest
import net.minecraft.block.Blocks
import net.minecraft.entity.EntityType
import net.minecraft.entity.MovementType
import net.minecraft.entity.decoration.ArmorStandEntity
import net.minecraft.test.GameTest
import net.minecraft.test.TestContext
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.Vec3d
import org.gamenet.minecraft.prismhoof.PrismHoofMod
import org.gamenet.minecraft.prismhoof.entity.Attack
import org.gamenet.minecraft.prismhoof.entity.Charge
import org.gamenet.minecraft.prismhoof.entity.ChargeAttackGoal
import org.gamenet.minecraft.prismhoof.entity.Pose
import org.gamenet.minecraft.prismhoof.entity.UnicornEntity

/**
 * The charge, in a world, driven a tick at a time.
 *
 * The goal is stepped by hand rather than left to the goal selector: what is under test
 * is the 65-tick script and the heading it commits to, and a selector that only re-checks
 * `canStart` on even ticks would make the assertions about *which* tick things happen on
 * unreadable. The goal's own `tick()` is the thing being exercised either way.
 *
 * The unicorn is stood on the ground by hand too, because `canStart` requires it and a
 * gametest's empty structure has no floor to fall onto.
 *
 * What this cannot show: whether the gallop reads as a gallop. Only `runClient` does.
 */
class ChargeGameTest : FabricGameTest {

    /**
     * A charge starts, snapshots a heading on the last windup tick, and drives the
     * unicorn along that heading -- not along the one to where the target has since gone.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE)
    fun chargeSnapshotsItsHeadingAndDrivesAlongIt(context: TestContext) {
        val unicorn = context.spawnEntity(PrismHoofMod.UNICORN, BlockPos(1, 1, 1))
        faceNorthOnGround(unicorn)
        val target = spawnTarget(context, unicorn, dx = 0.0, dz = 8.0)
        unicorn.target = target

        val goal = ChargeAttackGoal(unicorn)
        context.assertTrue(goal.canStart(), "a target 8 blocks dead ahead is chargeable")

        goal.start()
        context.assertTrue(unicorn.pose == Pose.CHARGE, "start should enter the charge pose")
        context.assertTrue(unicorn.poseTicks == 0, "the pose counter starts at zero")
        context.assertTrue(
            unicorn.attackCooldown(Attack.CHARGE) == Attack.CHARGE.cooldownTicks,
            "the charge's cooldown starts when the pose starts",
        )

        // Windup. It ends with the heading taken and the counter at the run's first tick.
        repeat(Charge.WINDUP_TICKS) { goal.tick() }
        context.assertTrue(
            unicorn.poseTicks == Charge.RUN_BEGINS,
            "twenty windup ticks should leave the counter at the run's first tick",
        )

        // Step the target aside, hard: it is now 90 degrees off the snapshotted heading.
        // A charge that tracked would turn after it.
        target.setPosition(unicorn.x + 8.0, unicorn.y, unicorn.z)

        goal.tick()
        val velocity = unicorn.velocity
        context.assertTrue(
            velocity.z > Charge.SPEED - 1.0e-6,
            "the run should drive along the snapshotted +Z heading, not after the target",
        )
        context.assertTrue(
            Math.abs(velocity.x) < 1.0e-6,
            "a target that stepped aside is charged past, not tracked: x velocity was ${velocity.x}",
        )

        // And that velocity is displacement, not decoration.
        val before = unicorn.z
        unicorn.move(MovementType.SELF, unicorn.velocity)
        context.assertTrue(
            unicorn.z - before > Charge.SPEED - 1.0e-6,
            "the driven velocity should carry the unicorn along the heading",
        )
        context.complete()
    }

    /** The bands are real: nothing inside 6 blocks and nothing past 12 may be charged. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE)
    fun chargeRefusesTheDeadBandAndAnythingOutOfRange(context: TestContext) {
        val unicorn = context.spawnEntity(PrismHoofMod.UNICORN, BlockPos(1, 1, 1))
        faceNorthOnGround(unicorn)
        val target = spawnTarget(context, unicorn, dx = 0.0, dz = 8.0)
        unicorn.target = target
        val goal = ChargeAttackGoal(unicorn)

        target.setPosition(unicorn.x, unicorn.y, unicorn.z + 5.0)
        context.assertTrue(!goal.canStart(), "5 blocks is inside the front dead band")

        target.setPosition(unicorn.x, unicorn.y, unicorn.z + 14.0)
        context.assertTrue(!goal.canStart(), "14 blocks is beyond the charge's reach")

        target.setPosition(unicorn.x + 8.0, unicorn.y, unicorn.z)
        context.assertTrue(!goal.canStart(), "8 blocks off the flank is not a charge")

        target.setPosition(unicorn.x, unicorn.y, unicorn.z + 8.0)
        context.assertTrue(goal.canStart(), "8 blocks dead ahead is")

        unicorn.setOnGround(false)
        context.assertTrue(!goal.canStart(), "a charge needs its feet on the ground")
        context.complete()
    }

    /** A charge that is torn down mid-run clears the pose and charges the global lockout. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE)
    fun stoppingMidRunRunsTheSameCleanupAsFinishing(context: TestContext) {
        val unicorn = context.spawnEntity(PrismHoofMod.UNICORN, BlockPos(1, 1, 1))
        faceNorthOnGround(unicorn)
        unicorn.target = spawnTarget(context, unicorn, dx = 0.0, dz = 8.0)

        val goal = ChargeAttackGoal(unicorn)
        goal.start()
        repeat(Charge.WINDUP_TICKS + 5) { goal.tick() }
        context.assertTrue(unicorn.pose == Pose.CHARGE, "should still be charging mid-run")

        goal.stop()

        context.assertTrue(!unicorn.isPosing, "stopping should clear the pose")
        context.assertTrue(unicorn.poseTicks == 0, "and zero the counter")
        context.assertTrue(
            unicorn.attackLockout > 0,
            "every end of a charge earns the global attack lockout",
        )
        context.complete()
    }

    /**
     * A charge whose entity is ticked by the server runs its full thirty ticks and covers
     * the ground it is supposed to cover.
     *
     * The one test here that needs a real world tick, and the only kind that could ever
     * have caught the bug it was written for. `ChargeAttackGoal.stalled` asks how far the
     * unicorn actually moved last tick; the first version asked `entity.prevX`, which
     * `Entity.baseTick` has already set equal to `x` by the time any goal runs. Every
     * hand-driven test above passed -- their entities never move, so no displacement is
     * the expected answer -- while in game the run died three ticks in and skidded.
     *
     * Only `travel` makes the two disagree, and only the server calls `travel`.
     *
     * Which forces the setup below, and both halves of it were learned the hard way:
     *
     * - **The AI stays on.** `MobEntity.canMoveVoluntarily()` is `super && !isAiDisabled()`,
     *   so a `NoAI` mob never reaches `travel` -- it does not even fall. Switching off the
     *   AI to force a hand-driven start switches off the one call this test exists to
     *   exercise, and the run then "stalls" on its third sample having never moved.
     * - **The unicorn is held on its mark until the charge starts.** `ChargeAttackGoal` is
     *   priority 1 and preempts the wander goal the moment `canStart` is true, but a
     *   wandering unicorn is rarely 6-to-12 blocks from the stand and pointed at it, so
     *   `canStart` was mostly false and the charge began anywhere in the first ~550 ticks.
     *   A fixed assertion tick failed about half of all runs on a charge that was working
     *   perfectly and had merely not started yet. When the charge *starts* is the goal
     *   selector's business and is not what is under test here.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 200)
    fun aChargeTickedByTheServerRunsItsFullLength(context: TestContext) {
        buildRunway(context)
        val unicorn = context.spawnEntity(PrismHoofMod.UNICORN, BlockPos(2, 3, 2))
        val target = context.spawnEntity(EntityType.ARMOR_STAND, BlockPos(2, 3, 2))

        var mark: Vec3d? = null
        var chargeSeen = false
        var runBeganAt: Vec3d? = null
        var runEndedAt: Vec3d? = null
        var furthestTick = 0
        var asserted = false
        // The load-bearing observation. `poseTicks == RECOVERY_BEGINS` cannot tell a
        // completed run from an aborted one -- an early end *jumps* the counter to that
        // value. Only a run that ticked all thirty of its ticks ever takes the value
        // before it, so that is what proves the run was not cut short.
        var sawLastRunTick = false

        context.runAtTick(2) {
            target.setPosition(unicorn.x, unicorn.y, unicorn.z + 9.0)
            unicorn.target = target
            faceNorthOnGround(unicorn)
            mark = unicorn.pos
        }

        // Sample once per tick. The counter advances by exactly one per tick, so every
        // value it takes is seen exactly once, and the run's two endpoints can be caught
        // by the tick they fall on rather than by guessing when they will come round.
        for (tick in 3L..190L) {
            context.runAtTick(tick) {
                if (asserted) return@runAtTick

                if (unicorn.pose == Pose.CHARGE) {
                    chargeSeen = true
                    val elapsed = unicorn.poseTicks
                    if (elapsed > furthestTick) furthestTick = elapsed
                    if (elapsed == Charge.RUN_BEGINS && runBeganAt == null) runBeganAt = unicorn.pos
                    if (elapsed == Charge.RECOVERY_BEGINS - 1) sawLastRunTick = true
                    if (elapsed == Charge.RECOVERY_BEGINS && runEndedAt == null) {
                        runEndedAt = unicorn.pos
                    }
                    return@runAtTick
                }

                if (!chargeSeen) {
                    // Undo whatever the wander goal did. Nothing here touches the charge:
                    // once the pose is entered this branch is never taken again, and the
                    // windup is free to shuffle the unicorn about as it likes.
                    val at = mark ?: return@runAtTick
                    unicorn.refreshPositionAndAngles(at.x, at.y, at.z, 0.0f, 0.0f)
                    unicorn.setVelocity(Vec3d.ZERO)
                    faceNorthOnGround(unicorn)
                    unicorn.target = target
                    return@runAtTick
                }

                // Out of the pose, having been in it: the charge is over, so judge it now.
                asserted = true
                context.assertTrue(runBeganAt != null, "the charge never reached its run")

                val began = runBeganAt!!
                val ended = runEndedAt
                context.assertTrue(
                    ended != null,
                    "the run never reached its recovery: it stopped at tick $furthestTick of " +
                        "${Charge.RECOVERY_BEGINS}, having been cut short",
                )
                context.assertTrue(
                    sawLastRunTick,
                    "the run was cut short: it never ticked ${Charge.RECOVERY_BEGINS - 1}, so " +
                        "an early end jumped the counter to ${Charge.RECOVERY_BEGINS}",
                )
                // The full `SPEED * RUN_TICKS`, to within floating point. There is no
                // friction to lose: `run` writes the velocity and `move` spends all of it,
                // every tick. Measured at 13.4999 -- the margin is for the arithmetic.
                val covered = horizontalDistance(began, ended!!)
                context.assertTrue(
                    covered > Charge.REACH - 0.1,
                    "the run covered only $covered blocks, not ${Charge.REACH}; it must " +
                        "overshoot its target, and a 9-block target sits well inside that",
                )
                context.assertTrue(
                    !unicorn.chargeBounced,
                    "a run that hit nothing must not be flagged as an impact: it skids",
                )
                context.complete()
            }
        }
    }

    /**
     * A charge into a wall stops, flags the impact, and still runs the pose to its end.
     *
     * The flag is what the recovery is drawn from -- a woozy head shake rather than a skid,
     * because nothing was slid. What this cannot show is whether the shake reads as one;
     * only `runClient` does. What it can show is that the *reason* reaches the client, and
     * that hitting a wall does not shorten the pose or leak the pose state.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 200)
    fun aChargeIntoAWallFlagsTheImpactAndStillEndsCleanly(context: TestContext) {
        buildRunway(context)
        val unicorn = context.spawnEntity(PrismHoofMod.UNICORN, BlockPos(2, 3, 2))
        val target = context.spawnEntity(EntityType.ARMOR_STAND, BlockPos(2, 3, 2))

        // Head-high, well past the 6-block minimum so the charge is legal, and well short
        // of the 13.5-block reach so the run must hit it rather than outrun it.
        val origin = context.getAbsolutePos(BlockPos(0, 0, 0))
        for (x in -4..8) {
            for (y in 3..5) {
                context.world.setBlockState(origin.add(x, y, 10), Blocks.STONE.defaultState)
            }
        }

        var mark: Vec3d? = null
        var chargeSeen = false
        var bouncedDuringRun = false
        var reachedRecovery = false
        var asserted = false

        context.runAtTick(2) {
            target.setPosition(unicorn.x, unicorn.y, unicorn.z + 8.0)
            unicorn.target = target
            faceNorthOnGround(unicorn)
            mark = unicorn.pos
        }

        for (tick in 3L..190L) {
            context.runAtTick(tick) {
                if (asserted) return@runAtTick

                if (unicorn.pose == Pose.CHARGE) {
                    chargeSeen = true
                    if (unicorn.chargeBounced) bouncedDuringRun = true
                    if (unicorn.poseTicks >= Charge.RECOVERY_BEGINS) reachedRecovery = true
                    return@runAtTick
                }

                if (!chargeSeen) {
                    val at = mark ?: return@runAtTick
                    unicorn.refreshPositionAndAngles(at.x, at.y, at.z, 0.0f, 0.0f)
                    unicorn.setVelocity(Vec3d.ZERO)
                    faceNorthOnGround(unicorn)
                    unicorn.target = target
                    return@runAtTick
                }

                asserted = true
                context.assertTrue(
                    bouncedDuringRun,
                    "a charge stopped by a wall must flag the impact, so the recovery is " +
                        "drawn as a head shake and not as a skid",
                )
                context.assertTrue(
                    reachedRecovery,
                    "an early end falls into the recovery rather than stopping the pose",
                )
                // The wall is 10 blocks out and the run reaches 13.5, so it cannot have
                // been outrun; and the unicorn must be behind the wall, not ground along it.
                context.assertTrue(
                    unicorn.z < origin.z + 10,
                    "the unicorn ended at z=${unicorn.z}, past the wall at ${origin.z + 10}",
                )
                context.assertTrue(!unicorn.isPosing, "the pose is cleared when it ends")
                context.assertTrue(unicorn.poseTicks == 0, "and the counter zeroed")
                context.complete()
            }
        }
    }

    /**
     * A charge into a single one-block step climbs it and does **not** daze.
     *
     * The bug: the unicorn's step height was the mob default 0.6, so a one-block lip that
     * `LivingEntity.travel` cannot auto-step over latched `horizontalCollision`, which
     * `runEnds` reads as `RunEnd.IMPACT` -- and the charge woozed as if it had hit a wall.
     * A one-block step is not a wall. Raising step height to a horse's 1.0 lets the run
     * mount the lip mid-charge: the collision never latches, the impact flag stays clear,
     * and the unicorn climbs onto the step in the same tick it reaches it.
     *
     * This needs a real world tick, because only the server's `travel` performs the
     * auto-step; a hand-driven `run()` writes velocity but never resolves collision.
     *
     * The arena is **deliberately compact and the test completes early**, the tick the climb
     * is observed rather than after the full 13.5-block run. GameTest packs structures in a
     * grid and does not clip a test's block writes to its own cell, so a long +Z runway (as
     * `buildRunway` paints) lands in a neighbour's world -- here it raised the pig's landing
     * floor in `ChargeImpactGameTest` and cost it 0.7 of a block of fall damage. A short lane
     * that ends where the assertion is made cannot reach that far.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 200)
    fun aChargeOverAOneBlockStepClimbsItAndDoesNotDaze(context: TestContext) {
        val origin = context.getAbsolutePos(BlockPos(0, 0, 0))
        // Force only the near chunks: the assertion lands while the unicorn is still ~8
        // blocks out, so the run never leaves this neighbourhood before the test completes.
        for (cx in -1..1) {
            for (cz in -1..1) {
                context.world.setChunkForced((origin.x shr 4) + cx, (origin.z shr 4) + cz, true)
            }
        }
        // Floor at y=2 (top face y=3, where the unicorn stands), and a one-block lip across
        // the lane from z=7 on (top face y=4). The lane is short: it only has to carry the
        // run to the step and a couple of blocks up onto it.
        for (x in -3..5) {
            for (z in -2..12) {
                context.world.setBlockState(origin.add(x, 2, z), Blocks.STONE.defaultState)
                if (z >= 7) {
                    context.world.setBlockState(origin.add(x, 3, z), Blocks.STONE.defaultState)
                }
            }
        }
        val startFloorY = (origin.y + 3).toDouble()
        val stepTopY = (origin.y + 4).toDouble()

        val unicorn = context.spawnEntity(PrismHoofMod.UNICORN, BlockPos(2, 3, 2))
        val target = context.spawnEntity(EntityType.ARMOR_STAND, BlockPos(2, 3, 2))

        var mark: Vec3d? = null
        var chargeSeen = false
        var bouncedDuringRun = false
        var climbed = false
        var reachedRun = false
        var asserted = false

        context.runAtTick(2) {
            // The target sits on top of the step so the charge is aimed straight over the lip.
            target.setPosition(unicorn.x, stepTopY, unicorn.z + 8.0)
            unicorn.target = target
            faceNorthOnGround(unicorn)
            mark = unicorn.pos
        }

        for (tick in 3L..190L) {
            context.runAtTick(tick) {
                if (asserted) return@runAtTick

                if (unicorn.pose == Pose.CHARGE) {
                    chargeSeen = true
                    if (unicorn.chargeBounced) bouncedDuringRun = true
                    if (unicorn.poseTicks >= Charge.RUN_BEGINS) reachedRun = true
                    // The lip is one block up; the auto-step lands the feet on its top face
                    // in the same tick the run reaches it. Catch that the moment it happens,
                    // while the unicorn is still well short of any neighbouring structure.
                    if (unicorn.y > stepTopY - 0.25) {
                        climbed = true
                        asserted = true
                        context.assertTrue(
                            !bouncedDuringRun,
                            "a one-block step is not a wall: the charge must not daze on it",
                        )
                        context.complete()
                    }
                    return@runAtTick
                }

                if (!chargeSeen) {
                    val at = mark ?: return@runAtTick
                    unicorn.refreshPositionAndAngles(at.x, at.y, at.z, 0.0f, 0.0f)
                    unicorn.setVelocity(Vec3d.ZERO)
                    faceNorthOnGround(unicorn)
                    unicorn.target = target
                    return@runAtTick
                }

                // Out of the pose without ever having climbed: the run ended before mounting
                // the step -- either it dazed on the lip and recoiled, or never reached it.
                asserted = true
                context.assertTrue(reachedRun, "the charge never reached its run")
                context.assertTrue(
                    !bouncedDuringRun,
                    "a one-block step is not a wall: the charge must not daze on it",
                )
                context.assertTrue(
                    climbed,
                    "the unicorn never mounted the one-block step (started at feet y=" +
                        "$startFloorY, step top y=$stepTopY): it failed to climb the lip",
                )
                context.complete()
            }
        }
    }

    /**
     * Stone under the whole run, and no barrier in front of it.
     *
     * The barrier is the point. `StructureTestUtil` encloses every gametest structure in
     * a shell of `minecraft:barrier`, and a 13.5-block charge out of a small structure
     * hits that shell about five blocks in -- which sets `horizontalCollision`, which is
     * exactly the frontal-collision end that `ChargeAttackGoal.runEnds` is specified to
     * take. The goal was never wrong here; the arena was three blocks deep.
     *
     * So clear the shell along the corridor and floor it. The runway is wide because the
     * unicorn's spawn yaw is arbitrary: the heading is snapshotted from the *positions*,
     * so the run goes +Z, but it is cheap to be generous.
     *
     * The chunks are forced for a reason that cost an afternoon. GameTest force-loads only
     * the chunks around the structure, and **an entity in an unloaded chunk is not ticked**.
     * A 13.5-block charge leaves that neighbourhood, so the unicorn would silently stop
     * ticking partway down the runway: its pose stayed `CHARGE`, its `poseTicks` froze
     * wherever it had got to, and the run never reached its recovery. Whether that happened
     * depended on where in its chunk the randomly-placed structure landed, which is why the
     * test failed perhaps half the time and passed the other half with the same code.
     */
    private fun buildRunway(context: TestContext) {
        val origin = context.getAbsolutePos(BlockPos(0, 0, 0))
        for (cx in -2..3) {
            for (cz in -2..3) {
                context.world.setChunkForced((origin.x shr 4) + cx, (origin.z shr 4) + cz, true)
            }
        }
        for (x in -14..18) {
            for (z in -14..30) {
                context.world.setBlockState(origin.add(x, 2, z), Blocks.STONE.defaultState)
                // Head height and then some: the shell is taller than the unicorn.
                for (y in 3..8) {
                    val pos = origin.add(x, y, z)
                    if (context.world.getBlockState(pos).isOf(Blocks.BARRIER)) {
                        context.world.setBlockState(pos, Blocks.AIR.defaultState)
                    }
                }
            }
        }
    }

    private fun horizontalDistance(from: Vec3d, to: Vec3d): Double {
        val dx = to.x - from.x
        val dz = to.z - from.z
        return Math.sqrt(dx * dx + dz * dz)
    }

    /** Yaw zero faces +Z. `canStart` reads bodyYaw, and requires the ground. */
    private fun faceNorthOnGround(unicorn: UnicornEntity) {
        unicorn.bodyYaw = 0.0f
        unicorn.headYaw = 0.0f
        unicorn.yaw = 0.0f
        unicorn.setOnGround(true)
    }

    /**
     * Something alive to charge at, placed in absolute coordinates so it can sit outside
     * the test structure -- the charge's own range band is wider than the structure is.
     */
    private fun spawnTarget(
        context: TestContext,
        unicorn: UnicornEntity,
        dx: Double,
        dz: Double,
    ): ArmorStandEntity {
        val stand = context.spawnEntity(EntityType.ARMOR_STAND, BlockPos(1, 1, 1))
        stand.setPosition(unicorn.x + dx, unicorn.y, unicorn.z + dz)
        return stand
    }
}
