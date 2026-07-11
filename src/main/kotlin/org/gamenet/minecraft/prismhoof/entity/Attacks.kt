package org.gamenet.minecraft.prismhoof.entity

import net.minecraft.entity.Entity
import net.minecraft.entity.LivingEntity
import net.minecraft.util.math.MathHelper

/**
 * Where a target stands relative to an attacker's facing.
 *
 * Three named regions rather than a raw angle, because every attack is legal in
 * exactly one of them and nothing else about the bearing matters.
 */
enum class Cone { FRONT, FLANK, REAR }

/**
 * The attacks a horned entity can throw, and how long each bars its own repeat.
 *
 * The cooldown is per attack and per unicorn -- never shared by the herd -- and it
 * starts when the pose starts, not when it ends. A charge that takes 65 ticks to run
 * has therefore already spent most of its 80 back before the unicorn is free again.
 * The 10-tick global lockout in [AttackSelector] is what separates one attack from the
 * next, and it starts when the pose *ends*.
 */
enum class Attack(val pose: Pose, val cooldownTicks: Int) {
    CHARGE(Pose.CHARGE, 80),
    STOMP(Pose.STOMP, 35),
    KICK(Pose.KICK, 30),
}

/**
 * Which attacks an entity may throw at all.
 *
 * A property on the entity rather than a check on its type. The foal charges and kicks
 * but never stomps, and the code that selects an attack must never learn to ask which
 * animal it is standing in -- it asks the profile.
 *
 * Only [Attack.CHARGE] is implemented. The other two are legal geometry with no goal
 * behind them yet, so no profile names them.
 */
data class AttackProfile(
    val moves: Set<Attack>,
    /**
     * Horn damage a charge from this profile deals. The adult/foal difference lives here,
     * on the profile, so the strike reads a number rather than asking which animal it is
     * standing in. See [Charge.ADULT_CHARGE_DAMAGE].
     */
    val chargeDamage: Float = 0.0f,
) {
    companion object {
        /** Throws nothing, and deals nothing. The default for any entity with no kit. */
        val NONE = AttackProfile(emptySet())

        /** The adult unicorn: it charges, and its horn skewers. */
        val ADULT = AttackProfile(setOf(Attack.CHARGE), Charge.ADULT_CHARGE_DAMAGE)

        /**
         * The foal: no charge in its move set yet, but its horn's damage is already
         * settled so the `foal` phase has one number less to invent. Named here rather
         * than reusing [NONE] so a foal that later gains the charge deals its own [1],
         * not the adult's six.
         */
        val FOAL = AttackProfile(emptySet(), Charge.FOAL_CHARGE_DAMAGE)
    }
}

/**
 * Who a horned entity's attacks pass through unharmed.
 *
 * Shared -- the charge consults it now, and the stomp and the kick will consult the very
 * same predicate when they land, so a herd cannot gore itself and all three attacks agree
 * on who is kin. The rule is membership in the herd, which is exactly [HornedEntity] (the
 * base of both the adult and the foal) and nothing else. A player or a vanilla mob caught
 * in an attack volume is *not* exempt; running them through is the intended, indiscriminate
 * behavior.
 *
 * The type test lives in one place so a later herd member is spared by every attack at
 * once. Its in-world behavior is pinned by a gametest, since a bare `is` check cannot be
 * exercised without spawning the entities it discriminates between.
 */
object AttackExemption {
    fun isExempt(target: Entity): Boolean = target is HornedEntity
}

/**
 * Which attack the geometry permits, as a pure function of range and bearing.
 *
 * It takes no entity, no target and no disposition, and it never asks *why* the
 * unicorn has a target. An angry unicorn and a territorial one pick their attack the
 * same way; what differs is only whether they have a target at all, and what the
 * reposition goal is allowed to do about it. Keeping that out of here is what makes
 * the whole table testable without a world.
 *
 * The dead bands -- 4 to 6 blocks in front, 3 to 6 behind -- are deliberate. Nothing
 * is legal there, and [RepositionGoal] is what escapes them. Do not close them by
 * widening an attack's range.
 */
object AttackSelector {

    /** Half-angle of the front cone, and of the rear cone about the reverse facing. */
    const val CONE_DEGREES = 60.0f

    /** The charge's band. Inclusive at both ends. */
    const val CHARGE_MIN_RANGE = 6.0
    const val CHARGE_MAX_RANGE = 12.0

    /** Not yet reachable: no profile names STOMP or KICK. See [AttackProfile]. */
    const val STOMP_MAX_RANGE = 4.0
    const val KICK_MAX_RANGE = 3.0

    /**
     * After any attack's pose ends, how long before the next may start.
     *
     * Distinct from [Attack.cooldownTicks] in both length and in when it begins. This
     * one exists so a unicorn cannot chain a kick straight onto the end of a charge,
     * and it is short enough that the pause reads as a beat rather than as a stall.
     */
    const val GLOBAL_LOCKOUT_TICKS = 10

    /** Which cone [relativeBearingDegrees] falls in. Dead ahead is zero. */
    fun cone(relativeBearingDegrees: Float): Cone {
        val off = MathHelper.abs(MathHelper.wrapDegrees(relativeBearingDegrees))
        return when {
            off <= CONE_DEGREES -> Cone.FRONT
            off >= 180.0f - CONE_DEGREES -> Cone.REAR
            else -> Cone.FLANK
        }
    }

    /** Whether the geometry alone permits [attack], ignoring move sets and cooldowns. */
    fun isLegal(attack: Attack, range: Double, relativeBearingDegrees: Float): Boolean {
        val cone = cone(relativeBearingDegrees)
        return when (attack) {
            Attack.CHARGE -> cone == Cone.FRONT && range in CHARGE_MIN_RANGE..CHARGE_MAX_RANGE
            Attack.STOMP -> cone == Cone.FRONT && range <= STOMP_MAX_RANGE
            Attack.KICK -> cone == Cone.REAR && range <= KICK_MAX_RANGE
        }
    }

    /**
     * The attack this geometry permits, or null if none does.
     *
     * No two attacks overlap -- the charge and the stomp share a cone but not a range,
     * and the kick is behind -- so [Attack]'s declaration order settles a tie that
     * cannot arise. Restricting to [moves] last means a foal in stomp range simply has
     * nothing legal, and repositions.
     */
    fun select(range: Double, relativeBearingDegrees: Float, moves: Set<Attack>): Attack? =
        Attack.entries.firstOrNull { it in moves && isLegal(it, range, relativeBearingDegrees) }
}

/**
 * How far [to] is from [from], ignoring height.
 *
 * Horizontal, because every cone and every range in [AttackSelector] is measured in the
 * plane the unicorn runs in. A player standing on a two-block pillar six blocks away is
 * six blocks away, and a charge at them is legal whether or not it can reach.
 */
fun horizontalRange(from: Entity, to: Entity): Double {
    val dx = to.x - from.x
    val dz = to.z - from.z
    return Math.sqrt(dx * dx + dz * dz)
}

/**
 * Where [to] lies relative to [from]'s facing, in degrees; zero is dead ahead.
 *
 * Off bodyYaw, not headYaw. A unicorn's head swings constantly under its look goals,
 * and an attack cone hung off the head would flicker between legal and illegal several
 * times a second while the body stood still. The body is what charges.
 */
fun relativeBearing(from: LivingEntity, to: Entity): Float {
    val dx = to.x - from.x
    val dz = to.z - from.z
    val bearing = (MathHelper.atan2(dz, dx) * MathHelper.DEGREES_PER_RADIAN).toFloat() - 90.0f
    return MathHelper.wrapDegrees(bearing - from.bodyYaw)
}
