package org.gamenet.minecraft.prismhoof.entity

import io.kotest.core.spec.style.ShouldSpec
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.shouldBe

/**
 * The charge's clock and its curves, checked without a world.
 *
 * The charge is a script over one integer counter, so all of it is reachable here. What a
 * spec cannot see is whether the gallop looks like a gallop, or whether the daze reads as
 * one; that needs `runClient` and a person.
 */
class ChargeSpec : ShouldSpec({

    /** Sub-tick, because the renderer asks at fractional tickDeltas. */
    val everyTick = (0..(Charge.MAX_DURATION_TICKS * 4)).map { it / 4.0f }

    context("the phases") {
        should("run 20 ticks of windup, 30 of run, and 15 of recovery -- or 34 if it hit") {
            Charge.WINDUP_TICKS shouldBe 20
            Charge.RUN_TICKS shouldBe 30
            Charge.SKID_TICKS shouldBe 15
            Charge.WOOZY_TICKS shouldBe 34
            Charge.durationTicks(bounced = false) shouldBe 65
            Charge.durationTicks(bounced = true) shouldBe 84
            Charge.MAX_DURATION_TICKS shouldBe 84
        }

        should("make the daze the longer beat, since dizziness reads as slow") {
            // The whole point of the second recovery. A daze that cost what a skid costs
            // was drawn once and read as a flinch.
            check(Charge.WOOZY_TICKS > Charge.SKID_TICKS * 2) {
                "a ${Charge.WOOZY_TICKS}-tick daze is not long enough to read as one"
            }
        }

        should("express each phase as a tick offset into the pose") {
            Charge.RUN_BEGINS shouldBe 20
            Charge.RECOVERY_BEGINS shouldBe 50
        }

        should("place every tick of the pose in exactly the phase its offset names") {
            for (bounced in listOf(false, true)) {
                val end = Charge.durationTicks(bounced)
                for (t in 0..19) Charge.phaseAt(t, bounced) shouldBe ChargePhase.WINDUP
                for (t in 20..49) Charge.phaseAt(t, bounced) shouldBe ChargePhase.RUN
                for (t in 50 until end) Charge.phaseAt(t, bounced) shouldBe ChargePhase.RECOVERY
                Charge.phaseAt(end, bounced) shouldBe ChargePhase.DONE
            }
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
                checkAt(t, Charge.woozyAmount(t)) { Charge.woozyAmount(t) in 0.0f..1.0f }
                checkAt(t, Charge.pawAmount(t)) { Charge.pawAmount(t) in 0.0f..1.0f }
                checkAt(t, Charge.lollPitch(t)) { Charge.lollPitch(t) in 0.0f..1.0f }
                for (bounced in listOf(false, true)) {
                    val drop = Charge.headDrop(t, bounced)
                    checkAt(t, drop) { drop in 0.0f..1.0f }
                }
            }
        }

        should("read zero when no charge is running") {
            val none = -1.0f
            Charge.gallopAmount(none) shouldBe 0.0f
            Charge.skidAmount(none) shouldBe 0.0f
            Charge.woozyAmount(none) shouldBe 0.0f
            Charge.pawAmount(none) shouldBe 0.0f
            Charge.lollYaw(none) shouldBe 0.0f
            Charge.lollPitch(none) shouldBe 0.0f
            Charge.headDrop(none, bounced = false) shouldBe 0.0f
            Charge.headDrop(none, bounced = true) shouldBe 0.0f
            Charge.sparkleIntervalScale(none, bounced = false) shouldBe 1.0f
            Charge.sparkleIntervalScale(none, bounced = true) shouldBe 1.0f
        }

        should("never show the gallop and a recovery at once, so their sum is a lerp weight") {
            // The models add these to reach one lerp weight. Both recoveries are checked,
            // though only ever one of them is drawn.
            for (t in everyTick) {
                val skid = Charge.gallopAmount(t) + Charge.skidAmount(t)
                checkAt(t, skid) { skid <= 1.0f }
                val woozy = Charge.gallopAmount(t) + Charge.woozyAmount(t)
                checkAt(t, woozy) { woozy <= 1.0f }
            }
        }

        should("never thicken the sparkles for the paw and the daze at once") {
            // sparkleIntervalScale multiplies the two rather than branching, which is only
            // sound because the windup and the recovery never overlap.
            for (t in everyTick) {
                val both = Charge.pawAmount(t) * Charge.woozyAmount(t)
                checkAt(t, both) { both == 0.0f }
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
            val clean = false
            Charge.sparkleIntervalScale(0.0f, clean) shouldBe 1.0f
            Charge.sparkleIntervalScale(Charge.RUN_BEGINS.toFloat(), clean) shouldBe 1.0f
            check(Charge.sparkleIntervalScale(10.0f, clean) < 0.5f) {
                "the windup should sparkle harder"
            }
        }
    }

    context("the skid") {
        should("be absent until the recovery, present within it, and gone at the end") {
            Charge.skidAmount(49.0f) shouldBe 0.0f
            Charge.skidAmount(Charge.RECOVERY_BEGINS.toFloat()) shouldBe 0.0f
            Charge.skidAmount(54.0f) shouldBeGreaterThan 0.9f
            Charge.skidAmount(Charge.durationTicks(bounced = false).toFloat()) shouldBe 0.0f
        }

        should("be over before the daze would be, since it is the shorter recovery") {
            // A charge that ran out must not still be skidding at a tick only a dazed one
            // could reach. The two windows are asymmetric on purpose.
            for (t in Charge.durationTicks(bounced = false)..Charge.MAX_DURATION_TICKS) {
                checkAt(t.toFloat(), Charge.skidAmount(t.toFloat())) {
                    Charge.skidAmount(t.toFloat()) == 0.0f
                }
            }
        }
    }

    context("the head drop") {
        should("hold the horn level for every tick the horn is travelling") {
            // Not symmetric like the paw: the drop is what aims the horn, so it must be
            // at its lowest across the whole run and not merely at the middle of it.
            for (bounced in listOf(false, true)) {
                Charge.headDrop(0.0f, bounced) shouldBe 0.0f
                Charge.headDrop(Charge.RUN_BEGINS.toFloat(), bounced) shouldBe 1.0f
                for (t in Charge.RUN_BEGINS..Charge.RECOVERY_BEGINS) {
                    checkAt(t.toFloat(), Charge.headDrop(t.toFloat(), bounced)) {
                        Charge.headDrop(t.toFloat(), bounced) == 1.0f
                    }
                }
            }
        }

        should("bring the head back up over the skid") {
            check(Charge.headDrop(60.0f, bounced = false) < 0.5f) {
                "the head should be rising by mid-skid"
            }
            Charge.headDrop(Charge.durationTicks(bounced = false).toFloat(), false) shouldBe 0.0f
        }

        should("snap the head up out of a wall far faster than a skid raises it") {
            // Geometry, not style. The dropped head is a lowered lance whose tip is inside
            // the block at the instant of impact, and the daze -- the loll, and the ring of
            // sparkles the horn writes -- is drawn on that head. It has to clear the wall
            // before it is worth playing. A daze that hung its head drew itself in stone.
            val soon = (Charge.RECOVERY_BEGINS + 6).toFloat()
            Charge.headDrop(soon, bounced = true) shouldBe 0.0f
            check(Charge.headDrop(soon, bounced = false) > 0.3f) {
                "a skid has no wall to clear and should still be lowering its head here"
            }
            Charge.headDrop(Charge.durationTicks(bounced = true).toFloat(), true) shouldBe 0.0f
        }
    }

    context("the woozy sag") {
        should("be absent until the recovery, present within it, and gone at the end") {
            Charge.woozyAmount(49.0f) shouldBe 0.0f
            Charge.woozyAmount(Charge.RECOVERY_BEGINS.toFloat()) shouldBe 0.0f
            Charge.woozyAmount(53.0f) shouldBeGreaterThan 0.9f
            Charge.woozyAmount(Charge.durationTicks(bounced = true).toFloat()) shouldBe 0.0f
        }

        should("slam on faster than the skid and let go more slowly") {
            // An impact is instantaneous where a skid is a deceleration; standing up out of
            // a daze is the slowest thing in the charge.
            Charge.woozyAmount(52.0f) shouldBeGreaterThan Charge.skidAmount(52.0f)
            val skidLeft = Charge.skidAmount((Charge.durationTicks(false) - 3).toFloat())
            val woozyLeft = Charge.woozyAmount((Charge.durationTicks(true) - 3).toFloat())
            check(woozyLeft < skidLeft) { "the daze should still be releasing at its end" }
        }
    }

    context("the woozy loll") {
        val recoveryTicks = Charge.RECOVERY_BEGINS until Charge.durationTicks(bounced = true)

        should("run only over the daze's window, which outlasts the skid's") {
            for (curve in listOf(Charge::lollYaw, Charge::lollPitch)) {
                curve(0.0f) shouldBe 0.0f
                curve((Charge.RECOVERY_BEGINS - 1).toFloat()) shouldBe 0.0f
                curve(Charge.durationTicks(bounced = true).toFloat()) shouldBe 0.0f
                curve((Charge.MAX_DURATION_TICKS + 10).toFloat()) shouldBe 0.0f
            }
        }

        should("start centred in both axes, so the impact does not snap the head") {
            // The run leaves the head aimed straight down the heading. Both curves are zero
            // on the recovery's first tick, so nothing jumps on the tick of the collision.
            Charge.lollYaw(Charge.RECOVERY_BEGINS.toFloat()) shouldBe 0.0f
            Charge.lollPitch(Charge.RECOVERY_BEGINS.toFloat()) shouldBe 0.0f
        }

        should("stay within one unit, since the model scales both into radians") {
            for (t in recoveryTicks) {
                val yaw = Charge.lollYaw(t.toFloat())
                checkAt(t.toFloat(), yaw) { yaw >= -1.0f && yaw <= 1.0f }
                val pitch = Charge.lollPitch(t.toFloat())
                checkAt(t.toFloat(), pitch) { pitch >= 0.0f && pitch <= 1.0f }
            }
        }

        should("hold its pitch a quarter cycle behind its yaw, so the muzzle sweeps a ring") {
            // The load-bearing property, and the difference between a head that circles and
            // a head that wipes side to side like a blade: yaw and pitch are in quadrature.
            // Where the yaw passes through zero the pitch is at an extreme, and vice versa.
            // (The ring of stars the player sees is DazeStarsRenderer's, not this curve's.
            // This is the head's own motion, and it should still be a circle.)
            //
            // Checked against the sag, which bounds the loll's envelope from above -- the
            // envelope itself is private, and asserting the circle identity against a value
            // recovered from yaw and pitch would only restate their definitions.
            val zeroCrossings = mutableListOf<Int>()
            var previous = Charge.lollYaw(Charge.RECOVERY_BEGINS.toFloat())
            for (t in Charge.RECOVERY_BEGINS + 1 until Charge.durationTicks(bounced = true)) {
                val v = Charge.lollYaw(t.toFloat())
                if (previous != 0.0f && v != 0.0f && (v > 0.0f) != (previous > 0.0f)) {
                    zeroCrossings.add(t)
                }
                previous = v
            }
            check(zeroCrossings.size >= 2) { "need two yaw zeroes to see a full circle" }

            // Half a circle in: the head is at the top of the ring, nose highest.
            val top = zeroCrossings[0].toFloat()
            val topPitch = Charge.lollPitch(top)
            check(topPitch > 0.5f * Charge.woozyAmount(top)) {
                "pitch $topPitch is not at its peak where the yaw crosses zero: not a circle"
            }

            // A full circle in: the head is back at the bottom, where the run left it.
            val bottom = zeroCrossings[1].toFloat()
            check(Charge.lollPitch(bottom) < 0.1f) {
                "pitch ${Charge.lollPitch(bottom)} did not return to the foot of the circle"
            }
        }

        should("loll slowly: between one and two circles, not a wobble") {
            // The failure this whole animation exists to fix. The head-shake it replaced
            // fitted nearly three swings into fifteen ticks and read as a twitch, because
            // dizziness reads as slow. Each pair of yaw sign changes is one circle.
            var crossings = 0
            var previous = Charge.lollYaw(Charge.RECOVERY_BEGINS.toFloat())
            for (t in Charge.RECOVERY_BEGINS + 1 until Charge.durationTicks(bounced = true)) {
                val v = Charge.lollYaw(t.toFloat())
                if (previous != 0.0f && v != 0.0f && (v > 0.0f) != (previous > 0.0f)) crossings++
                previous = v
            }
            check(crossings in 2..4) {
                "$crossings yaw sign changes: a daze wants one to two circles, no more"
            }
        }

        should("decay, so each circle is tighter than the one before it") {
            val mid = Charge.RECOVERY_BEGINS + Charge.WOOZY_TICKS / 2
            var early = 0.0f
            var late = 0.0f
            for (t in Charge.RECOVERY_BEGINS until mid) {
                early = maxOf(early, Math.abs(Charge.lollYaw(t.toFloat())))
            }
            for (t in mid until Charge.durationTicks(bounced = true)) {
                late = maxOf(late, Math.abs(Charge.lollYaw(t.toFloat())))
            }
            check(late < early) { "the loll did not decay: early $early, late $late" }
        }

        should("thicken the horn's sparkles through the daze, but only a little") {
            // The horn is decoration here. It used to be asked to *draw* the ring of stars
            // -- the tip swept this loll, and the motes behind it were the ring -- and this
            // scale was 0.10 to make the stream dense enough to do it. It drew a smear.
            // DazeStarsRenderer draws the ring now, directly above the horn, and a horn
            // firing every tick or two competes with it.
            val at = (Charge.RECOVERY_BEGINS + Charge.WOOZY_TICKS / 3).toFloat()
            Charge.sparkleIntervalScale(at, bounced = false) shouldBe 1.0f
            val dazed = Charge.sparkleIntervalScale(at, bounced = true)
            check(dazed in 0.4f..0.8f) {
                "the daze should sparkle harder than a walk and softer than the ring: $dazed"
            }
        }
    }

    context("the ring of stars") {
        should("start its spin at zero, so a fading-in ring does not also lurch") {
            Charge.starSpin(Charge.RECOVERY_BEGINS.toFloat()) shouldBe 0.0f
        }

        should("turn about once across the daze: fast enough to orbit, slow enough to count") {
            // Under one turn and the stars never get back where they started, which reads as
            // three specks drifting. Much over two and they blur into a solid gold halo.
            val turns = Charge.starSpin(Charge.durationTicks(bounced = true).toFloat()) /
                (2.0f * Math.PI.toFloat())
            check(turns in 0.75f..2.0f) { "$turns turns of the ring across the daze" }
        }

        should("keep turning at a constant rate, unlike the loll, which decays") {
            // The ring says the daze is ending by fading out. A ring that also slowed down
            // would say it twice, and the second saying reads as the stars getting stuck.
            val early = Charge.starSpin(56.0f) - Charge.starSpin(55.0f)
            val late = Charge.starSpin(80.0f) - Charge.starSpin(79.0f)
            check(Math.abs(early - late) < 1.0e-5f) { "the spin rate changed: $early vs $late" }
        }
    }
})

/** Kotest's failure message names the spec, not the tick that broke it. */
private fun checkAt(elapsed: Float, value: Float, predicate: () -> Boolean) {
    check(predicate()) { "charge at $elapsed ticks: $value" }
}
