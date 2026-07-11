package org.gamenet.minecraft.prismhoof

import net.fabricmc.api.ModInitializer
import net.fabricmc.fabric.api.`object`.builder.v1.entity.FabricDefaultAttributeRegistry
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents
import net.minecraft.entity.EntityType
import net.minecraft.entity.SpawnGroup
import net.minecraft.item.Item
import net.minecraft.item.ItemGroups
import net.minecraft.item.SpawnEggItem
import net.minecraft.registry.Registries
import net.minecraft.registry.Registry
import net.minecraft.util.Identifier
import org.gamenet.minecraft.prismhoof.entity.BabyUnicornEntity
import org.gamenet.minecraft.prismhoof.entity.RobotEntity
import org.gamenet.minecraft.prismhoof.entity.StickFigureEntity
import org.gamenet.minecraft.prismhoof.entity.UnicornEntity
import org.slf4j.LoggerFactory

object PrismHoofMod : ModInitializer {
    const val MOD_ID = "prismhoof"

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

    // Creative-only spawn egg for the adult unicorn. Two-tone eggs draw from these
    // colors (cream base, magenta spots), so no texture is needed. In 1.21.1 the
    // SpawnEggItem ctor is (EntityType<out MobEntity>, primaryColor, secondaryColor,
    // Item.Settings) and items still register without a RegistryKey argument.
    val UNICORN_SPAWN_EGG: SpawnEggItem = Registry.register(
        Registries.ITEM,
        Identifier.of(MOD_ID, "unicorn_spawn_egg"),
        SpawnEggItem(UNICORN, 0xF8F0E0, 0xE060C0, Item.Settings()),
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
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.SPAWN_EGGS).register { entries ->
            entries.add(UNICORN_SPAWN_EGG)
        }
        logger.info("PrismHoof initialized")
    }
}
