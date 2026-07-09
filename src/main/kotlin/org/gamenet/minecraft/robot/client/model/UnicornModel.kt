package org.gamenet.minecraft.robot.client.model

import kotlin.math.acos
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
    private val legFrontLeftLower = legFrontLeft.getChild("legFrontLeftLower")
    private val legFrontRight = root.getChild("legFrontRight")
    private val legFrontRightLower = legFrontRight.getChild("legFrontRightLower")
    private val legBackLeft = root.getChild("legBackLeft")
    private val legBackLeftLower = legBackLeft.getChild("legBackLeftLower")
    private val legBackRight = root.getChild("legBackRight")
    private val legBackRightLower = legBackRight.getChild("legBackRightLower")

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

        // Knees and hocks stay locked through the gait; only the rear folds them.
        // They are still assigned every frame, because one model instance serves
        // every unicorn on screen -- a knee left folded by the last entity rendered
        // would ride along onto the next one.
        legFrontLeftLower.pitch = 0.0f
        legFrontRightLower.pitch = 0.0f
        legBackLeftLower.pitch = 0.0f
        legBackRightLower.pitch = 0.0f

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

        // Rearing, while a rainbow runs. The renderer has already swung the whole
        // model backward about the hip by `theta` and dropped it by `sink` -- head,
        // tail and legs all hang off root rather than off body, so no single part
        // here could have done it. What is left is to pose the joints against it.
        //
        // The one identity to keep in mind: a segment pitched by p in model space
        // ends up leaning (p - theta) backward in the world, because the model is
        // already tipped by theta. Every angle below is written as theta plus the
        // world lean it is meant to end at, so it reads as the pose you see.
        val rear = entity.rearAmount(1.0f)
        if (rear > 0.0f) {
            val theta = rear * HornedEntity.REAR_MAX_RADIANS

            // Hind legs, and the whole reason the leg is two parts. The hip finishes
            // (LEG_PX - sink) above the ground, and two equal segments span exactly
            // that when each sits `delta` off the vertical -- femur behind it, cannon
            // in front. So the hock breaks, the croup sits down, and the hoof stays
            // planted directly under the hip for every value of rear rather than only
            // at the two ends of the ramp.
            val sink = entity.rearSinkPixels() * rear
            val delta = acos((1.0f - sink / LEG_PX).coerceIn(-1.0f, 1.0f))
            legBackLeft.pitch = theta + delta
            legBackRight.pitch = theta + delta
            legBackLeftLower.pitch = -2.0f * delta
            legBackRightLower.pitch = -2.0f * delta

            // Front legs hang clear of the ground and paw at the air, a third of a
            // cycle apart so the pair never reads as one welded limb. The paw rides
            // on top of the fold rather than replacing it, so the knee stays bent
            // through the whole stroke.
            val pawL = MathHelper.cos(animationProgress * PAW_RATE)
            val pawR = MathHelper.cos(animationProgress * PAW_RATE + PAW_OFFSET)
            legFrontLeft.pitch = theta - rear * (FORE_LEAN + pawL * PAW_SWING)
            legFrontRight.pitch = theta - rear * (FORE_LEAN + pawR * PAW_SWING)
            legFrontLeftLower.pitch = rear * (FORE_FOLD + pawL * PAW_FOLD)
            legFrontRightLower.pitch = rear * (FORE_FOLD + pawR * PAW_FOLD)

            // The barrel sways and breathes on clocks that share no period, so ten
            // seconds of holding never settles into a loop the eye can catch.
            val sway = MathHelper.cos(animationProgress * SWAY_RATE) * rear
            body.yaw = sway * SWAY_YAW
            body.roll = sway * SWAY_ROLL
            body.pivotY = MathHelper.cos(animationProgress * BREATH_RATE) * BREATH * rear

            // Back to exactly what HornedEntity.hornTip assumes: the aimed head, plus
            // the nod it shares with us. The graze idle above would otherwise swing the
            // horn through angles hornTip cannot see, and the arc would anchor off the
            // tip while looking almost right.
            head.yaw = headYaw * DEG_TO_RAD
            head.pitch = headPitch * DEG_TO_RAD + entity.rearNod(animationProgress, rear)
            head.roll = 0.0f

            // The tail obeys the same identity as the legs, and it is the one place
            // forgetting it is obvious: a pitch of TAIL_LIFT alone leans (TAIL_LIFT -
            // theta) *forward* once the body is up, swinging the tuft under the belly
            // and through the hind legs. Adding theta holds it vertical; TAIL_STREAM
            // then carries it back, clear of the croup that has just dropped behind.
            tail.pitch = theta + TAIL_LIFT + rear * TAIL_STREAM
        }
    }

    companion object {
        const val DEG_TO_RAD = 0.017453292f  // PI / 180
        const val LEG_SWING = 0.6981f  // 40 deg
        const val NECK_Y = 3.0f  // the withers; head.rp.y
        const val TAIL_Y = 3.0f  // the dock; tail.rp.y
        const val TAIL_LIFT = 0.15f  // carried a little away from the croup

        // The rear. The lean itself is HornedEntity.REAR_MAX_RADIANS -- read from
        // there, not copied, because every angle below is measured against it.
        const val LEG_PX = 14.0f  // hip pivot to the ground, over two segments
        const val FORE_LEAN = 0.35f  // forearm, ahead of world vertical
        const val FORE_FOLD = 1.75f  // knee, folding the hoof up and back
        const val PAW_SWING = 0.28f  // how far the paw carries the forearm
        const val PAW_FOLD = 0.40f  // and how much the knee opens with it
        const val PAW_RATE = 0.33f
        const val PAW_OFFSET = 2.1f  // a third of a cycle between the two forelegs
        const val SWAY_RATE = 0.07f
        const val SWAY_YAW = 0.10f
        const val SWAY_ROLL = 0.05f
        const val BREATH_RATE = 0.19f  // no common period with SWAY_RATE
        const val BREATH = 0.4f  // pixels; the barrel only, so no seam opens
        const val TAIL_STREAM = 0.30f  // behind vertical, once the rear is up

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
                    .uv(26, 36)
                    .cuboid(-3.5f, 2.5f, 8.0f, 7.0f, 6.0f, 2.0f, Dilation(-0.01f))  // croup
                ,
                ModelTransform.pivot(0.0f, 0.0f, 0.0f),
            )

            root.addChild(
                "head",
                ModelPartBuilder.create()
                    .uv(48, 0)
                    .cuboid(-2.5f, -5.0f, -4.0f, 5.0f, 6.0f, 6.0f)  // neck0
                    .uv(0, 36)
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
                    .uv(44, 36)
                    .cuboid(-0.5f, -10.5f, -6.0f, 1.0f, 4.0f, 4.0f)  // mane_poll
                    .uv(16, 36)
                    .cuboid(-0.5f, -9.5f, -2.0f, 1.0f, 5.0f, 4.0f, Dilation(-0.01f))  // crest_mid
                    .uv(54, 36)
                    .cuboid(-0.5f, -6.0f, 2.0f, 1.0f, 6.0f, 2.0f, Dilation(-0.02f))  // crest_low
                ,
                ModelTransform.pivot(0.0f, 3.0f, -8.0f),
            )

            root.addChild(
                "tail",
                ModelPartBuilder.create()
                    .uv(30, 45)
                    .cuboid(-1.5f, -1.0f, -1.0f, 3.0f, 3.0f, 3.0f)  // dock
                    .uv(108, 24)
                    .cuboid(-1.0f, 2.0f, -0.5f, 2.0f, 8.0f, 2.0f, Dilation(-0.01f))  // switch
                    .uv(60, 36)
                    .cuboid(-1.5f, 9.0f, -1.0f, 3.0f, 4.0f, 3.0f, Dilation(-0.02f))  // tuft
                ,
                ModelTransform.pivot(0.0f, 3.0f, 9.0f),
            )

            val legFrontLeft = root.addChild(
                "legFrontLeft",
                ModelPartBuilder.create()
                    .uv(70, 0)
                    .cuboid(-2.0f, -1.0f, -2.0f, 4.0f, 8.0f, 4.0f)  // upper
                ,
                ModelTransform.pivot(-3.0f, 10.0f, -5.0f),
            )

            legFrontLeft.addChild(
                "legFrontLeftLower",
                ModelPartBuilder.create()
                    .uv(60, 24)
                    .cuboid(-1.5f, -1.0f, -1.5f, 3.0f, 7.0f, 3.0f, Dilation(-0.01f))  // lower
                    .uv(72, 36)
                    .cuboid(-2.0f, 5.0f, -2.0f, 4.0f, 2.0f, 4.0f, Dilation(-0.02f))  // hoof
                ,
                ModelTransform.pivot(0.0f, 7.0f, 0.0f),
            )

            val legFrontRight = root.addChild(
                "legFrontRight",
                ModelPartBuilder.create()
                    .uv(86, 0)
                    .cuboid(-2.0f, -1.0f, -2.0f, 4.0f, 8.0f, 4.0f)  // upper
                ,
                ModelTransform.pivot(3.0f, 10.0f, -5.0f),
            )

            legFrontRight.addChild(
                "legFrontRightLower",
                ModelPartBuilder.create()
                    .uv(72, 24)
                    .cuboid(-1.5f, -1.0f, -1.5f, 3.0f, 7.0f, 3.0f, Dilation(-0.01f))  // lower
                    .uv(88, 36)
                    .cuboid(-2.0f, 5.0f, -2.0f, 4.0f, 2.0f, 4.0f, Dilation(-0.02f))  // hoof
                ,
                ModelTransform.pivot(0.0f, 7.0f, 0.0f),
            )

            val legBackLeft = root.addChild(
                "legBackLeft",
                ModelPartBuilder.create()
                    .uv(102, 0)
                    .cuboid(-2.0f, -1.0f, -2.0f, 4.0f, 8.0f, 4.0f)  // upper
                ,
                ModelTransform.pivot(-3.0f, 10.0f, 5.0f),
            )

            legBackLeft.addChild(
                "legBackLeftLower",
                ModelPartBuilder.create()
                    .uv(84, 24)
                    .cuboid(-1.5f, -1.0f, -1.5f, 3.0f, 7.0f, 3.0f, Dilation(-0.01f))  // lower
                    .uv(104, 36)
                    .cuboid(-2.0f, 5.0f, -2.0f, 4.0f, 2.0f, 4.0f, Dilation(-0.02f))  // hoof
                ,
                ModelTransform.pivot(0.0f, 7.0f, 0.0f),
            )

            val legBackRight = root.addChild(
                "legBackRight",
                ModelPartBuilder.create()
                    .uv(0, 24)
                    .cuboid(-2.0f, -1.0f, -2.0f, 4.0f, 8.0f, 4.0f)  // upper
                ,
                ModelTransform.pivot(3.0f, 10.0f, 5.0f),
            )

            legBackRight.addChild(
                "legBackRightLower",
                ModelPartBuilder.create()
                    .uv(96, 24)
                    .cuboid(-1.5f, -1.0f, -1.5f, 3.0f, 7.0f, 3.0f, Dilation(-0.01f))  // lower
                    .uv(0, 45)
                    .cuboid(-2.0f, 5.0f, -2.0f, 4.0f, 2.0f, 4.0f, Dilation(-0.02f))  // hoof
                ,
                ModelTransform.pivot(0.0f, 7.0f, 0.0f),
            )

            return TexturedModelData.of(modelData, 128, 64)
        }
    }
}
