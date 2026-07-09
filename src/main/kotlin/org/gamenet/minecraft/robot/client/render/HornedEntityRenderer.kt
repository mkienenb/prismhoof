package org.gamenet.minecraft.robot.client.render

import net.minecraft.client.render.entity.EntityRendererFactory
import net.minecraft.client.render.entity.MobEntityRenderer
import net.minecraft.client.render.entity.model.EntityModel
import net.minecraft.client.util.math.MatrixStack
import net.minecraft.util.math.RotationAxis
import org.gamenet.minecraft.robot.entity.HornedEntity

/**
 * Adds the rearing pose to a horned mob's renderer.
 *
 * The rear cannot be done in the model. `head`, `tail` and all four legs hang off
 * `root` rather than off `body`, so pitching `body` would rotate the barrel and
 * leave everything else standing where it was. Rotating here instead swings the
 * whole model, and does it about the entity origin -- which sits at the feet, so
 * the unicorn pivots up onto its hind hooves the way a real rear works.
 *
 * The sign is not arbitrary. `setupTransforms` has already applied
 * `POSITIVE_Y.rotationDegrees(180 - bodyYaw)`, so at bodyYaw 0 -- an entity facing
 * world +Z -- local +Z points backward. A positive rotation about X carries +Y
 * toward +Z, tilting the up-axis backward: nose up. [HornedEntity.hornTip] redoes
 * this rotation in entity space, where the lateral axis runs the other way and the
 * same pose needs the opposite sign.
 */
abstract class HornedEntityRenderer<T : HornedEntity, M : EntityModel<T>>(
    ctx: EntityRendererFactory.Context,
    model: M,
    shadowRadius: Float,
) : MobEntityRenderer<T, M>(ctx, model, shadowRadius) {

    override fun setupTransforms(
        entity: T,
        matrices: MatrixStack,
        animationProgress: Float,
        bodyYaw: Float,
        tickDelta: Float,
        scale: Float,
    ) {
        super.setupTransforms(entity, matrices, animationProgress, bodyYaw, tickDelta, scale)

        val rear = entity.rearAmount(tickDelta)
        if (rear <= 0.0f) return
        matrices.multiply(
            RotationAxis.POSITIVE_X.rotationDegrees(rear * HornedEntity.REAR_MAX_DEGREES),
        )
    }
}
