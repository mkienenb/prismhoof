package org.gamenet.minecraft.prismhoof.entity

import net.minecraft.util.math.Vec3d
import kotlin.math.cos
import kotlin.math.sin

/**
 * The velocity a charge's horn throws a victim, as a pure function of the geometry.
 *
 * Every reason `takeKnockback` cannot do this lives in [ChargeAttackGoal.strikeHornBox]'s
 * call site; what lives here is only the arithmetic, so the clamps and the scaling can be
 * pinned by `ChargeLaunchSpec` without a world -- exactly as [chargeHornBox] and
 * [PartPlacement] are. The goal reads the victim's knockback resistance and its own
 * snapshotted heading off live objects and hands them in; this object touches no entity.
 *
 * The impulse is **heading-dominant, cast aside, and vertical-dominant.** [launchVelocity]
 * returns a velocity whose horizontal part points mostly along the charge heading -- but
 * rotated [ASIDE_RADIANS] off it, so the victim is thrown off the lane rather than straight
 * down it -- and whose vertical part is the larger of the two. The victim is thrown up more
 * than out, because horizontal velocity bleeds at [HORIZONTAL_DECAY_PER_TICK] and vertical
 * at [VERTICAL_DECAY_PER_TICK], so an arc that reads as balanced is produced by a velocity
 * that is markedly vertical.
 *
 * The aside is not decoration. A victim thrown *straight* down the heading is thrown along
 * the very line the unicorn is still galloping down -- into the next mob in the line it is
 * skewering (which crams, and cost the charge its skewer in the in-client playtest) and onto
 * the unicorn's own skid-stop, landing it back in immediate re-attack range. Rotating the
 * horizontal impulse [ASIDE_RADIANS] off the heading spends none of the horizontal budget
 * -- the forward and aside parts are orthogonal, so their combined magnitude is still the
 * clamp, still under the vertical -- while carrying the victim clear of the lane.
 */
object ChargeLaunch {

    /**
     * The full-gallop impulse, and simultaneously the ceiling.
     *
     * The horizontal and vertical impulses are each this constant scaled by how fast the
     * unicorn was actually moving at impact (impact speed over [Charge.SPEED]), then coerced
     * back down to it -- so a nominal full-speed hit lands exactly here, a glancing early hit
     * lands proportionally short, and a charge that somehow overspeeds is capped rather than
     * turned into a trebuchet. That the constant is both the target and the cap is the whole
     * point: there is one number per axis, and it is the most a victim can ever be thrown.
     *
     * Horizontal is 0.85, fixed. Vertical is [VERTICAL_CLAMP], observed (by gametest).
     */
    const val HORIZONTAL_CLAMP = 0.85

    /**
     * The vertical impulse and its ceiling, in blocks per tick. **1.15, observed (by gametest).**
     *
     * Because fall damage is emergent -- Minecraft deals `ceil(fallDistance - 3)` and there
     * is no separate landing term -- this number *is* the fall-damage ceiling, and it must be
     * chosen well clear of a `ceil` seam. The PRD carried two simulations that disagreed about
     * where `move()` sits in the tick, one of which feared 1.15 would land two and a half
     * hearts. `ChargeImpactGameTest.aFullGallopLaunchDealsTheObservedTwoHeartsOfFallDamage`
     * settled it: `move()` is applied first, so the apex is the move-first 7.59 -- but fall
     * damage keys off `fallDistance` (the drop to where the victim lands), not the apex, and
     * that is **6.85**. `ceil(6.85 - 3)` is 4 points: **two hearts, as designed**, and 0.15 of
     * a block clear of the fallDistance-7.0 seam. The rejected 1.05 lands at fallDistance 5.92
     * -- one and a half hearts, under the design, and 0.08 of a block from its own `ceil` seam,
     * twice as close to a boundary as 1.15 is. Deterministic: eight launches gave one figure.
     */
    const val VERTICAL_CLAMP = 1.15

    /**
     * Vanilla's own per-tick drag on a launched entity, horizontal and vertical.
     *
     * Not applied here -- the game applies them every tick after the launch -- but recorded
     * because the whole reason the impulse is vertical-dominant is that horizontal bleeds
     * roughly five times faster (`0.91` against `0.98`). The reasoning that turns
     * [VERTICAL_CLAMP] into an apex runs on these two numbers, so `ChargeLaunchSpec`
     * pins them against accidental drift.
     */
    const val HORIZONTAL_DECAY_PER_TICK = 0.91
    const val VERTICAL_DECAY_PER_TICK = 0.98

    /**
     * How far off the charge heading the horizontal impulse is rotated, in radians: **0.5236,
     * a clean thirty degrees.**
     *
     * The forward part is `cos` of this (about 0.87 of the horizontal budget) and the aside
     * part `sin` (about 0.5) -- so the throw is still overwhelmingly downrange, still "aimed
     * along the heading, not back toward the unicorn", and merely cast a half-lane to one
     * side of it. Chosen small enough that the forward part dominates (the victim lands
     * downrange, as the acceptance list wants) and large enough that the aside carries it a
     * few blocks clear of the lane the unicorn is skidding down. The two parts are orthogonal,
     * so `cos^2 + sin^2 = 1` and the combined horizontal magnitude is exactly the clamp,
     * spending none of the budget the aside occupies.
     */
    const val ASIDE_RADIANS = 0.5236

    /**
     * The velocity to write onto a struck victim with `setVelocity`.
     *
     * [headingX]/[headingZ] is the charge's snapshotted heading -- a unit vector in the
     * ground plane, pointing the way the unicorn is running, so the victim is thrown
     * *downrange*, never back toward the unicorn. [impactSpeed] is the horizontal speed the
     * unicorn actually had at the tick of the hit; the impulse scales with it and is then
     * clamped, **after** the scaling, so both components are the smaller of "scaled" and
     * "the cap". [knockbackResistance] is the victim's `GENERIC_KNOCKBACK_RESISTANCE` in
     * [0, 1], applied by hand and last -- so a more resistant victim is always moved strictly
     * less, and the clamp is never something resistance can push a victim past.
     */
    fun launchVelocity(
        headingX: Double,
        headingZ: Double,
        impactSpeed: Double,
        knockbackResistance: Double,
    ): Vec3d {
        val scale = (impactSpeed / Charge.SPEED).coerceAtLeast(0.0)
        val horizontal = (HORIZONTAL_CLAMP * scale).coerceAtMost(HORIZONTAL_CLAMP)
        val vertical = (VERTICAL_CLAMP * scale).coerceAtMost(VERTICAL_CLAMP)
        val delivered = (1.0 - knockbackResistance).coerceIn(0.0, 1.0)
        // Split the horizontal budget between downrange and aside. The two directions are
        // orthonormal (heading is a unit vector, and the perpendicular below is its 90-degree
        // rotation), so the combined magnitude is `horizontal` unchanged -- the clamp, all of
        // it, still strictly under the vertical.
        val forward = horizontal * cos(ASIDE_RADIANS)
        val aside = horizontal * sin(ASIDE_RADIANS)
        // The heading rotated +90 degrees in the ground plane: the lane's left, consistently,
        // so a line of struck victims is thrown to one side rather than scattered onto it.
        val perpX = -headingZ
        val perpZ = headingX
        return Vec3d(
            (headingX * forward + perpX * aside) * delivered,
            vertical * delivered,
            (headingZ * forward + perpZ * aside) * delivered,
        )
    }
}
