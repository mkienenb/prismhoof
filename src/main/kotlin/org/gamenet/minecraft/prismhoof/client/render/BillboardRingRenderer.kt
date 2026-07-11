package org.gamenet.minecraft.prismhoof.client.render

import net.minecraft.client.render.RenderLayer
import net.minecraft.client.render.VertexConsumer
import net.minecraft.client.util.math.MatrixStack
import net.minecraft.util.Identifier
import net.minecraft.util.math.Vec3d
import org.gamenet.minecraft.prismhoof.PrismHoofMod
import org.joml.Vector3f
import kotlin.math.cos
import kotlin.math.sin

/**
 * A glowing horizontal ring -- a halo -- billboarded to hold its width from any angle.
 *
 * ## Parked, on purpose
 *
 * **Nothing calls this.** It is kept whole and ready, not deleted. It began life as the
 * ring under the daze stars, where a gold hoop over the head turned out to read as "a
 * cool halo" rather than as a dazed star ring -- so the daze kept the orbiting stars
 * ([DazeStarsRenderer]) and this, the halo, was set aside for a feature that actually
 * wants a halo: an aura on a tamed unicorn, a marker on a charmed mob, a ground ring on
 * a spawn point. Wire it up by calling [draw] from a `WorldRenderEvents.AFTER_ENTITIES`
 * handler the way `DazeStarsRenderer.register` does, feeding it a world-space centre and
 * a radius.
 *
 * It is deliberately self-contained -- its own layer, texture, and vertex helper -- so a
 * future caller can lift it without also dragging in the daze machinery. The small
 * overlap with `DazeStarsRenderer` is the price of that independence.
 *
 * ## How it holds up from any angle
 *
 * A flat horizontal ring seen from eye height is nearly edge-on, and an edge-on ribbon
 * is a pixel of nothing. So the band is **billboarded**: each segment is widened along
 * the direction perpendicular to both the ring and the line of sight. What you see is
 * the ring's silhouette -- an ellipse from above, a flat bar from the side -- of
 * constant apparent thickness either way. The loop wraps closed, so the band is solid
 * all the way round rather than stopping a segment short.
 *
 * ## The layer
 *
 * `getBeaconBeam(texture, true)`: no alpha cutout (so the band's soft halo survives to
 * zero, where every entity shader's `if (color.a < 0.1) discard;` would slice it at a
 * hard contour), no lightmap sampler (so it is emissive without asking), and it
 * depth-*tests* while writing only colour -- terrain occludes it, it never occludes
 * itself. It draws backfaces, so the band is emitted with one winding; a mirror would
 * blend over itself and double the opacity. See CLAUDE.md.
 */
object BillboardRingRenderer {

    /** The band's glow profile runs down v. Shared with the rainbow; it is not a rainbow. */
    private val TEXTURE: Identifier =
        Identifier.of(PrismHoofMod.MOD_ID, "textures/entity/rainbow.png")

    val LAYER: RenderLayer = RenderLayer.getBeaconBeam(TEXTURE, true)

    /** Warm gold, the halo's original hue. A caller may pass any colour to [draw]. */
    val GOLD = Vector3f(1.0f, 0.86f, 0.42f)

    /** Enough that the ring's silhouette is a circle and not a polygon. */
    private const val SEGMENTS = 36

    /**
     * Half the band's width, in blocks.
     *
     * Reads thinner than it measures: most of the outer half is the texture's halo, which
     * is nearly transparent, and the lit core is roughly a third of this.
     */
    private const val HALF_WIDTH = 0.055

    /** Written to satisfy the vertex format; the beacon-beam shader never reads it. */
    private const val FULL_BRIGHT = 0xF000F0

    /**
     * Draw one closed halo ring, centred at [centre], of [radius], in [color] at [alpha].
     *
     * The caller owns the matrix: push, translate by `-camera`, and hand in that entry,
     * exactly as `DazeStarsRenderer.renderAll` does. [camera] is the world-space eye, used
     * to face the band; [buffer] must be `consumers.getBuffer(`[LAYER]`)`.
     */
    fun draw(
        entry: MatrixStack.Entry,
        buffer: VertexConsumer,
        centre: Vec3d,
        radius: Double,
        camera: Vec3d,
        color: Vector3f,
        alpha: Float,
    ) {
        for (i in 0 until SEGMENTS) {
            val p0 = onRing(centre, radius, angleAt(i))
            val p1 = onRing(centre, radius, angleAt(i + 1))

            val tangent = p1.subtract(p0)
            val s0 = sideways(tangent, p0.subtract(camera))
            val s1 = sideways(tangent, p1.subtract(camera))

            // v runs across the band, because the glow profile runs down the texture's
            // height. u does nothing; pin it mid-texel. See gen_rainbow_texture.py.
            vertex(entry, buffer, p0.add(s0), color, alpha, 0.0f)
            vertex(entry, buffer, p0.subtract(s0), color, alpha, 1.0f)
            vertex(entry, buffer, p1.subtract(s1), color, alpha, 1.0f)
            vertex(entry, buffer, p1.add(s1), color, alpha, 0.0f)
        }
    }

    private fun angleAt(i: Int): Double = i.toDouble() / SEGMENTS * Math.PI * 2.0

    private fun onRing(centre: Vec3d, radius: Double, angle: Double): Vec3d =
        Vec3d(centre.x + cos(angle) * radius, centre.y, centre.z + sin(angle) * radius)

    /** Perpendicular to both the ring and the line of sight, [HALF_WIDTH] blocks long. */
    private fun sideways(tangent: Vec3d, toViewer: Vec3d): Vec3d {
        val cross = tangent.crossProduct(toViewer)
        // Degenerate when sighting straight down the band's tangent: it is edge-on there
        // and a pixel wide whichever perpendicular is picked.
        if (cross.lengthSquared() < 1.0e-9) return Vec3d(0.0, HALF_WIDTH, 0.0)
        return cross.normalize().multiply(HALF_WIDTH)
    }

    /**
     * One corner.
     *
     * Light (UV2) and normal are written because the beacon-beam *vertex format* declares
     * them and `BufferBuilder` throws on any declared element that is skipped. Its *shader*
     * reads neither. Do not conclude from the `.vsh` that these two lines are dead. Overlay
     * (UV1) really is absent from the format, so it must not be written.
     */
    private fun vertex(
        entry: MatrixStack.Entry,
        buffer: VertexConsumer,
        pos: Vec3d,
        color: Vector3f,
        alpha: Float,
        v: Float,
    ) {
        buffer.vertex(entry.positionMatrix, pos.x.toFloat(), pos.y.toFloat(), pos.z.toFloat())
            .color(color.x, color.y, color.z, alpha)
            .texture(0.5f, v)
            .light(FULL_BRIGHT)
            .normal(entry, 0.0f, 1.0f, 0.0f)
    }
}
