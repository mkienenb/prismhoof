package org.gamenet.minecraft.robot.client.model

import com.mojang.blaze3d.matrix.MatrixStack
import net.minecraft.client.renderer.IVertexBuilder
import net.minecraft.client.renderer.entity.model.EntityModel
import net.minecraft.client.renderer.model.ModelRenderer
import net.minecraft.entity.Entity
import net.minecraft.util.math.MathHelper

/**
 * Generated from robot.blend. Do not hand-edit box coordinates;
 * regenerate with models/gen_model.py. Texture: 128x64
 * (packed rows use 36px of 64px).
 */
class RobotModel<T : Entity> : EntityModel<T>() {

    private val head: ModelRenderer
    private val body: ModelRenderer
    private val armLeft: ModelRenderer
    private val armRight: ModelRenderer
    private val legLeft: ModelRenderer
    private val legRight: ModelRenderer

    init {
        // textureWidth/Height must be set before any addBox call: ModelRenderer
        // resolves UVs against them at box-construction time.
        textureWidth = 128
        textureHeight = 64

        head = ModelRenderer(this)
        head.setRotationPoint(0.0f, 0.0f, 0.0f)
        head.setTextureOffset(0, 0)  // head
        head.addBox(-4.0f, -8.0f, -4.0f, 8, 8, 8, 0.0f)
        head.setTextureOffset(94, 26)  // visor
        head.addBox(-3.5f, -6.0f, -4.5f, 7, 3, 1, 0.0f)
        head.setTextureOffset(14, 33)  // eye_l
        head.addBox(-3.0f, -5.0f, -4.8f, 2, 1, 1, 0.0f)
        head.setTextureOffset(20, 33)  // eye_r
        head.addBox(1.0f, -5.0f, -4.8f, 2, 1, 1, 0.0f)
        head.setTextureOffset(42, 26)  // ear_l
        head.addBox(-5.0f, -5.5f, -1.5f, 1, 3, 3, 0.0f)
        head.setTextureOffset(50, 26)  // ear_r
        head.addBox(4.0f, -5.5f, -1.5f, 1, 3, 3, 0.0f)
        head.setTextureOffset(90, 26)  // antenna
        head.addBox(-0.5f, -12.0f, 1.5f, 1, 4, 1, 0.0f)
        head.setTextureOffset(110, 26)  // antenna_tip
        head.addBox(-1.0f, -14.0f, 1.0f, 2, 2, 2, 0.0f)

        body = ModelRenderer(this)
        body.setRotationPoint(0.0f, 0.0f, 0.0f)
        body.setTextureOffset(32, 0)  // body
        body.addBox(-4.0f, 0.0f, -2.0f, 8, 12, 4, 0.0f)
        body.setTextureOffset(28, 26)  // chestplate
        body.addBox(-3.0f, 1.0f, -3.0f, 6, 5, 1, 0.0f)
        body.setTextureOffset(8, 33)  // core
        body.addBox(-1.0f, 2.5f, -3.5f, 2, 2, 1, 0.0f)
        body.setTextureOffset(0, 16)  // backpack
        body.addBox(-3.0f, 2.5f, 2.0f, 6, 7, 3, 0.0f)
        body.setTextureOffset(4, 26)  // waist
        body.addBox(-4.0f, 10.0f, -2.0f, 8, 2, 4, 0.1f)

        armLeft = ModelRenderer(this)
        armLeft.setRotationPoint(-5.5f, 2.0f, 0.0f)
        armLeft.setTextureOffset(88, 0)  // arm
        armLeft.addBox(-1.5f, 1.0f, -1.5f, 3, 10, 3, 0.0f)
        armLeft.setTextureOffset(58, 16)  // shoulder
        armLeft.addBox(-2.0f, -1.0f, -2.0f, 4, 3, 4, 0.0f)
        armLeft.setTextureOffset(122, 16)  // piston
        armLeft.addBox(-2.1f, 3.0f, -2.1f, 1, 6, 1, 0.0f)
        armLeft.setTextureOffset(74, 16)  // hand
        armLeft.addBox(-2.0f, 11.0f, -2.0f, 4, 3, 4, 0.0f)
        armLeft.setTextureOffset(58, 26)  // claw_a
        armLeft.addBox(-2.0f, 14.0f, -1.5f, 1, 3, 3, 0.0f)
        armLeft.setTextureOffset(66, 26)  // claw_b
        armLeft.addBox(1.0f, 14.0f, -1.5f, 1, 3, 3, 0.0f)

        armRight = ModelRenderer(this)
        armRight.setRotationPoint(5.5f, 2.0f, 0.0f)
        armRight.setTextureOffset(100, 0)  // arm
        armRight.addBox(-1.5f, 1.0f, -1.5f, 3, 10, 3, 0.0f)
        armRight.setTextureOffset(90, 16)  // shoulder
        armRight.addBox(-2.0f, -1.0f, -2.0f, 4, 3, 4, 0.0f)
        armRight.setTextureOffset(0, 26)  // piston
        armRight.addBox(1.1f, 3.0f, -2.1f, 1, 6, 1, 0.0f)
        armRight.setTextureOffset(106, 16)  // hand
        armRight.addBox(-2.0f, 11.0f, -2.0f, 4, 3, 4, 0.0f)
        armRight.setTextureOffset(74, 26)  // claw_a
        armRight.addBox(-2.0f, 14.0f, -1.5f, 1, 3, 3, 0.0f)
        armRight.setTextureOffset(82, 26)  // claw_b
        armRight.addBox(1.0f, 14.0f, -1.5f, 1, 3, 3, 0.0f)

        legLeft = ModelRenderer(this)
        legLeft.setRotationPoint(-1.9f, 12.0f, 0.0f)
        legLeft.setTextureOffset(56, 0)  // leg
        legLeft.addBox(-2.0f, 0.0f, -2.0f, 4, 10, 4, 0.0f)
        legLeft.setTextureOffset(118, 26)  // knee
        legLeft.addBox(-1.5f, 4.0f, -2.6f, 3, 2, 1, 0.0f)
        legLeft.setTextureOffset(18, 16)  // foot
        legLeft.addBox(-2.0f, 10.0f, -4.0f, 4, 2, 6, 0.0f)

        legRight = ModelRenderer(this)
        legRight.setRotationPoint(1.9f, 12.0f, 0.0f)
        legRight.setTextureOffset(72, 0)  // leg
        legRight.addBox(-2.0f, 0.0f, -2.0f, 4, 10, 4, 0.0f)
        legRight.setTextureOffset(0, 33)  // knee
        legRight.addBox(-1.5f, 4.0f, -2.6f, 3, 2, 1, 0.0f)
        legRight.setTextureOffset(38, 16)  // foot
        legRight.addBox(-2.0f, 10.0f, -4.0f, 4, 2, 6, 0.0f)

    }

