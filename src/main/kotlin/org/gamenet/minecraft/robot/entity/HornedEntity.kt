package org.gamenet.minecraft.robot.entity

import net.minecraft.entity.EntityType
import net.minecraft.entity.mob.PathAwareEntity
import net.minecraft.particle.DustParticleEffect
import net.minecraft.particle.ParticleEffect
import net.minecraft.particle.ParticleTypes
import net.minecraft.util.math.MathHelper
import net.minecraft.util.math.Vec3d
import net.minecraft.world.World
import org.joml.Vector3f

/**
 * A quadruped whose horn throws sparkles.
 *
 * The horn is geometry inside a `head` ModelPart, so its tip has to be re-derived
 * here from the same pivot and rotation the model uses -- there is no way to read
 * a ModelPart's world transform from the entity. That derivation is identical for
 * every horned mob and only the measurements differ, so subclasses hand up a
 * [Horn] and inherit the trigonometry.
 */
abstract class HornedEntity(
    type: EntityType<out HornedEntity>,
    world: World,
    private val horn: Horn,
) : PathAwareEntity(type, world) {

    /**
     * Where a horn tip sits, and how it sparkles.
     *
     * Model space is 16px per block with y growing downward from 24px above the
     * feet, so a model y of -m sits (24 + m) / 16 blocks above the hooves. All
     * four distances below are in blocks, already converted.
     */
    data class Horn(
        /** Head pivot, above the hooves. */
        val neckUp: Double,
        /** Head pivot, ahead of the entity's centre along its facing. */
        val neckForward: Double,
        /** Horn tip, above the head pivot. */
        val hornUp: Double,
        /** Horn tip, ahead of the head pivot. */
        val hornForward: Double,
        /** Ticks between sparkles: minTicks, plus up to jitterTicks more. */
        val minTicks: Int,
        val jitterTicks: Int,
        /** Sparkles land in the shell between these radii of the tip. */
        val inner: Double,
        val outer: Double,
        val dustScale: Float,
    )

    /** Client-side only; counts down to the next sparkle. */
    private var sparkleCooldown = 0

    override fun tick() {
        super.tick()
        if (world.isClient) spawnHornSparkles()
    }

    /**
     * Where this entity's horn tip sits in world space.
     *
     * [tickDelta] interpolates position and rotation between the previous tick and
     * this one. Pass 1.0 on a tick boundary, where it collapses to the current
     * values; anything drawn every frame has to interpolate or it will stutter
     * against the smoothly-rendered entity it is supposed to be attached to.
     */
    fun hornTip(tickDelta: Float): Vec3d {
        val px = MathHelper.lerp(tickDelta.toDouble(), prevX, x)
        val py = MathHelper.lerp(tickDelta.toDouble(), prevY, y)
        val pz = MathHelper.lerp(tickDelta.toDouble(), prevZ, z)

        // The head pivot hangs off the body, so it swings with bodyYaw...
        val bodyRad = MathHelper.lerpAngleDegrees(tickDelta, prevBodyYaw, bodyYaw) *
            MathHelper.RADIANS_PER_DEGREE
        val baseX = px - MathHelper.sin(bodyRad) * horn.neckForward
        val baseY = py + horn.neckUp
        val baseZ = pz + MathHelper.cos(bodyRad) * horn.neckForward

        // ...but the horn hangs off the head, which look-tracking aims with
        // headYaw/pitch. Pitching down by p carries the tip forward and lowers it.
        val headRad = MathHelper.lerpAngleDegrees(tickDelta, prevHeadYaw, headYaw) *
            MathHelper.RADIANS_PER_DEGREE
        val pitchRad = MathHelper.lerpAngleDegrees(tickDelta, prevPitch, pitch) *
            MathHelper.RADIANS_PER_DEGREE
        val cosP = MathHelper.cos(pitchRad)
        val sinP = MathHelper.sin(pitchRad)
        val forward = horn.hornForward * cosP + horn.hornUp * sinP
        val up = horn.hornUp * cosP - horn.hornForward * sinP

        return Vec3d(
            baseX - MathHelper.sin(headRad) * forward,
            baseY + up,
            baseZ + MathHelper.cos(headRad) * forward,
        )
    }

    private fun spawnHornSparkles() {
        if (--sparkleCooldown > 0) return
        sparkleCooldown = horn.minTicks + random.nextInt(horn.jitterTicks)

        val tip = hornTip(1.0f)
        val offset = randomShellOffset()
        world.addParticle(
            randomSparkle(),
            tip.x + offset.x, tip.y + offset.y, tip.z + offset.z,
            drift(), random.nextDouble() * 0.02, drift(),
        )
    }

    /**
     * A random point in the shell between [Horn.inner] and [Horn.outer] of the tip.
     * The inner bound is what keeps the sparkles reading as *near* the horn rather
     * than emitted from it -- a plain cube of jitter would put a good share of them
     * at zero offset, buried inside the horn geometry.
     */
    private fun randomShellOffset(): Vec3d {
        // Normalised gaussians are uniform over the sphere; any other direction
        // sampling I could write here would bunch up at the poles or the corners.
        var dir = Vec3d(random.nextGaussian(), random.nextGaussian(), random.nextGaussian())
        if (dir.lengthSquared() < 1.0e-6) dir = Vec3d(0.0, 1.0, 0.0)
        val radius = horn.inner + random.nextDouble() * (horn.outer - horn.inner)
        return dir.normalize().multiply(radius)
    }

    private fun drift(): Double = (random.nextDouble() * 2.0 - 1.0) * 0.02

    /**
     * Mostly a saturated dust mote of a random hue -- a unicorn should throw the
     * whole rainbow, not just white. Every so often a plain END_ROD lands among
     * them as a bright glint; unlike dust it is emissive and drifts on its own.
     */
    private fun randomSparkle(): ParticleEffect {
        if (random.nextInt(5) == 0) return ParticleTypes.END_ROD

        val rgb = MathHelper.hsvToRgb(random.nextFloat(), 0.7f, 1.0f)
        val color = Vector3f(
            (rgb shr 16 and 0xFF) / 255.0f,
            (rgb shr 8 and 0xFF) / 255.0f,
            (rgb and 0xFF) / 255.0f,
        )
        return DustParticleEffect(color, horn.dustScale)
    }
}
