package org.gamenet.minecraft.robot.client.render

import net.minecraft.client.render.entity.EntityRendererFactory
import net.minecraft.client.render.entity.MobEntityRenderer
import net.minecraft.util.Identifier
import org.gamenet.minecraft.robot.RobotMod
import org.gamenet.minecraft.robot.client.model.StickFigureModel
import org.gamenet.minecraft.robot.entity.StickFigureEntity

class StickFigureEntityRenderer(ctx: EntityRendererFactory.Context) :
    MobEntityRenderer<StickFigureEntity, StickFigureModel<StickFigureEntity>>(
        ctx,
        StickFigureModel(ctx.getPart(StickFigureModel.LAYER)),
        0.4f,
    ) {

    override fun getTexture(entity: StickFigureEntity): Identifier = TEXTURE

    private companion object {
        val TEXTURE: Identifier =
            Identifier.of(RobotMod.MOD_ID, "textures/entity/stick_figure.png")
    }
}
