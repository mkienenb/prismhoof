package org.gamenet.minecraft.prismhoof.gametest

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest
import net.minecraft.test.GameTest
import net.minecraft.test.TestContext
import net.minecraft.util.math.BlockPos
import org.gamenet.minecraft.prismhoof.PrismHoofMod
import org.gamenet.minecraft.prismhoof.entity.HornedEntity
import org.gamenet.minecraft.prismhoof.entity.Pose
import org.gamenet.minecraft.prismhoof.entity.RainbowPairing

/**
 * In-world wiring for the pose state machine.
 *
 * What `PoseSpec` cannot reach: the tracked data, whose default a client reads before
 * the server has said anything, and the pairing's two teardown paths, which touch a
 * cooldown that lives outside the tracker.
 *
 * A plain class, not an `object`. Minecraft reflects a no-arg constructor out of the
 * registered class, and a Kotlin `object`'s constructor is private.
 *
 * Run with `./gradlew runGametest`. The `fabric-gametest` entrypoint is only invoked
 * when `-Dfabric-api.gametest` is set, so this class is inert in a normal launch.
 */
class PoseGameTest : FabricGameTest {

    /** A freshly spawned unicorn is doing nothing, and the tracker's default says so. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE)
    fun spawnsWithNoPose(context: TestContext) {
        val unicorn = context.spawnEntity(PrismHoofMod.UNICORN, BlockPos(1, 1, 1))

        context.assertTrue(unicorn.isAlive, "unicorn should be alive")
        context.assertTrue(!unicorn.isPosing, "a fresh unicorn should not be posing")
        context.assertTrue(!unicorn.isRainbow, "a fresh unicorn should not be rainbowing")
        context.assertTrue(
            unicorn.rearAmount(1.0f) == 0.0f,
            "a unicorn with no pose should not be leaning",
        )
        context.complete()
    }

    /**
     * The counter runs up from zero, and the pose is live on the tick it is entered.
     *
     * `isPosing` is asserted while the counter still reads zero. That is the whole
     * point of testing the pose rather than the counter: a `poseTicks > 0` test would
     * miss the first tick of every pose.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE)
    fun poseTicksCountUpFromZero(context: TestContext) {
        val unicorn = context.spawnEntity(PrismHoofMod.UNICORN, BlockPos(1, 1, 1))
        beginRainbow(unicorn)

        context.assertTrue(unicorn.isRainbow, "should be rainbowing once begun")
        context.assertTrue(unicorn.isPosing, "isPosing is true on the pose's first tick")
        context.assertTrue(unicorn.poseTicks == 0, "the counter starts at zero, not at the duration")
        context.assertTrue(
            Pose.RAINBOW.rearSpec.durationTicks == RainbowPairing.DURATION_TICKS,
            "the rainbow's spec owns the duration the pairing counts to",
        )
        context.assertTrue(
            unicorn.rearAmount(0.0f) == 0.0f,
            "the lean begins at nothing and ramps up from there",
        )
        context.complete()
    }

    /** Interrupting takes the pose away and leaves the cooldown alone. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE)
    fun interruptClearsThePoseButNotTheCooldown(context: TestContext) {
        val unicorn = context.spawnEntity(PrismHoofMod.UNICORN, BlockPos(1, 1, 1))
        beginRainbow(unicorn)

        RainbowPairing.interrupt(unicorn)

        context.assertTrue(!unicorn.isPosing, "interrupt should clear the pose")
        context.assertTrue(unicorn.partnerId == -1, "interrupt should drop the partner")
        context.assertTrue(
            unicorn.pairCooldown == 0,
            "an interrupted rainbow was taken away, not spent, so it earns no cooldown",
        )
        context.complete()
    }

    /**
     * Enter the pose the way `RainbowPairing.activate` does, without a partner.
     *
     * The pairing's own activation needs two squared-up unicorns and a roll of the
     * dice; what is under test here is the state machine, not the courtship.
     */
    private fun beginRainbow(entity: HornedEntity) {
        entity.pose = Pose.RAINBOW
        entity.poseTicks = 0
    }
}
