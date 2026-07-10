package org.gamenet.minecraft.robot.entity

import io.kotest.core.spec.style.ShouldSpec
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.shouldBe

/**
 * The charge's clock and its curves, checked without a world.
 *
 * The charge is a 65-tick script over one integer counter, so all of it is reachable
 * here. What a spec cannot see is whether the gallop looks like a gallop; that needs
 * `runClient` and a person.
 */
class ChargeSpec : ShouldSpec({

    /** Sub-tick, because the renderer asks at fractional tickDeltas. */
    val everyTick = (0..(Charge.DURATION_TICKS * 4)).map { it / 4.0f }

    context("the phases") {
        should("run 20 ticks of windup, 30 of run, and 15 of recovery") {
            Charge.WINDUP_TICKS shouldBe 20
            Charge.RUN_TICKS shouldBe 30
            Charge.RECOVERY_TICKS shouldBe 15
            Charge.DURATION_TICKS shouldBe 65
        }

        should("express each phase as a tick offset into the pose") {
            Charge.RUN_BEGINS shouldBe 20
            Charge.RECOVERY_BEGINS shouldBe 50
        }

        should("place every tick of the pose in exactly the phase its offset names") {
            for (t in 0..19) Charge.phaseAt(t) shouldBe ChargePhase.WINDUP
            for (t in 20..49) Charge.phaseAt(t) shouldBe ChargePhase.RUN
            for (t in 50..64) Charge.phaseAt(t) shouldBe ChargePhase.RECOVERY
            Charge.phaseAt(65) shouldBe ChargePhase.DONE
        }
    }

    context("the run's reach") {
        should("be exactly the speed times the run's length") {
            Charge.SPEED * Charge.RUN_TICKS shouldBe (Charge.REACH plusOrMinus 1.0e-9)
        }

        should("strictly exceed the furthest range a charge may be started from") {
            // The whole move. A run that stopped short of 12 blocks would let a player
            // stand at the far edge of the band and watch the charge die in front of
            // them; one that overshoots every legal target always has to be dodged, and
            // always skids. If either number moves, this is what catches it.
            check(Charge.REACH > AttackSelector.CHARGE_MAX_RANGE) {
                "reach ${Charge.REACH} does not exceed ${AttackSelector.CHARGE_MAX_RANGE}"
            }
        }

        should("drive an absolute speed, not a ratio to the unicorn's amble") {
            Charge.SPEED shouldBe (0.45 plusOrMinus 1.0e-9)
        }
    }

    context("the cooldowns") {
        should("bar a repeat charge for 80 ticks, and any attack for 10 after the pose") {
            Attack.CHARGE.cooldownTicks shouldBe 80
            AttackSelector.GLOBAL_LOCKOUT_TICKS shouldBe 10
        }
    }

    context("every curve") {
        should("stay within [0, 1] across the whole pose, and sub-tick") {
            for (t in everyTick) {
                checkAt(t, Charge.gallopAmount(t)) { Charge.gallopAmount(t) in 0.0f..1.0f }
                checkAt(t, Charge.skidAmount(t)) { Charge.skidAmount(t) in 0.0f..1.0f }
                checkAt(t, Charge.pawAmount(t)) { Charge.pawAmount(t) in 0.0f..1.0f }
                checkAt(t, Charge.headDrop(t)) { Charge.headDrop(t) in 0.0f..1.0f }
            }
        }

        should("read zero when no charge is running") {
            val none = -1.0f
            Charge.gallopAmount(none) shouldBe 0.0f
            Charge.skidAmount(none) shouldBe 0.0f
            Charge.pawAmount(none) shouldBe 0.0f
            Charge.headDrop(none) shouldBe 0.0f
            Charge.sparkleIntervalScale(none) shouldBe 1.0f
        }

        should("never show the gallop and the skid at once, so their sum is a lerp weight") {
            for (t in everyTick) {
                val sum = Charge.gallopAmount(t) + Charge.skidAmount(t)
                checkAt(t, sum) { sum <= 1.0f }
            }
        }
    }

    context("the gallop") {
        should("be absent through the windup and fully in by the middle of the run") {
            Charge.gallopAmount(0.0f) shouldBe 0.0f
            Charge.gallopAmount(19.0f) shouldBe 0.0f
            Charge.gallopAmount(Charge.RUN_BEGINS.toFloat()) shouldBe 0.0f
            Charge.gallopAmount(35.0f) shouldBe 1.0f
        }

        should("be gone again by the tick the skid begins") {
            Charge.gallopAmount(Charge.RECOVERY_BEGINS.toFloat()) shouldBe 0.0f
            Charge.gallopAmount(60.0f) shouldBe 0.0f
        }

        should("start its beat at zero on the run's first tick") {
            Charge.beat(Charge.RUN_BEGINS.toFloat()) shouldBe 0.0f
        }
    }

    context("the paw") {
        should("swell through the windup and be gone once the run starts") {
            Charge.pawAmount(0.0f) shouldBe 0.0f
            Charge.pawAmount(10.0f) shouldBe 1.0f
            Charge.pawAmount(Charge.RUN_BEGINS.toFloat()) shouldBe 0.0f
        }

        should("thicken the horn's sparkles at its peak, and only there") {
            Charge.sparkleIntervalScale(0.0f) shouldBe 1.0f
            Charge.sparkleIntervalScale(Charge.RUN_BEGINS.toFloat()) shouldBe 1.0f
            check(Charge.sparkleIntervalScale(10.0f) < 0.5f) { "the windup should sparkle harder" }
        }
    }

    context("the skid") {
        should("be absent until the recovery, present within it, and gone at the end") {
            Charge.skidAmount(49.0f) shouldBe 0.0f
            Charge.skidAmount(Charge.RECOVERY_BEGINS.toFloat()) shouldBe 0.0f
            Charge.skidAmount(54.0f) shouldBeGreaterThan 0.9f
            Charge.skidAmount(Charge.DURATION_TICKS.toFloat()) shouldBe 0.0f
        }
    }

    context("the head drop") {
        should("hold the horn level for every tick the horn is travelling") {
            // Not symmetric like the paw: the drop is what aims the horn, so it must be
            // at its lowest across the whole run and not merely at the middle of it.
            Charge.headDrop(0.0f) shouldBe 0.0f
            Charge.headDrop(Charge.RUN_BEGINS.toFloat()) shouldBe 1.0f
            for (t in Charge.RUN_BEGINS..Charge.RECOVERY_BEGINS) {
                checkAt(t.toFloat(), Charge.headDrop(t.toFloat())) {
                    Charge.headDrop(t.toFloat()) == 1.0f
                }
            }
        }

        should("bring the head back up over the skid") {
            check(Charge.headDrop(60.0f) < 0.5f) { "the head should be rising by mid-skid" }
            Charge.headDrop(Charge.DURATION_TICKS.toFloat()) shouldBe 0.0f
        }
    }
})

/** Kotest's failure message names the spec, not the tick that broke it. */
private fun checkAt(elapsed: Float, value: Float, predicate: () -> Boolean) {
    check(predicate()) { "charge at $elapsed ticks: $value" }
}
