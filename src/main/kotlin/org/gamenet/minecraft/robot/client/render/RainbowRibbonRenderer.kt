package org.gamenet.minecraft.robot.client.render

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents
import net.minecraft.client.render.RenderLayer
import net.minecraft.client.render.VertexConsumer
import net.minecraft.client.util.math.MatrixStack
import net.minecraft.util.Identifier
import net.minecraft.util.math.Vec3d
import org.gamenet.minecraft.robot.RobotMod
import org.gamenet.minecraft.robot.entity.HornedEntity
import org.gamenet.minecraft.robot.entity.RainbowArc
import org.gamenet.minecraft.robot.entity.RainbowPairing

/**
 * Styles 1 and 2: a solid rainbow ribbon strung between two horn tips.
 *
 * Drawn from a world render event rather than as a FeatureRenderer hung off the
 * unicorn. A feature renderer runs inside the model's matrix stack -- y pointing
 * down, x mirrored, the rearing rotation already applied -- so world-space arc
 * points would have to be dragged back through all of that first. Here the only
 * transform is a translation by the camera position.
 */
object RainbowRibbonRenderer {

    private val TEXTURE: Identifier =
        Identifier.of(RobotMod.MOD_ID, "textures/entity/rainbow.png")

    /**
     * The beacon-beam layer, which is what a rainbow actually is: light, not a surface.
     *
     * Not `getEntityTranslucentEmissive`. That layer's shader opens with
     *
     *     vec4 color = texture(Sampler0, texCoord0);
     *     if (color.a < 0.1) discard;
     *
     * -- an alpha cutout against the *texture* sample, before vertex colour is mixed
     * in. Every texel of the glow's halo below 0.1 is thrown away, so the band ends on
     * a hard contour partway through its own falloff. No amount of shaping the texture
     * escapes it; the cutout always lands at the same alpha.
     *
     * `rendertype_beacon_beam` has no discard, so the halo fades the whole way to zero.
     * It carries no lightmap sampler either, which makes it emissive for free -- a
     * rainbow should not be dimmed by the cave it is standing in.
     *
     * `transparent = true` selects translucent blending with a colour-only write mask:
     * it depth-*tests*, so unicorns and terrain occlude the arc, but it does not write
     * depth and so never occludes itself.
     */
    private val LAYER: RenderLayer = RenderLayer.getBeaconBeam(TEXTURE, true)

    /** Enough to keep the crown of the arc from reading as a chain of flat facets. */
    private const val SEGMENTS = 48

    /**
     * Half the band's width, in blocks, at full strength.
     *
     * Wider than the band looks: most of the outer half is the texture's halo,
     * which is nearly transparent. The lit core is roughly a third of this.
     */
    private const val HALF_WIDTH = 0.5

    /** Peak opacity, down the core at the crown. You see the sky through a rainbow. */
    private const val MAX_ALPHA = 0.6f

    /** Fraction of the arc, at each end, spent fading up from nothing. */
    private const val TAPER = 0.22

    /** How far the band pulls in at the horn tips, as a fraction of [HALF_WIDTH]. */
    private const val TIP_WIDTH = 0.4

    /** Written to satisfy the vertex format; the beacon-beam shader never reads it. */
    private const val FULL_BRIGHT = 0xF000F0

    fun register() {
        WorldRenderEvents.AFTER_ENTITIES.register(WorldRenderEvents.AfterEntities { ctx ->
            renderAll(ctx)
        })
    }

    private fun renderAll(ctx: WorldRenderContext) {
        val world = ctx.world() ?: return
        val consumers = ctx.consumers() ?: return
        val matrices = ctx.matrixStack() ?: return
        // The arc is anchored to entities, so it wants the same delta the entity
        // renderers interpolate against -- the world clock, not the real-time one.
        val tickDelta = ctx.tickCounter().getTickDelta(false)

        for (entity in world.entities) {
            if (entity !is HornedEntity || !entity.isPosing) continue
            if (entity.rainbowStyle == RainbowPairing.STYLE_MOTES) continue

            val partner = entity.partner() ?: continue
            // Both ends of the pair know about it and both would draw. One ribbon,
            // drawn twice, is doubled alpha and a quad strip z-fighting with itself.
            if (entity.id > partner.id) continue

            draw(ctx, matrices, consumers.getBuffer(LAYER), entity, partner, tickDelta)
        }
    }

