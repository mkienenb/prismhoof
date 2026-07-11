package org.gamenet.minecraft.prismhoof.client.render

import net.minecraft.client.render.entity.EntityRendererFactory
import net.minecraft.util.Identifier
import org.gamenet.minecraft.prismhoof.PrismHoofMod
import org.gamenet.minecraft.prismhoof.client.model.UnicornModel
import org.gamenet.minecraft.prismhoof.entity.UnicornEntity

class UnicornEntityRenderer(ctx: EntityRendererFactory.Context) :
    HornedEntityRenderer<UnicornEntity, UnicornModel<UnicornEntity>>(
        ctx,
        UnicornModel(ctx.getPart(UnicornModel.LAYER)),
        // Wider shadow than the bipeds': the barrel is 8px across and the legs
        // stand 1px proud of it either side.
        0.7f,
    ) {

    override fun getTexture(entity: UnicornEntity): Identifier = TEXTURE

    private companion object {
        val TEXTURE: Identifier =
            Identifier.of(PrismHoofMod.MOD_ID, "textures/entity/unicorn.png")
    }
}
