package org.gamenet.minecraft.robot.client.model

import net.minecraft.client.model.Dilation
import net.minecraft.client.model.ModelData
import net.minecraft.client.model.ModelPart
import net.minecraft.client.model.ModelPartBuilder
import net.minecraft.client.model.ModelTransform
import net.minecraft.client.model.TexturedModelData
import net.minecraft.client.render.entity.model.EntityModelLayer
import net.minecraft.client.render.entity.model.SinglePartEntityModel
import net.minecraft.util.Identifier
import net.minecraft.util.math.MathHelper
import org.gamenet.minecraft.robot.entity.HornedEntity

/**
 * Generated from models/unicorn.blend (previewed) and the box spec. Do not hand-edit box coordinates;
 * regenerate with models/gen_unicorn_model.py. Texture: 128x64
 * (packed rows use 51px of 64px).
 */
class UnicornModel<T : HornedEntity>(private val root: ModelPart) :
    SinglePartEntityModel<T>() {

    private val body = root.getChild("body")
    private val head = root.getChild("head")
    private val tail = root.getChild("tail")
    private val legFrontLeft = root.getChild("legFrontLeft")
    private val legFrontRight = root.getChild("legFrontRight")
    private val legBackLeft = root.getChild("legBackLeft")
    private val legBackRight = root.getChild("legBackRight")

    override fun getPart(): ModelPart = root

    override fun setAngles(
        entity: T, limbAngle: Float, limbDistance: Float,
        animationProgress: Float, headYaw: Float, headPitch: Float,
    ) {
        // Neck, skull, horn and mane are one part hinged at the withers, so
        // tracking the look vector swings the whole head and neck together.
        head.yaw = headYaw * DEG_TO_RAD
        head.pitch = headPitch * DEG_TO_RAD

        // Trot, not a walk: the diagonal pairs move together.
        val phase = limbAngle * 0.6662f
        val swing = MathHelper.cos(phase)

        legFrontLeft.pitch = swing * LEG_SWING * limbDistance
        legBackRight.pitch = swing * LEG_SWING * limbDistance
        legFrontRight.pitch = -swing * LEG_SWING * limbDistance
        legBackLeft.pitch = -swing * LEG_SWING * limbDistance

        // The barrel rises and falls twice per stride -- once per diagonal
        // beat. Legs keep their own pivots, so the hooves stay planted.
        val bob = MathHelper.cos(phase * 2.0f) * 0.6f * limbDistance
        body.pivotY = bob
        head.pivotY = NECK_Y + bob
        tail.pivotY = TAIL_Y + bob

        // A nod on every stride, and the head swings a little against the body.
        head.pitch += swing * 0.05f * limbDistance
        head.yaw += swing * 0.0524f * limbDistance
        body.yaw = -swing * 0.0349f * limbDistance

        // Tail carried clear of the croup, swishing on its own clock so it never
        // falls into step with the legs.
        tail.pitch = TAIL_LIFT + MathHelper.cos(phase * 2.0f) * 0.12f * limbDistance
        tail.yaw = MathHelper.cos(animationProgress * 0.13f) * 0.18f

        // Idle: a slow graze. Fades out as soon as it starts moving.
        val idle = MathHelper.cos(animationProgress * 0.06f) * (1.0f - limbDistance)
        head.pitch += idle * 0.18f
        head.roll = idle * 0.05f
        body.roll = idle * 0.01f

        // Rearing, while a rainbow runs. The renderer swings the whole model about
        // the feet -- head, tail and legs all hang off root rather than off body, so
        // there is no single part here that could do it. What is left is the legs:
        // front ones would otherwise point straight out ahead of the chest, so
        // counter-rotate them most of the way back down, staggered so the pair does
        // not read as one welded limb. The tail drops clear of the ground the barrel
        // is now leaning over.
        val rear = entity.rearAmount(1.0f)
        if (rear > 0.0f) {
            val rearRad = rear * REAR_MAX_RAD
            legFrontLeft.pitch = rearRad * FRONT_LEG_TUCK
            legFrontRight.pitch = rearRad * (FRONT_LEG_TUCK - FRONT_LEG_STAGGER)
            legBackLeft.pitch = rearRad * BACK_LEG_BEND
            legBackRight.pitch = rearRad * BACK_LEG_BEND
            tail.pitch = TAIL_LIFT - rearRad * TAIL_DROP
        }
    }

    companion object {
        const val DEG_TO_RAD = 0.017453292f  // PI / 180
        const val LEG_SWING = 0.6981f  // 40 deg
        const val NECK_Y = 3.0f  // the withers; head.rp.y
        const val TAIL_Y = 3.0f  // the dock; tail.rp.y
        const val TAIL_LIFT = 0.15f  // carried a little away from the croup

        // 40 deg, matching HornedEntity.REAR_MAX_DEGREES. Duplicated because a
        // const val cannot compute a conversion, and nothing links the two.
        const val REAR_MAX_RAD = 0.6981f
        const val FRONT_LEG_TUCK = 0.55f  // of the rear angle, folded back under
        const val FRONT_LEG_STAGGER = 0.18f  // so the forelegs are not welded
        const val BACK_LEG_BEND = 0.15f  // hocks give a little under the load
        const val TAIL_DROP = 0.45f

        val LAYER: EntityModelLayer =
            EntityModelLayer(Identifier.of("robot", "unicorn"), "main")

        fun texturedModelData(): TexturedModelData {
            val modelData = ModelData()
            val root = modelData.root

            root.addChild(
                "body",
                ModelPartBuilder.create()
                    .uv(0, 0)
                    .cuboid(-4.0f, 2.0f, -8.0f, 8.0f, 8.0f, 16.0f)  // barrel
                    .uv(40, 24)
                    .cuboid(-3.5f, 2.5f, -11.0f, 7.0f, 7.0f, 3.0f, Dilation(-0.01f))  // chest
                    .uv(22, 36)
                    .cuboid(-3.5f, 2.5f, 8.0f, 7.0f, 6.0f, 2.0f, Dilation(-0.01f))  // croup
                ,
                ModelTransform.pivot(0.0f, 0.0f, 0.0f),
            )

            root.addChild(
                "head",
                ModelPartBuilder.create()
                    .uv(48, 0)
                    .cuboid(-2.5f, -5.0f, -4.0f, 5.0f, 6.0f, 6.0f)  // neck0
                    .uv(68, 24)
                    .cuboid(-2.0f, -9.0f, -6.0f, 4.0f, 5.0f, 4.0f, Dilation(-0.01f))  // neck1
                    .uv(16, 24)
                    .cuboid(-2.5f, -10.0f, -12.0f, 5.0f, 4.0f, 7.0f, Dilation(-0.02f))  // skull
                    .uv(16, 45)
                    .cuboid(-2.0f, -8.5f, -14.5f, 4.0f, 3.0f, 3.0f, Dilation(-0.03f))  // muzzle
                    .uv(72, 45)
                    .cuboid(-2.6f, -9.0f, -10.5f, 1.0f, 1.0f, 1.0f)  // eye_l
                    .uv(76, 45)
                    .cuboid(1.6f, -9.0f, -10.5f, 1.0f, 1.0f, 1.0f)  // eye_r
                    .uv(60, 45)
                    .cuboid(-2.0f, -12.0f, -8.0f, 1.0f, 2.0f, 1.0f)  // ear_l
                    .uv(64, 45)
                    .cuboid(1.0f, -12.0f, -8.0f, 1.0f, 2.0f, 1.0f)  // ear_r
                    .uv(42, 45)
                    .cuboid(-1.0f, -12.0f, -11.0f, 2.0f, 2.0f, 2.0f)  // horn_base
                    .uv(56, 45)
                    .cuboid(-0.5f, -15.0f, -11.5f, 1.0f, 3.0f, 1.0f, Dilation(-0.01f))  // horn_mid
                    .uv(68, 45)
                    .cuboid(-0.5f, -17.0f, -12.0f, 1.0f, 2.0f, 1.0f, Dilation(-0.02f))  // horn_tip
                    .uv(50, 45)
                    .cuboid(-0.5f, -12.0f, -9.0f, 1.0f, 2.0f, 2.0f)  // forelock
                    .uv(40, 36)
                    .cuboid(-0.5f, -10.5f, -6.0f, 1.0f, 4.0f, 4.0f)  // mane_poll
                    .uv(12, 36)
                    .cuboid(-0.5f, -9.5f, -2.0f, 1.0f, 5.0f, 4.0f, Dilation(-0.01f))  // crest_mid
                    .uv(50, 36)
                    .cuboid(-0.5f, -6.0f, 2.0f, 1.0f, 6.0f, 2.0f, Dilation(-0.02f))  // crest_low
                ,
                ModelTransform.pivot(0.0f, 3.0f, -8.0f),
            )

            root.addChild(
                "tail",
                ModelPartBuilder.create()
                    .uv(30, 45)
                    .cuboid(-1.5f, -1.0f, -1.0f, 3.0f, 3.0f, 3.0f)  // dock
                    .uv(60, 24)
                    .cuboid(-1.0f, 2.0f, -0.5f, 2.0f, 8.0f, 2.0f, Dilation(-0.01f))  // switch
                    .uv(56, 36)
                    .cuboid(-1.5f, 9.0f, -1.0f, 3.0f, 4.0f, 3.0f, Dilation(-0.02f))  // tuft
                ,
                ModelTransform.pivot(0.0f, 3.0f, 9.0f),
            )

            root.addChild(
                "legFrontLeft",
                ModelPartBuilder.create()
                    .uv(70, 0)
                    .cuboid(-2.0f, -1.0f, -2.0f, 4.0f, 8.0f, 4.0f)  // upper
                    .uv(84, 24)
                    .cuboid(-1.5f, 7.0f, -1.5f, 3.0f, 6.0f, 3.0f, Dilation(-0.01f))  // lower
                    .uv(68, 36)
                    .cuboid(-2.0f, 12.0f, -2.0f, 4.0f, 2.0f, 4.0f, Dilation(-0.02f))  // hoof
                ,
                ModelTransform.pivot(-3.0f, 10.0f, -5.0f),
            )

            root.addChild(
                "legFrontRight",
                ModelPartBuilder.create()
                    .uv(86, 0)
                    .cuboid(-2.0f, -1.0f, -2.0f, 4.0f, 8.0f, 4.0f)  // upper
                    .uv(96, 24)
                    .cuboid(-1.5f, 7.0f, -1.5f, 3.0f, 6.0f, 3.0f, Dilation(-0.01f))  // lower
                    .uv(84, 36)
                    .cuboid(-2.0f, 12.0f, -2.0f, 4.0f, 2.0f, 4.0f, Dilation(-0.02f))  // hoof
                ,
                ModelTransform.pivot(3.0f, 10.0f, -5.0f),
            )

            root.addChild(
                "legBackLeft",
                ModelPartBuilder.create()
                    .uv(102, 0)
                    .cuboid(-2.0f, -1.0f, -2.0f, 4.0f, 8.0f, 4.0f)  // upper
                    .uv(108, 24)
                    .cuboid(-1.5f, 7.0f, -1.5f, 3.0f, 6.0f, 3.0f, Dilation(-0.01f))  // lower
                    .uv(100, 36)
                    .cuboid(-2.0f, 12.0f, -2.0f, 4.0f, 2.0f, 4.0f, Dilation(-0.02f))  // hoof
                ,
                ModelTransform.pivot(-3.0f, 10.0f, 5.0f),
            )

            root.addChild(
                "legBackRight",
                ModelPartBuilder.create()
                    .uv(0, 24)
                    .cuboid(-2.0f, -1.0f, -2.0f, 4.0f, 8.0f, 4.0f)  // upper
                    .uv(0, 36)
                    .cuboid(-1.5f, 7.0f, -1.5f, 3.0f, 6.0f, 3.0f, Dilation(-0.01f))  // lower
                    .uv(0, 45)
                    .cuboid(-2.0f, 12.0f, -2.0f, 4.0f, 2.0f, 4.0f, Dilation(-0.02f))  // hoof
                ,
                ModelTransform.pivot(3.0f, 10.0f, 5.0f),
            )

            return TexturedModelData.of(modelData, 128, 64)
        }
    }
}
