package org.gamenet.minecraft.robot.entity

import net.minecraft.entity.EntityType
import net.minecraft.entity.ai.goal.LookAroundGoal
import net.minecraft.entity.ai.goal.LookAtEntityGoal
import net.minecraft.entity.ai.goal.SwimGoal
import net.minecraft.entity.ai.goal.WanderAroundFarGoal
import net.minecraft.entity.attribute.DefaultAttributeContainer
import net.minecraft.entity.attribute.EntityAttributes
import net.minecraft.entity.mob.MobEntity
import net.minecraft.entity.mob.PathAwareEntity
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.particle.DustParticleEffect
import net.minecraft.particle.ParticleEffect
import net.minecraft.particle.ParticleTypes
import net.minecraft.util.math.MathHelper
import net.minecraft.util.math.Vec3d
import net.minecraft.world.World
import org.joml.Vector3f

class UnicornEntity(type: EntityType<out UnicornEntity>, world: World) :
    PathAwareEntity(type, world) {

    /** Client-side only; counts down to the next sparkle. */
    private var sparkleCooldown = 0

    override fun initGoals() {
        goalSelector.add(0, SwimGoal(this))
        // Wanders faster than the bipeds do -- the trot in UnicornModel.setAngles
        // is scaled by limbDistance, so a slow amble barely animates.
        goalSelector.add(1, WanderAroundFarGoal(this, 1.2))
        goalSelector.add(2, LookAtEntityGoal(this, PlayerEntity::class.java, 10.0f))
        goalSelector.add(3, LookAroundGoal(this))
    }

    override fun tick() {
        super.tick()
        if (world.isClient) spawnHornSparkles()
    }

    /**
     * A sparkle every half second or so, in the air around the horn tip. The horn
     * is geometry inside UnicornModel's `head` part, so the tip has to be re-derived
     * here from the same pivot and rotation the model uses -- there is no way to
     * read a ModelPart's world transform from the entity.
     */
    private fun spawnHornSparkles() {
        if (--sparkleCooldown > 0) return
        sparkleCooldown = SPARKLE_MIN_TICKS + random.nextInt(SPARKLE_JITTER_TICKS)

        // The head pivot hangs off the body, so it swings with bodyYaw...
        val bodyRad = bodyYaw * MathHelper.RADIANS_PER_DEGREE
        val baseX = x - MathHelper.sin(bodyRad) * NECK_FORWARD
        val baseY = y + NECK_UP
        val baseZ = z + MathHelper.cos(bodyRad) * NECK_FORWARD

        // ...but the horn hangs off the head, which look-tracking aims with
        // headYaw/pitch. Pitching down by p carries the tip forward and lowers it.
        val headRad = headYaw * MathHelper.RADIANS_PER_DEGREE
        val pitchRad = pitch * MathHelper.RADIANS_PER_DEGREE
        val cosP = MathHelper.cos(pitchRad)
        val sinP = MathHelper.sin(pitchRad)
        val forward = HORN_FORWARD * cosP + HORN_UP * sinP
        val up = HORN_UP * cosP - HORN_FORWARD * sinP

        val tipX = baseX - MathHelper.sin(headRad) * forward
        val tipY = baseY + up
        val tipZ = baseZ + MathHelper.cos(headRad) * forward

        val offset = randomShellOffset()
        world.addParticle(
            randomSparkle(),
            tipX + offset.x, tipY + offset.y, tipZ + offset.z,
            drift(), random.nextDouble() * 0.02, drift(),
        )
    }

    /**
     * A random point in the shell between SPARKLE_INNER and SPARKLE_OUTER of the
     * tip. The inner bound is what keeps the sparkles reading as *near* the horn
     * rather than emitted from it -- a plain cube of jitter would put a good share
     * of them at zero offset, buried inside the horn geometry.
     */
    private fun randomShellOffset(): Vec3d {
        // Normalised gaussians are uniform over the sphere; any other direction
        // sampling I could write here would bunch up at the poles or the corners.
        var dir = Vec3d(random.nextGaussian(), random.nextGaussian(), random.nextGaussian())
        if (dir.lengthSquared() < 1.0e-6) dir = Vec3d(0.0, 1.0, 0.0)
        val radius = SPARKLE_INNER + random.nextDouble() * (SPARKLE_OUTER - SPARKLE_INNER)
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
        return DustParticleEffect(color, DUST_SCALE)
    }

    companion object {
        // Model space is 16px per block with y growing downward from 24px up, so a
        // model y of -m sits (24 + m) / 16 blocks above the hooves. head's pivot is
        // (0, 3, -8); the horn_tip cuboid centres on (0, -16, -11.5) from there.
        const val NECK_UP = 1.3125          // (24 - 3) / 16
        const val NECK_FORWARD = 0.5        // 8 / 16, along the facing
        const val HORN_UP = 1.0             // 16 / 16, above the head pivot
        const val HORN_FORWARD = 0.71875    // 11.5 / 16, ahead of the head pivot

        // One sparkle every 0.4s to 0.75s, so the horn twinkles rather than smokes.
        const val SPARKLE_MIN_TICKS = 8
        const val SPARKLE_JITTER_TICKS = 8
        // Sparkles hang in a shell around the tip, never on it. Blocks are metres,
        // so this is roughly 4 to 9 inches out.
        const val SPARKLE_INNER = 0.10
        const val SPARKLE_OUTER = 0.24
        const val DUST_SCALE = 0.8f

        fun createUnicornAttributes(): DefaultAttributeContainer.Builder =
            MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 20.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.35)
    }
}
