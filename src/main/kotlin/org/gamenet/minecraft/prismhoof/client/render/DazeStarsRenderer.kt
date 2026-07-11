package org.gamenet.minecraft.prismhoof.client.render

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents
import net.minecraft.client.render.RenderLayer
import net.minecraft.client.render.VertexConsumer
import net.minecraft.client.util.math.MatrixStack
import net.minecraft.util.Identifier
import net.minecraft.util.math.Vec3d
import org.gamenet.minecraft.prismhoof.PrismHoofMod
import org.gamenet.minecraft.prismhoof.entity.HornedEntity
import org.joml.Vector3f
import kotlin.math.cos
import kotlin.math.sin

/**
 * The cartoon daze: fat white stars orbiting over a stunned unicorn's head.
 *
 * Just the stars. There is no drawn ring -- they circle an invisible one. An earlier
 * version drew a gold halo band under them and it stole the show: three small gold stars
 * on a gold hoop fused into "a cool halo" with no stars in it. The halo was good enough
 * to keep, for something that actually wants a halo, so it was set aside whole in
 * [BillboardRingRenderer] and the daze became what it should have been -- stars, circling.
 *
 * ## Why this is geometry and not particles
 *
 * The ring of stars was tried twice before out of the horn's own sparkle stream. The
 * dazed head lolls in a circle (`Charge.lollYaw`, `Charge.lollPitch`), the horn tip is a
 * particle emitter, so thicken the stream and the tip *writes* a circle behind it. It
 * read as a smear: the motes are randomly hued, scattered through a shell around the tip,
 * a tick or two apart, and they drift.
 *
 * Nor can a particle ever *orbit*. Vanilla particles are spawned and abandoned -- the
 * spawner cannot move one afterwards -- so a star made of particles is a fresh particle
 * every tick along the path, trailing twenty ticks of stale ones: a comet, not a star.
 * There is no dial that fixes that; the shape is wrong. Drawn as quads, the stars are
 * exactly where the orbit says and exactly as bright as asked.
 *
 * ## Why it is in a world render event
 *
 * The same reason [RainbowRibbonRenderer] is. A `FeatureRenderer` runs inside the model's
 * matrix stack -- y down, x mirrored, the rearing rotation already applied -- and
 * everything here is world-space. Here the only transform is a translation by the camera.
 *
 * ## Why the stars survive being looked at from any angle
 *
 * Each star is a **billboarded** quad facing the camera, but it holds **world-up** as its
 * up axis rather than the camera's: a star that rolled with the player's head would spin
 * whenever the view tilted. Seen from directly above it is still a whole star, foreshortened.
 *
 * The orbit circle itself is horizontal in world axes -- the cartoon convention, and also
 * what keeps the stars out of the wall the unicorn just drove its horn into: the ring is
 * measured off the steady head *pivot*, not the lolling horn tip. See [HornedEntity.Daze].
 *
 * ## The layer
 *
 * `getBeaconBeam(texture, true)`. The star sprite is soft -- its glow falls to zero alpha
 * -- and every entity shader opens with `if (color.a < 0.1) discard;` against the texture
 * sample, before vertex colour is mixed in, which would slice the glow off at a hard
 * contour. The beacon-beam shader has no cutout, samples no lightmap (so the stars are
 * emissive, which a stunned unicorn in a cave needs), and depth-*tests* while writing only
 * colour -- terrain occludes the stars, they never occlude themselves. It draws backfaces,
 * so each quad is one winding; a mirror would double the opacity. See CLAUDE.md.
 */
object DazeStarsRenderer {

    /** One five-pointed star, white, all shape in alpha. `models/gen_daze_star_texture.py`. */
    private val STAR_TEXTURE: Identifier =
        Identifier.of(PrismHoofMod.MOD_ID, "textures/entity/daze_star.png")

    private val STAR_LAYER: RenderLayer = RenderLayer.getBeaconBeam(STAR_TEXTURE, true)

    /** Peak opacity of a star. Opaque: the stars are the whole effect. */
    private const val STAR_ALPHA = 1.0f

    /**
     * White.
     *
     * Cartoon daze stars are white far more often than gold; white reads against grass,
     * stone and sky alike. Gold was the first try, and on the gold ring that used to sit
     * under them the stars vanished into it -- half the reason the ring is gone. The tint
     * multiplies the sprite, which is already white, so this is really just "leave it be."
     */
    private val STAR_COLOR = Vector3f(1.0f, 1.0f, 1.0f)

    /**
     * Three stars, evenly spaced. Two read as a wobble and four as a solid crown; three is
     * what the cartoons settled on, and they had longer to think about it.
     */
    private const val STARS = 3

    /**
     * How fast a star tumbles about its own centre, relative to its progress around the
     * orbit. Slow, and irrational against [STARS] so the three never line up the same way
     * twice.
     */
    private const val STAR_TUMBLE = 0.37f

    /** Written to satisfy the vertex format; the beacon-beam shader never reads it. */
    private const val FULL_BRIGHT = 0xF000F0

    private val WORLD_UP = Vec3d(0.0, 1.0, 0.0)

