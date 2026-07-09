package org.gamenet.minecraft.robot.client.render

import net.minecraft.client.render.entity.EntityRendererFactory
import net.minecraft.client.render.entity.MobEntityRenderer
import net.minecraft.util.Identifier
import org.gamenet.minecraft.robot.RobotMod
import org.gamenet.minecraft.robot.client.model.UnicornModel
import org.gamenet.minecraft.robot.entity.UnicornEntity

class UnicornEntityRenderer(ctx: EntityRendererFactory.Context) :
    MobEntityRenderer<UnicornEntity, UnicornModel<UnicornEntity>>(
        ctx,
        UnicornModel(ctx.getPart(UnicornModel.LAYER)),
        // Wider shadow than the bipeds': the barrel is 8px across and the legs
        // stand 1px proud of it either side.
        0.7f,
    ) {

    override fun getTexture(entity: UnicornEntity): Identifier = TEXTURE

    private companion object {
        val TEXTURE: Identifier =
            Identifier.of(RobotMod.MOD_ID, "textures/entity/unicorn.png")
    }
}
