package org.gamenet.minecraft.robot.client.render

import net.minecraft.client.render.entity.EntityRendererFactory
import net.minecraft.client.render.entity.MobEntityRenderer
import net.minecraft.util.Identifier
import org.gamenet.minecraft.robot.RobotMod
import org.gamenet.minecraft.robot.client.model.BabyUnicornModel
import org.gamenet.minecraft.robot.entity.BabyUnicornEntity

class BabyUnicornEntityRenderer(ctx: EntityRendererFactory.Context) :
    MobEntityRenderer<BabyUnicornEntity, BabyUnicornModel<BabyUnicornEntity>>(
        ctx,
        BabyUnicornModel(ctx.getPart(BabyUnicornModel.LAYER)),
        // The barrel is 6px across and the legs stand 1px proud of it either
        // side, so the foal casts a shadow a little over half the adult's.
        0.4f,
    ) {

    override fun getTexture(entity: BabyUnicornEntity): Identifier = TEXTURE

    private companion object {
        val TEXTURE: Identifier =
            Identifier.of(RobotMod.MOD_ID, "textures/entity/baby_unicorn.png")
    }
}
