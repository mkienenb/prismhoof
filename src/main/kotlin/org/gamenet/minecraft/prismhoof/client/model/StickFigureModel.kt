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
 * Generated from models/stick_figure.blend (previewed) and the box spec. Do not hand-edit box coordinates;
 * regenerate with models/gen_stick_model.py. Texture: 64x64
 * (packed rows use 47px of 64px).
 */
class StickFigureModel<T : Entity>(private val root: ModelPart) :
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

        // Walk cycle: a looser, springier gait than the robot's --
        // legs +-45 deg, arms +-40 deg counter-phase, scaled by limbDistance.
        val phase = limbAngle * 0.6662f
        val swing = MathHelper.cos(phase)

        legLeft.pitch = swing * LEG_SWING * limbDistance
        legRight.pitch = -swing * LEG_SWING * limbDistance
        armLeft.pitch = -swing * ARM_SWING * limbDistance
        armRight.pitch = swing * ARM_SWING * limbDistance

        // Arms splay outward at the top of each swing; legs scissor slightly.
        armLeft.roll = -MathHelper.abs(swing) * 0.15f * limbDistance
        armRight.roll = MathHelper.abs(swing) * 0.15f * limbDistance
        legLeft.roll = swing * 0.05f * limbDistance
        legRight.roll = -swing * 0.05f * limbDistance

        // Counter-sway + double-frequency bob. The mannequin bounces harder
        // than the robot: it has no mass to speak of.
        body.yaw = -swing * 0.1047f * limbDistance
        head.yaw += swing * 0.0698f * limbDistance
        val bob = MathHelper.cos(phase * 2.0f) * 0.8f * limbDistance
        body.pivotY = bob
        head.pivotY = bob

        // Idle: a slow head loll and a faint sway, so it never looks frozen.
        val idle = MathHelper.cos(animationProgress * 0.067f) * (1.0f - limbDistance)
        head.roll = idle * 0.09f
        body.roll = idle * 0.02f
        armLeft.roll += idle * 0.06f
        armRight.roll += -idle * 0.06f
    }

    companion object {
        const val DEG_TO_RAD = 0.017453292f  // PI / 180
        const val LEG_SWING = 0.7854f  // 45 deg
        const val ARM_SWING = 0.6981f  // 40 deg

        val LAYER: EntityModelLayer =
            EntityModelLayer(Identifier.of("prismhoof", "stick_figure"), "main")

        fun texturedModelData(): TexturedModelData {
            val modelData = ModelData()
            val root = modelData.root

            root.addChild(
                "head",
                ModelPartBuilder.create()
                    .uv(0, 10)
                    .cuboid(-3.0f, -7.0f, -2.0f, 6.0f, 4.0f, 4.0f)  // skull_x
                    .uv(20, 0)
                    .cuboid(-2.0f, -8.0f, -2.0f, 4.0f, 6.0f, 4.0f, Dilation(-0.01f))  // skull_y
                    .uv(0, 0)
                    .cuboid(-2.0f, -7.0f, -3.0f, 4.0f, 4.0f, 6.0f, Dilation(-0.02f))  // skull_z
                    .uv(42, 42)
                    .cuboid(-2.0f, -6.0f, -3.4f, 1.0f, 1.0f, 1.0f)  // eye_l
                    .uv(46, 42)
                    .cuboid(1.0f, -6.0f, -3.4f, 1.0f, 1.0f, 1.0f)  // eye_r
                    .uv(34, 42)
                    .cuboid(-1.5f, -4.0f, -3.4f, 3.0f, 1.0f, 1.0f)  // mouth
                    .uv(42, 10)
                    .cuboid(-1.0f, -4.0f, -1.0f, 2.0f, 5.0f, 2.0f, Dilation(-0.03f))  // neck
                ,
                ModelTransform.pivot(0.0f, 0.0f, 0.0f),
            )

            root.addChild(
                "body",
                ModelPartBuilder.create()
                    .uv(20, 10)
                    .cuboid(-2.0f, 0.0f, -1.0f, 4.0f, 6.0f, 2.0f)  // chest_x
                    .uv(36, 0)
                    .cuboid(-1.0f, 0.0f, -1.5f, 2.0f, 6.0f, 3.0f, Dilation(-0.01f))  // chest_z
                    .uv(10, 42)
                    .cuboid(-5.0f, 1.5f, -1.0f, 10.0f, 2.0f, 2.0f, Dilation(-0.01f))  // clavicle
                    .uv(0, 31)
                    .cuboid(-1.0f, 5.0f, -1.0f, 2.0f, 4.0f, 2.0f, Dilation(-0.03f))  // waist
                    .uv(36, 18)
                    .cuboid(-2.0f, 8.0f, -1.0f, 4.0f, 4.0f, 2.0f)  // pelvis_x
                    .uv(32, 10)
                    .cuboid(-1.0f, 8.0f, -1.5f, 2.0f, 4.0f, 3.0f, Dilation(-0.01f))  // pelvis_z
                ,
                ModelTransform.pivot(0.0f, 0.0f, 0.0f),
            )

            root.addChild(
                "armLeft",
                ModelPartBuilder.create()
                    .uv(48, 18)
                    .cuboid(-1.5f, -1.5f, -1.5f, 3.0f, 3.0f, 3.0f)  // shoulder
                    .uv(8, 31)
                    .cuboid(-1.0f, 1.0f, -0.5f, 2.0f, 5.0f, 1.0f)  // upper_x
                    .uv(50, 10)
                    .cuboid(-0.5f, 1.0f, -1.0f, 1.0f, 5.0f, 2.0f, Dilation(-0.01f))  // upper_z
                    .uv(0, 37)
                    .cuboid(-1.5f, 5.0f, -1.5f, 3.0f, 2.0f, 3.0f)  // elbow
                    .uv(14, 31)
                    .cuboid(-1.0f, 6.0f, -0.5f, 2.0f, 5.0f, 1.0f)  // fore_x
                    .uv(56, 10)
                    .cuboid(-0.5f, 6.0f, -1.0f, 1.0f, 5.0f, 2.0f, Dilation(-0.01f))  // fore_z
                    .uv(48, 37)
                    .cuboid(-1.5f, 10.0f, -1.0f, 3.0f, 3.0f, 2.0f, Dilation(-0.01f))  // hand
                ,
                ModelTransform.pivot(-5.0f, 2.5f, 0.0f),
            )

            root.addChild(
                "armRight",
                ModelPartBuilder.create()
                    .uv(0, 25)
                    .cuboid(-1.5f, -1.5f, -1.5f, 3.0f, 3.0f, 3.0f)  // shoulder
                    .uv(20, 31)
                    .cuboid(-1.0f, 1.0f, -0.5f, 2.0f, 5.0f, 1.0f)  // upper_x
                    .uv(0, 18)
                    .cuboid(-0.5f, 1.0f, -1.0f, 1.0f, 5.0f, 2.0f, Dilation(-0.01f))  // upper_z
                    .uv(12, 37)
                    .cuboid(-1.5f, 5.0f, -1.5f, 3.0f, 2.0f, 3.0f)  // elbow
                    .uv(26, 31)
                    .cuboid(-1.0f, 6.0f, -0.5f, 2.0f, 5.0f, 1.0f)  // fore_x
                    .uv(6, 18)
                    .cuboid(-0.5f, 6.0f, -1.0f, 1.0f, 5.0f, 2.0f, Dilation(-0.01f))  // fore_z
                    .uv(0, 42)
                    .cuboid(-1.5f, 10.0f, -1.0f, 3.0f, 3.0f, 2.0f, Dilation(-0.01f))  // hand
                ,
                ModelTransform.pivot(5.0f, 2.5f, 0.0f),
            )

            root.addChild(
                "legLeft",
                ModelPartBuilder.create()
                    .uv(12, 25)
                    .cuboid(-1.5f, -1.5f, -1.5f, 3.0f, 3.0f, 3.0f)  // hip
                    .uv(32, 31)
                    .cuboid(-1.0f, 1.0f, -0.5f, 2.0f, 5.0f, 1.0f)  // thigh_x
                    .uv(12, 18)
                    .cuboid(-0.5f, 1.0f, -1.0f, 1.0f, 5.0f, 2.0f, Dilation(-0.01f))  // thigh_z
                    .uv(24, 37)
                    .cuboid(-1.5f, 5.0f, -1.5f, 3.0f, 2.0f, 3.0f)  // knee
                    .uv(38, 31)
                    .cuboid(-1.0f, 6.0f, -0.5f, 2.0f, 5.0f, 1.0f)  // shin_x
                    .uv(18, 18)
                    .cuboid(-0.5f, 6.0f, -1.0f, 1.0f, 5.0f, 2.0f, Dilation(-0.01f))  // shin_z
                    .uv(24, 25)
                    .cuboid(-1.0f, 10.0f, -3.0f, 2.0f, 2.0f, 4.0f, Dilation(-0.01f))  // foot
                ,
                ModelTransform.pivot(-1.9f, 12.0f, 0.0f),
            )

            root.addChild(
                "legRight",
                ModelPartBuilder.create()
                    .uv(36, 25)
                    .cuboid(-1.5f, -1.5f, -1.5f, 3.0f, 3.0f, 3.0f)  // hip
                    .uv(44, 31)
                    .cuboid(-1.0f, 1.0f, -0.5f, 2.0f, 5.0f, 1.0f)  // thigh_x
                    .uv(24, 18)
                    .cuboid(-0.5f, 1.0f, -1.0f, 1.0f, 5.0f, 2.0f, Dilation(-0.01f))  // thigh_z
                    .uv(36, 37)
                    .cuboid(-1.5f, 5.0f, -1.5f, 3.0f, 2.0f, 3.0f)  // knee
                    .uv(50, 31)
                    .cuboid(-1.0f, 6.0f, -0.5f, 2.0f, 5.0f, 1.0f)  // shin_x
                    .uv(30, 18)
                    .cuboid(-0.5f, 6.0f, -1.0f, 1.0f, 5.0f, 2.0f, Dilation(-0.01f))  // shin_z
                    .uv(48, 25)
                    .cuboid(-1.0f, 10.0f, -3.0f, 2.0f, 2.0f, 4.0f, Dilation(-0.01f))  // foot
                ,
                ModelTransform.pivot(1.9f, 12.0f, 0.0f),
            )

            return TexturedModelData.of(modelData, 64, 64)
        }
    }
}
