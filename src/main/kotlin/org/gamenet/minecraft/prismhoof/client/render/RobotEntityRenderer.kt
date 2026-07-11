package org.gamenet.minecraft.prismhoof.client.render

import net.minecraft.client.render.entity.EntityRendererFactory
import net.minecraft.client.render.entity.MobEntityRenderer
import net.minecraft.util.Identifier
import org.gamenet.minecraft.prismhoof.PrismHoofMod
import org.gamenet.minecraft.prismhoof.client.model.RobotModel
import org.gamenet.minecraft.prismhoof.entity.RobotEntity

class RobotEntityRenderer(ctx: EntityRendererFactory.Context) :
    MobEntityRenderer<RobotEntity, RobotModel<RobotEntity>>(
        ctx,
        RobotModel(ctx.getPart(RobotModel.LAYER)),
        0.5f,
    ) {

    override fun getTexture(entity: RobotEntity): Identifier = TEXTURE

    private companion object {
        val TEXTURE: Identifier =
            Identifier.of(PrismHoofMod.MOD_ID, "textures/entity/robot.png")
    }
}