    private val parts = listOf(head, body, armLeft, armRight, legLeft, legRight)

    override fun setRotationAngles(
        entity: T, limbSwing: Float, limbSwingAmount: Float,
        ageInTicks: Float, netHeadYaw: Float, headPitch: Float,
    ) {
        // Head tracks the look vector.
        head.rotateAngleY = netHeadYaw * DEG_TO_RAD
        head.rotateAngleX = headPitch * DEG_TO_RAD

        // Walk cycle. Mirrors the 20-frame loop authored in robot.blend:
        // legs +-35 deg, arms +-28 deg counter-phase, scaled by limbSwingAmount.
        val phase = limbSwing * 0.6662f
        val swing = MathHelper.cos(phase)

        legLeft.rotateAngleX = swing * LEG_SWING * limbSwingAmount
        legRight.rotateAngleX = -swing * LEG_SWING * limbSwingAmount
        armLeft.rotateAngleX = -swing * ARM_SWING * limbSwingAmount
        armRight.rotateAngleX = swing * ARM_SWING * limbSwingAmount

        // Counter-sway + double-frequency vertical bob, as authored.
        body.rotateAngleY = swing * 0.0698f * limbSwingAmount
        head.rotateAngleY += -swing * 0.0524f * limbSwingAmount
        val bob = MathHelper.cos(phase * 2.0f) * 0.4f * limbSwingAmount
        body.rotationPointY = bob
        head.rotationPointY = bob

        // Idle: slow antenna-led hover so the robot never looks frozen.
        val idle = MathHelper.cos(ageInTicks * 0.08f) * (1.0f - limbSwingAmount)
        head.rotateAngleZ = idle * 0.035f
        armLeft.rotateAngleZ = idle * 0.05f
        armRight.rotateAngleZ = -idle * 0.05f
    }

    override fun render(
        stack: MatrixStack, buffer: IVertexBuilder,
        packedLight: Int, packedOverlay: Int,
        red: Float, green: Float, blue: Float, alpha: Float,
    ) {
        parts.forEach {
            it.render(stack, buffer, packedLight, packedOverlay, red, green, blue, alpha)
        }
    }

    private companion object {
        const val DEG_TO_RAD = 0.017453292f  // PI / 180
        const val LEG_SWING = 0.6109f  // 35 deg
        const val ARM_SWING = 0.4887f  // 28 deg
    }
}
