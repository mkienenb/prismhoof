package org.gamenet.minecraft.prismhoof.entity

import io.kotest.core.spec.style.ShouldSpec
import io.kotest.matchers.shouldBe

/**
 * The charge's impact bookkeeping, checked without a world.
 *
 * The two pieces a spec can reach are pure: the per-entity hit set ([ChargeHitSet]) and
 * the damage a profile carries ([AttackProfile]). Both are plain data with no Minecraft
 * behind them, so the dedup, the exemption and the adult-vs-foal amount are all pinned here
 * rather than inferred from a unicorn running past a camera. The in-world wiring -- that the
 * horn box actually finds a victim, that the damage is attributed, that a horned entity is
 * spared -- is `ChargeImpactGameTest`'s job, because a live entity is the one thing this
 * cannot supply.
 */
class ChargeImpactSpec : ShouldSpec({

    context("the per-charge hit set") {
        should("strike a given entity exactly once, however many ticks offer it") {
            val hits = ChargeHitSet()
            hits.claim(42, exempt = false) shouldBe true
            hits.claim(42, exempt = false) shouldBe false
            hits.claim(42, exempt = false) shouldBe false
            hits.size shouldBe 1
        }

        should("key per entity, so a second victim is struck on its own account") {
            // The indiscriminate rule, falling out of the structure: a bystander with its
            // own id is hit even while the target's id is already spent.
            val hits = ChargeHitSet()
            hits.claim(1, exempt = false) shouldBe true
            hits.claim(2, exempt = false) shouldBe true
            hits.claim(1, exempt = false) shouldBe false
            hits.size shouldBe 2
        }

        should("clear when the pose ends, so the next charge may strike the same entity") {
            val hits = ChargeHitSet()
            hits.claim(7, exempt = false) shouldBe true
            hits.clear()
            hits.contains(7) shouldBe false
            hits.claim(7, exempt = false) shouldBe true
        }
    }

    context("the exemption, folded into the hit set") {
        should("never strike an exempt entity, and never record it") {
            val hits = ChargeHitSet()
            hits.claim(9, exempt = true) shouldBe false
            hits.contains(9) shouldBe false
            hits.size shouldBe 0
        }

        should("leave that id claimable, since an exempt offer stores nothing") {
            val hits = ChargeHitSet()
            hits.claim(9, exempt = true) shouldBe false
            hits.claim(9, exempt = false) shouldBe true
        }
    }

    context("the charge damage, read off the profile and never off the type") {
        should("skewer for the adult's six and dent for the foal's one") {
            AttackProfile.ADULT.chargeDamage shouldBe Charge.ADULT_CHARGE_DAMAGE
            AttackProfile.FOAL.chargeDamage shouldBe Charge.FOAL_CHARGE_DAMAGE
            Charge.ADULT_CHARGE_DAMAGE shouldBe 6.0f
            Charge.FOAL_CHARGE_DAMAGE shouldBe 1.0f
        }

        should("let the adult charge and hold the foal to a horn it cannot yet swing") {
            (Attack.CHARGE in AttackProfile.ADULT.moves) shouldBe true
            (Attack.CHARGE in AttackProfile.FOAL.moves) shouldBe false
        }
    }
})