    private fun draw(
        ctx: WorldRenderContext,
        matrices: MatrixStack,
        buffer: VertexConsumer,
        a: HornedEntity,
        b: HornedEntity,
        tickDelta: Float,
    ) {
        val intensity = a.rearAmount(tickDelta)
        if (intensity < 0.01f) return

        val tipA = a.hornTip(tickDelta)
        val tipB = b.hornTip(tickDelta)
        val camera = ctx.camera().pos

        matrices.push()
        matrices.translate(-camera.x, -camera.y, -camera.z)
        val entry = matrices.peek()

        for (i in 0 until SEGMENTS) {
            val t0 = i.toDouble() / SEGMENTS
            val t1 = (i + 1).toDouble() / SEGMENTS
            val p0 = RainbowArc.point(tipA, tipB, t0)
            val p1 = RainbowArc.point(tipA, tipB, t1)

            val e0 = envelope(t0)
            val e1 = envelope(t1)

            // Turn the band to face the camera: the offset that widens it is
            // perpendicular both to the arc and to the line of sight. The band also
            // narrows toward each tip, so it tapers to a wisp instead of stopping on
            // the two square corners of a full-width quad.
            val tangent = p1.subtract(p0)
            val s0 = sideways(tangent, p0.subtract(camera), halfWidth(intensity, e0))
            val s1 = sideways(tangent, p1.subtract(camera), halfWidth(intensity, e1))

            val c0 = RainbowArc.color(t0)
            val c1 = RainbowArc.color(t1)
            val a0 = MAX_ALPHA * intensity * e0.toFloat()
            val a1 = MAX_ALPHA * intensity * e1.toFloat()

            // One winding. The beacon-beam layer draws backfaces, so the strip is
            // already visible from either side; emitting the mirrored quad as well
            // would blend the band over itself and double its opacity.
            quad(entry, buffer, p0, s0, p1, s1, c0, c1, a0, a1)
        }

        matrices.pop()
    }

    /**
     * How present the rainbow is at [t] along the arc: 0 at each horn tip, 1 across
     * the middle.
     *
     * Smoothstep rather than a linear ramp -- it arrives at both zero value *and*
     * zero slope, so the arc dissolves into the tip rather than fading at a constant
     * rate and then stopping, which the eye reads as an edge just as readily as an
     * opaque one.
     */
    private fun envelope(t: Double): Double {
        val e = minOf(t, 1.0 - t) / TAPER
        if (e >= 1.0) return 1.0
        return e * e * (3.0 - 2.0 * e)
    }

    /**
     * Half-width at a point whose [envelope] is [e].
     *
     * Never reaches zero: a band pinched to a true point would come to a sharp
     * corner at the tip, which is the thing being fixed. It thins to [TIP_WIDTH] and
     * lets alpha carry the rest of the way out.
     */
    private fun halfWidth(intensity: Float, e: Double): Double =
        HALF_WIDTH * intensity * (TIP_WIDTH + (1.0 - TIP_WIDTH) * e)

    /** Perpendicular to both the arc and the line of sight, [half] blocks long. */
    private fun sideways(tangent: Vec3d, toViewer: Vec3d, half: Double): Vec3d {
        val cross = tangent.crossProduct(toViewer)
        // Degenerate when looking straight down the arc's tangent. Any perpendicular
        // will do there: the band is edge-on and a pixel wide either way.
        if (cross.lengthSquared() < 1.0e-9) return Vec3d(0.0, half, 0.0)
        return cross.normalize().multiply(half)
    }

    /** One corner of a strip quad: where it is, its hue, its alpha, its across-band v. */
    private class Corner(
        val pos: Vec3d,
        val color: org.joml.Vector3f,
        val alpha: Float,
        val v: Float,
    )

    private fun quad(
        entry: MatrixStack.Entry,
        buffer: VertexConsumer,
        p0: Vec3d, s0: Vec3d,
        p1: Vec3d, s1: Vec3d,
        c0: org.joml.Vector3f, c1: org.joml.Vector3f,
        a0: Float, a1: Float,
    ) {
        val corners = listOf(
            Corner(p0.add(s0), c0, a0, 0.0f),
            Corner(p0.subtract(s0), c0, a0, 1.0f),
            Corner(p1.subtract(s1), c1, a1, 1.0f),
            Corner(p1.add(s1), c1, a1, 0.0f),
        )
        // The across-band coordinate is v, not u: the glow profile runs down the
        // texture's height. The old code sampled it as u, swept across eight identical
        // columns at the opaque middle row -- so the falloff was never read at all, and
        // the band came out flat-topped with hard sides. u does nothing here; pin it
        // mid-texel.
        //
        // Light (UV2) and normal are written because the beacon-beam *vertex format*
        // declares them, and BufferBuilder throws if any declared element is missing.
        // Its *shader* reads neither -- it takes only Position, Color and UV0, and has
        // no lightmap sampler at all, which is what makes this layer emissive. Do not
        // conclude from the .vsh that these lines are dead. Overlay (UV1) really is
        // absent from the format, so it must not be written.
        for (c in corners) {
            buffer.vertex(entry.positionMatrix, c.pos.x.toFloat(), c.pos.y.toFloat(), c.pos.z.toFloat())
                .color(c.color.x, c.color.y, c.color.z, c.alpha)
                .texture(0.5f, c.v)
                .light(FULL_BRIGHT)
                .normal(entry, 0.0f, 1.0f, 0.0f)
        }
    }
}
