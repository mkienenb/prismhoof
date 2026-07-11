package org.gamenet.minecraft.prismhoof.entity

import io.kotest.core.spec.style.ShouldSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

/**
 * The pose curves, checked without a world.
 *
 * `HornedEntity` cannot be instantiated outside a running server, so the lean
 * arithmetic lives in [RearSpec] where it can be exercised directly. What is asserted
 * here is what the rest of the codebase assumes and cannot check for itself: that
 * `rearAmount` is a *fraction*, unsigned and never above one. `swimAmount` scales the
 * paddle by `1 - rearAmount` to crossfade the two leans, and `setAngles` multiplies the
 * hip sink by it. An amount outside `[0, 1]` inverts the paddle or drives the hock
 * through the ground, and neither would throw.
 */
class PoseSpec : ShouldSpec({

    /** Sub-tick, because renderers ask at fractional tickDeltas, not on tick boundaries. */
    fun ticksOf(spec: RearSpec): List<Float> =
        (0..(spec.durationTicks * 4)).map { it / 4.0f }

    /** The poses that can actually be entered today. The rest have no lean yet. */
    val running = Pose.entries.filter { it.rearSpec.durationTicks > 0 }

    context("rearAmount") {
        should("stay within [0, 1] across every pose and every tick of its duration") {
            for (pose in Pose.entries) {
                for (t in ticksOf(pose.rearSpec)) {
                    val amount = pose.rearSpec.amount(t)
                    checkAt(pose, t, amount) { amount in 0.0f..1.0f }
                }
            }
        }

        should("be unsigned even where the pose's lean is negative") {
            val backward = RearSpec(radians = -0.5f, rampTicks = 5.0f, durationTicks = 20, sink = 1.0f)
            for (t in ticksOf(backward)) {
                checkAt(Pose.NONE, t, backward.amount(t)) { backward.amount(t) >= 0.0f }
            }
            backward.amount(10.0f) shouldBe (1.0f plusOrMinus 1.0e-6f)
        }

        should("read zero at both ends of the pose and one at the peak") {
            for (pose in running) {
                val spec = pose.rearSpec
                spec.amount(0.0f) shouldBe 0.0f
                spec.amount(spec.durationTicks.toFloat()) shouldBe 0.0f
                spec.amount(spec.durationTicks / 2.0f) shouldBe (1.0f plusOrMinus 1.0e-6f)
            }
        }

        should("hold a pose whose duration is zero at zero, rather than divide by its ramp") {
            Pose.NONE.rearSpec.amount(0.0f) shouldBe 0.0f
            Pose.NONE.rearSpec.amount(50.0f) shouldBe 0.0f
        }
    }

    context("swimAmount's crossfade factor") {
        should("never go negative for any pose at any tick") {
            for (pose in Pose.entries) {
                for (t in ticksOf(pose.rearSpec)) {
                    val factor = 1.0f - pose.rearSpec.amount(t)
                    checkAt(pose, t, factor) { factor >= 0.0f }
                }
            }
        }
    }

    context("fadeAmount") {
        should("read 0.0 at pose start and 1.0 at pose end") {
            for (pose in running) {
                val spec = pose.rearSpec
                spec.fade(0.0f) shouldBe 0.0f
                spec.fade(spec.durationTicks.toFloat()) shouldBe 1.0f
            }
        }

        should("stay flat at zero until the closing ramp begins") {
            val spec = Pose.RAINBOW.rearSpec
            val fadeBegins = spec.durationTicks - spec.rampTicks
            spec.fade(fadeBegins - 1.0f) shouldBe 0.0f
            spec.fade(fadeBegins + 1.0f) shouldNotBe 0.0f
        }

        should("mirror rearAmount over the closing ramp, so a handoff neither gaps nor overlaps") {
            val spec = Pose.RAINBOW.rearSpec
            val fadeBegins = spec.durationTicks - spec.rampTicks
            for (t in 0..spec.rampTicks.toInt()) {
                val elapsed = fadeBegins + t
                spec.fade(elapsed) shouldBe ((1.0f - spec.amount(elapsed)) plusOrMinus 1.0e-6f)
            }
        }
    }

    context("the wire format") {
        should("keep NONE at ordinal zero, so a tracker default is the absence of a pose") {
            Pose.NONE.ordinal shouldBe 0
            Pose.fromOrdinal(0) shouldBe Pose.NONE
        }

        should("hold the ordinals every client and server agree on") {
            Pose.entries.map { it.name } shouldBe
                listOf("NONE", "RAINBOW", "CHARGE", "STOMP", "KICK")
        }

        should("read an unknown pose as no pose rather than throw") {
            Pose.fromOrdinal(Pose.entries.size) shouldBe Pose.NONE
            Pose.fromOrdinal(-1) shouldBe Pose.NONE
        }
    }
})

/** Kotest's failure message names the spec, not the pose and tick that broke it. */
private fun checkAt(pose: Pose, elapsed: Float, value: Float, predicate: () -> Boolean) {
    check(predicate()) { "$pose at $elapsed ticks: $value" }
}
