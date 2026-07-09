package org.gamenet.minecraft.robot.client.render

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents
import net.minecraft.client.render.OverlayTexture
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

    /** Emissive: a rainbow should not be dimmed by the cave it is standing in. */
    private val LAYER: RenderLayer = RenderLayer.getEntityTranslucentEmissive(TEXTURE)

    /** Enough to keep the crown of the arc from reading as a chain of flat facets. */
    private const val SEGMENTS = 48

    /** Half the band's width, in blocks, at full strength. */
    private const val HALF_WIDTH = 0.35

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

            // Turn the band to face the camera: the offset that widens it is
            // perpendicular both to the arc and to the line of sight.
            val tangent = p1.subtract(p0)
            val half = HALF_WIDTH * intensity
            val s0 = sideways(tangent, p0.subtract(camera), half)
            val s1 = sideways(tangent, p1.subtract(camera), half)

            val c0 = RainbowArc.color(t0)
            val c1 = RainbowArc.color(t1)
            val alpha = intensity

            // Both windings. Which face points at the camera depends on the sign of
            // the cross product above, which flips as the viewer walks around the
            // arc; the layer culls backfaces, so a single winding would make the
            // ribbon vanish from one side.
            quad(entry, buffer, p0, s0, p1, s1, c0, c1, alpha, flip = false)
            quad(entry, buffer, p0, s0, p1, s1, c0, c1, alpha, flip = true)
        }

        matrices.pop()
    }

    /** Perpendicular to both the arc and the line of sight, [half] blocks long. */
    private fun sideways(tangent: Vec3d, toViewer: Vec3d, half: Double): Vec3d {
        val cross = tangent.crossProduct(toViewer)
        // Degenerate when looking straight down the arc's tangent. Any perpendicular
        // will do there: the band is edge-on and a pixel wide either way.
        if (cross.lengthSquared() < 1.0e-9) return Vec3d(0.0, half, 0.0)
        return cross.normalize().multiply(half)
    }

    private fun quad(
        entry: MatrixStack.Entry,
        buffer: VertexConsumer,
        p0: Vec3d, s0: Vec3d,
        p1: Vec3d, s1: Vec3d,
        c0: org.joml.Vector3f, c1: org.joml.Vector3f,
        alpha: Float,
        flip: Boolean,
    ) {
        val corners = listOf(
            Triple(p0.add(s0), c0, 0.0f),
            Triple(p0.subtract(s0), c0, 1.0f),
            Triple(p1.subtract(s1), c1, 1.0f),
            Triple(p1.add(s1), c1, 0.0f),
        )
        val order = if (flip) corners.reversed() else corners
        // u runs across the band, v along it. The texture is a plain alpha falloff,
        // so v is irrelevant -- only the across-band coordinate does any work.
        for ((pos, color, u) in order) {
            buffer.vertex(entry.positionMatrix, pos.x.toFloat(), pos.y.toFloat(), pos.z.toFloat())
                .color(color.x, color.y, color.z, alpha)
                .texture(u, 0.5f)
                .overlay(OverlayTexture.DEFAULT_UV)
                .light(FULL_BRIGHT)
                .normal(entry, 0.0f, 1.0f, 0.0f)
        }
    }
}
