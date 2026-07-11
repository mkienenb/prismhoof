package org.gamenet.minecraft.prismhoof.client.model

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
import org.gamenet.minecraft.prismhoof.entity.Charge
import org.gamenet.minecraft.prismhoof.entity.HornedEntity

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

        // The same diagonal trot as the adult, but stepped faster: the foal's
        // legs are shorter, so covering the same ground takes more strides.
        val phase = limbAngle * 0.9f
        val swing = MathHelper.cos(phase)

        legFrontLeft.pitch = swing * LEG_SWING * limbDistance
        legBackRight.pitch = swing * LEG_SWING * limbDistance
        legFrontRight.pitch = -swing * LEG_SWING * limbDistance
        legBackLeft.pitch = -swing * LEG_SWING * limbDistance

        // See UnicornModel: locked through the gait, but assigned every frame all
        // the same, because one model instance serves every foal on screen. So is
        // body.pitch, which only the charge ever writes.
        legFrontLeftLower.pitch = 0.0f
        legFrontRightLower.pitch = 0.0f
        legBackLeftLower.pitch = 0.0f
        legBackRightLower.pitch = 0.0f
        body.pitch = 0.0f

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

        // Rearing while a rainbow runs, and paddling while out of its depth. See
        // UnicornModel for the derivation -- the renderer has swung the model back about
        // the hip by `theta` and dropped it by `sink`, a segment pitched by p ends up
        // leaning (p - theta) backward in the world, and `swim` is pre-scaled by
        // (1 - rear) so the two poses crossfade rather than stack. The foal folds its
        // forelegs tighter than the adult and paws faster; short limbs fold up harder
        // and fidget quicker. It also has a busier idle to overwrite, so this block
        // lands last.
        val rear = entity.rearAmount(1.0f)
        val swim = entity.swimAmount(1.0f)
        // See UnicornModel: negative unless a charge is running, and declared up here
        // because poseNod takes it wherever it is called from.
        val chargeTicks = entity.chargeElapsed(1.0f)
        if (rear > 0.0f || swim > 0.0f) {
            val pose = rear + swim
            // The lean is the running pose's, read off the entity rather than named
            // here: a rear, a stomp and a kick each swing the body by a different
            // signed angle, and every joint below is measured against whichever one
            // the body is actually doing.
            val theta = rear * entity.rearRadians() +
                swim * HornedEntity.SWIM_MAX_RADIANS

            val pawL = MathHelper.cos(animationProgress * PAW_RATE)
            val pawR = MathHelper.cos(animationProgress * PAW_RATE + PAW_OFFSET)
            val kickL = MathHelper.cos(animationProgress * PAW_RATE + HIND_OFFSET)
            val kickR = MathHelper.cos(animationProgress * PAW_RATE + HIND_OFFSET + PAW_OFFSET)

            // Rearing: hocks break so the hoof stays planted under the sinking hip, and
            // `delta` carries the rear factor already, inside the sink it is an arccos
            // of. The sink is the running pose's, not the rainbow's. Swimming: nothing
            // to plant on, so the same joints trail and kick.
            val sink = entity.rearSinkPixels() * rear
            val delta = acos((1.0f - sink / LEG_PX).coerceIn(-1.0f, 1.0f))
            legBackLeft.pitch = theta + delta + swim * (HIND_TRAIL + kickL * STROKE_SWING)
            legBackRight.pitch = theta + delta + swim * (HIND_TRAIL + kickR * STROKE_SWING)
            legBackLeftLower.pitch = -2.0f * delta - swim * (HIND_FOLD + kickL * STROKE_FOLD)
            legBackRightLower.pitch = -2.0f * delta - swim * (HIND_FOLD + kickR * STROKE_FOLD)

            // The rear's tight FORE_FOLD would leave a paddling foal with its knees
            // welded to its chest, so swimming folds far less and reaches further.
            legFrontLeft.pitch = theta - rear * (FORE_LEAN + pawL * PAW_SWING) -
                swim * (SWIM_LEAN + pawL * STROKE_SWING)
            legFrontRight.pitch = theta - rear * (FORE_LEAN + pawR * PAW_SWING) -
                swim * (SWIM_LEAN + pawR * STROKE_SWING)
            legFrontLeftLower.pitch = rear * (FORE_FOLD + pawL * PAW_FOLD) +
                swim * (SWIM_FOLD + pawL * STROKE_FOLD)
            legFrontRightLower.pitch = rear * (FORE_FOLD + pawR * PAW_FOLD) +
                swim * (SWIM_FOLD + pawR * STROKE_FOLD)

            val sway = MathHelper.cos(animationProgress * SWAY_RATE) * pose
            body.yaw = sway * SWAY_YAW
            body.roll = sway * SWAY_ROLL
            body.pivotY = MathHelper.cos(animationProgress * BREATH_RATE) * BREATH * pose

            // Exactly what HornedEntity.hornTip assumes, plus the nod it shares with
            // us. The three-cosine fidget above would otherwise swing the horn through
            // angles hornTip cannot see, and the arc would anchor off the tip.
            head.yaw = headYaw * DEG_TO_RAD
            head.pitch = headPitch * DEG_TO_RAD +
                entity.poseNod(animationProgress, rear, swim, chargeTicks)
            head.roll = 0.0f

            // See UnicornModel: without the theta the tuft swings forward under the
            // belly, because TAIL_LIFT is a model-space angle and the body has moved.
            tail.pitch = theta + TAIL_LIFT + pose * TAIL_STREAM
        }

        // The charge. Read UnicornModel for the derivation; what differs here is only
        // the amplitudes. A foal gallops with more of everything -- it reaches further,
        // folds tighter and rocks harder than its parent, on legs half the length.
        //
        // A foal cannot charge yet: BabyUnicornEntity's move set is empty until the
        // `foal` phase. This runs the moment one is added, and no sooner.
        if (chargeTicks >= 0.0f) {
            val gallop = Charge.gallopAmount(chargeTicks)
            val paw = Charge.pawAmount(chargeTicks)

            // Two recoveries over two windows: a run that ran out skids, a run that hit a
            // wall lolls its head through a longer daze. See UnicornModel.
            val bounced = entity.chargeBounced
            val skid = if (bounced) 0.0f else Charge.skidAmount(chargeTicks)
            val woozy = if (bounced) Charge.woozyAmount(chargeTicks) else 0.0f
            val running = gallop + skid + woozy

            val beat = Charge.beat(chargeTicks)
            val fore = MathHelper.cos(beat)
            val hind = MathHelper.cos(beat + GALLOP_SPLIT)

            legFrontLeft.pitch = MathHelper.lerp(gallop, legFrontLeft.pitch, fore * GALLOP_REACH)
            legFrontRight.pitch = MathHelper.lerp(gallop, legFrontRight.pitch, fore * GALLOP_REACH)
            legBackLeft.pitch = MathHelper.lerp(gallop, legBackLeft.pitch, hind * GALLOP_DRIVE)
            legBackRight.pitch = MathHelper.lerp(gallop, legBackRight.pitch, hind * GALLOP_DRIVE)

            val knee = gallop * GALLOP_KNEE * (1.0f + fore) * 0.5f
            val hock = -gallop * GALLOP_HOCK * (1.0f - hind) * 0.5f
            legFrontLeftLower.pitch = knee
            legFrontRightLower.pitch = knee
            legBackLeftLower.pitch = hock
            legBackRightLower.pitch = hock

            val pawSwing = MathHelper.cos(animationProgress * WINDUP_PAW_RATE)
            legFrontLeft.pitch += paw * (WINDUP_PAW_LEAN + pawSwing * WINDUP_PAW_SWING)
            legFrontLeftLower.pitch += paw * (WINDUP_PAW_FOLD - pawSwing * WINDUP_PAW_FOLD)

            legFrontLeft.pitch = MathHelper.lerp(skid, legFrontLeft.pitch, -SKID_BRACE)
            legFrontRight.pitch = MathHelper.lerp(skid, legFrontRight.pitch, -SKID_BRACE)
            legFrontLeftLower.pitch = MathHelper.lerp(skid, legFrontLeftLower.pitch, SKID_FETLOCK)
            legFrontRightLower.pitch = MathHelper.lerp(skid, legFrontRightLower.pitch, SKID_FETLOCK)
            legBackLeft.pitch = MathHelper.lerp(skid, legBackLeft.pitch, SKID_TUCK)
            legBackRight.pitch = MathHelper.lerp(skid, legBackRight.pitch, SKID_TUCK)
            legBackLeftLower.pitch = MathHelper.lerp(skid, legBackLeftLower.pitch, -SKID_HOCK)
            legBackRightLower.pitch = MathHelper.lerp(skid, legBackRightLower.pitch, -SKID_HOCK)

            // The woozy recovery, in place of the skid. See UnicornModel.
            legFrontLeft.pitch = MathHelper.lerp(woozy, legFrontLeft.pitch, WOOZY_FORE)
            legFrontRight.pitch = MathHelper.lerp(woozy, legFrontRight.pitch, WOOZY_FORE)
            legFrontLeftLower.pitch = MathHelper.lerp(woozy, legFrontLeftLower.pitch, WOOZY_KNEE)
            legFrontRightLower.pitch = MathHelper.lerp(woozy, legFrontRightLower.pitch, WOOZY_KNEE)
            legBackLeft.pitch = MathHelper.lerp(woozy, legBackLeft.pitch, -WOOZY_HIND)
            legBackRight.pitch = MathHelper.lerp(woozy, legBackRight.pitch, -WOOZY_HIND)
            legBackLeftLower.pitch = MathHelper.lerp(woozy, legBackLeftLower.pitch, WOOZY_HOCK)
            legBackRightLower.pitch = MathHelper.lerp(woozy, legBackRightLower.pitch, WOOZY_HOCK)

            body.pitch = gallop * MathHelper.cos(beat + GALLOP_PITCH_PHASE) * GALLOP_PITCH -
                skid * SKID_PITCH + woozy * WOOZY_SAG
            body.yaw = MathHelper.lerp(running, body.yaw, 0.0f)
            body.yaw -= woozy * Charge.lollYaw(chargeTicks) * WOOZY_SWAY
            body.roll = MathHelper.lerp(running, body.roll, 0.0f)
            body.pivotY = MathHelper.lerp(gallop, body.pivotY, MathHelper.cos(beat) * GALLOP_BOB)
            // The sag toward the ground; hornTip subtracts the same distance. See UnicornModel.
            body.pivotY += entity.woozySinkPixels(chargeTicks)
            head.pivotY = NECK_Y + body.pivotY
            tail.pivotY = TAIL_Y + body.pivotY

            tail.pitch = MathHelper.lerp(running, tail.pitch, TAIL_LIFT + GALLOP_TAIL)
            tail.pitch = MathHelper.lerp(woozy, tail.pitch, WOOZY_TAIL)
            tail.yaw = MathHelper.lerp(running, tail.yaw, 0.0f)

            // Exactly what HornedEntity.hornTip assumes, plus the head drop that levels the
            // horn and the loll that ends a charge which hit something. The three-cosine
            // fidget above would otherwise leave the sparkles off the tip. The loll is a yaw
            // and a pitch, and the roll stays zero: hornTip does not model roll.
            head.yaw = headYaw * DEG_TO_RAD + entity.poseTurn(chargeTicks)
            head.pitch = headPitch * DEG_TO_RAD +
                entity.poseNod(animationProgress, rear, swim, chargeTicks)
            head.roll = 0.0f
        }
    }

    companion object {
        const val DEG_TO_RAD = 0.017453292f  // PI / 180
        const val LEG_SWING = 0.8727f  // 50 deg, against the adult's 40
        const val NECK_Y = 10.0f  // the withers; head.rp.y
        const val TAIL_Y = 10.0f  // the dock; tail.rp.y
        const val TAIL_LIFT = 0.35f  // flagged high, as foals carry it

        // The rear. The lean itself belongs to the running pose and is read through
        // entity.rearRadians(), not copied, because every angle below is measured
        // against it.
        const val LEG_PX = 10.0f  // hip pivot to the ground, over two segments
        const val FORE_LEAN = 0.30f  // forearm, ahead of world vertical
        const val FORE_FOLD = 2.00f  // knee; tighter than the adult's 1.75
        const val PAW_SWING = 0.34f  // a foal paws harder than it needs to
        const val PAW_FOLD = 0.45f
        const val PAW_RATE = 0.45f  // and quicker than the adult's 0.33
        const val PAW_OFFSET = 2.1f  // a third of a cycle between the two forelegs
        const val SWAY_RATE = 0.11f
        const val SWAY_YAW = 0.14f
        const val SWAY_ROLL = 0.08f
        const val BREATH_RATE = 0.26f  // no common period with SWAY_RATE
        const val BREATH = 0.3f  // pixels; the barrel only, so no seam opens
        const val TAIL_STREAM = 0.25f  // less than the adult's; already flagged high

        // The paddle. The lean is HornedEntity.SWIM_MAX_RADIANS -- shared with the
        // adult, because a foal floats at the same angle even though it strokes harder.
        // See UnicornModel: the knee comes up and forward, or the leg reads as standing
        // on a floor that is not there. The foal folds tighter, as it does everywhere.
        const val HIND_OFFSET = 3.1f  // hind pair, near half a cycle behind the front
        const val SWIM_LEAN = 0.55f  // foreleg, ahead of world vertical; knee up
        const val SWIM_FOLD = 1.35f  // knee; folded tighter than the adult's 1.20
        const val HIND_TRAIL = 0.32f  // hind leg, behind world vertical
        const val HIND_FOLD = 0.55f  // hock, hoof drawn up under the belly
        const val STROKE_SWING = 0.50f  // it thrashes harder than it needs to, as ever
        const val STROKE_FOLD = 0.42f

        // The charge. Charge.kt owns the clock; these are the angles, and the foal
        // overdoes every one of them against the adult's. Its legs are half as long, so
        // the same ground costs it more stride, and a gambol is what a foal has instead
        // of a gallop.
        const val GALLOP_SPLIT = 3.14159f  // half a cycle: the hind pair against the front
        const val GALLOP_REACH = 1.10f  // against the adult's 0.95
        const val GALLOP_DRIVE = 1.00f
        const val GALLOP_KNEE = 1.40f  // folds tighter, as it does everywhere
        const val GALLOP_HOCK = 1.05f
        const val GALLOP_PITCH = 0.22f  // a light body rocks harder
        const val GALLOP_PITCH_PHASE = 1.5708f  // a quarter cycle behind the forelegs
        const val GALLOP_BOB = 1.9f  // pixels; it leaves the ground, as its trot does
        const val GALLOP_TAIL = 0.45f  // less: it is already flagged high

        // The windup's paw, quicker again than the adult's 0.55 -- a foal fidgets even
        // when it means it.
        const val WINDUP_PAW_RATE = 0.70f
        const val WINDUP_PAW_LEAN = -0.34f
        const val WINDUP_PAW_SWING = 0.42f
        const val WINDUP_PAW_FOLD = 0.50f

        // The skid.
        const val SKID_BRACE = 0.95f
        const val SKID_FETLOCK = 0.12f
        const val SKID_TUCK = 0.65f
        const val SKID_HOCK = 0.85f
        const val SKID_PITCH = 0.34f  // subtracted, so nose-up

        // The woozy recovery. More of everything than the adult's, as the gallop is.
        const val WOOZY_FORE = -0.58f
        const val WOOZY_KNEE = 1.18f
        const val WOOZY_HIND = 0.40f
        const val WOOZY_HOCK = 0.60f
        const val WOOZY_SAG = 0.36f  // added, so nose-down
        const val WOOZY_SWAY = 0.22f
        const val WOOZY_TAIL = 0.05f

        val LAYER: EntityModelLayer =
            EntityModelLayer(Identifier.of("prismhoof", "baby_unicorn"), "main")

        fun texturedModelData(): TexturedModelData {
            val modelData = ModelData()
            val root = modelData.root

            root.addChild(
                "body",
                ModelPartBuilder.create()
                    .uv(0, 0)
                    .cuboid(-3.0f, 9.0f, -5.0f, 6.0f, 5.0f, 10.0f)  // barrel
                    .uv(0, 42)
                    .cuboid(-2.5f, 9.5f, -7.0f, 5.0f, 4.0f, 2.0f, Dilation(-0.01f))  // chest
                    .uv(14, 42)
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
                    .uv(48, 42)
                    .cuboid(-3.1f, -8.0f, -7.0f, 1.0f, 3.0f, 3.0f)  // eye_l_bar_v
                    .uv(28, 42)
                    .cuboid(-3.1f, -7.5f, -7.5f, 1.0f, 2.0f, 4.0f, Dilation(-0.01f))  // eye_l_bar_h
                    .uv(14, 54)
                    .cuboid(-3.2f, -7.5f, -6.5f, 1.0f, 2.0f, 2.0f)  // pupil_l
                    .uv(38, 54)
                    .cuboid(-3.3f, -7.5f, -6.5f, 1.0f, 1.0f, 1.0f)  // glint_l
                    .uv(56, 42)
                    .cuboid(2.1f, -8.0f, -7.0f, 1.0f, 3.0f, 3.0f)  // eye_r_bar_v
                    .uv(38, 42)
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
                    .uv(0, 48)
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

            val legFrontLeft = root.addChild(
                "legFrontLeft",
                ModelPartBuilder.create()
                    .uv(32, 15)
                    .cuboid(-1.5f, -1.0f, -1.5f, 3.0f, 6.0f, 3.0f)  // upper
                ,
                ModelTransform.pivot(-2.5f, 14.0f, -3.0f),
            )

            legFrontLeft.addChild(
                "legFrontLeftLower",
                ModelPartBuilder.create()
                    .uv(20, 35)
                    .cuboid(-1.0f, -1.0f, -1.0f, 2.0f, 5.0f, 2.0f, Dilation(-0.01f))  // lower
                    .uv(8, 48)
                    .cuboid(-1.5f, 3.0f, -1.5f, 3.0f, 2.0f, 3.0f, Dilation(-0.02f))  // hoof
                ,
                ModelTransform.pivot(0.0f, 5.0f, 0.0f),
            )

            val legFrontRight = root.addChild(
                "legFrontRight",
                ModelPartBuilder.create()
                    .uv(44, 15)
                    .cuboid(-1.5f, -1.0f, -1.5f, 3.0f, 6.0f, 3.0f)  // upper
                ,
                ModelTransform.pivot(2.5f, 14.0f, -3.0f),
            )

            legFrontRight.addChild(
                "legFrontRightLower",
                ModelPartBuilder.create()
                    .uv(28, 35)
                    .cuboid(-1.0f, -1.0f, -1.0f, 2.0f, 5.0f, 2.0f, Dilation(-0.01f))  // lower
                    .uv(20, 48)
                    .cuboid(-1.5f, 3.0f, -1.5f, 3.0f, 2.0f, 3.0f, Dilation(-0.02f))  // hoof
                ,
                ModelTransform.pivot(0.0f, 5.0f, 0.0f),
            )

            val legBackLeft = root.addChild(
                "legBackLeft",
                ModelPartBuilder.create()
                    .uv(0, 26)
                    .cuboid(-1.5f, -1.0f, -1.5f, 3.0f, 6.0f, 3.0f)  // upper
                ,
                ModelTransform.pivot(-2.5f, 14.0f, 3.0f),
            )

            legBackLeft.addChild(
                "legBackLeftLower",
                ModelPartBuilder.create()
                    .uv(36, 35)
                    .cuboid(-1.0f, -1.0f, -1.0f, 2.0f, 5.0f, 2.0f, Dilation(-0.01f))  // lower
                    .uv(32, 48)
                    .cuboid(-1.5f, 3.0f, -1.5f, 3.0f, 2.0f, 3.0f, Dilation(-0.02f))  // hoof
                ,
                ModelTransform.pivot(0.0f, 5.0f, 0.0f),
            )

            val legBackRight = root.addChild(
                "legBackRight",
                ModelPartBuilder.create()
                    .uv(12, 26)
                    .cuboid(-1.5f, -1.0f, -1.5f, 3.0f, 6.0f, 3.0f)  // upper
                ,
                ModelTransform.pivot(2.5f, 14.0f, 3.0f),
            )

            legBackRight.addChild(
                "legBackRightLower",
                ModelPartBuilder.create()
                    .uv(44, 35)
                    .cuboid(-1.0f, -1.0f, -1.0f, 2.0f, 5.0f, 2.0f, Dilation(-0.01f))  // lower
                    .uv(44, 48)
                    .cuboid(-1.5f, 3.0f, -1.5f, 3.0f, 2.0f, 3.0f, Dilation(-0.02f))  // hoof
                ,
                ModelTransform.pivot(0.0f, 5.0f, 0.0f),
            )

            return TexturedModelData.of(modelData, 64, 64)
        }
    }
}
