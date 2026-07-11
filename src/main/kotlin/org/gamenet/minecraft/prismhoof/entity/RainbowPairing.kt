package org.gamenet.minecraft.prismhoof.entity

import net.minecraft.util.math.MathHelper

/**
 * Finds pairs of horned entities that should throw a rainbow between their horns,
 * and runs the pose counter once they do. Server-side; the result reaches clients
 * through [HornedEntity]'s tracked data.
 *
 * Every trigger constant lives here so the effect can be forced while it is being
 * tuned: set [ACTIVATION_CHANCE] to 1.0f and any two unicorns that line up fire on
 * the next scan.
 *
 * Leave [COOLDOWN_TICKS] alone while doing so. Zeroing it as well starts the next
 * pairing the instant this one ends, so the rear-up runs into the previous arc's
 * dissolve and the two ends of the effect -- the only part worth watching -- become
 * impossible to tell apart.
 */
object RainbowPairing {

    /** How long a rainbow lasts. Ten seconds. */
    const val DURATION_TICKS = 200

    /** After an effect ends, how long before either unicorn may pair again. */
    const val COOLDOWN_TICKS = 600

    /**
     * Horn tip to horn tip, in blocks -- not entity centre to entity centre.
     *
     * A foal's horn is lower and shorter than an adult's, so gating on centre
     * distance would give a mixed pair a visibly steeper, shorter arc than an adult
     * pair at the same range.
     *
     * Below the minimum a sagging arc reads as a droopy line. The maximum sits well
     * inside the 5-chunk default tracking range, so any client that sees one end
     * sees the other.
     */
    const val MIN_TIP_DISTANCE = 8.0
    const val MAX_TIP_DISTANCE = 24.0

    /** How far off dead-on each entity may be and still count as facing the other. */
    const val FACING_DEGREES = 30.0f

    /** Scanning is O(nearby entities); 10 Hz is ample behind a rare roll. */
    const val SCAN_INTERVAL_TICKS = 10
    const val ACTIVATION_CHANCE = 0.1f

    fun serverTick(entity: HornedEntity) {
        if (entity.isRainbow) {
            tickPose(entity)
            return
        }
        // Some other pose owns the body. It runs its own counter and its own teardown;
        // scanning for a partner underneath it would start a rainbow mid-charge.
        if (entity.isPosing) return
        if (entity.pairCooldown > 0) {
            entity.pairCooldown--
            return
        }
        if (entity.age % SCAN_INTERVAL_TICKS != 0) return
        if (entity.random.nextFloat() >= ACTIVATION_CHANCE) return

        val partner = findPartner(entity) ?: return
        activate(entity, partner)
    }

    private fun tickPose(entity: HornedEntity) {
        // Both ends count independently. If the partner unloaded, died, or was never
        // pointing back at us, drop the pose rather than stand frozen forever aiming
        // at nothing. That is a completion, not an interruption: the pair is spent
        // either way, and letting it re-pair instantly would strobe.
        val partner = entity.partner()
        if (partner == null || !partner.isAlive || partner.partnerId != entity.id) {
            complete(entity)
            return
        }
        entity.poseTicks += 1
        if (entity.poseTicks >= Pose.RAINBOW.rearSpec.durationTicks) complete(entity)
    }

    /** The rainbow ran its course. Both ends earn the cooldown separately, as each ends. */
    private fun complete(entity: HornedEntity) {
        clear(entity)
        entity.pairCooldown = COOLDOWN_TICKS
    }

    /**
     * Cut a rainbow short -- something more urgent than standing about has come up.
     *
     * No cooldown: the pose was taken away rather than spent, and a unicorn that was
     * interrupted the moment it reared should not be barred from rearing for half a
     * minute. The partner is left alone deliberately. It notices next tick that we are
     * no longer pointing back at it and tears itself down through [tickPose], which is
     * the same path a partner that unloaded takes, and it does earn the cooldown --
     * its rainbow really did end on its own.
     */
    fun interrupt(entity: HornedEntity) {
        if (!entity.isRainbow) return
        clear(entity)
    }

    private fun clear(entity: HornedEntity) {
        entity.pose = Pose.NONE
        entity.poseTicks = 0
        entity.partnerId = -1
    }

    private fun activate(a: HornedEntity, b: HornedEntity) {
        for (entity in listOf(a, b)) {
            entity.pose = Pose.RAINBOW
            entity.poseTicks = 0
        }
        // Set the ids last, and only once both are already posing: tickPose treats a
        // partner that is not pointing back as a broken pair and tears it down.
        a.partnerId = b.id
        b.partnerId = a.id
    }

    private fun findPartner(entity: HornedEntity): HornedEntity? {
        // Tips overhang the hitbox, so widen the search past the tip-distance cap.
        val box = entity.boundingBox.expand(MAX_TIP_DISTANCE + 4.0)
        val candidates = entity.world.getEntitiesByClass(HornedEntity::class.java, box) {
            it !== entity && it.isAlive && !it.isPosing && it.pairCooldown <= 0
        }
        return candidates.firstOrNull { squaredUp(entity, it) }
    }

    /** Far enough apart, and each facing the other. */
    private fun squaredUp(a: HornedEntity, b: HornedEntity): Boolean {
        val gap = a.hornTip(1.0f).distanceTo(b.hornTip(1.0f))
        if (gap < MIN_TIP_DISTANCE || gap > MAX_TIP_DISTANCE) return false
        return facing(a, b) && facing(b, a)
    }

    /**
     * Is [from] squared up on [to]?
     *
     * Off bodyYaw, not headYaw. Heads swing constantly under LookAtEntityGoal and
     * LookAroundGoal, so a headYaw test trips on a passing glance; body orientation
     * is what "squared up" means. Both directions are tested by the caller -- a
     * one-sided test fires when one unicorn happens to stare at another's flank.
     */
    private fun facing(from: HornedEntity, to: HornedEntity): Boolean {
        val bearing = bearingDegrees(from, to)
        return MathHelper.abs(MathHelper.wrapDegrees(bearing - from.bodyYaw)) <= FACING_DEGREES
    }

    /** Minecraft yaw of the heading from [from] to [to]: 0 is +Z, growing clockwise. */
    fun bearingDegrees(from: HornedEntity, to: HornedEntity): Float {
        val dx = to.x - from.x
        val dz = to.z - from.z
        return (MathHelper.atan2(dz, dx) * MathHelper.DEGREES_PER_RADIAN).toFloat() - 90.0f
    }
}