    fun register() {
        WorldRenderEvents.AFTER_ENTITIES.register(WorldRenderEvents.AfterEntities { ctx ->
            renderAll(ctx)
        })
    }

    private fun renderAll(ctx: WorldRenderContext) {
        val world = ctx.world() ?: return
        val consumers = ctx.consumers() ?: return
        val matrices = ctx.matrixStack() ?: return
        // The stars are anchored to an entity, so they want the delta the entity renderers
        // interpolate against -- the world clock, not the real-time one.
        val tickDelta = ctx.tickCounter().getTickDelta(false)

        for (entity in world.entities) {
            if (entity !is HornedEntity) continue
            val amount = entity.dazeAmount(tickDelta)
            if (amount < 0.01f) continue

            val camera = ctx.camera().pos
            val centre = entity.dazeRingCentre(tickDelta)
            val radius = entity.dazeRingRadius(tickDelta)

            matrices.push()
            matrices.translate(-camera.x, -camera.y, -camera.z)
            val entry = matrices.peek()

            drawStars(
                entry, consumers.getBuffer(STAR_LAYER), centre, radius, camera, amount,
                spin = entity.dazeSpin(tickDelta),
                half = entity.dazeStarHalfSize() * amount,
            )

            matrices.pop()
        }
    }

    /** The stars: one camera-facing quad each, spaced evenly around the invisible orbit. */
    private fun drawStars(
        entry: MatrixStack.Entry,
        buffer: VertexConsumer,
        centre: Vec3d,
        radius: Double,
        camera: Vec3d,
        amount: Float,
        spin: Float,
        half: Double,
    ) {
        val alpha = STAR_ALPHA * amount

        for (k in 0 until STARS) {
            val angle = spin + k * (Math.PI * 2.0 / STARS)
            val p = onRing(centre, radius, angle)

            // Face the camera, keeping world-up as the sprite's up. `right` is the
            // horizontal perpendicular to the line of sight; `up` completes the frame and
            // tips with it, so a star seen from directly above is still a whole star.
            val toCamera = camera.subtract(p)
            if (toCamera.lengthSquared() < 1.0e-9) continue
            val view = toCamera.normalize()
            var right = view.crossProduct(WORLD_UP)
            // Degenerate looking straight down the world's up axis. Any perpendicular does.
            right = if (right.lengthSquared() < 1.0e-9) Vec3d(1.0, 0.0, 0.0) else right.normalize()
            val up = right.crossProduct(view).normalize()

            // Tumble the sprite in its own plane, so the stars are not three copies of one
            // frozen decal sliding around a circle.
            val roll = spin * STAR_TUMBLE
            val cr = cos(roll.toDouble())
            val sr = sin(roll.toDouble())
            val rx = right.multiply(cr).add(up.multiply(sr)).multiply(half)
            val uy = up.multiply(cr).subtract(right.multiply(sr)).multiply(half)

            // Wound counter-clockwise as seen from the camera, so the front face points at
            // the viewer. `getBeaconBeam` *culls* back faces -- despite drawing a beam that
            // looks two-sided, and despite the note this file once carried -- so a
            // clockwise quad vanishes entirely. A billboard only ever shows one face, so one
            // correctly-wound winding is right; a mirror would just be a culled back face.
            //
            // v is flipped against the sprite's rows: the texture's origin is top-left and
            // `uy` points up. The star has one point up and two down, so this is visible.
            vertex(entry, buffer, p.add(rx).add(uy), STAR_COLOR, alpha, 1.0f, 0.0f)
            vertex(entry, buffer, p.add(rx).subtract(uy), STAR_COLOR, alpha, 1.0f, 1.0f)
            vertex(entry, buffer, p.subtract(rx).subtract(uy), STAR_COLOR, alpha, 0.0f, 1.0f)
            vertex(entry, buffer, p.subtract(rx).add(uy), STAR_COLOR, alpha, 0.0f, 0.0f)
        }
    }

    private fun onRing(centre: Vec3d, radius: Double, angle: Double): Vec3d =
        Vec3d(centre.x + cos(angle) * radius, centre.y, centre.z + sin(angle) * radius)

    /**
     * One corner.
     *
     * Light (UV2) and normal are written because the beacon-beam *vertex format* declares
     * them and `BufferBuilder` throws on any declared element that is skipped. Its *shader*
     * reads neither -- it takes Position, Color and UV0 only, and has no lightmap sampler
     * at all, which is what makes this layer emissive. Do not conclude from the `.vsh` that
     * these two lines are dead. Overlay (UV1) really is absent from the format, so it must
     * not be written.
     */
    private fun vertex(
        entry: MatrixStack.Entry,
        buffer: VertexConsumer,
        pos: Vec3d,
        color: Vector3f,
        alpha: Float,
        u: Float,
        v: Float,
    ) {
        buffer.vertex(entry.positionMatrix, pos.x.toFloat(), pos.y.toFloat(), pos.z.toFloat())
            .color(color.x, color.y, color.z, alpha)
            .texture(u, v)
            .light(FULL_BRIGHT)
            .normal(entry, 0.0f, 1.0f, 0.0f)
    }
}
