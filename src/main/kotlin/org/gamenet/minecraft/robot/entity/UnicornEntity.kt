package org.gamenet.minecraft.robot.entity

import net.minecraft.entity.EntityType
import net.minecraft.entity.ai.goal.LookAroundGoal
import net.minecraft.entity.ai.goal.LookAtEntityGoal
import net.minecraft.entity.ai.goal.SwimGoal
import net.minecraft.entity.ai.goal.WanderAroundFarGoal
import net.minecraft.entity.attribute.DefaultAttributeContainer
import net.minecraft.entity.attribute.EntityAttributes
import net.minecraft.entity.mob.MobEntity
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.registry.tag.FluidTags
import net.minecraft.world.World

class UnicornEntity(type: EntityType<out UnicornEntity>, world: World) :
    HornedEntity(type, world, HORN, REAR, SWIM_SINK) {

    override fun initGoals() {
        goalSelector.add(0, SwimGoal(this))
        // Above the wander and look goals: while a rainbow runs it must hold the
        // MOVE and LOOK controls, or the anchors drift and the arc shears.
        goalSelector.add(1, RainbowPoseGoal(this))
        // Wanders faster than the bipeds do -- the trot in UnicornModel.setAngles
        // is scaled by limbDistance, so a slow amble barely animates.
        goalSelector.add(2, WanderAroundFarGoal(this, 1.2))
        goalSelector.add(3, LookAtEntityGoal(this, PlayerEntity::class.java, 10.0f))
        goalSelector.add(4, LookAroundGoal(this))
    }

    /**
     * An adult stands taller than one block, so it wades through a puddle rather
     * than swimming it -- but [SwimGoal] bobs it off the bottom, which defeats the
     * inherited `!isOnGround` half of the test on its own. Requiring water in the
     * block *below* the one the hooves are in is a property of the pool and not of
     * the bob: a one-block pool can never satisfy it, at any point in the jump.
     *
     * The adult is drawn a full block down while paddling ([SWIM_SINK]), so getting
     * this wrong is not subtle -- the hooves punch through the seabed.
     */
    override fun isAfloat(): Boolean =
        super.isAfloat() && world.getFluidState(blockPos.down()).isIn(FluidTags.WATER)

    companion object {
        // UnicornModel's head pivot is (0, 3, -8); its horn_tip cuboid centres on
        // (0, -16, -11.5) from there. See HornedEntity.Horn for the unit conversion.
        private val HORN = Horn(
            neckUp = 1.3125,        // (24 - 3) / 16
            neckForward = 0.5,      // 8 / 16, along the facing
            hornUp = 1.0,           // 16 / 16, above the head pivot
            hornForward = 0.71875,  // 11.5 / 16, ahead of the head pivot
            // One sparkle every 0.4s to 0.75s, so the horn twinkles rather than smokes.
            minTicks = 8,
            jitterTicks = 8,
            // Sparkles hang in a shell around the tip, never on it. Blocks are metres,
            // so this is roughly 4 to 9 inches out.
            inner = 0.10,
            outer = 0.24,
            dustScale = 0.8f,
        )

        // UnicornModel's hind leg pivots are (+-3, 10, 5), and the hooves land on
        // y=24. So the hip rides 14px above the ground and 5px behind centre, and
        // the leg is two 7px segments hinged at y=17.
        private val REAR = Rear(
            pivotUp = 0.875,     // (24 - 10) / 16
            pivotBack = 0.3125,  // 5 / 16, behind the facing
            // Small, because the fold angle is acos(1 - sink/leg) and cosine is
            // flat near zero: every pixel of sink here costs several degrees at
            // the hock. Three pixels broke it to -76 degrees and read as a dog
            // sitting down. One and a half gives -53.
            sink = 0.09375,      // 1.5 / 16
        )

        // How far the model is drawn below the floating hitbox while paddling. See
        // HornedEntity.tiltSink for why this exists at all.
        //
        // Buoyancy settles the entity with the waterline at its *origin*, which is
        // the hooves -- so a part's height above the surface is just its height above
        // the hooves, less this. That is measured, not derived: with no sink at all
        // the hooves visibly dangle at the surface.
        //
        // The barrel runs 14px to 22px above the hooves. Sixteen pixels down puts the
        // waterline a shade above its underside, so the barrel is awash and the legs
        // are gone; the nose-up lean then lifts chest and neck clear and drives the
        // croup under. Nine pixels was not enough by half: it left the whole barrel
        // riding proud, which reads as a unicorn standing on the sea.
        private const val SWIM_SINK = 1.0  // 16 / 16

        fun createUnicornAttributes(): DefaultAttributeContainer.Builder =
            MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 20.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.35)
    }
}
