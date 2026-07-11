package org.gamenet.minecraft.prismhoof.entity

import io.kotest.core.spec.style.ShouldSpec
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.doubles.shouldBeGreaterThan
import io.kotest.matchers.doubles.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The charge's launch impulse, checked without a world.
 *
 * [ChargeLaunch.launchVelocity] is pure arithmetic over the geometry -- a heading, an impact
 * speed and the victim's knockback resistance -- so every property the acceptance list pins
 * (the post-scaling clamps, the vertical-over-horizontal dominance, the speed scaling and the
 * resistance scaling) is reachable here from plain numbers, exactly as `HornBoxSpec` reaches
 * the box. The in-world half -- that `setVelocity` and `velocityModified` actually launch a
 * live victim -- is `ChargeImpactGameTest`'s, since a velocity flag on a real entity is the
 * one thing this cannot supply.
 *
 * The heading passed below is a unit vector, as the goal snapshots it, so the horizontal
 * magnitude of the returned velocity equals the scaled/clamped horizontal impulse directly.
 */
class ChargeLaunchSpec : ShouldSpec({

    // A unit heading off the axes, so a component swap or a sign error cannot hide.
    val hx = 0.6
    val hz = 0.8
    fun horizontal(vx: Double, vz: Double) = sqrt(vx * vx + vz * vz)

    context("the full-gallop impulse") {
        should("throw mostly downrange but cast aside, up more than out, at exactly the clamps") {
            val v = ChargeLaunch.launchVelocity(hx, hz, Charge.SPEED, knockbackResistance = 0.0)
            // The whole horizontal magnitude is the clamp: the aside spends none of the budget.
            horizontal(v.x, v.z) shouldBe (ChargeLaunch.HORIZONTAL_CLAMP plusOrMinus 1e-9)
            // Resolve the horizontal into its downrange part (projection on the unit heading)
            // and its aside part (projection on the heading's +90-degree perpendicular).
            val downrange = v.x * hx + v.z * hz
            val aside = v.x * -hz + v.z * hx
            // Downrange is the clamp scaled by cos(ASIDE_RADIANS), aside by sin -- so the throw
            // is rotated exactly ASIDE_RADIANS off the heading, and downrange dominates.
            downrange shouldBe (ChargeLaunch.HORIZONTAL_CLAMP * cos(ChargeLaunch.ASIDE_RADIANS) plusOrMinus 1e-9)
            aside shouldBe (ChargeLaunch.HORIZONTAL_CLAMP * sin(ChargeLaunch.ASIDE_RADIANS) plusOrMinus 1e-9)
            downrange shouldBeGreaterThan aside
            downrange shouldBeGreaterThan 0.0
            // Vertical is the vertical clamp (1.15, observed by gametest), and the larger one.
            v.y shouldBe (ChargeLaunch.VERTICAL_CLAMP plusOrMinus 1e-9)
            v.y shouldBeGreaterThan horizontal(v.x, v.z)
        }

        should("aim downrange, never back toward the unicorn") {
            val v = ChargeLaunch.launchVelocity(hx, hz, Charge.SPEED, knockbackResistance = 0.0)
            // Same sign as the heading on each ground axis: thrown the way the charge ran.
            (v.x > 0.0) shouldBe (hx > 0.0)
            (v.z > 0.0) shouldBe (hz > 0.0)
            (v.y > 0.0) shouldBe true
        }
    }

    context("the clamps, applied after scaling and never before") {
        should("hold horizontal at 0.85 however far the charge overspeeds") {
            // Twice the intended speed must not become twice the throw: the clamp is the cap.
            val v = ChargeLaunch.launchVelocity(hx, hz, Charge.SPEED * 2.0, knockbackResistance = 0.0)
            horizontal(v.x, v.z) shouldBeLessThanOrEqual ChargeLaunch.HORIZONTAL_CLAMP + 1e-9
            horizontal(v.x, v.z) shouldBe (ChargeLaunch.HORIZONTAL_CLAMP plusOrMinus 1e-9)
        }

        should("hold vertical at the observed clamp on overspeed") {
            val v = ChargeLaunch.launchVelocity(hx, hz, Charge.SPEED * 3.0, knockbackResistance = 0.0)
            v.y shouldBe (ChargeLaunch.VERTICAL_CLAMP plusOrMinus 1e-9)
        }
    }

    context("the impulse scales with impact speed") {
        should("make a half-speed hit a markedly smaller impulse than a full-speed one") {
            val full = ChargeLaunch.launchVelocity(hx, hz, Charge.SPEED, knockbackResistance = 0.0)
            val half = ChargeLaunch.launchVelocity(hx, hz, Charge.SPEED * 0.5, knockbackResistance = 0.0)
            // Below full speed the clamp does not bite, so both components scale linearly:
            // a half-speed hit is half the throw, out and up alike.
            horizontal(half.x, half.z) shouldBe (horizontal(full.x, full.z) * 0.5 plusOrMinus 1e-9)
            half.y shouldBe (full.y * 0.5 plusOrMinus 1e-9)
            // "Markedly smaller", stated bluntly so the intent is not just implied by the maths.
            (horizontal(half.x, half.z) < horizontal(full.x, full.z)) shouldBe true
            (half.y < full.y) shouldBe true
        }

        should("keep vertical over horizontal at a below-clamp speed too") {
            val v = ChargeLaunch.launchVelocity(hx, hz, Charge.SPEED * 0.5, knockbackResistance = 0.0)
            v.y shouldBeGreaterThan horizontal(v.x, v.z)
        }

        should("throw nothing at all when the unicorn had no speed") {
            val v = ChargeLaunch.launchVelocity(hx, hz, 0.0, knockbackResistance = 0.0)
            v.x shouldBe (0.0 plusOrMinus 1e-12)
            v.y shouldBe (0.0 plusOrMinus 1e-12)
            v.z shouldBe (0.0 plusOrMinus 1e-12)
        }
    }

    context("knockback resistance, applied by hand") {
        should("move a half-resistant victim exactly half as far, both components") {
            val plain = ChargeLaunch.launchVelocity(hx, hz, Charge.SPEED, knockbackResistance = 0.0)
            val armored = ChargeLaunch.launchVelocity(hx, hz, Charge.SPEED, knockbackResistance = 0.5)
            horizontal(armored.x, armored.z) shouldBe (horizontal(plain.x, plain.z) * 0.5 plusOrMinus 1e-9)
            armored.y shouldBe (plain.y * 0.5 plusOrMinus 1e-9)
        }

        should("not move a fully resistant victim at all") {
            val v = ChargeLaunch.launchVelocity(hx, hz, Charge.SPEED, knockbackResistance = 1.0)
            v.x shouldBe (0.0 plusOrMinus 1e-12)
            v.y shouldBe (0.0 plusOrMinus 1e-12)
            v.z shouldBe (0.0 plusOrMinus 1e-12)
        }

        should("apply resistance after the clamp, so it can never push a victim past it") {
            // Overspeed (clamped) and resisted: the delivered throw is clamp * (1 - resist),
            // strictly under the clamp -- resistance only ever reduces.
            val v = ChargeLaunch.launchVelocity(hx, hz, Charge.SPEED * 5.0, knockbackResistance = 0.5)
            v.y shouldBe (ChargeLaunch.VERTICAL_CLAMP * 0.5 plusOrMinus 1e-9)
            horizontal(v.x, v.z) shouldBe (ChargeLaunch.HORIZONTAL_CLAMP * 0.5 plusOrMinus 1e-9)
        }
    }

    context("the shipped figures the clamps and the arc are stated against") {
        should("pin the horizontal clamp, the observed vertical clamp, and the decays") {
            ChargeLaunch.HORIZONTAL_CLAMP shouldBe 0.85
            ChargeLaunch.VERTICAL_CLAMP shouldBe 1.15
            ChargeLaunch.HORIZONTAL_DECAY_PER_TICK shouldBe 0.91
            ChargeLaunch.VERTICAL_DECAY_PER_TICK shouldBe 0.98
        }
    }
})
