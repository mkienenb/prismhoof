package org.gamenet.minecraft.robot.client.render

import net.minecraft.client.render.entity.EntityRendererFactory
import net.minecraft.client.render.entity.MobEntityRenderer
import net.minecraft.util.Identifier
import org.gamenet.minecraft.robot.RobotMod
import org.gamenet.minecraft.robot.client.model.RobotModel
import org.gamenet.minecraft.robot.entity.RobotEntity

class RobotEntityRenderer(ctx: EntityRendererFactory.Context) :
    MobEntityRenderer<RobotEntity, RobotModel<RobotEntity>>(
        ctx,
        RobotModel(ctx.getPart(RobotModel.LAYER)),
        0.5f,
    ) {

    override fun getTexture(entity: RobotEntity): Identifier = TEXTURE

    private companion object {
        val TEXTURE: Identifier =
            Identifier.of(RobotMod.MOD_ID, "textures/entity/robot.png")
    }
}
