package org.gamenet.minecraft.robot.client

import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry
import org.gamenet.minecraft.robot.RobotMod
import org.gamenet.minecraft.robot.client.model.BabyUnicornModel
import org.gamenet.minecraft.robot.client.model.RobotModel
import org.gamenet.minecraft.robot.client.model.StickFigureModel
import org.gamenet.minecraft.robot.client.model.UnicornModel
import org.gamenet.minecraft.robot.client.render.BabyUnicornEntityRenderer
import org.gamenet.minecraft.robot.client.render.DazeStarsRenderer
import org.gamenet.minecraft.robot.client.render.HornBoxDebugRenderer
import org.gamenet.minecraft.robot.client.render.RainbowRibbonRenderer
import org.gamenet.minecraft.robot.client.render.RobotEntityRenderer
import org.gamenet.minecraft.robot.client.render.StickFigureEntityRenderer
import org.gamenet.minecraft.robot.client.render.UnicornEntityRenderer

object RobotModClient : ClientModInitializer {
    override fun onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(RobotModel.LAYER) {
            RobotModel.texturedModelData()
        }
        EntityRendererRegistry.register(RobotMod.ROBOT, ::RobotEntityRenderer)

        EntityModelLayerRegistry.registerModelLayer(StickFigureModel.LAYER) {
            StickFigureModel.texturedModelData()
        }
        EntityRendererRegistry.register(RobotMod.STICK_FIGURE, ::StickFigureEntityRenderer)

        EntityModelLayerRegistry.registerModelLayer(UnicornModel.LAYER) {
            UnicornModel.texturedModelData()
        }
        EntityRendererRegistry.register(RobotMod.UNICORN, ::UnicornEntityRenderer)

        EntityModelLayerRegistry.registerModelLayer(BabyUnicornModel.LAYER) {
            BabyUnicornModel.texturedModelData()
        }
        EntityRendererRegistry.register(RobotMod.BABY_UNICORN, ::BabyUnicornEntityRenderer)

        // The arc spans two entities, so it belongs to neither one's renderer. The ring of
        // stars belongs to one, but it is world-space geometry and a FeatureRenderer would
        // hand it the model's matrix -- see DazeStarsRenderer.
        RainbowRibbonRenderer.register()
        DazeStarsRenderer.register()
        // A developer aid, gated behind HornBoxDebugRenderer.FORCED_FOR_TESTING_DO_NOT_COMMIT:
        // registers nothing while that is false, so it is inert in shipped builds.
        HornBoxDebugRenderer.register()
        RobotMod.logger.info("Robot client initialized")
    }
}
