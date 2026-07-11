package org.gamenet.minecraft.prismhoof.entity

import net.minecraft.entity.EntityType
import net.minecraft.entity.ai.goal.LookAroundGoal
import net.minecraft.entity.ai.goal.LookAtEntityGoal
import net.minecraft.entity.ai.goal.SwimGoal
import net.minecraft.entity.ai.goal.WanderAroundFarGoal
import net.minecraft.entity.attribute.DefaultAttributeContainer
import net.minecraft.entity.attribute.EntityAttributes
import net.minecraft.entity.mob.MobEntity
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.world.World

/**
 * A foal. Its own entity type rather than an `isBaby()` flag on [UnicornEntity]:
 * that flag lives on PassiveEntity, and the unicorn is a PathAwareEntity with no
 * breeding or growth to hang it off. Summon it directly.
 */
class BabyUnicornEntity(type: EntityType<out BabyUnicornEntity>, world: World) :
    HornedEntity(type, world, HORN, REAR, SWIM_SINK, DAZE) {

    /**
     * No charge yet -- its move set is empty until the `foal` phase -- but its horn's
     * damage is already settled at one. A property on the profile, not a type check: the
     * strike reads the number and never asks whether it is a foal.
     */
    override val attackProfile = AttackProfile.FOAL

    override fun initGoals() {
        goalSelector.add(0, SwimGoal(this))
        // See UnicornEntity: above wander and look, so the pose holds the anchors.
        goalSelector.add(1, RainbowPoseGoal(this))
        // Quicker and more curious than the adult: it wanders faster and notices
        // players from further off.
        goalSelector.add(2, WanderAroundFarGoal(this, 1.4))
        goalSelector.add(3, LookAtEntityGoal(this, PlayerEntity::class.java, 12.0f))
        goalSelector.add(4, LookAroundGoal(this))
    }

    companion object {
        // BabyUnicornModel's head pivot is (0, 10, -5); its horn_nub cuboid centres
        // on (0, -13, -5) from there. See HornedEntity.Horn for the unit conversion.
        private val HORN = Horn(
            neckUp = 0.875,         // (24 - 10) / 16
            neckForward = 0.3125,   // 5 / 16, along the facing
            hornUp = 0.8125,        // 13 / 16, above the head pivot
            hornForward = 0.3125,   // 5 / 16, ahead of the head pivot
            // A quarter of the adult's sparkle rate: it averages 48 ticks between
            // motes -- one every 2.4s -- against the adult's 12. The shell is
            // tighter and the motes smaller too; the horn is a 4px nub, and the
            // adult's numbers around it read as a cloud with a foal inside.
            minTicks = 32,
            jitterTicks = 32,
            inner = 0.07,
            outer = 0.16,
            dustScale = 0.55f,
        )

        /**
         * The foal's star orbit. See `UnicornEntity.DAZE` for the reasoning.
         *
         * Scaled off the adult's rather than shrunk by eye, and carried forward off the
         * neck the same way. A foal's head sits 0.875 up, so the orbit floats around 1.9
         * blocks -- below a player's eyeline, where the adult's is above it.
         *
         * The stars shrink faster than the orbit does. At the adult's proportion three of
         * them would meet, and a foal would be wearing a solid halo.
         */
        private val DAZE = Daze(
            ringUp = 0.95,
            ringForward = 0.30,
            ringRadius = 0.30,
            starHalfSize = 0.16,
        )

        // BabyUnicornModel's hind leg pivots are (+-2.5, 14, 3), hooves on y=24: the
        // hip rides 10px up and 3px back, over two 5px segments hinged at y=19.
        private val REAR = Rear(
            pivotUp = 0.625,     // (24 - 14) / 16
            pivotBack = 0.1875,  // 3 / 16, behind the facing
            // One of ten, against the adult's one and a half of fourteen. Held to
            // the same fraction of the leg, so both fold their hocks by about the
            // same angle.
            sink = 0.0625,       // 1 / 16
        )

        // See UnicornEntity.SWIM_SINK: the waterline lands at the entity origin, so
        // this is simply how far the barrel is pulled down toward it.
        //
        // The foal's barrel runs 10px to 15px above the hooves against the adult's
        // 14px to 22px, so the two sinks are not a scaling of one another and cannot
        // be derived from leg length or hip height -- only from where each barrel
        // sits. Six pixels leaves this one awash at the same point on its own barrel
        // that sixteen leaves the adult's.
        private const val SWIM_SINK = 0.375  // 6 / 16

        // Fragile and quick, which is what being small buys you. The attack damage is
        // declared but unreachable: the foal's move set is empty until the `foal` phase,
        // so it has nothing to hit with. See UnicornEntity for what is already upstream.
        fun createBabyUnicornAttributes(): DefaultAttributeContainer.Builder =
            MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 8.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.42)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 1.0)
    }
}
