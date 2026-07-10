package org.gamenet.minecraft.robot.entity

import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/** Which leg of the charge a given elapsed tick falls in. */
enum class ChargePhase { WINDUP, RUN, RECOVERY, DONE }

/**
 * The charge: its clock, its speed, and every curve the animation reads off that clock.
 *
 * Nothing here touches Minecraft. The charge is a fixed 65-tick script, and a script is
 * arithmetic on one integer -- so it is exercised directly by `ChargeSpec` rather than
 * inferred from a unicorn running past a camera.
 *
 * **Every phase is a tick offset into the pose**, counted from [HornedEntity.poseTicks],
 * which counts up from zero. So the tick a strike lands on and the tick the animation
 * shows it landing on are the same number written in the same place, and a phase that is
 * retimed moves both at once. [ChargeAttackGoal] runs the clock; the generated
 * `setAngles` reads it; neither owns it.
 */
object Charge {

    /**
     * Head dropped, one foreleg pawing, snorting. The unicorn is not rooted -- it may
     * turn and step to keep a viable lane -- but it holds roughly still, and the tell is
     * a full second long because a charge that arrives without warning is not a fight.
     */
    const val WINDUP_TICKS = 20

    /** Thirty ticks of driven velocity. See [SPEED]. */
    const val RUN_TICKS = 30

    /** Forelegs braced, barrel pitched back, and no turning and no attacking. */
    const val RECOVERY_TICKS = 15

    /** The run begins on this tick of the pose, and the recovery on that one. */
    const val RUN_BEGINS = WINDUP_TICKS
    const val RECOVERY_BEGINS = RUN_BEGINS + RUN_TICKS
    const val DURATION_TICKS = RECOVERY_BEGINS + RECOVERY_TICKS

    /**
     * Blocks per tick, driven straight into the entity's velocity.
     *
     * **Absolute, and never a multiple of `GENERIC_MOVEMENT_SPEED`.** A ratio would tie
     * the charge to the amble, so tuning how fast a unicorn wanders across a meadow
     * would silently retune how far its charge overshoots -- and the overshoot is the
     * whole point of the move. It is also why this is not pathfinding: a navigator slows
     * on arrival, and a charge that stops politely at its target has no skid to recover
     * from and cannot be dodged by stepping aside.
     *
     * Twenty-three blocks per second, a little over three times a sprinting player.
     */
    const val SPEED = 0.45

    /**
     * How far the run carries the unicorn: [SPEED] times [RUN_TICKS].
     *
     * This **must** exceed [AttackSelector.CHARGE_MAX_RANGE], and the inequality is the
     * move. A run that stopped short of the furthest legal target would let a player
     * stand at 12 blocks and watch the charge die in front of them; a run that overshoots
     * every legal target is one that always has to be dodged, and always skids. Asserted
     * in `ChargeSpec`, not merely intended here.
     */
    const val REACH = 13.5

    /**
     * Ticks the gallop takes to blend in over the trot at the start of the run, and out
     * again at its end. Short: the unicorn is already at full speed on the first run
     * tick, so a long blend would draw a trot at 23 blocks a second.
     */
    private const val BLEND_TICKS = 4.0f

    /** The paw ramps in and out over this much of the windup at each end. */
    private const val PAW_RAMP = 4.0f

    /** The skid slams on and releases slowly, as a skid does. */
    private const val SKID_RAMP = 3.0f
    private const val SKID_RELEASE = 6.0f

    /**
     * Radians of head-shake per recovery tick, and how fast the shake dies away.
     *
     * Together these give about two and three-quarter shakes across the fifteen recovery
     * ticks, each smaller than the last. Fewer reads as a single flinch; more reads as a
     * wet dog.
     */
    private const val SHAKE_RATE = 1.15f
    private const val SHAKE_DECAY = 0.13f

    /**
     * Radians of gallop cycle per tick: about four strides across the 30-tick run.
     *
     * Driven by the charge's own phase and not by `limbDistance`, because during a run
     * the speed is [SPEED] -- a chosen constant. There is nothing for the legs to read
     * their cadence off; the run says how fast they go.
     */
    const val BEAT_RATE = 0.8f

    /** How much denser the horn sparkles during the windup, at the peak of the tell. */
    private const val WINDUP_SPARKLE_DENSITY = 0.3f

    fun phaseAt(elapsed: Int): ChargePhase = when {
        elapsed < RUN_BEGINS -> ChargePhase.WINDUP
        elapsed < RECOVERY_BEGINS -> ChargePhase.RUN
        elapsed < DURATION_TICKS -> ChargePhase.RECOVERY
        else -> ChargePhase.DONE
    }

