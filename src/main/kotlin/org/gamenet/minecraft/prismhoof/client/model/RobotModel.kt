package org.gamenet.minecraft.prismhoof.client.model

import net.minecraft.client.model.Dilation
import net.minecraft.client.model.ModelData
import net.minecraft.client.model.ModelPart
import net.minecraft.client.model.ModelPartBuilder
import net.minecraft.client.model.ModelTransform
import net.minecraft.client.model.TexturedModelData
import net.minecraft.client.render.entity.model.EntityModelLayer
import net.minecraft.client.render.entity.model.SinglePartEntityModel
import net.minecraft.entity.Entity
import net.minecraft.util.Identifier
import net.minecraft.util.math.MathHelper

/**
 * Generated from robot.blend. Do not hand-edit box coordinates;
 * regenerate with models/gen_model.py. Texture: 128x64
 * (packed rows use 36px of 64px).
 */
class RobotModel<T : Entity>(private val root: ModelPart) :
    SinglePartEntityModel<T>() {

    private val head = root.getChild("head")
    private val body = root.getChild("body")
    private val armLeft = root.getChild("armLeft")
    private val armRight = root.getChild("armRight")
    private val legLeft = root.getChild("legLeft")
    private val legRight = root.getChild("legRight")

    override fun getPart(): ModelPart = root

    override fun setAngles(
        entity: T, limbAngle: Float, limbDistance: Float,
        animationProgress: Float, headYaw: Float, headPitch: Float,
    ) {
        // Head tracks the look vector.
        head.yaw = headYaw * DEG_TO_RAD
        head.pitch = headPitch * DEG_TO_RAD

        // Walk cycle. Mirrors the 20-frame loop authored in robot.blend:
        // legs +-35 deg, arms +-28 deg counter-phase, scaled by limbDistance.
        val phase = limbAngle * 0.6662f
        val swing = MathHelper.cos(phase)

        legLeft.pitch = swing * LEG_SWING * limbDistance
        legRight.pitch = -swing * LEG_SWING * limbDistance
        armLeft.pitch = -swing * ARM_SWING * limbDistance
        armRight.pitch = swing * ARM_SWING * limbDistance

        // Counter-sway + double-frequency vertical bob, as authored.
        body.yaw = swing * 0.0698f * limbDistance
        head.yaw += -swing * 0.0524f * limbDistance
        val bob = MathHelper.cos(phase * 2.0f) * 0.4f * limbDistance
        body.pivotY = bob
        head.pivotY = bob

        // Idle: slow antenna-led hover so the robot never looks frozen.
        val idle = MathHelper.cos(animationProgress * 0.08f) * (1.0f - limbDistance)
        head.roll = idle * 0.035f
        armLeft.roll = idle * 0.05f
        armRight.roll = -idle * 0.05f
    }

    companion object {
        const val DEG_TO_RAD = 0.017453292f  // PI / 180
        const val LEG_SWING = 0.6109f  // 35 deg
        const val ARM_SWING = 0.4887f  // 28 deg

        val LAYER: EntityModelLayer =
            EntityModelLayer(Identifier.of("prismhoof", "robot"), "main")

        fun texturedModelData(): TexturedModelData {
            val modelData = ModelData()
            val root = modelData.root

            root.addChild(
                "head",
                ModelPartBuilder.create()
                    .uv(0, 0)
                    .cuboid(-4.0f, -8.0f, -4.0f, 8.0f, 8.0f, 8.0f)  // head
                    .uv(94, 26)
                    .cuboid(-3.5f, -6.0f, -4.5f, 7.0f, 3.0f, 1.0f)  // visor
                    .uv(14, 33)
                    .cuboid(-3.0f, -5.0f, -4.8f, 2.0f, 1.0f, 1.0f)  // eye_l
                    .uv(20, 33)
                    .cuboid(1.0f, -5.0f, -4.8f, 2.0f, 1.0f, 1.0f)  // eye_r
                    .uv(42, 26)
                    .cuboid(-5.0f, -5.5f, -1.5f, 1.0f, 3.0f, 3.0f)  // ear_l
                    .uv(50, 26)
                    .cuboid(4.0f, -5.5f, -1.5f, 1.0f, 3.0f, 3.0f)  // ear_r
                    .uv(90, 26)
                    .cuboid(-0.5f, -12.0f, 1.5f, 1.0f, 4.0f, 1.0f)  // antenna
                    .uv(110, 26)
                    .cuboid(-1.0f, -14.0f, 1.0f, 2.0f, 2.0f, 2.0f)  // antenna_tip
                ,
                ModelTransform.pivot(0.0f, 0.0f, 0.0f),
            )

            root.addChild(
                "body",
                ModelPartBuilder.create()
                    .uv(32, 0)
                    .cuboid(-4.0f, 0.0f, -2.0f, 8.0f, 12.0f, 4.0f)  // body
                    .uv(28, 26)
                    .cuboid(-3.0f, 1.0f, -3.0f, 6.0f, 5.0f, 1.0f)  // chestplate
                    .uv(8, 33)
                    .cuboid(-1.0f, 2.5f, -3.5f, 2.0f, 2.0f, 1.0f)  // core
                    .uv(0, 16)
                    .cuboid(-3.0f, 2.5f, 2.0f, 6.0f, 7.0f, 3.0f)  // backpack
                    .uv(4, 26)
                    .cuboid(-4.0f, 10.0f, -2.0f, 8.0f, 2.0f, 4.0f, Dilation(0.1f))  // waist
                ,
                ModelTransform.pivot(0.0f, 0.0f, 0.0f),
            )

            root.addChild(
                "armLeft",
                ModelPartBuilder.create()
                    .uv(88, 0)
                    .cuboid(-1.5f, 1.0f, -1.5f, 3.0f, 10.0f, 3.0f)  // arm
                    .uv(58, 16)
                    .cuboid(-2.0f, -1.0f, -2.0f, 4.0f, 3.0f, 4.0f)  // shoulder
                    .uv(122, 16)
                    .cuboid(-2.1f, 3.0f, -2.1f, 1.0f, 6.0f, 1.0f)  // piston
                    .uv(74, 16)
                    .cuboid(-2.0f, 11.0f, -2.0f, 4.0f, 3.0f, 4.0f)  // hand
                    .uv(58, 26)
                    .cuboid(-2.0f, 14.0f, -1.5f, 1.0f, 3.0f, 3.0f)  // claw_a
                    .uv(66, 26)
                    .cuboid(1.0f, 14.0f, -1.5f, 1.0f, 3.0f, 3.0f)  // claw_b
                ,
                ModelTransform.pivot(-5.5f, 2.0f, 0.0f),
            )

            root.addChild(
                "armRight",
                ModelPartBuilder.create()
                    .uv(100, 0)
                    .cuboid(-1.5f, 1.0f, -1.5f, 3.0f, 10.0f, 3.0f)  // arm
                    .uv(90, 16)
                    .cuboid(-2.0f, -1.0f, -2.0f, 4.0f, 3.0f, 4.0f)  // shoulder
                    .uv(0, 26)
                    .cuboid(1.1f, 3.0f, -2.1f, 1.0f, 6.0f, 1.0f)  // piston
                    .uv(106, 16)
                    .cuboid(-2.0f, 11.0f, -2.0f, 4.0f, 3.0f, 4.0f)  // hand
                    .uv(74, 26)
                    .cuboid(-2.0f, 14.0f, -1.5f, 1.0f, 3.0f, 3.0f)  // claw_a
                    .uv(82, 26)
                    .cuboid(1.0f, 14.0f, -1.5f, 1.0f, 3.0f, 3.0f)  // claw_b
                ,
                ModelTransform.pivot(5.5f, 2.0f, 0.0f),
            )

            root.addChild(
                "legLeft",
                ModelPartBuilder.create()
                    .uv(56, 0)
                    .cuboid(-2.0f, 0.0f, -2.0f, 4.0f, 10.0f, 4.0f)  // leg
                    .uv(118, 26)
                    .cuboid(-1.5f, 4.0f, -2.6f, 3.0f, 2.0f, 1.0f)  // knee
                    .uv(18, 16)
                    .cuboid(-2.0f, 10.0f, -4.0f, 4.0f, 2.0f, 6.0f)  // foot
                ,
                ModelTransform.pivot(-1.9f, 12.0f, 0.0f),
            )

            root.addChild(
                "legRight",
                ModelPartBuilder.create()
                    .uv(72, 0)
                    .cuboid(-2.0f, 0.0f, -2.0f, 4.0f, 10.0f, 4.0f)  // leg
                    .uv(0, 33)
                    .cuboid(-1.5f, 4.0f, -2.6f, 3.0f, 2.0f, 1.0f)  // knee
                    .uv(38, 16)
                    .cuboid(-2.0f, 10.0f, -4.0f, 4.0f, 2.0f, 6.0f)  // foot
                ,
                ModelTransform.pivot(1.9f, 12.0f, 0.0f),
            )

            return TexturedModelData.of(modelData, 128, 64)
        }
    }
}
