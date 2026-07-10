package org.gamenet.minecraft.robot.entity

import net.minecraft.util.math.Vec3d

/**
 * The velocity a charge's horn throws a victim, as a pure function of the geometry.
 *
 * Every reason `takeKnockback` cannot do this lives in [ChargeAttackGoal.strikeHornBox]'s
 * call site; what lives here is only the arithmetic, so the clamps and the scaling can be
 * pinned by `ChargeLaunchSpec` without a world -- exactly as [chargeHornBox] and
 * [PartPlacement] are. The goal reads the victim's knockback resistance and its own
 * snapshotted heading off live objects and hands them in; this object touches no entity.
 *
 * The impulse is **heading-aimed and vertical-dominant.** [launchVelocity] returns a
 * velocity whose horizontal part points along the charge heading and whose vertical part
 * is the larger of the two -- the victim is thrown up more than out, because horizontal
 * velocity bleeds at [HORIZONTAL_DECAY_PER_TICK] and vertical at [VERTICAL_DECAY_PER_TICK],
 * so an arc that reads as balanced is produced by a velocity that is markedly vertical.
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
        return Vec3d(
            headingX * horizontal * delivered,
            vertical * delivered,
            headingZ * horizontal * delivered,
        )
    }
}
