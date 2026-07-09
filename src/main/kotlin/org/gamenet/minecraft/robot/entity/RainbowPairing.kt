package org.gamenet.minecraft.robot.entity

import net.minecraft.util.math.MathHelper

/**
 * Finds pairs of horned entities that should throw a rainbow between their horns,
 * and runs the countdown once they do. Server-side; the result reaches clients
 * through [HornedEntity]'s tracked data.
 *
 * Every trigger constant lives here so the effect can be forced while the three
 * arc styles are being compared -- set [ACTIVATION_CHANCE] to 1.0f and
 * [COOLDOWN_TICKS] to 0 and any two unicorns that line up will fire immediately.
 */
object RainbowPairing {

    /** How long a rainbow lasts. Ten seconds. */
    const val DURATION_TICKS = 200

    /** The three arc styles, cycled on each activation so they can be compared. */
    const val STYLE_MOTES = 0
    const val STYLE_RIBBON = 1
    const val STYLE_BOTH = 2
    const val STYLE_COUNT = 3

    /** After an effect ends, how long before either unicorn may pair again. */
    const val COOLDOWN_TICKS = 600

    /**
     * Horn tip to horn tip, in blocks -- not entity centre to entity centre.
     *
     * A foal's horn is lower and shorter than an adult's, so gating on centre
     * distance would give a mixed pair a visibly steeper, shorter arc than an adult
     * pair at the same range, and arc shape is the thing being compared across the
     * three styles.
     *
     * Below the minimum a sagging arc reads as a droopy line and the styles stop
     * being distinguishable. The maximum sits well inside the 5-chunk default
     * tracking range, so any client that sees one end sees the other.
     */
    const val MIN_TIP_DISTANCE = 8.0
    const val MAX_TIP_DISTANCE = 24.0

    /** How far off dead-on each entity may be and still count as facing the other. */
    const val FACING_DEGREES = 30.0f

    /** Scanning is O(nearby entities); 10 Hz is ample behind a rare roll. */
    const val SCAN_INTERVAL_TICKS = 10
    const val ACTIVATION_CHANCE = 0.1f

    /**
     * Cycles 0, 1, 2 -- motes, ribbon, both -- so the three can be compared.
     *
     * Server-side, and global to the world rather than per-pair: a per-pair counter
     * would mean tracking down the same two unicorns again to advance the cycle,
     * which is the opposite of what a comparison wants. It is synced per activation,
     * so every client watching a given pair draws the same style.
     */
    private var styleCounter = 0

    fun serverTick(entity: HornedEntity) {
        if (entity.isPosing) {
            tickPose(entity)
            return
        }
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
        // Both ends count down independently. If the partner unloaded, died, or was
        // never pointing back at us, drop the pose rather than stand frozen forever
        // aiming at nothing.
        val partner = entity.partner()
        if (partner == null || !partner.isAlive || partner.partnerId != entity.id) {
            end(entity)
            return
        }
        entity.poseTicks -= 1
        if (entity.poseTicks <= 0) end(entity)
    }

    private fun end(entity: HornedEntity) {
        entity.poseTicks = 0
        entity.partnerId = -1
        entity.pairCooldown = COOLDOWN_TICKS
    }

    private fun activate(a: HornedEntity, b: HornedEntity) {
        val style = styleCounter++ % STYLE_COUNT
        for (entity in listOf(a, b)) {
            entity.rainbowStyle = style
            entity.poseTicks = DURATION_TICKS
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
