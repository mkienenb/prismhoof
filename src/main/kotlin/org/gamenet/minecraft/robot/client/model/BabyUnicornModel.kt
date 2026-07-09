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
 * Generated from models/baby_unicorn.blend (previewed) and the box spec. Do not hand-edit box coordinates;
 * regenerate with models/gen_baby_unicorn_model.py. Texture: 64x64
 * (packed rows use 59px of 64px).
 */
class BabyUnicornModel<T : HornedEntity>(private val root: ModelPart) :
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

        // The same diagonal trot as the adult, but stepped faster: the foal's
        // legs are shorter, so covering the same ground takes more strides.
        val phase = limbAngle * 0.9f
        val swing = MathHelper.cos(phase)

        legFrontLeft.pitch = swing * LEG_SWING * limbDistance
        legBackRight.pitch = swing * LEG_SWING * limbDistance
        legFrontRight.pitch = -swing * LEG_SWING * limbDistance
        legBackLeft.pitch = -swing * LEG_SWING * limbDistance

        // The barrel rises and falls twice per stride -- once per diagonal beat.
        // Nearly twice the adult's lift: the gait is a gambol, not a trot, and a
        // light body on long legs leaves the ground. Legs keep their own pivots,
        // so the hooves stay planted.
        val bob = MathHelper.cos(phase * 2.0f) * 1.1f * limbDistance
        body.pivotY = bob
        head.pivotY = NECK_Y + bob
        tail.pivotY = TAIL_Y + bob

        // The head is oversized and the neck is short, so it nods and swings
        // harder against the body than the adult's does.
        head.pitch += swing * 0.12f * limbDistance
        head.yaw += swing * 0.09f * limbDistance
        body.yaw = -swing * 0.06f * limbDistance
        body.roll = swing * 0.03f * limbDistance

        // Tail flagged high and swishing on its own clock, so it never falls
        // into step with the legs.
        tail.pitch = TAIL_LIFT + MathHelper.cos(phase * 2.0f) * 0.25f * limbDistance
        tail.yaw = MathHelper.cos(animationProgress * 0.22f) * 0.3f

        // Idle: not the adult's slow graze -- a foal fidgets. Three cosines at
        // rates with no common period, so the head never settles into a loop the
        // eye can catch. Fades out as soon as it starts moving.
        val idle = 1.0f - limbDistance
        head.pitch += MathHelper.cos(animationProgress * 0.11f) * 0.16f * idle
        head.yaw += MathHelper.cos(animationProgress * 0.07f) * 0.22f * idle
        head.roll = MathHelper.cos(animationProgress * 0.09f) * 0.10f * idle
        body.roll += MathHelper.cos(animationProgress * 0.05f) * 0.02f * idle

        // Rearing, while a rainbow runs. See UnicornModel: the renderer swings the
        // whole model about the feet, and only the legs and tail are left to pose.
        // The foal tucks its forelegs harder than the adult does -- short limbs
        // fold up tighter -- and it has no idle fidget to fight while it holds the
        // pose, so the block lands last and overwrites both.
        val rear = entity.rearAmount(1.0f)
        if (rear > 0.0f) {
            val rearRad = rear * REAR_MAX_RAD
            legFrontLeft.pitch = rearRad * FRONT_LEG_TUCK
            legFrontRight.pitch = rearRad * (FRONT_LEG_TUCK - FRONT_LEG_STAGGER)
            legBackLeft.pitch = rearRad * BACK_LEG_BEND
            legBackRight.pitch = rearRad * BACK_LEG_BEND
            tail.pitch = TAIL_LIFT - rearRad * TAIL_DROP
            head.roll = 0.0f
        }
    }

    companion object {
        const val DEG_TO_RAD = 0.017453292f  // PI / 180
        const val LEG_SWING = 0.8727f  // 50 deg, against the adult's 40
        const val NECK_Y = 10.0f  // the withers; head.rp.y
        const val TAIL_Y = 10.0f  // the dock; tail.rp.y
        const val TAIL_LIFT = 0.35f  // flagged high, as foals carry it

        // 40 deg, matching HornedEntity.REAR_MAX_DEGREES. Duplicated because a
        // const val cannot compute a conversion, and nothing links the two.
        const val REAR_MAX_RAD = 0.6981f
        const val FRONT_LEG_TUCK = 0.72f  // tighter than the adult's 0.55
        const val FRONT_LEG_STAGGER = 0.24f  // so the forelegs are not welded
        const val BACK_LEG_BEND = 0.20f  // hocks give a little under the load
        const val TAIL_DROP = 0.30f  // less to drop; it is already flagged high

        val LAYER: EntityModelLayer =
            EntityModelLayer(Identifier.of("robot", "baby_unicorn"), "main")

        fun texturedModelData(): TexturedModelData {
            val modelData = ModelData()
            val root = modelData.root

            root.addChild(
                "body",
                ModelPartBuilder.create()
                    .uv(0, 0)
                    .cuboid(-3.0f, 9.0f, -5.0f, 6.0f, 5.0f, 10.0f)  // barrel
                    .uv(20, 35)
                    .cuboid(-2.5f, 9.5f, -7.0f, 5.0f, 4.0f, 2.0f, Dilation(-0.01f))  // chest
                    .uv(34, 35)
                    .cuboid(-2.5f, 9.5f, 5.0f, 5.0f, 4.0f, 2.0f, Dilation(-0.01f))  // croup
                ,
                ModelTransform.pivot(0.0f, 0.0f, 0.0f),
            )

            root.addChild(
                "head",
                ModelPartBuilder.create()
                    .uv(0, 15)
                    .cuboid(-2.0f, -4.0f, -2.0f, 4.0f, 6.0f, 5.0f)  // neck0
                    .uv(18, 15)
                    .cuboid(-1.5f, -7.0f, -4.0f, 3.0f, 5.0f, 4.0f, Dilation(-0.01f))  // neck1
                    .uv(32, 0)
                    .cuboid(-3.0f, -10.0f, -8.0f, 6.0f, 6.0f, 7.0f, Dilation(-0.02f))  // skull
                    .uv(42, 26)
                    .cuboid(-2.0f, -7.5f, -10.0f, 4.0f, 4.0f, 3.0f, Dilation(-0.03f))  // muzzle
                    .uv(10, 42)
                    .cuboid(-3.1f, -8.0f, -7.0f, 1.0f, 3.0f, 3.0f)  // eye_l_bar_v
                    .uv(48, 35)
                    .cuboid(-3.1f, -7.5f, -7.5f, 1.0f, 2.0f, 4.0f, Dilation(-0.01f))  // eye_l_bar_h
                    .uv(14, 54)
                    .cuboid(-3.2f, -7.5f, -6.5f, 1.0f, 2.0f, 2.0f)  // pupil_l
                    .uv(38, 54)
                    .cuboid(-3.3f, -7.5f, -6.5f, 1.0f, 1.0f, 1.0f)  // glint_l
                    .uv(18, 42)
                    .cuboid(2.1f, -8.0f, -7.0f, 1.0f, 3.0f, 3.0f)  // eye_r_bar_v
                    .uv(0, 42)
                    .cuboid(2.1f, -7.5f, -7.5f, 1.0f, 2.0f, 4.0f, Dilation(-0.01f))  // eye_r_bar_h
                    .uv(20, 54)
                    .cuboid(2.2f, -7.5f, -6.5f, 1.0f, 2.0f, 2.0f)  // pupil_r
                    .uv(42, 54)
                    .cuboid(2.3f, -7.5f, -6.5f, 1.0f, 1.0f, 1.0f)  // glint_r
                    .uv(26, 54)
                    .cuboid(-2.5f, -13.0f, -3.0f, 1.0f, 3.0f, 1.0f)  // ear_l
                    .uv(30, 54)
                    .cuboid(1.5f, -13.0f, -3.0f, 1.0f, 3.0f, 1.0f)  // ear_r
                    .uv(6, 54)
                    .cuboid(-1.0f, -12.0f, -6.0f, 2.0f, 2.0f, 2.0f)  // horn_base
                    .uv(34, 54)
                    .cuboid(-0.5f, -14.0f, -5.5f, 1.0f, 2.0f, 1.0f, Dilation(-0.01f))  // horn_nub
                    .uv(0, 54)
                    .cuboid(-0.5f, -13.0f, -4.0f, 1.0f, 3.0f, 2.0f, Dilation(-0.01f))  // forelock
                    .uv(24, 26)
                    .cuboid(-0.5f, -9.0f, -2.0f, 1.0f, 5.0f, 4.0f)  // mane_poll
                    .uv(34, 26)
                    .cuboid(-0.5f, -6.0f, 2.0f, 1.0f, 5.0f, 3.0f, Dilation(-0.01f))  // crest_mid
                    .uv(26, 42)
                    .cuboid(-0.5f, -3.0f, 4.0f, 1.0f, 3.0f, 3.0f, Dilation(-0.02f))  // crest_low
                ,
                ModelTransform.pivot(0.0f, 10.0f, -5.0f),
            )

            root.addChild(
                "tail",
                ModelPartBuilder.create()
                    .uv(56, 48)
                    .cuboid(-1.0f, -1.0f, -1.0f, 2.0f, 3.0f, 2.0f)  // dock
                    .uv(12, 35)
                    .cuboid(-1.0f, 1.0f, -0.5f, 2.0f, 5.0f, 2.0f, Dilation(-0.01f))  // switch
                    .uv(0, 35)
                    .cuboid(-1.5f, 5.0f, -1.0f, 3.0f, 4.0f, 3.0f, Dilation(-0.02f))  // tuft
                ,
                ModelTransform.pivot(0.0f, 10.0f, 6.0f),
            )

            root.addChild(
                "legFrontLeft",
                ModelPartBuilder.create()
                    .uv(32, 15)
                    .cuboid(-1.5f, -1.0f, -1.5f, 3.0f, 6.0f, 3.0f)  // upper
                    .uv(34, 42)
                    .cuboid(-1.0f, 5.0f, -1.0f, 2.0f, 4.0f, 2.0f, Dilation(-0.01f))  // lower
                    .uv(8, 48)
                    .cuboid(-1.5f, 8.0f, -1.5f, 3.0f, 2.0f, 3.0f, Dilation(-0.02f))  // hoof
                ,
                ModelTransform.pivot(-2.5f, 14.0f, -3.0f),
            )

            root.addChild(
                "legFrontRight",
                ModelPartBuilder.create()
                    .uv(44, 15)
                    .cuboid(-1.5f, -1.0f, -1.5f, 3.0f, 6.0f, 3.0f)  // upper
                    .uv(42, 42)
                    .cuboid(-1.0f, 5.0f, -1.0f, 2.0f, 4.0f, 2.0f, Dilation(-0.01f))  // lower
                    .uv(20, 48)
                    .cuboid(-1.5f, 8.0f, -1.5f, 3.0f, 2.0f, 3.0f, Dilation(-0.02f))  // hoof
                ,
                ModelTransform.pivot(2.5f, 14.0f, -3.0f),
            )

            root.addChild(
                "legBackLeft",
                ModelPartBuilder.create()
                    .uv(0, 26)
                    .cuboid(-1.5f, -1.0f, -1.5f, 3.0f, 6.0f, 3.0f)  // upper
                    .uv(50, 42)
                    .cuboid(-1.0f, 5.0f, -1.0f, 2.0f, 4.0f, 2.0f, Dilation(-0.01f))  // lower
                    .uv(32, 48)
                    .cuboid(-1.5f, 8.0f, -1.5f, 3.0f, 2.0f, 3.0f, Dilation(-0.02f))  // hoof
                ,
                ModelTransform.pivot(-2.5f, 14.0f, 3.0f),
            )

            root.addChild(
                "legBackRight",
                ModelPartBuilder.create()
                    .uv(12, 26)
                    .cuboid(-1.5f, -1.0f, -1.5f, 3.0f, 6.0f, 3.0f)  // upper
                    .uv(0, 48)
                    .cuboid(-1.0f, 5.0f, -1.0f, 2.0f, 4.0f, 2.0f, Dilation(-0.01f))  // lower
                    .uv(44, 48)
                    .cuboid(-1.5f, 8.0f, -1.5f, 3.0f, 2.0f, 3.0f, Dilation(-0.02f))  // hoof
                ,
                ModelTransform.pivot(2.5f, 14.0f, 3.0f),
            )

            return TexturedModelData.of(modelData, 64, 64)
        }
    }
}
