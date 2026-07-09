package org.gamenet.minecraft.robot

import net.fabricmc.api.ModInitializer
import net.fabricmc.fabric.api.`object`.builder.v1.entity.FabricDefaultAttributeRegistry
import net.minecraft.entity.EntityType
import net.minecraft.entity.SpawnGroup
import net.minecraft.registry.Registries
import net.minecraft.registry.Registry
import net.minecraft.util.Identifier
import org.gamenet.minecraft.robot.entity.BabyUnicornEntity
import org.gamenet.minecraft.robot.entity.RobotEntity
import org.gamenet.minecraft.robot.entity.StickFigureEntity
import org.gamenet.minecraft.robot.entity.UnicornEntity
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

    val STICK_FIGURE: EntityType<StickFigureEntity> = Registry.register(
        Registries.ENTITY_TYPE,
        Identifier.of(MOD_ID, "stick_figure"),
        EntityType.Builder.create(::StickFigureEntity, SpawnGroup.CREATURE)
            .dimensions(0.6f, 1.95f)
            .build("stick_figure"),
    )

    // Taller and much longer than the bipeds. The horn overhangs the hitbox,
    // as a horse's head does in vanilla.
    val UNICORN: EntityType<UnicornEntity> = Registry.register(
        Registries.ENTITY_TYPE,
        Identifier.of(MOD_ID, "unicorn"),
        EntityType.Builder.create(::UnicornEntity, SpawnGroup.CREATURE)
            .dimensions(1.4f, 1.6f)
            .build("unicorn"),
    )

    // The foal's horn tip reaches 1.75 blocks, so it overhangs this hitbox by
    // more than the adult's does. That is what a big head on a small body costs.
    val BABY_UNICORN: EntityType<BabyUnicornEntity> = Registry.register(
        Registries.ENTITY_TYPE,
        Identifier.of(MOD_ID, "baby_unicorn"),
        EntityType.Builder.create(::BabyUnicornEntity, SpawnGroup.CREATURE)
            .dimensions(0.7f, 1.0f)
            .build("baby_unicorn"),
    )

    override fun onInitialize() {
        FabricDefaultAttributeRegistry.register(ROBOT, RobotEntity.createRobotAttributes())
        FabricDefaultAttributeRegistry.register(
            STICK_FIGURE, StickFigureEntity.createStickFigureAttributes(),
        )
        FabricDefaultAttributeRegistry.register(
            UNICORN, UnicornEntity.createUnicornAttributes(),
        )
        FabricDefaultAttributeRegistry.register(
            BABY_UNICORN, BabyUnicornEntity.createBabyUnicornAttributes(),
        )
        logger.info("Robot initialized")
    }
}
