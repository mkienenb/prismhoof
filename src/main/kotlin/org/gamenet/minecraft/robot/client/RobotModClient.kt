package org.gamenet.minecraft.robot.client

import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry
import org.gamenet.minecraft.robot.RobotMod
import org.gamenet.minecraft.robot.client.model.RobotModel
import org.gamenet.minecraft.robot.client.render.RobotEntityRenderer

object RobotModClient : ClientModInitializer {
    override fun onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(RobotModel.LAYER) {
            RobotModel.texturedModelData()
        }
        EntityRendererRegistry.register(RobotMod.ROBOT, ::RobotEntityRenderer)
        RobotMod.logger.info("Robot client initialized")
    }
}
