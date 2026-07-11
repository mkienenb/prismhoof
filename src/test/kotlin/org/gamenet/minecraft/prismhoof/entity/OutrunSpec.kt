package org.gamenet.minecraft.prismhoof.entity

import io.kotest.core.spec.style.ShouldSpec
import io.kotest.matchers.doubles.shouldBeGreaterThan
import io.kotest.matchers.doubles.shouldBeGreaterThanOrEqual

/**
 * The outrun arithmetic, checked without a world.
 *
 * The in-client complaint was that a unicorn could not shake a baby zombie: at the old
 * movement speed of 0.35 it was a near-tie with the ~0.345 a baby zombie effectively runs,
 * so "move a little, get caught, move a little, get caught." This pins the margin the
 * bumped [UnicornEntity.ADULT_MOVEMENT_SPEED] buys, so the numbers cannot silently drift
 * back to a tie. The behavioral proof -- a fleeing unicorn ticked in a world actually
 * out-distancing a pursuer of that speed -- lives in `OutrunGameTest`.
 */
class OutrunSpec : ShouldSpec({

    // A baby zombie's ground speed is the adult zombie's GENERIC_MOVEMENT_SPEED lifted by the
    // baby speed modifier. Both are vanilla constants (net.minecraft ZombieEntity): the base is
    // 0.23, and ZombieEntity.BABY_SPEED_BONUS applies +0.5 as a multiplicative percent modifier.
    val adultZombieSpeed = 0.23
    val babySpeedBonus = 0.5
    val babyZombieSpeed = adultZombieSpeed * (1.0 + babySpeedBonus) // 0.345

    // The old value, kept only to document what "near-tie" meant and that the fix moved off it.
    val oldUnicornSpeed = 0.35

    context("the adult unicorn's movement speed") {
        should("clearly beat a baby zombie's, not tie it") {
            UnicornEntity.ADULT_MOVEMENT_SPEED shouldBeGreaterThan babyZombieSpeed
            // A clear margin, not a hair: at least a tenth of a block per attribute-unit over the
            // baby zombie, so the gap actually opens on open ground instead of merely holding.
            (UnicornEntity.ADULT_MOVEMENT_SPEED - babyZombieSpeed) shouldBeGreaterThanOrEqual 0.10
        }

        should("have moved off the old near-tie of 0.35") {
            // 0.35 cleared 0.345 by only 0.005 -- positive on paper, a tie the zombie erased in
            // practice. The new value is a real margin above both the zombie and that old value.
            (oldUnicornSpeed - babyZombieSpeed) shouldBeGreaterThan 0.0
            UnicornEntity.ADULT_MOVEMENT_SPEED shouldBeGreaterThan oldUnicornSpeed
        }
    }
})
