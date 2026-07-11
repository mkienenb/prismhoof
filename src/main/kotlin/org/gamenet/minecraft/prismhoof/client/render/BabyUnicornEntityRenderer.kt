package org.gamenet.minecraft.prismhoof.client.render

import net.minecraft.client.render.entity.EntityRendererFactory
import net.minecraft.util.Identifier
import org.gamenet.minecraft.prismhoof.PrismHoofMod
import org.gamenet.minecraft.prismhoof.client.model.BabyUnicornModel
import org.gamenet.minecraft.prismhoof.entity.BabyUnicornEntity

class BabyUnicornEntityRenderer(ctx: EntityRendererFactory.Context) :
    HornedEntityRenderer<BabyUnicornEntity, BabyUnicornModel<BabyUnicornEntity>>(
        ctx,
        BabyUnicornModel(ctx.getPart(BabyUnicornModel.LAYER)),
        // The barrel is 6px across and the legs stand 1px proud of it either
        // side, so the foal casts a shadow a little over half the adult's.
        0.4f,
    ) {

    override fun getTexture(entity: BabyUnicornEntity): Identifier = TEXTURE

    private companion object {
        val TEXTURE: Identifier =
            Identifier.of(PrismHoofMod.MOD_ID, "textures/entity/baby_unicorn.png")
    }
}
