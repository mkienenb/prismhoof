package org.gamenet.minecraft.prismhoof.entity

import net.minecraft.util.math.MathHelper
import net.minecraft.util.math.Vec3d
import org.joml.Vector3f

/**
 * The curve a rainbow follows between two horn tips, and the colour along it.
 *
 * One source of geometry for all three styles: the motes sample points off it, the
 * ribbon strips quads along it, and "both" does each. If the two disagreed by even
 * a little the combined style would show the motes swimming beside the ribbon
 * rather than through it.
 *
 * Pure maths -- no client classes -- so the particle code in [HornedEntity] and the
 * feature renderer can share it without the common source set reaching into client.
 */
object RainbowArc {

    /** Peak height above the chord, as a fraction of the distance between the tips. */
    const val RISE_RATIO = 0.32

    /** Red through violet. Stopping short of 1.0 keeps the far end off red again. */
    const val HUE_SPAN = 0.78f

    /**
     * A point on the arc, [t] running 0 at [a] to 1 at [b].
     *
     * It bows upward. A rainbow is not a hanging rope: the parabola `4t(1-t)` peaks
     * at 1 halfway along and vanishes at both ends, so the curve leaves each horn
     * tip exactly and rises to [RISE_RATIO] of the span at its crown.
     */
    fun point(a: Vec3d, b: Vec3d, t: Double): Vec3d {
        val rise = a.distanceTo(b) * RISE_RATIO * 4.0 * t * (1.0 - t)
        return Vec3d(
            MathHelper.lerp(t, a.x, b.x),
            MathHelper.lerp(t, a.y, b.y) + rise,
            MathHelper.lerp(t, a.z, b.z),
        )
    }

    /** The colour at [t] along the arc: red at one horn, violet at the other. */
    fun color(t: Double): Vector3f {
        val rgb = MathHelper.hsvToRgb(t.toFloat() * HUE_SPAN, 0.9f, 1.0f)
        return Vector3f(
            (rgb shr 16 and 0xFF) / 255.0f,
            (rgb shr 8 and 0xFF) / 255.0f,
            (rgb and 0xFF) / 255.0f,
        )
    }
}
