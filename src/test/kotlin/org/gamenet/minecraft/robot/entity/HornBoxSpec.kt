package org.gamenet.minecraft.robot.entity

import io.kotest.core.spec.style.ShouldSpec
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.doubles.shouldBeGreaterThanOrEqual
import io.kotest.matchers.shouldBe
import net.minecraft.util.math.Vec3d

/**
 * The charge's horn hit box, checked without a world.
 *
 * `HornedEntity.hornBox` cannot be instantiated off a running server, but the box it
 * returns is nothing more than [chargeHornBox] wrapped around [HornedEntity.hornTip]. The
 * top-level [chargeHornBox] takes a plain [Vec3d], so the interesting properties -- that
 * the box is centred on the tip, that the margin widens it symmetrically, and that it is
 * wide enough not to be tunneled through -- are all reachable here from a synthetic tip.
 *
 * `Box` is pure math; constructing one triggers no `DataTracker` registration, so this
 * spec never boots a [HornedEntity].
 */
class HornBoxSpec : ShouldSpec({

    // A tip somewhere off the origin, so a centring bug cannot hide behind a zero.
    val tip = Vec3d(3.0, 65.0, -7.0)
    val margin = Charge.HORN_BOX_MARGIN

    context("the horn box") {
        should("be centred on the horn tip") {
            val box = chargeHornBox(tip)
            box.center.x shouldBe (tip.x plusOrMinus 1e-9)
            box.center.y shouldBe (tip.y plusOrMinus 1e-9)
            box.center.z shouldBe (tip.z plusOrMinus 1e-9)
        }

        should("widen symmetrically by the forgiveness margin on every face") {
            val box = chargeHornBox(tip)
            // Each face sits exactly `margin` from the tip, in both directions on each axis.
            (tip.x - box.minX) shouldBe (margin plusOrMinus 1e-9)
            (box.maxX - tip.x) shouldBe (margin plusOrMinus 1e-9)
            (tip.y - box.minY) shouldBe (margin plusOrMinus 1e-9)
            (box.maxY - tip.y) shouldBe (margin plusOrMinus 1e-9)
            (tip.z - box.minZ) shouldBe (margin plusOrMinus 1e-9)
            (box.maxZ - tip.z) shouldBe (margin plusOrMinus 1e-9)
        }

        should("be a cube 2 * margin across, never lengthened past the margin") {
            val box = chargeHornBox(tip)
            (box.maxX - box.minX) shouldBe (2.0 * margin plusOrMinus 1e-9)
            (box.maxY - box.minY) shouldBe (2.0 * margin plusOrMinus 1e-9)
            (box.maxZ - box.minZ) shouldBe (2.0 * margin plusOrMinus 1e-9)
        }
    }

    context("the anti-tunneling invariant") {
        // Assumption: the narrowest target the charge must catch is a vanilla endermite /
        // silverfish at 0.4 blocks wide -- the thinnest hostile hitboxes in 1.21.1. A
        // wider narrowest target would only make the bound easier to satisfy.
        should("keep the box at least a tick of advance minus the narrowest target wide") {
            val width = 2.0 * Charge.HORN_BOX_MARGIN
            val bound = Charge.SPEED - Charge.NARROWEST_TARGET_WIDTH
            width shouldBeGreaterThanOrEqual bound
        }

        should("pin the shipped figures the invariant is stated against") {
            Charge.SPEED shouldBe 0.45
            Charge.NARROWEST_TARGET_WIDTH shouldBe 0.4
            Charge.HORN_BOX_MARGIN shouldBe 0.15
        }
    }
})