    /**
     * How much of the two-beat gallop is showing, 0 to 1.
     *
     * Zero everywhere outside the run, so the trot underneath it comes back untouched
     * during the windup and the skid takes over cleanly at the end. Every curve below
     * takes a **negative** [elapsed] to mean no charge is running, which is what
     * [HornedEntity.chargeElapsed] returns then.
     */
    fun gallopAmount(elapsed: Float): Float {
        if (elapsed < RUN_BEGINS || elapsed > RECOVERY_BEGINS) return 0.0f
        val rise = (elapsed - RUN_BEGINS) / BLEND_TICKS
        val fall = (RECOVERY_BEGINS - elapsed) / BLEND_TICKS
        return smoothstep(min(rise, fall).coerceIn(0.0f, 1.0f))
    }

    /** How much of the braced, barrel-back skid is showing, 0 to 1. */
    fun skidAmount(elapsed: Float): Float {
        if (elapsed < RECOVERY_BEGINS || elapsed >= DURATION_TICKS) return 0.0f
        val since = elapsed - RECOVERY_BEGINS
        val rise = since / SKID_RAMP
        val fall = (RECOVERY_TICKS - since) / SKID_RELEASE
        return smoothstep(min(rise, fall).coerceIn(0.0f, 1.0f))
    }

    /**
     * The woozy head shake, -1 to 1, over the recovery of a charge that hit something.
     *
     * Shares [skidAmount]'s window exactly, because it *is* the recovery: a charge that
     * ends against a wall owes the same fifteen ticks of helplessness as one that ran out,
     * and only the drawing differs. Which of the two is drawn is not decided here --
     * `Charge` knows the clock and nothing about walls. `HornedEntity.chargeBounced` says
     * which, and `ChargeAttackGoal` sets it.
     *
     * Zero at the recovery's first tick, so the head starts where the run left it and is
     * not snapped aside; a damped sine gives that for free. The decay is what makes it read
     * as shaking something *off* rather than as a gait.
     *
     * Applied as a head **yaw**, through `HornedEntity.poseTurn`. Never as a roll: `hornTip`
     * does not model roll, and the sparkles would leave the horn.
     */
    fun headShake(elapsed: Float): Float {
        if (elapsed < RECOVERY_BEGINS || elapsed >= DURATION_TICKS) return 0.0f
        val since = elapsed - RECOVERY_BEGINS
        return sin(since * SHAKE_RATE) * exp(-since * SHAKE_DECAY)
    }

    /** How hard the near foreleg is pawing the ground, 0 to 1. Windup only. */
    fun pawAmount(elapsed: Float): Float {
        if (elapsed < 0.0f || elapsed >= RUN_BEGINS) return 0.0f
        val rise = elapsed / PAW_RAMP
        val fall = (RUN_BEGINS - elapsed) / PAW_RAMP
        return smoothstep(min(rise, fall).coerceIn(0.0f, 1.0f))
    }

    /**
     * How far the head is dropped, 0 to 1: down through the windup, held level down the
     * whole run, and lifted again as the unicorn skids.
     *
     * Not symmetric like [pawAmount], because the drop is what aims the horn. It has to
     * be at its lowest for every tick the horn is travelling, and the run is the only
     * part of the pose the horn is travelling in.
     *
     * [HornedEntity.poseNod] scales this into radians of head pitch, and `hornTip` reads
     * the same function -- so the sparkles stay on the horn through all three legs.
     */
    fun headDrop(elapsed: Float): Float {
        if (elapsed < 0.0f || elapsed >= DURATION_TICKS) return 0.0f
        if (elapsed <= RECOVERY_BEGINS) {
            return smoothstep((elapsed / WINDUP_TICKS).coerceIn(0.0f, 1.0f))
        }
        val since = (elapsed - RECOVERY_BEGINS) / RECOVERY_TICKS
        return 1.0f - smoothstep(since.coerceIn(0.0f, 1.0f))
    }

    /** The gallop clock, in radians. Zero on the first tick of the run. */
    fun beat(elapsed: Float): Float = (elapsed - RUN_BEGINS) * BEAT_RATE

    /**
     * What to multiply the horn's sparkle interval by: 1 normally, less while pawing.
     *
     * Interval rather than rate, so a foal's sparse horn and an adult's busy one thicken
     * by the same factor rather than to the same density.
     */
    fun sparkleIntervalScale(elapsed: Float): Float =
        1.0f - (1.0f - WINDUP_SPARKLE_DENSITY) * pawAmount(elapsed)
}
