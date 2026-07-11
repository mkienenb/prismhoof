package org.gamenet.minecraft.prismhoof.entity

import io.kotest.core.spec.style.ShouldSpec
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.doubles.shouldBeGreaterThanOrEqual
import io.kotest.matchers.doubles.shouldBeLessThanOrEqual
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
    val down = Charge.HORN_BOX_DOWN_EXTENT

    context("the horn box") {
        should("be centred on the horn tip horizontally, with the floor dropped below it") {
            val box = chargeHornBox(tip)
            // Horizontally the tip is the centre; vertically the box hangs below the tip, so the
            // Y centre sits half the downward extent under it.
            box.center.x shouldBe (tip.x plusOrMinus 1e-9)
            box.center.z shouldBe (tip.z plusOrMinus 1e-9)
            box.center.y shouldBe (tip.y - down / 2.0 plusOrMinus 1e-9)
        }

        should("widen horizontally by the forgiveness margin, symmetric on X and Z") {
            val box = chargeHornBox(tip)
            // Each horizontal face sits exactly `margin` from the tip, in both directions.
            (tip.x - box.minX) shouldBe (margin plusOrMinus 1e-9)
            (box.maxX - tip.x) shouldBe (margin plusOrMinus 1e-9)
            (tip.z - box.minZ) shouldBe (margin plusOrMinus 1e-9)
            (box.maxZ - tip.z) shouldBe (margin plusOrMinus 1e-9)
        }

        should("keep the ceiling at the margin but drop the floor by the downward extent") {
            val box = chargeHornBox(tip)
            // The top face is untouched -- still `margin` above the tip, so nothing a block up
            // is newly caught. The bottom face drops by the extra downward extent.
            (box.maxY - tip.y) shouldBe (margin plusOrMinus 1e-9)
            (tip.y - box.minY) shouldBe (margin + down plusOrMinus 1e-9)
        }

        should("stay 2 * margin wide horizontally, taller only downward") {
            val box = chargeHornBox(tip)
            (box.maxX - box.minX) shouldBe (2.0 * margin plusOrMinus 1e-9)
            (box.maxZ - box.minZ) shouldBe (2.0 * margin plusOrMinus 1e-9)
            (box.maxY - box.minY) shouldBe (2.0 * margin + down plusOrMinus 1e-9)
        }
    }

    context("the head-dropped charge box reaches a short mob") {
        // During the head-dropped run the horn tip rides at roughly feet+1.37 (the gametest
        // observes the box spanning feet+1.22 .. feet+1.52). A chicken (~0.7 tall) and a
        // spider (~0.9 tall) stand on the same ground; their AABBs are [feet, feet+0.7] and
        // [feet, feet+0.9]. The box must reach DOWN into them, or it floats overhead.
        val feet = 65.0
        val headDropTip = Vec3d(3.0, feet + 1.37, -7.0)

        // AABB overlap on Y: box floor at/below the mob's top, box ceiling at/above its feet.
        fun overlapsMobOfHeight(height: Double) {
            val box = chargeHornBox(headDropTip)
            box.minY shouldBeLessThanOrEqual (feet + height)
            box.maxY shouldBeGreaterThanOrEqual feet
        }

        should("overlap a 0.7-tall chicken standing on the same ground") {
            overlapsMobOfHeight(0.7)
        }

        should("overlap a 0.9-tall spider standing on the same ground") {
            overlapsMobOfHeight(0.9)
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
