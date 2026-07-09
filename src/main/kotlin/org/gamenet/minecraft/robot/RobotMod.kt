package org.gamenet.minecraft.robot

import net.fabricmc.api.ModInitializer
import net.fabricmc.fabric.api.`object`.builder.v1.entity.FabricDefaultAttributeRegistry
import net.minecraft.entity.EntityType
import net.minecraft.entity.SpawnGroup
import net.minecraft.registry.Registries
import net.minecraft.registry.Registry
import net.minecraft.util.Identifier
import org.gamenet.minecraft.robot.entity.RobotEntity
import org.slf4j.LoggerFactory

object RobotMod : ModInitializer {
    const val MOD_ID = "robot"

    val logger = LoggerFactory.getLogger(MOD_ID)

    val ROBOT: EntityType<RobotEntity> = Registry.register(
        Registries.ENTITY_TYPE,
        Identifier.of(MOD_ID, "robot"),
        EntityType.Builder.create(::RobotEntity, SpawnGroup.CREATURE)
            .dimensions(0.6f, 1.95f)
            .build("robot"),
    )

    override fun onInitialize() {
        FabricDefaultAttributeRegistry.register(ROBOT, RobotEntity.createRobotAttributes())
        logger.info("Robot initialized")
    }
}
