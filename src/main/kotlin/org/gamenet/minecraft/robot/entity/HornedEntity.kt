package org.gamenet.minecraft.robot.entity

import net.minecraft.entity.EntityType
import net.minecraft.entity.data.DataTracker
import net.minecraft.entity.data.TrackedData
import net.minecraft.entity.data.TrackedDataHandlerRegistry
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

    /** Server-side only; ticks left before this entity may pair again. */
    internal var pairCooldown = 0

    /**
     * The partner's entity id while a rainbow is running, or -1.
     *
     * All three of these are tracked rather than plain fields because the client
     * needs every one of them: the partner to find the arc's far anchor, the style
     * to know what to draw, and the countdown to fade the arc in and out. The
     * server owns them; nothing writes them client-side.
     */
    internal var partnerId: Int
        get() = dataTracker.get(PARTNER_ID)
        set(value) = dataTracker.set(PARTNER_ID, value)

    /** Which of the three arc styles this activation drew. See RainbowPairing. */
    internal var rainbowStyle: Int
        get() = dataTracker.get(RAINBOW_STYLE)
        set(value) = dataTracker.set(RAINBOW_STYLE, value)

    /** Ticks left in the pose, counting down from RainbowPairing.DURATION_TICKS. */
    internal var poseTicks: Int
        get() = dataTracker.get(POSE_TICKS)
        set(value) = dataTracker.set(POSE_TICKS, value)

    val isPosing: Boolean get() = poseTicks > 0

    /** The other end of the arc, on whichever side is asking. Null once it unloads. */
    fun partner(): HornedEntity? {
        val id = partnerId
        if (id < 0) return null
        return world.getEntityById(id) as? HornedEntity
    }

    override fun initDataTracker(builder: DataTracker.Builder) {
        super.initDataTracker(builder)
        builder.add(PARTNER_ID, -1)
        builder.add(RAINBOW_STYLE, 0)
        builder.add(POSE_TICKS, 0)
    }

    override fun tick() {
        super.tick()
        if (world.isClient) {
            spawnHornSparkles()
            spawnRainbowMotes()
        } else {
            RainbowPairing.serverTick(this)
        }
    }

    /**
     * Styles 0 and 2: dust motes scattered along the arc to the partner's horn.
     *
     * Only the lower-id end of the pair spawns them. Both entities know about the
     * pair and both tick, so letting each spawn would double the density -- which
     * would make the motes in style 2 read differently from style 0 for a reason
     * that has nothing to do with the style.
     *
     * Density scales with the span. A fixed count would leave a 24-block arc looking
     * like a dotted line and an 8-block one like a solid bar.
     */
    private fun spawnRainbowMotes() {
        if (!isPosing || rainbowStyle == RainbowPairing.STYLE_RIBBON) return
        val partner = partner() ?: return
        if (id > partner.id) return

        // Fade the motes in with the rear, so the arc grows as the horns rise.
        val intensity = rearAmount(1.0f)
        if (intensity < 0.05f) return

        val a = hornTip(1.0f)
        val b = partner.hornTip(1.0f)
        val count = MathHelper.ceil(a.distanceTo(b) / BLOCKS_PER_MOTE * intensity)

        repeat(count) {
            val t = random.nextDouble()
            val p = RainbowArc.point(a, b, t)
            val jitter = MOTE_JITTER
            world.addParticle(
                DustParticleEffect(RainbowArc.color(t), MOTE_SCALE),
                p.x + (random.nextDouble() * 2.0 - 1.0) * jitter,
                p.y + (random.nextDouble() * 2.0 - 1.0) * jitter,
                p.z + (random.nextDouble() * 2.0 - 1.0) * jitter,
                0.0, 0.0, 0.0,
            )
        }
    }

    /**
     * How far into the rear this entity is, 0 to 1, eased at both ends.
     *
     * Read by the renderer to swing the model, by the generated `setAngles` to tuck
     * the front legs, and by [hornTip] to carry the horn along with them. Those three
     * must agree or the arc will anchor somewhere the horn is not.
     */
    fun rearAmount(tickDelta: Float): Float {
        val remaining = poseTicks - tickDelta
        if (remaining <= 0.0f) return 0.0f
        val elapsed = RainbowPairing.DURATION_TICKS - remaining
        val ramp = MathHelper.clamp(
            minOf(elapsed, remaining) / REAR_RAMP_TICKS, 0.0f, 1.0f,
        )
        // Smoothstep: rearing up and settling back down both want to start and end
        // at zero velocity, or the unicorn snaps into the pose.
        return ramp * ramp * (3.0f - 2.0f * ramp)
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

        val tip = Vec3d(
            baseX - MathHelper.sin(headRad) * forward,
            baseY + up,
            baseZ + MathHelper.cos(headRad) * forward,
        )

        // Rearing rotates the whole model about the feet, and carries the horn with
        // it -- a 40 degree rear moves an adult's tip by most of a block. The
        // renderer does this with a matrix it never shares, so redo it here.
        val rear = rearAmount(tickDelta)
        if (rear == 0.0f) return tip
        return rearRotate(tip, Vec3d(px, py, pz), bodyRad, rear * REAR_MAX_RADIANS)
    }

    /**
     * Swing [point] up and back about the entity's lateral axis, as a rear does.
     *
     * The pivot is the entity's position, which sits at its feet -- a real rear
     * turns about the hind hooves. The axis is the body's lateral, so this rotates
     * in the plane the unicorn is facing along and not in some world-aligned one.
     *
     * The sign is the trap. Here the lateral axis is `(cos yaw, 0, sin yaw)`, whose
     * cross product with the forward vector points *down*, so a positive rotation
     * about it drops the nose. Negate to rear. The renderer's matrix runs in a frame
     * where local +Z is backward and the equivalent rotation is positive. Two
     * frames, two signs, one pose; get either wrong and the horn sparkles detach
     * from the horn, which is what makes them a usable tell-tale.
     */
    private fun rearRotate(point: Vec3d, pivot: Vec3d, bodyRad: Float, angle: Float): Vec3d {
        val axis = Vec3d(MathHelper.cos(bodyRad).toDouble(), 0.0, MathHelper.sin(bodyRad).toDouble())
        val d = point.subtract(pivot)
        val cos = MathHelper.cos(-angle).toDouble()
        val sin = MathHelper.sin(-angle).toDouble()
        // Rodrigues: d cos + (axis x d) sin + axis (axis . d)(1 - cos).
        val rotated = d.multiply(cos)
            .add(axis.crossProduct(d).multiply(sin))
            .add(axis.multiply(axis.dotProduct(d) * (1.0 - cos)))
        return pivot.add(rotated)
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

    companion object {
        /**
         * How far back a rearing unicorn leans, and how long it takes to get there.
         *
         * The generated models carry this angle again as a radian constant, because
         * `setAngles` tucks the front legs against it and `const val` cannot compute.
         * Change it here and in `models/gen_*_model.py`, or the legs will tuck for a
         * rear the body is no longer doing. Nothing links them.
         */
        const val REAR_MAX_DEGREES = 40.0f
        const val REAR_MAX_RADIANS = 0.6981317f
        const val REAR_RAMP_TICKS = 20.0f

        /** One mote per this many blocks of arc, per tick. Tuned by eye. */
        private const val BLOCKS_PER_MOTE = 4.0
        private const val MOTE_JITTER = 0.12
        private const val MOTE_SCALE = 1.1f

        // Registered against HornedEntity, not the concrete subclasses: the tracker
        // walks the class hierarchy, so one registration serves every horned mob and
        // a mixed adult/foal pair reads the same ids on both ends.
        private val PARTNER_ID: TrackedData<Int> =
            DataTracker.registerData(HornedEntity::class.java, TrackedDataHandlerRegistry.INTEGER)
        private val RAINBOW_STYLE: TrackedData<Int> =
            DataTracker.registerData(HornedEntity::class.java, TrackedDataHandlerRegistry.INTEGER)
        private val POSE_TICKS: TrackedData<Int> =
            DataTracker.registerData(HornedEntity::class.java, TrackedDataHandlerRegistry.INTEGER)
    }
}
