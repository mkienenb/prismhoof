package org.gamenet.minecraft.robot.entity

import io.kotest.core.spec.style.ShouldSpec
import io.kotest.matchers.doubles.shouldBeGreaterThanOrEqual
import io.kotest.matchers.doubles.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import net.minecraft.util.math.Vec3d

/**
 * The back-away arithmetic, checked without a world.
 *
 * [RepositionGoal.retreatDestination] is the whole of the fix's decisiveness: it aims at a
 * fixed point straight back from the target, out in the middle of the charge band, so a
 * single retreat clears the 4-to-6 dead band with margin and ends where the charge is legal.
 * The behavioral proof -- that a unicorn ticked in a world actually reaches that point --
 * lives in `RepositionGameTest`; this pins the geometry the world test then trusts.
 */
class RepositionSpec : ShouldSpec({

    fun rangeToTarget(from: Vec3d, target: Vec3d): Double {
        val dx = from.x - target.x
        val dz = from.z - target.z
        return Math.sqrt(dx * dx + dz * dz)
    }

    context("the retreat destination") {
        should("land in the middle of the charge band, out from the target") {
            val target = Vec3d(0.0, 0.0, 5.0)
            val unicorn = Vec3d(0.0, 0.0, 0.0) // 5 blocks in front, deep in the dead band
            val dest = RepositionGoal.retreatDestination(unicorn, target)
            rangeToTarget(dest, target) shouldBe RepositionGoal.RETREAT_TARGET_RANGE
        }

        should("clear the 6-block minimum decisively, not by a hair") {
            // From anywhere in the front dead band, one retreat ends comfortably in range.
            for (start in listOf(0.5, 1.0, 2.0, 3.0, 4.0, 5.9)) {
                val target = Vec3d(0.0, 0.0, start)
                val dest = RepositionGoal.retreatDestination(Vec3d(0.0, 0.0, 0.0), target)
                rangeToTarget(dest, target) shouldBeGreaterThanOrEqual AttackSelector.CHARGE_MIN_RANGE + 2.0
            }
        }

        should("never overshoot past the 12-block charge maximum") {
            val target = Vec3d(0.0, 0.0, 5.0)
            val dest = RepositionGoal.retreatDestination(Vec3d(0.0, 0.0, 0.0), target)
            rangeToTarget(dest, target) shouldBeLessThanOrEqual AttackSelector.CHARGE_MAX_RANGE
        }

        should("retreat straight back along the current bearing, keeping the target ahead") {
            // Target dead ahead (+z): the destination is directly behind (-z), same x.
            val target = Vec3d(0.0, 0.0, 5.0)
            val dest = RepositionGoal.retreatDestination(Vec3d(0.0, 0.0, 0.0), target)
            dest.x shouldBe 0.0
            (dest.z < 0.0) shouldBe true
        }

        should("preserve the unicorn's own height, not the target's") {
            val dest = RepositionGoal.retreatDestination(Vec3d(0.0, 64.0, 0.0), Vec3d(0.0, 70.0, 5.0))
            dest.y shouldBe 64.0
        }

        should("not divide by zero when the target is exactly underfoot") {
            val here = Vec3d(3.0, 0.0, 3.0)
            val dest = RepositionGoal.retreatDestination(here, here)
            rangeToTarget(dest, here) shouldBe RepositionGoal.RETREAT_TARGET_RANGE
        }
    }
})
