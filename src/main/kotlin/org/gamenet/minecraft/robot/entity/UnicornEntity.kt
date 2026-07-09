package org.gamenet.minecraft.robot.entity

import net.minecraft.entity.EntityType
import net.minecraft.entity.ai.goal.LookAroundGoal
import net.minecraft.entity.ai.goal.LookAtEntityGoal
import net.minecraft.entity.ai.goal.SwimGoal
import net.minecraft.entity.ai.goal.WanderAroundFarGoal
import net.minecraft.entity.attribute.DefaultAttributeContainer
import net.minecraft.entity.attribute.EntityAttributes
import net.minecraft.entity.mob.MobEntity
import net.minecraft.entity.mob.PathAwareEntity
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.world.World

class UnicornEntity(type: EntityType<out UnicornEntity>, world: World) :
    PathAwareEntity(type, world) {

    override fun initGoals() {
        goalSelector.add(0, SwimGoal(this))
        // Wanders faster than the bipeds do -- the trot in UnicornModel.setAngles
        // is scaled by limbDistance, so a slow amble barely animates.
        goalSelector.add(1, WanderAroundFarGoal(this, 1.2))
        goalSelector.add(2, LookAtEntityGoal(this, PlayerEntity::class.java, 10.0f))
        goalSelector.add(3, LookAroundGoal(this))
    }

    companion object {
        fun createUnicornAttributes(): DefaultAttributeContainer.Builder =
            MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 20.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.35)
    }
}
