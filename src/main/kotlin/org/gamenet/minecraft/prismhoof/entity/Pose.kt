package org.gamenet.minecraft.prismhoof.entity

import kotlin.math.min

/**
 * Rearing up and settling back down both want to start and end at zero velocity, or
 * the unicorn snaps into the pose.
 */
fun smoothstep(t: Float): Float = t * t * (3.0f - 2.0f * t)

/**
 * How a pose leans the body, and for how long.
 *
 * The lean is **signed** and the curve is not. [amount] answers only "how far through
 * this lean are we", in `[0, 1]`; [radians] carries the direction and the amplitude.
 * That split is what lets a kick reuse every consumer of the rear by handing them a
 * negative angle, rather than each one growing a branch on which pose is running.
 *
 * Nothing here touches Minecraft. The lean arithmetic is the part of the pose machine
 * worth testing, and it stays testable by not needing a world to instantiate.
 */
class RearSpec(
    /** Peak lean, radians. Positive swings the nose up and the croup down. */
    val radians: Float,
    /** Ticks spent climbing to the peak, and again coming down from it. */
    val rampTicks: Float,
    /** Ticks from the first tick of the pose to the last. */
    val durationTicks: Int,
    /**
     * How far the hip drops at the peak, as a multiple of the entity's own rear sink.
     *
     * A multiple rather than a distance because the sink is anatomy: an adult's hocks
     * fold further than a foal's, and the two must not read the same number of blocks.
     * The entity owns the distance (see `HornedEntity.Rear.sink`); the pose owns only
     * how much of it this lean asks for.
     */
    val sink: Float,
    /** Applied to both ramps. Shared by [amount] and [fade] so the two stay mirrored. */
    val ease: (Float) -> Float = ::smoothstep,
) {

    /**
     * How far into the lean the pose is at [elapsed] ticks, 0 to 1, eased at both ends.
     *
     * Symmetric: it reads the same value climbing and settling and cannot tell rise
     * from fall. Anything that must happen only at the end reads [fade] instead.
     */
    fun amount(elapsed: Float): Float {
        if (durationTicks <= 0 || elapsed <= 0.0f) return 0.0f
        val remaining = durationTicks - elapsed
        if (remaining <= 0.0f) return 0.0f
        return ease(min(elapsed, remaining).div(rampTicks).coerceIn(0.0f, 1.0f))
    }

    /**
     * How far into the *fade-out* the pose is: 0 until it begins to go, 1 as it
     * finishes going.
     *
     * Over the closing [rampTicks] this is exactly `1 - amount`, so anything handed off
     * at the end comes up at the rate the pose goes down. Written out rather than
     * expressed as that subtraction, because the identity holds only on the descending
     * half.
     */
    fun fade(elapsed: Float): Float {
        val remaining = durationTicks - elapsed
        if (remaining <= 0.0f) return 1.0f
        if (remaining >= rampTicks) return 0.0f
        return 1.0f - ease(remaining / rampTicks)
    }

    companion object {
        /** No lean, no duration. [amount] is 0 and [fade] is 1 at every tick. */
        val STILL = RearSpec(radians = 0.0f, rampTicks = 1.0f, durationTicks = 0, sink = 0.0f)
    }
}

/**
 * What a horned entity is doing with its whole body, and the one thing that decides
 * how the renderer, the generated `setAngles` and `hornTip` lean it.
 *
 * **The ordinals are a wire format.** The pose reaches the client as an `INTEGER`
 * tracked value -- `TrackedDataHandlerRegistry` has no enum handler -- so it travels
 * as `ordinal`. [NONE] must stay at zero, because zero is the tracker's default and
 * the absence of a pose is what a freshly spawned unicorn should be doing. Reorder
 * these and every client in a mixed-version world reads a different pose than the
 * server sent.
 */
enum class Pose(val rearSpec: RearSpec) {
    NONE(RearSpec.STILL),

    /** Reared, holding, dissolving. Ten seconds; see [RainbowPairing]. */
    RAINBOW(
        RearSpec(
            // Forty degrees, over a ramp long enough that a rear reads as a decision.
            radians = 0.6981317f,
            rampTicks = 20.0f,
            durationTicks = RainbowPairing.DURATION_TICKS,
            sink = 1.0f,
        ),
    ),

    // The three attacks exist here so the wire format is settled before anything
    // fills them in. Each gains its lean in its own phase; until then they cannot be
    // entered, and a zero duration means nothing could hold one if it did.
    CHARGE(RearSpec.STILL),
    STOMP(RearSpec.STILL),
    KICK(RearSpec.STILL),
    ;

    companion object {
        /** Anything off the end of the enum is a pose this client has never heard of. */
        fun fromOrdinal(ordinal: Int): Pose = entries.getOrElse(ordinal) { NONE }
    }
}
