package org.gamenet.minecraft.prismhoof.entity

/**
 * The victims a single charge has already run through, keyed by entity id.
 *
 * Keyed **per entity, not per target**. The charge's indiscriminate rule -- a player run
 * through on the way to the skeleton is hit on his own account -- falls out of the data
 * structure rather than out of a check: a set of ids holds at most one entry per entity,
 * so each is damaged at most once per charge by construction, and "hit twice" is not a
 * state this can even represent.
 *
 * The exemption is folded in here, at [claim], rather than left to the caller, so that
 * "an exempt entity is never hit" is a property the pure `ChargeImpactSpec` proves without
 * a world -- alongside the dedup -- rather than a convention that only the wiring honours.
 *
 * Cleared when the pose ends; see [ChargeAttackGoal].
 */
class ChargeHitSet {
    private val hit = HashSet<Int>()

    /**
     * Offer [entityId] for a hit. Returns true exactly once per entity per charge -- the
     * first time a non-exempt entity is seen -- and false ever after; and false always for
     * an exempt one, which is never recorded and so costs the set nothing.
     */
    fun claim(entityId: Int, exempt: Boolean): Boolean {
        if (exempt) return false
        return hit.add(entityId)
    }

    fun contains(entityId: Int): Boolean = entityId in hit

    val size: Int get() = hit.size

    fun clear() = hit.clear()
}
