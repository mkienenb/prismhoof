package org.gamenet.minecraft.robot.client

import net.fabricmc.api.ClientModInitializer
import org.gamenet.minecraft.robot.RobotMod

object RobotModClient : ClientModInitializer {
    override fun onInitializeClient() {
        RobotMod.logger.info("Robot client initialized")
    }
}
