package org.gamenet.minecraft.prismhoof.client.render

import net.minecraft.client.render.entity.EntityRendererFactory
import net.minecraft.client.render.entity.MobEntityRenderer
import net.minecraft.client.render.entity.model.EntityModel
import net.minecraft.client.util.math.MatrixStack
import net.minecraft.util.math.MathHelper
import net.minecraft.util.math.RotationAxis
import org.gamenet.minecraft.prismhoof.entity.HornedEntity

/**
 * Adds the leaning poses -- rearing, and paddling while afloat -- to a horned mob's
 * renderer.
 *
 * They are one gesture at two amplitudes: nose up, about the hip. The renderer asks
 * [HornedEntity.tiltRadians] for the sum rather than switching on which pose is
 * running, because [HornedEntity.swimAmount] already yields to the rear and the two
 * therefore cross-fade instead of stacking.
 *
 * The rear cannot be done in the model. `head`, `tail` and all four legs hang off
 * `root` rather than off `body`, so pitching `body` would rotate the barrel and
 * leave everything else standing where it was. Rotating here instead swings the
 * whole model.
 *
 * It swings about the **hip**. The obvious pivots are both wrong. The entity origin
 * sits at ground level under the barrel's centre, so turning there drives the hind
 * hooves a fifth of a block into the ground. Turning about the hind hooves instead
 * keeps them planted but hurls the hip backward -- at 40 degrees, most of a block --
 * and no hind-leg pose that still reaches the ground reads as anything but a
 * collapse. The hip is the joint a real rear actually turns about: it stays put, the
 * barrel and neck sweep up in front of it, and the hocks fold beneath it. That last
 * part is why the model then drops by [HornedEntity.Rear.sink] -- the folded leg is
 * shorter than the straight one, so the croup sits down as it bends.
 *
 * At this point in `render` the matrix is still in world axes: +Y up, one unit per
 * block. `setupTransforms` has already applied
 * `POSITIVE_Y.rotationDegrees(180 - bodyYaw)`, so local +Z points backward, which is
 * also the direction the model's +z runs. A positive rotation about X carries +Y
 * toward +Z, tilting the up-axis backward: nose up.
 *
 * [HornedEntity.hornTip] redoes all of this in entity space, where the lateral axis
 * runs the other way and the same pose needs the opposite sign. The order matters as
 * much as the sign -- rotate about the un-sunk hip, *then* sink -- and the two must
 * agree, or the horn sparkles visibly detach from the horn the moment a unicorn
 * rears. That halo is the tell-tale; it is known-good and already tracks the tip.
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

        val tilt = entity.tiltRadians(tickDelta)
        if (tilt <= 0.0f) return

        val spec = entity.rearGeometry()
        // Read bottom-up, as the matrix stack applies them: swing about the hip,
        // then let the whole animal settle by `sink` along world down. A rear sinks
        // because its hocks fold; a paddle sinks because buoyancy floats the hitbox
        // too high to look like swimming. See HornedEntity.tiltSink.
        matrices.translate(0.0, -entity.tiltSink(tickDelta), 0.0)
        matrices.translate(0.0, spec.pivotUp, spec.pivotBack)
        matrices.multiply(
            RotationAxis.POSITIVE_X.rotationDegrees(tilt * MathHelper.DEGREES_PER_RADIAN),
        )
        matrices.translate(0.0, -spec.pivotUp, -spec.pivotBack)
    }
}
