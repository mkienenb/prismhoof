package org.gamenet.minecraft.robot.client.render

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents
import net.minecraft.client.render.RenderLayer
import net.minecraft.client.render.WorldRenderer
import org.gamenet.minecraft.robot.entity.HornedEntity

/**
 * A developer aid: the charge's horn hit box, drawn as a wireframe cube in the world so the
 * volume can be watched travelling down the horn through a full charge.
 *
 * ## Why there is no second copy of the geometry
 *
 * This overlay draws exactly [HornedEntity.hornBox], the same box `charge-impact` will damage
 * against -- both go through [HornedEntity.hornTip] and `PartPlacement.place`, which is the one
 * and only place the pivot-and-tilt trigonometry lives. A visible gap between the drawn box and
 * where a target actually takes damage is therefore a bug in the attack, never in the overlay:
 * there is nothing here to disagree with the damage, because there is one box. `HornBoxGameTest`
 * pins that -- it asserts the box this overlay draws equals the box built the way damage builds
 * it. Do not reconstruct the tip here; call `entity.hornBox(tickDelta)` and nothing else.
 *
 * ## Why it is a world render event, and lines
 *
 * The same reason [DazeStarsRenderer] and [RainbowRibbonRenderer] are: the box is world-space,
 * and a `FeatureRenderer` would hand it the model's matrix (y down, x mirrored, the rearing
 * rotation already applied). Here the only transform is the camera translation.
 *
 * The twelve edges are drawn by vanilla's own [WorldRenderer.drawBox] against
 * [RenderLayer.getLines]. That helper writes the Lines vertex format in full -- Position, Colour
 * **and Normal** -- so the "write every declared element or `BufferBuilder` throws" trap is
 * handled for us, and it emits each edge with the winding the lines shader expects, so no edge
 * culls away. The lines layer depth-*tests*, so terrain in front of the box occludes it, which
 * is what you want when checking whether the box sits on the horn rather than floating over the
 * wall behind it.
 *
 * ## Gating
 *
 * Off in shipped behaviour. It is gated behind the repo's `FORCED_FOR_TESTING_DO_NOT_COMMIT`
 * convention -- a compile-time `const` committed `false`, its exact token caught by
 * `grep -rn "FORCED" src/main/kotlin/` before any commit. Flip it to `true`, watch the box, flip
 * it back. It registers no world-render callback at all while `false`, so it costs nothing in a
 * shipped build, and it adds no item, command, keybind or tester UI.
 */
object HornBoxDebugRenderer {

    /**
     * Draws the charge horn box over every horned mob when `true`. **Never the shipped
     * behaviour**, and it is committed as `false`.
     *
     * The token is exact so `grep -rn "FORCED" src/main/kotlin/` finds it before a commit, as
     * the project's convention requires. See [org.gamenet.minecraft.robot.entity.UnicornEntity]
     * for the same gate on the target selector.
     */
    const val FORCED_FOR_TESTING_DO_NOT_COMMIT = false

    /** Box outline colour: opaque cyan, so it reads against grass, stone and sky alike. */
    private const val R = 0.0f
    private const val G = 1.0f
    private const val B = 1.0f
    private const val A = 1.0f

    /**
     * Registers the overlay only when the dev gate is on. While it is off nothing hooks the
     * world-render event, so a shipped build never pays for it and never draws it.
     */
    fun register() {
        @Suppress("KotlinConstantConditions")
        if (!FORCED_FOR_TESTING_DO_NOT_COMMIT) return
        WorldRenderEvents.AFTER_ENTITIES.register(WorldRenderEvents.AfterEntities { ctx ->
            renderAll(ctx)
        })
    }

    private fun renderAll(ctx: WorldRenderContext) {
        val world = ctx.world() ?: return
        val consumers = ctx.consumers() ?: return
        val matrices = ctx.matrixStack() ?: return
        // The box is anchored to an entity, so it wants the delta the entity renderers
        // interpolate against -- the world clock, not the real-time one.
        val tickDelta = ctx.tickCounter().getTickDelta(false)
        val camera = ctx.camera().pos

        for (entity in world.entities) {
            if (entity !is HornedEntity) continue

            // The one box. Not recomputed here -- this is the very box charge-impact damages
            // against, so the overlay cannot lie about where the horn is.
            val box = entity.hornBox(tickDelta)

            matrices.push()
            matrices.translate(-camera.x, -camera.y, -camera.z)
            // drawBox writes the full Lines format (Position, Color, Normal) and winds every
            // edge itself; we only hand it the world-space box and a colour.
            WorldRenderer.drawBox(
                matrices,
                consumers.getBuffer(RenderLayer.getLines()),
                box,
                R, G, B, A,
            )
            matrices.pop()
        }
    }
}
