package org.gamenet.minecraft.prismhoof.client

import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry
import org.gamenet.minecraft.prismhoof.PrismHoofMod
import org.gamenet.minecraft.prismhoof.client.model.BabyUnicornModel
import org.gamenet.minecraft.prismhoof.client.model.RobotModel
import org.gamenet.minecraft.prismhoof.client.model.StickFigureModel
import org.gamenet.minecraft.prismhoof.client.model.UnicornModel
import org.gamenet.minecraft.prismhoof.client.render.BabyUnicornEntityRenderer
import org.gamenet.minecraft.prismhoof.client.render.DazeStarsRenderer
import org.gamenet.minecraft.prismhoof.client.render.RainbowRibbonRenderer
import org.gamenet.minecraft.prismhoof.client.render.RobotEntityRenderer
import org.gamenet.minecraft.prismhoof.client.render.StickFigureEntityRenderer
import org.gamenet.minecraft.prismhoof.client.render.UnicornEntityRenderer

object PrismHoofModClient : ClientModInitializer {
    override fun onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(RobotModel.LAYER) {
            RobotModel.texturedModelData()
        }
        EntityRendererRegistry.register(PrismHoofMod.ROBOT, ::RobotEntityRenderer)

        EntityModelLayerRegistry.registerModelLayer(StickFigureModel.LAYER) {
            StickFigureModel.texturedModelData()
        }
        EntityRendererRegistry.register(PrismHoofMod.STICK_FIGURE, ::StickFigureEntityRenderer)

        EntityModelLayerRegistry.registerModelLayer(UnicornModel.LAYER) {
            UnicornModel.texturedModelData()
        }
        EntityRendererRegistry.register(PrismHoofMod.UNICORN, ::UnicornEntityRenderer)

        EntityModelLayerRegistry.registerModelLayer(BabyUnicornModel.LAYER) {
            BabyUnicornModel.texturedModelData()
        }
        EntityRendererRegistry.register(PrismHoofMod.BABY_UNICORN, ::BabyUnicornEntityRenderer)

        // The arc spans two entities, so it belongs to neither one's renderer. The ring of
        // stars belongs to one, but it is world-space geometry and a FeatureRenderer would
        // hand it the model's matrix -- see DazeStarsRenderer.
        RainbowRibbonRenderer.register()
        DazeStarsRenderer.register()
        PrismHoofMod.logger.info("PrismHoof client initialized")
    }
}
