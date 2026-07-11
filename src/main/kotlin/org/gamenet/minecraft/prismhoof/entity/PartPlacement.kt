package org.gamenet.minecraft.prismhoof.entity

/**
 * Where a body part attached to a horned mob sits in world space, as pure arithmetic.
 *
 * `HornedEntity.hornTip` used to carry this trigonometry inline. The forehoof and
 * hind-hoof volumes of `stomp` and `kick` need the identical placement, so it lives
 * here as one function and there is exactly one way to find a body part in the world.
 *
 * Nothing here touches Minecraft, the same way [RearSpec] carries the lean arithmetic
 * without a world. **The trig stays out on purpose.** `MathHelper.sin`/`cos` are a
 * lookup-table approximation, not `Math.sin`; the horn tip has always been placed with
 * them, and re-deriving the angles here with `kotlin.math` would move the sparkles by a
 * fraction of a pixel. So the caller computes every sine and cosine with the same
 * `MathHelper` it always has and hands them in as plain doubles, and this function does
 * only the multiplies, adds and one Rodrigues rotation. That keeps the output of
 * [HornedEntity.hornTip] byte-for-byte what it was while making the placement testable
 * with no server -- see `PartPlacementSpec`.
 */
object PartPlacement {

    /** A world position as three plain doubles, so no Minecraft `Vec3d` is needed here. */
    data class WorldPoint(val x: Double, val y: Double, val z: Double)

    /**
     * Locate a part in world space: place its pivot on the swinging body, aim an offset
     * off that pivot, then -- if the pose leans -- swing the whole thing about the hip
     * and drop it.
     *
     * The order is the order `hornTip` has always used, and the order the renderer's
     * matrix uses: place, aim, rotate about the un-sunk hip, then sink.
     *
     * Every angle arrives pre-resolved as a `(sin, cos)` pair, computed by the caller
     * with `MathHelper` so the numbers match the model. A part fixed to the body rather
     * than aimed by the head (a hoof) passes the body's own `(sin, cos)` for the head
     * yaw and an identity pitch of `(0, 1)`.
     *
     * @param originX interpolated entity position, x
     * @param originY interpolated entity position, y (the feet)
     * @param originZ interpolated entity position, z
     * @param bodySin sine of the body yaw; the facing is `(-bodySin, 0, bodyCos)`
     * @param bodyCos cosine of the body yaw
     * @param pivotUp the part's pivot, blocks above the feet
     * @param pivotForward the part's pivot, blocks ahead of the origin along the facing
     * @param pivotSink blocks the pivot is lowered by (the woozy sag), applied before the aim
     * @param headSin sine of the aim yaw the offset is swung by
     * @param headCos cosine of the aim yaw
     * @param pitchSin sine of the aim pitch; positive pitch is nose-down
     * @param pitchCos cosine of the aim pitch
     * @param offsetUp the offset from the pivot, blocks up in the aim's own frame
     * @param offsetForward the offset from the pivot, blocks forward in the aim's own frame
     * @param hipUp the hip, blocks above the feet; the rear turns about it
     * @param hipBack the hip, blocks behind the origin along the facing
     * @param tilt the lean, radians; zero returns the aimed point untouched, as before
     * @param tiltCos cosine of `-tilt`, precomputed by the caller
     * @param tiltSin sine of `-tilt`, precomputed by the caller
     * @param sink blocks the whole leaning model drops, subtracted last
     */
    fun place(
        originX: Double,
        originY: Double,
        originZ: Double,
        bodySin: Double,
        bodyCos: Double,
        pivotUp: Double,
        pivotForward: Double,
        pivotSink: Double,
        headSin: Double,
        headCos: Double,
        pitchSin: Double,
        pitchCos: Double,
        offsetUp: Double,
        offsetForward: Double,
        hipUp: Double,
        hipBack: Double,
        tilt: Double,
        tiltCos: Double,
        tiltSin: Double,
        sink: Double,
    ): WorldPoint {
        // The pivot hangs off the body: it swings with the body yaw and drops with the
        // woozy sag, but carries none of the aim.
        val pivotX = originX - bodySin * pivotForward
        val pivotY = originY + pivotUp - pivotSink
        val pivotZ = originZ + bodyCos * pivotForward

        // Aim the offset down the head: pitching by p carries it forward and lowers it,
        // then the yaw swings that forward reach around.
        val forward = offsetForward * pitchCos + offsetUp * pitchSin
        val up = offsetUp * pitchCos - offsetForward * pitchSin
        val tipX = pivotX - headSin * forward
        val tipY = pivotY + up
        val tipZ = pivotZ + headCos * forward

        // No lean: the aimed point is the answer, and there is no hip round-trip to lose
        // a bit to. (A leaning pose always sinks too, so a zero tilt means a zero sink.)
        if (tilt == 0.0) return WorldPoint(tipX, tipY, tipZ)

        // Rear: swing the tip about the hip in the plane the body faces along, then drop
        // it. The lateral axis is `(bodyCos, 0, bodySin)`; a positive rotation about it
        // drops the nose, so the caller passes cos/sin of `-tilt` to rear instead.
        val hipX = originX + bodySin * hipBack
        val hipY = originY + hipUp
        val hipZ = originZ - bodyCos * hipBack

        val dx = tipX - hipX
        val dy = tipY - hipY
        val dz = tipZ - hipZ

        // Rodrigues about axis `a = (bodyCos, 0, bodySin)`:
        //   d*cos + (a x d)*sin + a*(a . d)*(1 - cos)
        val crossX = -bodySin * dy
        val crossY = bodySin * dx - bodyCos * dz
        val crossZ = bodyCos * dy
        val dot = bodyCos * dx + bodySin * dz
        val k = dot * (1.0 - tiltCos)

        val rotX = dx * tiltCos + crossX * tiltSin + bodyCos * k
        val rotY = dy * tiltCos + crossY * tiltSin
        val rotZ = dz * tiltCos + crossZ * tiltSin + bodySin * k

        return WorldPoint(
            hipX + rotX,
            hipY + rotY - sink,
            hipZ + rotZ,
        )
    }
}
