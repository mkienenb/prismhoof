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
import net.minecraft.world.World

class UnicornEntity(type: EntityType<out UnicornEntity>, world: World) :
    HornedEntity(type, world, HORN) {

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

        fun createUnicornAttributes(): DefaultAttributeContainer.Builder =
            MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 20.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.35)
    }
}
