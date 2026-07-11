package org.gamenet.minecraft.prismhoof.entity

import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/** Which leg of the charge a given elapsed tick falls in. */
enum class ChargePhase { WINDUP, RUN, RECOVERY, DONE }

/**
 * The charge: its clock, its speed, and every curve the animation reads off that clock.
 *
 * Nothing here touches Minecraft. The charge is a fixed script over one integer, so it is
 * exercised directly by `ChargeSpec` rather than inferred from a unicorn running past a
 * camera.
 *
 * **Every phase is a tick offset into the pose**, counted from [HornedEntity.poseTicks],
 * which counts up from zero. So the tick a strike lands on and the tick the animation
 * shows it landing on are the same number written in the same place, and a phase that is
 * retimed moves both at once. [ChargeAttackGoal] runs the clock; the generated
 * `setAngles` reads it; neither owns it.
 *
 * The script is **65 ticks long, or 84 if the run ended against a wall.** Every function
 * that reaches into the recovery therefore takes a `bounced` flag: the daze is not the
 * skid played differently, it is a longer beat. See [recoveryTicks].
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
    const val SKID_TICKS = 15

    /**
     * The daze, and it is more than twice the skid.
     *
     * Not a free parameter. Dizziness reads as *slow* -- as time thickening -- and three
     * quarters of a second cannot carry that at any amplitude. The first attempt spent the
     * skid's fifteen ticks on nearly three head-shakes, and what it drew was a flinch:
     * correct as a hit reaction, and saying nothing about the unicorn's head ringing.
     *
     * The cost is real and is written down rather than hidden. A bounced charge holds its
     * pose 19 ticks longer than a clean one, which is 19 more ticks in which no attack may
     * start ([ChargeAttackGoal.canStart] refuses a posing entity) -- and it outlasts
     * [Attack.CHARGE.cooldownTicks], so the tick the daze ends is separated from the next
     * legal charge by the global lockout alone rather than by the fifteen ticks a clean
     * charge leaves. Five ticks, in favour of the animal that just hit a wall. Judged not
     * worth a second cooldown to fix.
     */
    const val WOOZY_TICKS = 34

    /** The run begins on this tick of the pose, and the recovery on that one. */
    const val RUN_BEGINS = WINDUP_TICKS
    const val RECOVERY_BEGINS = RUN_BEGINS + RUN_TICKS

    /**
     * How long the recovery lasts, and so how long the whole pose does.
     *
     * The one place the two endings differ in *timing* rather than in drawing. Every
     * curve below that lives in the recovery window has to be told which one is running,
     * because "how far through the recovery are we" has two answers.
     */
    fun recoveryTicks(bounced: Boolean): Int = if (bounced) WOOZY_TICKS else SKID_TICKS

    fun durationTicks(bounced: Boolean): Int = RECOVERY_BEGINS + recoveryTicks(bounced)

    /** The longest a charge can run: for anything sizing a buffer or a tick limit. */
    const val MAX_DURATION_TICKS = RECOVERY_BEGINS + WOOZY_TICKS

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
     * How far the charge's horn hit box is widened past the horn tip, in blocks, on every
     * face -- so the box is `2 * HORN_BOX_MARGIN` across. A **forgiveness margin**: a
     * charge that passes a hair to the side of a target still connects, because a lance
     * aimed by look-tracking is never pixel-perfect. It only ever **widens** the box; it
     * never lengthens the run, the windup, or any timing window.
     *
     * Small on purpose -- a little over two texture pixels. Large enough to swallow the aim
     * jitter, small enough that it does not reach a bystander standing clear of the horn
     * and does not add to [REACH]. `charge-impact` damages against this box and the debug
     * overlay draws it; both build it from [HornedEntity.hornTip], so there is one box.
     */
    const val HORN_BOX_MARGIN = 0.15

    /**
     * How far the horn box reaches **downward** past its symmetric floor, in blocks. This is a
     * separate, vertical-only extent: during the head-dropped run the horn tip rides at roughly
     * feet+1.37, so the symmetric [HORN_BOX_MARGIN] alone floors the box at feet+1.22 -- above a
     * chicken (~0.7 tall) and a spider (~0.9 tall) standing on the same ground, which then run
     * under it untouched. Dropping the floor by this much brings it to ~feet+0.32, well inside a
     * 0.7- and a 0.9-tall AABB, while the ceiling stays at feet+1.52 so nothing a block or two up
     * is newly caught.
     *
     * It is deliberately **not** folded into [HORN_BOX_MARGIN]: the anti-tunneling invariant below
     * reads `2 * HORN_BOX_MARGIN` as a *horizontal* width against a tick of advance, and a
     * vertical stretch must not perturb that check. [chargeHornBox] applies this as a second,
     * Y-only stretch after the symmetric expand, so the horizontal box is byte-for-byte unchanged.
     */
    const val HORN_BOX_DOWN_EXTENT = 0.90

    /**
     * Horn damage a charge deals, in half-hearts, by animal.
     *
     * The two numbers are the whole adult/foal difference in the strike, and they are read
     * off the entity's [AttackProfile] -- never off its type. An adult skewers for three
     * hearts; a foal's horn is a nub and barely dents. A collateral hit deals exactly what
     * a targeted one does: the horn does not know which entity it meant to run through.
     */
    const val ADULT_CHARGE_DAMAGE = 6.0f
    const val FOAL_CHARGE_DAMAGE = 1.0f

    /**
     * The narrowest target the charge is meant to catch, in blocks: a vanilla endermite or
     * silverfish, both 0.4 wide -- the thinnest hostile hitboxes in 1.21.1. Read only to
     * state the anti-tunneling invariant below; nothing consumes it at runtime.
     */
    const val NARROWEST_TARGET_WIDTH = 0.4

    /**
     * **Anti-tunneling invariant.** The horn box is `2 * HORN_BOX_MARGIN` wide, and that
     * width must never fall below one tick of advance ([SPEED]) minus the narrowest target
     * it must catch ([NARROWEST_TARGET_WIDTH]). If it did, a thin target could sit entirely
     * in the gap between the box at tick `t-1` and the box at tick `t` and be tunneled
     * clean through in a single step.
     *
     * The fallback, should the margin ever be cut below this bound, is to stop testing a
     * single point-in-time box and instead **sweep `hornTip(t-1)` -> `hornTip(t)`**, so no
     * gap can open between ticks regardless of how thin the box is. Enforced here and in
     * `ChargeSpec`.
     */
    init {
        require(2.0 * HORN_BOX_MARGIN >= SPEED - NARROWEST_TARGET_WIDTH) {
            "horn box (${2.0 * HORN_BOX_MARGIN} wide) is narrower than a tick of advance " +
                "($SPEED) minus the narrowest target ($NARROWEST_TARGET_WIDTH): a target " +
                "can tunnel through the charge. Widen HORN_BOX_MARGIN or sweep hornTip(t-1)->hornTip(t)."
        }
    }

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

    /** The daze slams on in two ticks and lets go over twelve. Nothing was slid. */
    private const val WOOZY_RAMP = 2.0f
    private const val WOOZY_RELEASE = 12.0f

    /**
     * How fast the head snaps back up out of a wall it just drove a horn into.
     *
     * A quarter of a second: fast enough to read as a recoil, and fast enough that the loll
     * which follows it happens in open air rather than inside the block. See [headDrop].
     */
    private const val WOOZY_LIFT_TICKS = 5.0f

    /**
     * Radians of loll per recovery tick, and how fast the loll dies away.
     *
     * [LOLL_RATE] times [WOOZY_TICKS] is about seven radians: one and an eighth circles
     * across the daze. Slow enough that the one circle is legible as a circle rather than
     * as a wobble, which is the entire difference between this and the head-shake it
     * replaced -- that ran at five times the rate and read as a twitch.
     *
     * It used to run half again as fast, because the loll was also what *drew* the ring of
     * stars: the horn tip swept the circle and its sparkle trail wrote it in the air. That
     * never read -- the trail is randomly hued, randomly offset and one to two ticks apart,
     * so what it drew was a smear. `DazeStarsRenderer` draws the ring now, as geometry, and
     * the loll is relieved of the job. It can therefore be what it should always have been:
     * a slow, wide sway of the head, tuned against how a dazed animal moves and against
     * nothing else. See `HornedEntity.WOOZY_LOLL_YAW`.
     *
     * The decay leaves the last circle at about half the first. It is applied on top of
     * [woozyAmount], never instead of it: the envelope is what guarantees the loll is zero
     * at both ends of the window, and the decay only makes each circle tighter than the
     * last.
     */
    private const val LOLL_RATE = 0.21f
    private const val LOLL_DECAY = 0.030f

    /**
     * Radians the ring of stars turns per recovery tick: about one and an eighth turns
     * across the daze, the same as the loll.
     *
     * Deliberately its own constant and not [LOLL_RATE], despite being equal today. The
     * two circles are drawn in different places by different code -- the head lolls, the
     * ring orbits above it -- and they are tuned against different things. Locking them
     * together would be a coincidence pretending to be a constraint.
     *
     * Unlike the loll this does **not** decay. A daze that slows down is a daze that is
     * ending, and the ring already says it is ending by fading out with [woozyAmount].
     * Saying it twice reads as the stars getting stuck.
     */
    private const val STAR_SPIN_RATE = 0.21f

    /**
     * Where the stars are around their ring, in radians, at [elapsed].
     *
     * Zero at the recovery's first tick, and it keeps counting whether or not the ring is
     * visible -- the ring's *presence* is [woozyAmount] and its *angle* is this, and the
     * two are kept apart so a ring fading in does not also lurch.
     */
    fun starSpin(elapsed: Float): Float = (elapsed - RECOVERY_BEGINS) * STAR_SPIN_RATE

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

    /**
     * And during the daze, a little denser again.
     *
     * This was 0.10 when the sparkle stream was asked to *be* the ring of stars: the horn
     * tip swept the loll's circle and the motes it left behind were meant to hang along it.
     * They did not. The stream is randomly hued, scattered through a shell around the tip,
     * and one to two ticks apart at that density -- so it drew a coloured smear that moved
     * with the head, and the ring was never legible as a ring. `DazeStarsRenderer` draws
     * one now, out of geometry, at a size and brightness this file cannot reach.
     *
     * So the horn is back to being decoration, and this is back to being modest. It has to
     * be: the ring hangs directly above the horn, and a horn firing a mote every tick or
     * two competes with the thing the player is supposed to be looking at.
     */
    private const val WOOZY_SPARKLE_DENSITY = 0.5f

    fun phaseAt(elapsed: Int, bounced: Boolean): ChargePhase = when {
        elapsed < RUN_BEGINS -> ChargePhase.WINDUP
        elapsed < RECOVERY_BEGINS -> ChargePhase.RUN
        elapsed < durationTicks(bounced) -> ChargePhase.RECOVERY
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

    /**
     * How much of the braced, barrel-back skid is showing, 0 to 1.
     *
     * The recovery of a charge that **ran out**, and it takes no `bounced` flag because a
     * charge that hit a wall never shows any of it. Its window is [SKID_TICKS] long; the
     * daze's is [WOOZY_TICKS]. See [woozyAmount], its sibling and never its overlap.
     */
    fun skidAmount(elapsed: Float): Float {
        if (elapsed < RECOVERY_BEGINS || elapsed >= durationTicks(bounced = false)) return 0.0f
        val since = elapsed - RECOVERY_BEGINS
        val rise = since / SKID_RAMP
        val fall = (SKID_TICKS - since) / SKID_RELEASE
        return smoothstep(min(rise, fall).coerceIn(0.0f, 1.0f))
    }

    /**
     * How much of the woozy sag is showing, 0 to 1: the recovery of a charge that **hit**.
     *
     * [skidAmount]'s opposite number, on its own longer window. It slams on far faster
     * than the skid does -- an impact is instantaneous where a skid is a deceleration --
     * and lets go far more slowly, because standing up out of a daze is the slowest thing
     * in the whole charge.
     *
     * It is also the envelope every other woozy curve is multiplied by, which is what
     * makes them all provably zero at the recovery's first tick (no snap out of the run)
     * and at its last (no snap into standing).
     */
    fun woozyAmount(elapsed: Float): Float {
        if (elapsed < RECOVERY_BEGINS || elapsed >= durationTicks(bounced = true)) return 0.0f
        val since = elapsed - RECOVERY_BEGINS
        val rise = since / WOOZY_RAMP
        val fall = (WOOZY_TICKS - since) / WOOZY_RELEASE
        return smoothstep(min(rise, fall).coerceIn(0.0f, 1.0f))
    }

    /**
     * The woozy loll: a head **yaw** in [-1, 1], paired with [lollPitch].
     *
     * Together the two swing the head around a slow inward spiral. `(sin t, 1 - cos t)` is
     * a circle through the origin, so a head that carries this yaw and that pitch sweeps
     * its muzzle around a ring -- starting and ending at the aim the run left it, never
     * snapping.
     *
     * This is the daze's **body language**, and only that. It used to be its drawing as
     * well: the horn tip is a sparkle emitter, and the circle was supposed to be written
     * in the motes it left behind. It never read. The stars a player actually sees are
     * geometry now, drawn by `DazeStarsRenderer` in a ring above the head that does not
     * depend on this curve at all. The loll answers to nothing but how a rung animal holds
     * its head, which is why it is slower and wider than it once was.
     *
     * There is still **no roll**, and the reason survives the change. `hornTip`
     * reconstructs the tip from `headYaw` and `pitch` alone, so a roll would carry the horn
     * somewhere the tip reconstruction does not follow -- and in `charge-impact` the hit
     * volume sits at that reconstructed tip. Yaw and pitch are the two angles the
     * reconstruction models, so they are the two angles a pose may use.
     *
     * Which of the two recoveries is drawn is not decided here -- `Charge` knows the clock
     * and nothing about walls. `HornedEntity.chargeBounced` says which, `ChargeAttackGoal`
     * sets it, and `poseTurn`/`poseNod` are the single call sites both `setAngles` and
     * `hornTip` read.
     */
    fun lollYaw(elapsed: Float): Float {
        val envelope = lollEnvelope(elapsed)
        if (envelope <= 0.0f) return 0.0f
        return sin(lollPhase(elapsed)) * envelope
    }

    /**
     * The loll's **pitch**, 0 to 1, and the other half of the circle [lollYaw] traces.
     *
     * `(1 - cos) / 2` rather than a cosine, so it is zero when the yaw is -- at the first
     * tick of the recovery, where the head must still be exactly where the run's aim left
     * it. A raw cosine starts at its peak and would snap the nose a third of a radian on
     * the tick of impact.
     *
     * Never negative: it is scaled into radians by a signed constant
     * (`HornedEntity.WOOZY_LOLL_PITCH`), which is what chooses whether the tip circles up
     * over the nose or down under the chin.
     */
    fun lollPitch(elapsed: Float): Float {
        val envelope = lollEnvelope(elapsed)
        if (envelope <= 0.0f) return 0.0f
        return (1.0f - cos(lollPhase(elapsed))) * 0.5f * envelope
    }

    private fun lollPhase(elapsed: Float): Float = (elapsed - RECOVERY_BEGINS) * LOLL_RATE

    /**
     * Bounded by [woozyAmount] and decayed on top of it.
     *
     * The envelope carries the window -- zero outside it, zero at both of its ends -- and
     * the exponential makes each circle tighter than the last, which is what a daze wearing
     * off looks like. Bounded in [0, 1] because both factors are.
     *
     * Both callers return an exact `0.0f` when this does, rather than multiplying a sine
     * by it. Outside the window the phase is negative, `sin` of it is usually negative, and
     * the product is **negative zero** -- which is not `equals` to zero, and which the
     * models would then lerp against. Cheaper this way in any case.
     */
    private fun lollEnvelope(elapsed: Float): Float {
        val amount = woozyAmount(elapsed)
        if (amount <= 0.0f) return 0.0f
        return amount * exp(-(elapsed - RECOVERY_BEGINS) * LOLL_DECAY)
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
     * whole run, and lifted again over the recovery.
     *
     * Not symmetric like [pawAmount], because the drop is what aims the horn. It has to
     * be at its lowest for every tick the horn is travelling, and the run is the only
     * part of the pose the horn is travelling in.
     *
     * **A charge that hit a wall lifts its head far faster than one that ran out**, and
     * this is a geometric constraint rather than a stylistic choice. The dropped head is a
     * lowered lance whose tip sits better than a block ahead of the chest -- so at the
     * instant of impact the horn is *inside the block*. The daze is drawn on the head and
     * its ring of sparkles spawns at the tip, and neither is visible from inside stone. The
     * head must clear the wall before the animation it carries is worth playing, so the
     * drop releases over [WOOZY_LIFT_TICKS] and the loll then circles a raised head.
     *
     * That the animal has been rung is carried by `HornedEntity.WOOZY_HEAD_LIFT`, by the
     * loll, by the buckled forelegs and by the sag -- not by a hanging head, which was the
     * first attempt and which drew the whole daze underground.
     *
     * [HornedEntity.poseNod] scales this into radians of head pitch, and `hornTip` reads
     * the same function -- so the sparkles stay on the horn through all three legs.
     */
    fun headDrop(elapsed: Float, bounced: Boolean): Float {
        if (elapsed < 0.0f || elapsed >= durationTicks(bounced)) return 0.0f
        if (elapsed <= RECOVERY_BEGINS) {
            return smoothstep((elapsed / WINDUP_TICKS).coerceIn(0.0f, 1.0f))
        }
        val release = if (bounced) WOOZY_LIFT_TICKS else SKID_TICKS.toFloat()
        val since = (elapsed - RECOVERY_BEGINS) / release
        return 1.0f - smoothstep(since.coerceIn(0.0f, 1.0f))
    }

    /** The gallop clock, in radians. Zero on the first tick of the run. */
    fun beat(elapsed: Float): Float = (elapsed - RUN_BEGINS) * BEAT_RATE

    /**
     * What to multiply the horn's sparkle interval by: 1 normally, less while pawing, and
     * less still through a daze.
     *
     * Interval rather than rate, so a foal's sparse horn and an adult's busy one thicken
     * by the same factor rather than to the same density.
     *
     * The two thickenings are multiplied rather than chosen between, and it costs nothing
     * to do so: [pawAmount] is confined to the windup and [woozyAmount] to the recovery,
     * so at every tick of the pose at least one of them is zero. Multiplying says that
     * without a branch, and stays right if a later phase ever overlaps them.
     */
    fun sparkleIntervalScale(elapsed: Float, bounced: Boolean): Float {
        val paw = 1.0f - (1.0f - WINDUP_SPARKLE_DENSITY) * pawAmount(elapsed)
        if (!bounced) return paw
        return paw * (1.0f - (1.0f - WOOZY_SPARKLE_DENSITY) * woozyAmount(elapsed))
    }
}
