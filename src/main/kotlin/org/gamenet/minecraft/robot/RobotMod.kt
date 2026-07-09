package org.gamenet.minecraft.robot

import net.fabricmc.api.ModInitializer
import org.slf4j.LoggerFactory

object RobotMod : ModInitializer {
    const val MOD_ID = "robot"

    val logger = LoggerFactory.getLogger(MOD_ID)

    override fun onInitialize() {
        logger.info("Robot initialized")
    }
}
