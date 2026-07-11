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

        // Knees and hocks stay locked through the gait; only the rear and the gallop
        // fold them. They are still assigned every frame, because one model instance
        // serves every unicorn on screen -- a knee left folded by the last entity
        // rendered would ride along onto the next one. `body.pitch` is reset for the
        // same reason: only the charge ever writes it.
        legFrontLeftLower.pitch = 0.0f
        legFrontRightLower.pitch = 0.0f
        legBackLeftLower.pitch = 0.0f
        legBackRightLower.pitch = 0.0f
        body.pitch = 0.0f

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

        // Rearing while a rainbow runs, and paddling while out of its depth. One
        // gesture at two amplitudes: the renderer has already swung the whole model
        // backward about the hip by `theta` and dropped it by `sink` -- head, tail and
        // legs all hang off root rather than off body, so no single part here could
        // have done it. What is left is to pose the joints against it.
        //
        // The one identity to keep in mind: a segment pitched by p in model space
        // ends up leaning (p - theta) backward in the world, because the model is
        // already tipped by theta. Every angle below is written as theta plus the
        // world lean it is meant to end at, so it reads as the pose you see.
        //
        // `swim` is already scaled by (1 - rear), so every `rear * A + swim * B` below
        // is a crossfade rather than a doubling, and a unicorn that starts a rainbow
        // while afloat rises out of the paddle into the rear instead of past it.
        val rear = entity.rearAmount(1.0f)
        val swim = entity.swimAmount(1.0f)
        // Ticks into a running charge, or negative if none is. Declared up here
        // because poseNod needs it inside the rear block too -- a unicorn cannot rear
        // and charge at once, but poseNod is one function and takes one set of
        // arguments wherever it is called from.
        val chargeTicks = entity.chargeElapsed(1.0f)
        if (rear > 0.0f || swim > 0.0f) {
            val pose = rear + swim
            // The lean is the running pose's, read off the entity rather than named
            // here: a rear, a stomp and a kick each swing the body by a different
            // signed angle, and every joint below is measured against whichever one
            // the body is actually doing.
            val theta = rear * entity.rearRadians() +
                swim * HornedEntity.SWIM_MAX_RADIANS

            // One clock drives all four legs. The forelegs sit a third of a cycle apart
            // so the pair never reads as one welded limb, and the hind pair is offset
            // again against the front -- what makes a paddle read as swimming rather
            // than as four legs bicycling in unison.
            val pawL = MathHelper.cos(animationProgress * PAW_RATE)
            val pawR = MathHelper.cos(animationProgress * PAW_RATE + PAW_OFFSET)
            val kickL = MathHelper.cos(animationProgress * PAW_RATE + HIND_OFFSET)
            val kickR = MathHelper.cos(animationProgress * PAW_RATE + HIND_OFFSET + PAW_OFFSET)

            // Hind legs, and the whole reason the leg is two parts. Rearing: the hip
            // finishes (LEG_PX - sink) above the ground, and two equal segments span
            // exactly that when each sits `delta` off the vertical -- femur behind it,
            // cannon in front. So the hock breaks, the croup sits down, and the hoof
            // stays planted directly under the hip for every value of rear rather than
            // only at the two ends of the ramp. `delta` needs no `rear` factor of its
            // own: it is an arccos of a sink that already carries one, so it vanishes
            // with the rear.
            //
            // A swimming unicorn has nothing to plant on. The same two joints trail the
            // leg behind the vertical and draw the hoof up under the belly instead.
            //
            // rearSinkPixels() is the running pose's sink, not the rainbow's: a pose
            // that leans further drops the hip further, and the hock has to fold to
            // match or the planted hoof leaves the ground.
            val sink = entity.rearSinkPixels() * rear
            val delta = acos((1.0f - sink / LEG_PX).coerceIn(-1.0f, 1.0f))
            legBackLeft.pitch = theta + delta + swim * (HIND_TRAIL + kickL * STROKE_SWING)
            legBackRight.pitch = theta + delta + swim * (HIND_TRAIL + kickR * STROKE_SWING)
            legBackLeftLower.pitch = -2.0f * delta - swim * (HIND_FOLD + kickL * STROKE_FOLD)
            legBackRightLower.pitch = -2.0f * delta - swim * (HIND_FOLD + kickR * STROKE_FOLD)

            // Front legs hang clear of the ground and paw at the air. The paw rides
            // on top of the fold rather than replacing it, so the knee stays bent
            // through the whole stroke. Swimming reaches further out and folds far less:
            // FORE_FOLD tucks the hoof up against the forearm for a strike, which under
            // water would be a leg that never leaves the chest.
            legFrontLeft.pitch = theta - rear * (FORE_LEAN + pawL * PAW_SWING) -
                swim * (SWIM_LEAN + pawL * STROKE_SWING)
            legFrontRight.pitch = theta - rear * (FORE_LEAN + pawR * PAW_SWING) -
                swim * (SWIM_LEAN + pawR * STROKE_SWING)
            legFrontLeftLower.pitch = rear * (FORE_FOLD + pawL * PAW_FOLD) +
                swim * (SWIM_FOLD + pawL * STROKE_FOLD)
            legFrontRightLower.pitch = rear * (FORE_FOLD + pawR * PAW_FOLD) +
                swim * (SWIM_FOLD + pawR * STROKE_FOLD)

            // The barrel sways and breathes on clocks that share no period, so ten
            // seconds of holding never settles into a loop the eye can catch. Afloat it
            // reads as the water working on the barrel, which is why it is scaled by the
            // whole pose and not by the rear alone.
            val sway = MathHelper.cos(animationProgress * SWAY_RATE) * pose
            body.yaw = sway * SWAY_YAW
            body.roll = sway * SWAY_ROLL
            body.pivotY = MathHelper.cos(animationProgress * BREATH_RATE) * BREATH * pose

            // Back to exactly what HornedEntity.hornTip assumes: the aimed head, plus
            // the nod it shares with us. The graze idle above would otherwise swing the
            // horn through angles hornTip cannot see, and the arc would anchor off the
            // tip while looking almost right.
            head.yaw = headYaw * DEG_TO_RAD
            head.pitch = headPitch * DEG_TO_RAD +
                entity.poseNod(animationProgress, rear, swim, chargeTicks)
            head.roll = 0.0f

            // The tail obeys the same identity as the legs, and it is the one place
            // forgetting it is obvious: a pitch of TAIL_LIFT alone leans (TAIL_LIFT -
            // theta) *forward* once the body is up, swinging the tuft under the belly
            // and through the hind legs. Adding theta holds it vertical; TAIL_STREAM
            // then carries it back, clear of the croup that has just dropped behind --
            // or, afloat, streaming in the water astern.
            tail.pitch = theta + TAIL_LIFT + pose * TAIL_STREAM
        }

        // The charge: a two-beat gallop crossfaded over the trot, and the skid that ends
        // it. Every weight is scaled by the charge's own phase and never by limbDistance,
        // because during a run the speed is Charge.SPEED -- a chosen constant -- so the
        // legs have nothing to read a cadence off. The trot underneath is still computed,
        // and every joint here lerps away from whatever it left.
        //
        // Nothing below leans the body about the hip, so unlike the rear there is no
        // `theta` to measure against: the renderer leaves a charging unicorn upright and
        // only its joints move. `body.pitch` therefore pitches the barrel alone -- head,
        // tail and legs hang off root, not off body, and stay where they were put.
        if (chargeTicks >= 0.0f) {
            val gallop = Charge.gallopAmount(chargeTicks)
            val paw = Charge.pawAmount(chargeTicks)

            // Two recoveries, and they are not one envelope drawn two ways. A charge that ran
            // its length skids to a halt in fifteen ticks; a charge that hit a wall slid
            // nothing, and spends thirty-four being dazed. Different curves over different
            // windows -- so each is asked for separately, and `chargeBounced` picks.
            val bounced = entity.chargeBounced
            val skid = if (bounced) 0.0f else Charge.skidAmount(chargeTicks)
            val woozy = if (bounced) Charge.woozyAmount(chargeTicks) else 0.0f
            // At most one of the three is non-zero at any tick -- the gallop is gone by the
            // tick the recovery begins, and the two recoveries are mutually exclusive -- so
            // the sum is a lerp weight in [0, 1] and not a doubling.
            val running = gallop + skid + woozy

            // Rocking horse: the forelegs reach together and the hind legs drive together,
            // half a cycle apart. Diagonal pairs read as a jog however fast the ground goes
            // by, which is exactly what the trot underneath looks like at 0.45 blocks a tick.
            val beat = Charge.beat(chargeTicks)
            val fore = MathHelper.cos(beat)
            val hind = MathHelper.cos(beat + GALLOP_SPLIT)

            legFrontLeft.pitch = MathHelper.lerp(gallop, legFrontLeft.pitch, fore * GALLOP_REACH)
            legFrontRight.pitch = MathHelper.lerp(gallop, legFrontRight.pitch, fore * GALLOP_REACH)
            legBackLeft.pitch = MathHelper.lerp(gallop, legBackLeft.pitch, hind * GALLOP_DRIVE)
            legBackRight.pitch = MathHelper.lerp(gallop, legBackRight.pitch, hind * GALLOP_DRIVE)

            // Positive pitch swings a hoof backward, so a leg folds as it comes back under
            // the body and straightens as it reaches out. `fore` is +1 with the foreleg
            // trailing; `hind` is +1 with the hind leg driving, and its hock breaks the
            // opposite way from the knee, as a horse's does.
            val knee = gallop * GALLOP_KNEE * (1.0f + fore) * 0.5f
            val hock = -gallop * GALLOP_HOCK * (1.0f - hind) * 0.5f
            legFrontLeftLower.pitch = knee
            legFrontRightLower.pitch = knee
            legBackLeftLower.pitch = hock
            legBackRightLower.pitch = hock

            // The tell. The head is already down -- poseNod carries that, below -- and the
            // near foreleg paws the ground. The near one only: a matched pair scraping
            // together is a curtsey, not a threat.
            val pawSwing = MathHelper.cos(animationProgress * WINDUP_PAW_RATE)
            legFrontLeft.pitch += paw * (WINDUP_PAW_LEAN + pawSwing * WINDUP_PAW_SWING)
            legFrontLeftLower.pitch += paw * (WINDUP_PAW_FOLD - pawSwing * WINDUP_PAW_FOLD)

            // The skid, laid over whatever the gallop left: forelegs thrown out in front
            // and braced nearly straight, hind legs drawn up under the belly.
            legFrontLeft.pitch = MathHelper.lerp(skid, legFrontLeft.pitch, -SKID_BRACE)
            legFrontRight.pitch = MathHelper.lerp(skid, legFrontRight.pitch, -SKID_BRACE)
            legFrontLeftLower.pitch = MathHelper.lerp(skid, legFrontLeftLower.pitch, SKID_FETLOCK)
            legFrontRightLower.pitch = MathHelper.lerp(skid, legFrontRightLower.pitch, SKID_FETLOCK)
            legBackLeft.pitch = MathHelper.lerp(skid, legBackLeft.pitch, SKID_TUCK)
            legBackRight.pitch = MathHelper.lerp(skid, legBackRight.pitch, SKID_TUCK)
            legBackLeftLower.pitch = MathHelper.lerp(skid, legBackLeftLower.pitch, -SKID_HOCK)
            legBackRightLower.pitch = MathHelper.lerp(skid, legBackRightLower.pitch, -SKID_HOCK)

            // The woozy recovery, in place of the skid. Nothing was slid: the unicorn walked
            // into a wall, so it sags. The forelegs buckle, the hind legs plant under it, and
            // the whole barrel settles toward the ground -- see HornedEntity.woozySinkPixels,
            // which is what separates a daze from a stumble. The head's loll and hang are not
            // here either: they are poseTurn and poseNod, because hornTip adds the same angles.
            legFrontLeft.pitch = MathHelper.lerp(woozy, legFrontLeft.pitch, WOOZY_FORE)
            legFrontRight.pitch = MathHelper.lerp(woozy, legFrontRight.pitch, WOOZY_FORE)
            legFrontLeftLower.pitch = MathHelper.lerp(woozy, legFrontLeftLower.pitch, WOOZY_KNEE)
            legFrontRightLower.pitch = MathHelper.lerp(woozy, legFrontRightLower.pitch, WOOZY_KNEE)
            legBackLeft.pitch = MathHelper.lerp(woozy, legBackLeft.pitch, -WOOZY_HIND)
            legBackRight.pitch = MathHelper.lerp(woozy, legBackRight.pitch, -WOOZY_HIND)
            legBackLeftLower.pitch = MathHelper.lerp(woozy, legBackLeftLower.pitch, WOOZY_HOCK)
            legBackRightLower.pitch = MathHelper.lerp(woozy, legBackRightLower.pitch, WOOZY_HOCK)

            // Positive pitches the barrel nose-down. The gallop rocks it about level a
            // quarter cycle behind the forelegs; the skid throws it back and holds it; the
            // impact drops it onto the forehand.
            body.pitch = gallop * MathHelper.cos(beat + GALLOP_PITCH_PHASE) * GALLOP_PITCH -
                skid * SKID_PITCH + woozy * WOOZY_SAG
            body.yaw = MathHelper.lerp(running, body.yaw, 0.0f)
            // The barrel staggers against the head's loll rather than with it. Safe to write
            // here and nowhere else: head, tail and legs hang off root, not off body, so this
            // turns the barrel alone and hornTip -- which reads the entity's bodyYaw, not this
            // part's -- is untouched by it.
            body.yaw -= woozy * Charge.lollYaw(chargeTicks) * WOOZY_SWAY
            body.roll = MathHelper.lerp(running, body.roll, 0.0f)
            body.pivotY = MathHelper.lerp(gallop, body.pivotY, MathHelper.cos(beat) * GALLOP_BOB)
            // Down toward the ground, on top of whatever the gallop's bob left. Model y grows
            // downward, so this adds. The head and tail hang off root rather than off body, so
            // they are carried down by hand -- as the gallop's bob already is, two lines on.
            //
            // Read off the entity and not off a constant here, because hornTip subtracts the
            // very same distance. A sink the model knew and hornTip did not would lower the
            // drawn horn and leave the sparkles hanging where it used to be.
            body.pivotY += entity.woozySinkPixels(chargeTicks)
            head.pivotY = NECK_Y + body.pivotY
            tail.pivotY = TAIL_Y + body.pivotY

            // Streaming out behind, and held there through the skid -- but dropped by the
            // impact, which took the drive out of the animal.
            tail.pitch = MathHelper.lerp(running, tail.pitch, TAIL_LIFT + GALLOP_TAIL)
            tail.pitch = MathHelper.lerp(woozy, tail.pitch, WOOZY_TAIL)
            tail.yaw = MathHelper.lerp(running, tail.yaw, 0.0f)

            // Back to exactly what HornedEntity.hornTip assumes: the aimed head, plus the
            // pose's own yaw and pitch -- for a charge, the drop that levels the horn at chest
            // height, and the loll that ends a charge which hit something. The graze idle
            // above would otherwise swing the horn through angles hornTip cannot see, and the
            // sparkles would leave the tip. They are the tell-tale: a horn the sparkles have
            // left is a horn whose attack volume is somewhere the horn is not.
            //
            // Which is also why the loll is a yaw paired with a pitch, and the roll stays
            // nailed to zero. Rolling a dazed head about the muzzle's own axis is the natural
            // way to draw this, and hornTip does not model roll: the tip would swing and the
            // sparkles would not. Yaw and pitch together trace the tip around a ring -- and
            // because the sparkles do follow those two, the ring is drawn in stars.
            head.yaw = headYaw * DEG_TO_RAD + entity.poseTurn(chargeTicks)
            head.pitch = headPitch * DEG_TO_RAD +
                entity.poseNod(animationProgress, rear, swim, chargeTicks)
            head.roll = 0.0f
        }
    }

    companion object {
        const val DEG_TO_RAD = 0.017453292f  // PI / 180
        const val LEG_SWING = 0.6981f  // 40 deg
        const val NECK_Y = 3.0f  // the withers; head.rp.y
        const val TAIL_Y = 3.0f  // the dock; tail.rp.y
        const val TAIL_LIFT = 0.15f  // carried a little away from the croup

        // The rear. The lean itself belongs to the running pose and is read through
        // entity.rearRadians(), not copied, because every angle below is measured
        // against it.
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

        // The paddle. The lean is HornedEntity.SWIM_MAX_RADIANS, again read from there
        // rather than copied. All four legs share PAW_RATE and PAW_OFFSET with the rear;
        // what differs is where they hang and how far the stroke carries them.
        //
        // SWIM_LEAN and SWIM_FOLD together are what stop this reading as a horse
        // standing in the sea. A foreleg that merely hangs is a leg looking for a floor,
        // however hard it swings. The knee has to come up and forward -- 34 degrees of
        // upper leg ahead of vertical, folded 69 degrees at the knee -- so the cannon
        // lies roughly level and the hoof paddles out in front of the chest.
        const val HIND_OFFSET = 3.1f  // hind pair, near half a cycle behind the front
        const val SWIM_LEAN = 0.60f  // foreleg, ahead of world vertical; knee up
        const val SWIM_FOLD = 1.20f  // knee, folding the cannon up toward level
        const val HIND_TRAIL = 0.35f  // hind leg, behind world vertical
        const val HIND_FOLD = 0.50f  // hock, hoof drawn up under the belly
        const val STROKE_SWING = 0.40f  // how far one stroke carries any limb
        const val STROKE_FOLD = 0.35f  // and how much its lower joint opens with it

        // The charge. Charge.kt owns the clock -- when each leg of the pose begins, how
        // the weights ramp, and the beat rate. These are only the angles it drives.
        const val GALLOP_SPLIT = 3.14159f  // half a cycle: the hind pair against the front
        const val GALLOP_REACH = 0.95f  // foreleg, fore and aft of vertical
        const val GALLOP_DRIVE = 0.85f  // hind leg; it drives less far than the front reaches
        const val GALLOP_KNEE = 1.20f  // knee, folded as the hoof comes back under the body
        const val GALLOP_HOCK = 0.90f  // hock, breaking the other way
        const val GALLOP_PITCH = 0.16f  // barrel, rocking about level
        const val GALLOP_PITCH_PHASE = 1.5708f  // a quarter cycle behind the forelegs
        const val GALLOP_BOB = 1.4f  // pixels; more than the trot's 0.6, as a gallop is
        const val GALLOP_TAIL = 0.55f  // streaming out behind

        // The windup's paw. Quicker than the rear's, which is a flourish; this one is a
        // threat, and it is the second of the two things that say so -- the first being
        // the horn sparkling three times as hard. See HornedEntity.spawnHornSparkles.
        const val WINDUP_PAW_RATE = 0.55f
        const val WINDUP_PAW_LEAN = -0.30f  // near foreleg, held out ahead of vertical
        const val WINDUP_PAW_SWING = 0.35f  // and scraping fore and aft about that
        const val WINDUP_PAW_FOLD = 0.40f  // the knee opening and closing with the scrape

        // The skid. Fifteen ticks the unicorn has earned by not being able to steer.
        const val SKID_BRACE = 0.85f  // forelegs thrown out in front
        const val SKID_FETLOCK = 0.10f  // and braced nearly straight
        const val SKID_TUCK = 0.55f  // hind legs drawn up under the belly
        const val SKID_HOCK = 0.70f
        const val SKID_PITCH = 0.28f  // barrel thrown back; subtracted, so nose-up

        // The woozy recovery: the charge that hit a wall. The same fifteen ticks as the skid,
        // and the same envelope. The head's shake and lift are not here -- they belong to
        // HornedEntity.poseTurn and .poseNod, which hornTip reads too. The sink is not here
        // either: it is HornedEntity.woozySinkPixels, for the same reason.
        const val WOOZY_FORE = -0.50f  // forelegs rocked back under, not thrown out
        const val WOOZY_KNEE = 1.05f  // and buckled hard: 60 degrees, the weight is on them
        const val WOOZY_HIND = 0.34f  // hind legs planted, taking what is left
        const val WOOZY_HOCK = 0.52f
        const val WOOZY_SAG = 0.32f  // barrel dropped onto the forehand; added, so nose-down
        const val WOOZY_SWAY = 0.18f  // and staggering against the head's loll
        const val WOOZY_TAIL = 0.05f  // dropped, not streaming

        val LAYER: EntityModelLayer =
            EntityModelLayer(Identifier.of("prismhoof", "unicorn"), "main")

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
