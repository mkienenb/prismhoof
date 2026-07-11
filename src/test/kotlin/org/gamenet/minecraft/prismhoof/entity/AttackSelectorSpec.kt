package org.gamenet.minecraft.prismhoof.entity

import io.kotest.core.spec.style.ShouldSpec
import io.kotest.matchers.shouldBe

/**
 * The attack geometry, checked without a world.
 *
 * [AttackSelector] takes a range and a bearing and nothing else -- no entity, no target,
 * no disposition -- which is what lets every boundary be walked from both sides here
 * rather than inferred from a unicorn's behavior on screen.
 *
 * Each boundary is tested *at* the edge and on either side of it, because every one of
 * them is inclusive and an off-by-a-hair would still let a charge look roughly right.
 */
class AttackSelectorSpec : ShouldSpec({

    /** The only move set that exists this phase; see `AttackProfile`. */
    val adult = setOf(Attack.CHARGE)

    context("the cones") {
        should("call anything within 60 degrees of the facing the front") {
            AttackSelector.cone(0.0f) shouldBe Cone.FRONT
            AttackSelector.cone(59.9f) shouldBe Cone.FRONT
            AttackSelector.cone(60.0f) shouldBe Cone.FRONT
            AttackSelector.cone(-60.0f) shouldBe Cone.FRONT
        }

        should("call anything within 60 degrees of the reverse facing the rear") {
            AttackSelector.cone(180.0f) shouldBe Cone.REAR
            AttackSelector.cone(120.0f) shouldBe Cone.REAR
            AttackSelector.cone(-120.0f) shouldBe Cone.REAR
            AttackSelector.cone(-179.9f) shouldBe Cone.REAR
        }

        should("call everything else the flank") {
            AttackSelector.cone(60.1f) shouldBe Cone.FLANK
            AttackSelector.cone(90.0f) shouldBe Cone.FLANK
            AttackSelector.cone(119.9f) shouldBe Cone.FLANK
            AttackSelector.cone(-90.0f) shouldBe Cone.FLANK
        }

        should("wrap, so a bearing expressed the long way round lands in the same cone") {
            AttackSelector.cone(360.0f) shouldBe Cone.FRONT
            AttackSelector.cone(-300.0f) shouldBe Cone.FRONT
            AttackSelector.cone(540.0f) shouldBe Cone.REAR
        }
    }

    context("the charge's range band") {
        should("be legal from 6 to 12 blocks inclusive, dead ahead") {
            AttackSelector.select(6.0, 0.0f, adult) shouldBe Attack.CHARGE
            AttackSelector.select(9.0, 0.0f, adult) shouldBe Attack.CHARGE
            AttackSelector.select(12.0, 0.0f, adult) shouldBe Attack.CHARGE
        }

        should("be illegal on either side of the band") {
            AttackSelector.select(5.99, 0.0f, adult) shouldBe null
            AttackSelector.select(12.01, 0.0f, adult) shouldBe null
        }

        should("be legal at the edge of the front cone and not a hair outside it") {
            AttackSelector.select(9.0, 60.0f, adult) shouldBe Attack.CHARGE
            AttackSelector.select(9.0, -60.0f, adult) shouldBe Attack.CHARGE
            AttackSelector.select(9.0, 60.1f, adult) shouldBe null
        }

        should("be illegal on the flank and behind, at every range in the band") {
            AttackSelector.select(9.0, 90.0f, adult) shouldBe null
            AttackSelector.select(9.0, 180.0f, adult) shouldBe null
        }
    }

    context("the dead bands") {
        should("leave a target 4 to 6 blocks in front with nothing legal") {
            // 4 is where the stomp's range ends and 6 is where the charge's begins, so
            // this gap is real and deliberate. RepositionGoal is what escapes it.
            AttackSelector.select(4.0, 0.0f, adult) shouldBe null
            AttackSelector.select(5.0, 0.0f, adult) shouldBe null
            AttackSelector.select(5.99, 0.0f, adult) shouldBe null
        }

        should("leave a target 3 to 6 blocks behind with nothing legal") {
            AttackSelector.select(3.0, 180.0f, adult) shouldBe null
            AttackSelector.select(5.0, 180.0f, adult) shouldBe null
        }
    }

    context("the move set") {
        should("veto an attack the geometry permits") {
            AttackSelector.isLegal(Attack.CHARGE, 9.0, 0.0f) shouldBe true
            AttackSelector.select(9.0, 0.0f, emptySet()) shouldBe null
        }

        should("never return the stomp or the kick, which no profile names yet") {
            val everyBearing = (-180..180 step 5).map { it.toFloat() }
            val everyRange = (0..20).map { it.toDouble() }
            for (bearing in everyBearing) {
                for (range in everyRange) {
                    val picked = AttackSelector.select(range, bearing, adult)
                    check(picked == null || picked == Attack.CHARGE) {
                        "$picked at $range blocks, bearing $bearing"
                    }
                }
            }
        }
    }

    context("the geometry the stomp and the kick will inherit") {
        // Asserted now because the boundaries are what carve the dead bands above, and
        // a phase that moves one of them must be made to move the band with it.
        should("put the stomp in the front cone at 4 blocks and no further") {
            AttackSelector.isLegal(Attack.STOMP, 4.0, 0.0f) shouldBe true
            AttackSelector.isLegal(Attack.STOMP, 4.01, 0.0f) shouldBe false
            AttackSelector.isLegal(Attack.STOMP, 2.0, 90.0f) shouldBe false
        }

        should("put the kick in the rear cone at 3 blocks and no further") {
            AttackSelector.isLegal(Attack.KICK, 3.0, 180.0f) shouldBe true
            AttackSelector.isLegal(Attack.KICK, 3.01, 180.0f) shouldBe false
            AttackSelector.isLegal(Attack.KICK, 2.0, 0.0f) shouldBe false
        }
    }
})
