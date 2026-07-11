package org.gamenet.minecraft.prismhoof.entity

import io.kotest.core.spec.style.ShouldSpec
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.shouldBe
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The pivot-and-tilt placement, checked without a world.
 *
 * `HornedEntity.hornTip` cannot be instantiated off a running server, so the geometry it
 * used to carry inline now lives in [PartPlacement] where it can be driven directly. Two
 * things are asserted here: that the extracted arithmetic still matches the pre-refactor
 * formula tip-for-tip (the horn sparkles must not move), and that the placement is right
 * at representative body yaws, head pitches, and rear tilts -- including a full rear.
 *
 * The test computes its sines and cosines with `kotlin.math`; it is checking the
 * arithmetic, not `MathHelper`'s lookup table. In the running model both the wrapper and
 * anything else that consumes this pass `MathHelper`-derived numbers, which is what keeps
 * the tip byte-identical -- see the note in [PartPlacement].
 */
class PartPlacementSpec : ShouldSpec({

    // A representative adult horn: pivot up the neck and ahead of centre, tip up and
    // forward of that pivot. Numbers in blocks, of the order the real horn uses.
    val neckUp = 1.5
    val neckForward = 0.4
    val hornUp = 0.9
    val hornForward = 0.3
    val hipUp = 0.7
    val hipBack = 0.5

    /**
     * Drive [PartPlacement.place] the way the wrapper does, from angles rather than their
     * sines: yaw of the body, yaw and pitch of the head's aim, and the rear tilt.
     */
    fun placeAt(
        ox: Double = 0.0,
        oy: Double = 0.0,
        oz: Double = 0.0,
        bodyRad: Double = 0.0,
        headRad: Double = 0.0,
        pitchRad: Double = 0.0,
        pivotSink: Double = 0.0,
        tilt: Double = 0.0,
        sink: Double = 0.0,
    ): PartPlacement.WorldPoint =
        PartPlacement.place(
            originX = ox, originY = oy, originZ = oz,
            bodySin = sin(bodyRad), bodyCos = cos(bodyRad),
            pivotUp = neckUp, pivotForward = neckForward, pivotSink = pivotSink,
            headSin = sin(headRad), headCos = cos(headRad),
            pitchSin = sin(pitchRad), pitchCos = cos(pitchRad),
            offsetUp = hornUp, offsetForward = hornForward,
            hipUp = hipUp, hipBack = hipBack,
            tilt = tilt, tiltCos = cos(-tilt), tiltSin = sin(-tilt),
            sink = sink,
        )

    /**
     * The pre-refactor arithmetic, transcribed straight from the old `hornTip`. If the
     * extraction dropped or reordered a term, [PartPlacement.place] stops matching this.
     */
    fun legacyTip(
        ox: Double, oy: Double, oz: Double,
        bodyRad: Double, headRad: Double, pitchRad: Double,
        pivotSink: Double, tilt: Double, sink: Double,
    ): PartPlacement.WorldPoint {
        val baseX = ox - sin(bodyRad) * neckForward
        val baseY = oy + neckUp - pivotSink
        val baseZ = oz + cos(bodyRad) * neckForward
        val forward = hornForward * cos(pitchRad) + hornUp * sin(pitchRad)
        val up = hornUp * cos(pitchRad) - hornForward * sin(pitchRad)
        val tipX = baseX - sin(headRad) * forward
        val tipY = baseY + up
        val tipZ = baseZ + cos(headRad) * forward
        if (tilt == 0.0) return PartPlacement.WorldPoint(tipX, tipY, tipZ)
        val hipX = ox + sin(bodyRad) * hipBack
        val hipY = oy + hipUp
        val hipZ = oz - cos(bodyRad) * hipBack
        val ax = cos(bodyRad)
        val az = sin(bodyRad)
        val dx = tipX - hipX
        val dy = tipY - hipY
        val dz = tipZ - hipZ
        val c = cos(-tilt)
        val s = sin(-tilt)
        // Rodrigues: d cos + (axis x d) sin + axis (axis . d)(1 - cos).
        val crossX = -az * dy
        val crossY = az * dx - ax * dz
        val crossZ = ax * dy
        val dot = ax * dx + az * dz
        val rotX = dx * c + crossX * s + ax * dot * (1.0 - c)
        val rotY = dy * c + crossY * s
        val rotZ = dz * c + crossZ * s + az * dot * (1.0 - c)
        return PartPlacement.WorldPoint(hipX + rotX, hipY + rotY - sink, hipZ + rotZ)
    }

    fun PartPlacement.WorldPoint.shouldEqual(other: PartPlacement.WorldPoint, eps: Double = 1.0e-9) {
        x shouldBe (other.x plusOrMinus eps)
        y shouldBe (other.y plusOrMinus eps)
        z shouldBe (other.z plusOrMinus eps)
    }

    context("the extracted arithmetic matches the pre-refactor horn") {
        should("agree with the old formula across yaw, pitch, tilt, sink and offset origins") {
            val origins = listOf(Triple(0.0, 0.0, 0.0), Triple(123.5, 64.0, -87.25))
            val angles = listOf(-2.0, -0.7, 0.0, 0.5, 1.9, Math.PI)
            for ((ox, oy, oz) in origins) {
                for (bodyRad in angles) {
                    for (headRad in angles) {
                        for (pitchRad in listOf(-0.6, 0.0, 0.9)) {
                            for (tilt in listOf(0.0, 0.4189, 0.6981317)) {
                                val pivotSink = if (tilt == 0.0) 0.0 else 0.17
                                val sink = if (tilt == 0.0) 0.0 else 0.31
                                placeAt(
                                    ox = ox, oy = oy, oz = oz,
                                    bodyRad = bodyRad, headRad = headRad, pitchRad = pitchRad,
                                    pivotSink = pivotSink, tilt = tilt, sink = sink,
                                ).shouldEqual(
                                    legacyTip(
                                        ox, oy, oz, bodyRad, headRad, pitchRad,
                                        pivotSink, tilt, sink,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    context("placement with no lean") {
        should("stack the pivot and offset straight up and ahead when it faces +Z") {
            // Body yaw 0 faces +Z; a level head puts the tip neckUp+hornUp above the feet
            // and neckForward+hornForward ahead.
            placeAt().shouldEqual(
                PartPlacement.WorldPoint(0.0, neckUp + hornUp, neckForward + hornForward),
            )
        }

        should("carry the whole part around when the body yaws a quarter turn") {
            // At yaw +90 degrees the facing swings to -X, so forward reach lands on -X and
            // the depth on Z collapses to zero.
            val p = placeAt(bodyRad = Math.PI / 2.0, headRad = Math.PI / 2.0)
            p.shouldEqual(
                PartPlacement.WorldPoint(-(neckForward + hornForward), neckUp + hornUp, 0.0),
            )
        }

        should("translate rigidly with the entity origin") {
            val here = placeAt()
            val there = placeAt(ox = 100.0, oy = 40.0, oz = -25.0)
            there.shouldEqual(PartPlacement.WorldPoint(here.x + 100.0, here.y + 40.0, here.z - 25.0))
        }

        should("lower the pivot by the woozy sag before aiming") {
            val sag = 0.17
            val dropped = placeAt(pivotSink = sag)
            dropped.shouldEqual(placeAt().let { PartPlacement.WorldPoint(it.x, it.y - sag, it.z) })
        }
    }

    context("aiming the head") {
        should("drop the tip and reach further out as the nose pitches down") {
            val level = placeAt()
            val noseDown = placeAt(pitchRad = 0.8)
            check(noseDown.y < level.y) { "pitching down should lower the tip" }
            // The horn's own length tips from mostly-up toward mostly-forward, so its reach
            // ahead grows.
            check(noseDown.z > level.z) { "pitching down should reach further ahead" }
        }

        should("keep the tip a fixed distance from the pivot whatever the aim") {
            // Yaw and pitch only rotate the rigid offset about the pivot, so its length is
            // invariant: sqrt(hornUp^2 + hornForward^2).
            val pivot = PartPlacement.WorldPoint(0.0, neckUp, neckForward)
            val reach = sqrt(hornUp * hornUp + hornForward * hornForward)
            for (headRad in listOf(-1.2, 0.3, 2.5)) {
                for (pitchRad in listOf(-0.9, 0.0, 1.1)) {
                    val p = placeAt(headRad = headRad, pitchRad = pitchRad)
                    val d = sqrt(
                        (p.x - pivot.x) * (p.x - pivot.x) +
                            (p.y - pivot.y) * (p.y - pivot.y) +
                            (p.z - pivot.z) * (p.z - pivot.z),
                    )
                    d shouldBe (reach plusOrMinus 1.0e-9)
                }
            }
        }
    }

    context("the rear") {
        // A hip below and behind the aimed tip; the same tilt the rainbow rears by.
        val rearTilt = 0.6981317 // 40 degrees

        should("swing the tip about the hip without changing its distance from it") {
            val hip = PartPlacement.WorldPoint(0.0, hipUp, -hipBack)
            fun distFromHip(p: PartPlacement.WorldPoint) = sqrt(
                (p.x - hip.x) * (p.x - hip.x) +
                    (p.y - hip.y) * (p.y - hip.y) +
                    (p.z - hip.z) * (p.z - hip.z),
            )
            val upright = placeAt() // tilt 0: the aimed tip, no hip round-trip
            val reared = placeAt(tilt = rearTilt, sink = 0.0)
            distFromHip(reared) shouldBe (distFromHip(upright) plusOrMinus 1.0e-9)
        }

        should("lift the horn up and back over the hip") {
            val upright = placeAt()
            val reared = placeAt(tilt = rearTilt, sink = 0.0)
            check(reared.y > upright.y) { "a rear should raise the tip" }
            check(reared.z < upright.z) { "a rear should carry the tip back over the body" }
        }

        should("subtract the sink last, straight down, after the swing") {
            val dry = placeAt(tilt = rearTilt, sink = 0.0)
            val sunk = placeAt(tilt = rearTilt, sink = 0.5)
            sunk.shouldEqual(PartPlacement.WorldPoint(dry.x, dry.y - 0.5, dry.z))
        }

        should("rotate in the plane the body faces, not a world-aligned one") {
            // Facing +X (yaw -90), the rear must swing the tip within the x-y plane and
            // leave z on the facing line. The hip sits at z = 0 for this facing, so a
            // correct in-plane swing keeps the tip's z pinned to the hip's.
            val yaw = -Math.PI / 2.0
            val hipZ = 0.0 - cos(yaw) * hipBack // = 0 for this yaw
            val reared = placeAt(bodyRad = yaw, headRad = yaw, tilt = rearTilt, sink = 0.0)
            reared.z shouldBe (hipZ plusOrMinus 1.0e-9)
        }
    }

    context("a zero tilt") {
        should("return the aimed tip untouched, ignoring the hip and the sink") {
            // The wrapper only ever passes a nonzero sink alongside a nonzero tilt, but the
            // guard must not let a stray sink through on the no-lean path.
            val aimed = placeAt(headRad = 0.7, pitchRad = 0.3)
            val guarded = PartPlacement.place(
                originX = 0.0, originY = 0.0, originZ = 0.0,
                bodySin = 0.0, bodyCos = 1.0,
                pivotUp = neckUp, pivotForward = neckForward, pivotSink = 0.0,
                headSin = sin(0.7), headCos = cos(0.7),
                pitchSin = sin(0.3), pitchCos = cos(0.3),
                offsetUp = hornUp, offsetForward = hornForward,
                hipUp = hipUp, hipBack = hipBack,
                tilt = 0.0, tiltCos = 1.0, tiltSin = 0.0,
                sink = 999.0,
            )
            guarded.shouldEqual(aimed)
        }
    }
})
