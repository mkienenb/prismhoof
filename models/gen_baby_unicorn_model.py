#!/usr/bin/env python3
"""Baby unicorn (foal) model spec.

Same frame as the adult: y grows downward, ground is y=24, model faces -z.
This is not the adult scaled down. A uniform shrink reads as a toy horse,
because what makes a foal legible as a foal is that the head *doesn't* shrink
with the body. Measured against `gen_unicorn_model.py`:

    barrel    8x8x16 -> 6x5x10   (0.6 of the adult's length)
    skull     5x4x7  -> 6x6x7    (wider and taller than the adult's)
    eyes      1x1x1  -> a 3x4 octagon, 2x2 pupil, 1x1 glint: half the cheek
    horn      3 segments, 7px -> 2 segments, 4px: a nub
    legs      15px   -> 11px     (0.73, against a 0.63 body)

So the head is bigger in absolute terms than the adult's, the legs are long
for the body, and the horn has barely started. Withers land at 0.94 blocks
(the adult's are at 1.375) and the horn tip at 1.75 (the adult's at 2.375).
The tip still overhangs the hitbox, as the adult's does.

Structure follows the adult exactly -- head is one part hinged at the withers,
as vanilla's horse groups it, and each leg is a femur with a cannon hung off it
at the knee so the hock can bend for a rear. Legs pair diagonally into a trot.

Packing, emission and the self-checks live in modelgen.py.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import modelgen  # noqa: E402

# See gen_unicorn_model: interpenetrating boxes sharing a face plane z-fight in
# game even where Blender resolves them. Each box in an overlapping set shrinks
# by a hundredth of a pixel so no two faces are ever exactly coincident.
EPS = 0.01

# The withers, at the barrel's top face. Needed again in setAngles: bobbing the
# body reassigns pivotY, which would otherwise reset the neck to y=0.
NECK_Y = 10.0
TAIL_Y = 10.0

# name, (minx,miny,minz), (dx,dy,dz), delta
GROUPS = {
    "body": {
        "rp": (0.0, 0.0, 0.0),
        "boxes": [
            # Short and shallow: 10px long against the adult's 16, and the back
            # sits at y=9 -> 15px above ground, 0.94 blocks at the withers.
            ("barrel", (-3, 9, -5), (6, 5, 10), 0.0),
            # Half a pixel narrower and shallower than the barrel on every side,
            # so their faces never meet its faces. Each butts against a barrel
            # end cap: coincident planes, but opposed normals, so backface
            # culling draws exactly one of them.
            ("chest", (-2.5, 9.5, -7), (5, 4, 2), -EPS),
            ("croup", (-2.5, 9.5, 5), (5, 4, 2), -EPS),
        ],
    },
    # Hinged at the withers: neck + skull + horn + mane + ears, one part.
    #
    # Every box below is quoted with its *absolute* y and z in the comments,
    # because what matters here is the union of the boxes seen from the side.
    # The first pass sized each box sensibly on its own and left two holes in
    # that union -- open air, visible straight through the neck in the render.
    # Consecutive boxes must overlap in BOTH y and z, not merely touch.
    "head": {
        "rp": (0.0, NECK_Y, -5.0),
        "boxes": [
            # Two boxes, the upper stepped forward and up -- the whole lean of
            # the neck, baked into geometry because ModelTransform gets only a
            # pivot and any base rotation would be clobbered by look-tracking.
            # Short and steep, not long and shallow: the first pass ran the neck
            # out 12px in front of a 10px barrel and the foal read as a giraffe.
            # The skull now sits over the chest. neck0's base sinks 3px into the
            # barrel so the joint has no seam when the head turns.
            ("neck0", (-2, -4, -2), (4, 6, 5), 0.0),        # y 6..12,  z -7..-2
            ("neck1", (-1.5, -7, -4), (3, 5, 4), -EPS),     # y 3..8,   z -9..-5
            # 6x6x7, against the adult's 5x4x7: bigger in absolute terms than a
            # grown unicorn's, on a body two thirds the size. Overlaps neck1 by
            # three pixels in y and z rather than butting against it -- a bare
            # butt joint at the poll creases when the head pitches down. Crown
            # lands at y=0, i.e. 1.5 blocks: 0.56 above the withers, the same
            # rise the adult has, so the big head does not read as stuck on a
            # pole.
            ("skull", (-3, -10, -8), (6, 6, 7), -2 * EPS),  # y 0..6,   z -13..-6
            # Blunt and short, the way a foal's is. Dropped half a pixel below
            # the skull's underside: sharing that plane would z-fight along the
            # jaw, which is exactly where the eye goes looking.
            ("muzzle", (-2, -7.5, -10), (4, 4, 3), -3 * EPS),  # y 2.5..6.5, z -15..-12
            # The whole point of the exercise: a 3x3 footprint on the cheek
            # against the adult's 1x1, set low and forward where a foal's eye
            # sits, with two pixels of skull above it and one below.
            #
            # Four boxes each, because a lone slab reads as a window, not an eye.
            # Two crossed bars -- one 3 tall by 3 deep, one 2 tall by 4 deep --
            # union to a 3x4 octagon, chamfering the four corners by half a pixel
            # apiece. The 2x2 pupil sits proud in the middle, and a 1x1 glint
            # sits proud of *that*, high and toward the muzzle, where a catchlight
            # falls. The sclera is 4 deep rather than 3 so a full pixel of white
            # shows fore and aft of the pupil; at 3 the rim was half a pixel and
            # the eye rendered as a black hole.
            #
            # The bars share an outer face plane, so the horizontal one is dilated
            # inwards or the whole eye z-fights. Pupil and glint each stand a
            # further tenth of a pixel out, which needs no dilation.
            ("eye_l_bar_v", (-3.1, -8, -7), (1, 3, 3), 0.0),
            ("eye_l_bar_h", (-3.1, -7.5, -7.5), (1, 2, 4), -EPS),
            ("pupil_l", (-3.2, -7.5, -6.5), (1, 2, 2), 0.0),
            ("glint_l", (-3.3, -7.5, -6.5), (1, 1, 1), 0.0),
            ("eye_r_bar_v", (2.1, -8, -7), (1, 3, 3), 0.0),
            ("eye_r_bar_h", (2.1, -7.5, -7.5), (1, 2, 4), -EPS),
            ("pupil_r", (2.2, -7.5, -6.5), (1, 2, 2), 0.0),
            ("glint_r", (2.3, -7.5, -6.5), (1, 1, 1), 0.0),
            # A pixel taller than the adult's, on a skull that is itself taller,
            # and set back on the crown behind the horn.
            ("ear_l", (-2.5, -13, -3), (1, 3, 1), 0.0),
            ("ear_r", (1.5, -13, -3), (1, 3, 1), 0.0),
            # Two segments and 4px, against the adult's three and 7px. It has
            # barely erupted: a bud on the brow, not a spiral. The tip lands at
            # 1.75 blocks, against the adult's 2.375.
            ("horn_base", (-1, -12, -6), (2, 2, 2), 0.0),
            ("horn_nub", (-0.5, -14, -5.5), (1, 2, 1), -EPS),
            # Floppy, and taller than the horn it sits behind. Its front face
            # would otherwise be coplanar with horn_base's back face.
            ("forelock", (-0.5, -13, -4), (1, 3, 2), -EPS),
            # The mane is a 1px fin, and it exists only where it clears the
            # neck's back face -- centred inside a 3px neck it would be wholly
            # interior and invisible. The back steps from z=-6 (skull) to -5
            # (neck1) to -2 (neck0), so the fin steps with it: one box anchored
            # in the skull, one behind neck1, one behind neck0 sinking into the
            # barrel. Each is 2px proud of the part it hides behind.
            ("mane_poll", (-0.5, -9, -2), (1, 5, 4), 0.0),   # y 1..6,  z -7..-3
            # Runs down to the barrel's top face at y=9. A pixel shorter and it
            # leaves a hole at z -2..-1, y 8..9, between neck0's back face and
            # the barrel -- the flood-fill check catches it, the eye does not.
            ("crest_mid", (-0.5, -6, 2), (1, 5, 3), -EPS),   # y 4..9,  z -3..0
            ("crest_low", (-0.5, -3, 4), (1, 3, 3), -2 * EPS),  # y 7..10, z -1..2
        ],
    },
    # Short switch, oversized tuft: a foal's tail is mostly brush.
    "tail": {
        "rp": (0.0, TAIL_Y, 6.0),
        "boxes": [
            ("dock", (-1, -1, -1), (2, 3, 2), 0.0),
            ("switch", (-1, 1, -0.5), (2, 5, 2), -EPS),
            ("tuft", (-1.5, 5, -1), (3, 4, 3), -2 * EPS),
        ],
    },
    # Pivots inset to z=-3 / z=+3 rather than the barrel's own ends at -5 / +5:
    # a leg flush with an end cap shares that cap's plane and z-fights across
    # the whole shoulder. Legs stand 1px proud of the barrel's sides, and the
    # inner faces stop at x=+-1, so the mirrored pair never meets at x=0.
    #
    # Split into femur and cannon at the knee, as the adult's are -- a rear needs
    # a hock that bends. The joint sits at y=19, halfway down a 10px leg, so the
    # segments are equal and setAngles' symmetric hock angle holds.
    "legFrontLeft": {
        "rp": (-2.5, 14.0, -3.0),
        "boxes": [
            # Starts a pixel above the pivot, sunk into the barrel, so swinging
            # the leg never opens a gap at the shoulder.
            ("upper", (-1.5, -1, -1.5), (3, 6, 3), 0.0),
        ],
    },
    "legFrontLeftLower": {
        "parent": "legFrontLeft",
        "rp": (0.0, 5.0, 0.0),
        "boxes": [
            # A pixel up into the femur, so the knee has no gap when it folds.
            ("lower", (-1, -1, -1), (2, 5, 2), -EPS),
            # Bottom face lands exactly on y=24. The cannon bone above it ends
            # a pixel inside, so it has no visible cap.
            ("hoof", (-1.5, 3, -1.5), (3, 2, 3), -2 * EPS),
        ],
    },
    "legFrontRight": {
        "rp": (2.5, 14.0, -3.0),
        "boxes": [
            ("upper", (-1.5, -1, -1.5), (3, 6, 3), 0.0),
        ],
    },
    "legFrontRightLower": {
        "parent": "legFrontRight",
        "rp": (0.0, 5.0, 0.0),
        "boxes": [
            ("lower", (-1, -1, -1), (2, 5, 2), -EPS),
            ("hoof", (-1.5, 3, -1.5), (3, 2, 3), -2 * EPS),
        ],
    },
    "legBackLeft": {
        "rp": (-2.5, 14.0, 3.0),
        "boxes": [
            ("upper", (-1.5, -1, -1.5), (3, 6, 3), 0.0),
        ],
    },
    "legBackLeftLower": {
        "parent": "legBackLeft",
        "rp": (0.0, 5.0, 0.0),
        "boxes": [
            ("lower", (-1, -1, -1), (2, 5, 2), -EPS),
            ("hoof", (-1.5, 3, -1.5), (3, 2, 3), -2 * EPS),
        ],
    },
    "legBackRight": {
        "rp": (2.5, 14.0, 3.0),
        "boxes": [
            ("upper", (-1.5, -1, -1.5), (3, 6, 3), 0.0),
        ],
    },
    "legBackRightLower": {
        "parent": "legBackRight",
        "rp": (0.0, 5.0, 0.0),
        "boxes": [
            ("lower", (-1, -1, -1), (2, 5, 2), -EPS),
            ("hoof", (-1.5, 3, -1.5), (3, 2, 3), -2 * EPS),
        ],
    },
}

# Hip pivot (y=14) to the ground (y=24), over two 5px segments.
LEG_PX = 24.0 - GROUPS["legBackLeft"]["rp"][1]

# The foal's widest rect is the barrel at 32px, so a 64px atlas shelves it
# alongside the skull instead of stranding it on a row of its own.
TEX_W = 64

SET_ANGLES = [
    "// Neck, skull, horn and mane are one part hinged at the withers, so",
    "// tracking the look vector swings the whole head and neck together.",
    "head.yaw = headYaw * DEG_TO_RAD",
    "head.pitch = headPitch * DEG_TO_RAD",
    "",
    "// The same diagonal trot as the adult, but stepped faster: the foal's",
    "// legs are shorter, so covering the same ground takes more strides.",
    "val phase = limbAngle * 0.9f",
    "val swing = MathHelper.cos(phase)",
    "",
    "legFrontLeft.pitch = swing * LEG_SWING * limbDistance",
    "legBackRight.pitch = swing * LEG_SWING * limbDistance",
    "legFrontRight.pitch = -swing * LEG_SWING * limbDistance",
    "legBackLeft.pitch = -swing * LEG_SWING * limbDistance",
    "",
    "// See UnicornModel: locked through the gait, but assigned every frame all",
    "// the same, because one model instance serves every foal on screen. So is",
    "// body.pitch, which only the charge ever writes.",
    "legFrontLeftLower.pitch = 0.0f",
    "legFrontRightLower.pitch = 0.0f",
    "legBackLeftLower.pitch = 0.0f",
    "legBackRightLower.pitch = 0.0f",
    "body.pitch = 0.0f",
    "",
    "// The barrel rises and falls twice per stride -- once per diagonal beat.",
    "// Nearly twice the adult's lift: the gait is a gambol, not a trot, and a",
    "// light body on long legs leaves the ground. Legs keep their own pivots,",
    "// so the hooves stay planted.",
    "val bob = MathHelper.cos(phase * 2.0f) * 1.1f * limbDistance",
    "body.pivotY = bob",
    "head.pivotY = NECK_Y + bob",
    "tail.pivotY = TAIL_Y + bob",
    "",
    "// The head is oversized and the neck is short, so it nods and swings",
    "// harder against the body than the adult's does.",
    "head.pitch += swing * 0.12f * limbDistance",
    "head.yaw += swing * 0.09f * limbDistance",
    "body.yaw = -swing * 0.06f * limbDistance",
    "body.roll = swing * 0.03f * limbDistance",
    "",
    "// Tail flagged high and swishing on its own clock, so it never falls",
    "// into step with the legs.",
    "tail.pitch = TAIL_LIFT + MathHelper.cos(phase * 2.0f) * 0.25f * limbDistance",
    "tail.yaw = MathHelper.cos(animationProgress * 0.22f) * 0.3f",
    "",
    "// Idle: not the adult's slow graze -- a foal fidgets. Three cosines at",
    "// rates with no common period, so the head never settles into a loop the",
    "// eye can catch. Fades out as soon as it starts moving.",
    "val idle = 1.0f - limbDistance",
    "head.pitch += MathHelper.cos(animationProgress * 0.11f) * 0.16f * idle",
    "head.yaw += MathHelper.cos(animationProgress * 0.07f) * 0.22f * idle",
    "head.roll = MathHelper.cos(animationProgress * 0.09f) * 0.10f * idle",
    "body.roll += MathHelper.cos(animationProgress * 0.05f) * 0.02f * idle",
    "",
    "// Rearing while a rainbow runs, and paddling while out of its depth. See",
    "// UnicornModel for the derivation -- the renderer has swung the model back about",
    "// the hip by `theta` and dropped it by `sink`, a segment pitched by p ends up",
    "// leaning (p - theta) backward in the world, and `swim` is pre-scaled by",
    "// (1 - rear) so the two poses crossfade rather than stack. The foal folds its",
    "// forelegs tighter than the adult and paws faster; short limbs fold up harder",
    "// and fidget quicker. It also has a busier idle to overwrite, so this block",
    "// lands last.",
    "val rear = entity.rearAmount(1.0f)",
    "val swim = entity.swimAmount(1.0f)",
    "// See UnicornModel: negative unless a charge is running, and declared up here",
    "// because poseNod takes it wherever it is called from.",
    "val chargeTicks = entity.chargeElapsed(1.0f)",
    "if (rear > 0.0f || swim > 0.0f) {",
    "    val pose = rear + swim",
    "    // The lean is the running pose's, read off the entity rather than named",
    "    // here: a rear, a stomp and a kick each swing the body by a different",
    "    // signed angle, and every joint below is measured against whichever one",
    "    // the body is actually doing.",
    "    val theta = rear * entity.rearRadians() +",
    "        swim * HornedEntity.SWIM_MAX_RADIANS",
    "",
    "    val pawL = MathHelper.cos(animationProgress * PAW_RATE)",
    "    val pawR = MathHelper.cos(animationProgress * PAW_RATE + PAW_OFFSET)",
    "    val kickL = MathHelper.cos(animationProgress * PAW_RATE + HIND_OFFSET)",
    "    val kickR = MathHelper.cos(animationProgress * PAW_RATE + HIND_OFFSET + PAW_OFFSET)",
    "",
    "    // Rearing: hocks break so the hoof stays planted under the sinking hip, and",
    "    // `delta` carries the rear factor already, inside the sink it is an arccos",
    "    // of. The sink is the running pose's, not the rainbow's. Swimming: nothing",
    "    // to plant on, so the same joints trail and kick.",
    "    val sink = entity.rearSinkPixels() * rear",
    "    val delta = acos((1.0f - sink / LEG_PX).coerceIn(-1.0f, 1.0f))",
    "    legBackLeft.pitch = theta + delta + swim * (HIND_TRAIL + kickL * STROKE_SWING)",
    "    legBackRight.pitch = theta + delta + swim * (HIND_TRAIL + kickR * STROKE_SWING)",
    "    legBackLeftLower.pitch = -2.0f * delta - swim * (HIND_FOLD + kickL * STROKE_FOLD)",
    "    legBackRightLower.pitch = -2.0f * delta - swim * (HIND_FOLD + kickR * STROKE_FOLD)",
    "",
    "    // The rear's tight FORE_FOLD would leave a paddling foal with its knees",
    "    // welded to its chest, so swimming folds far less and reaches further.",
    "    legFrontLeft.pitch = theta - rear * (FORE_LEAN + pawL * PAW_SWING) -",
    "        swim * (SWIM_LEAN + pawL * STROKE_SWING)",
    "    legFrontRight.pitch = theta - rear * (FORE_LEAN + pawR * PAW_SWING) -",
    "        swim * (SWIM_LEAN + pawR * STROKE_SWING)",
    "    legFrontLeftLower.pitch = rear * (FORE_FOLD + pawL * PAW_FOLD) +",
    "        swim * (SWIM_FOLD + pawL * STROKE_FOLD)",
    "    legFrontRightLower.pitch = rear * (FORE_FOLD + pawR * PAW_FOLD) +",
    "        swim * (SWIM_FOLD + pawR * STROKE_FOLD)",
    "",
    "    val sway = MathHelper.cos(animationProgress * SWAY_RATE) * pose",
    "    body.yaw = sway * SWAY_YAW",
    "    body.roll = sway * SWAY_ROLL",
    "    body.pivotY = MathHelper.cos(animationProgress * BREATH_RATE) * BREATH * pose",
    "",
    "    // Exactly what HornedEntity.hornTip assumes, plus the nod it shares with",
    "    // us. The three-cosine fidget above would otherwise swing the horn through",
    "    // angles hornTip cannot see, and the arc would anchor off the tip.",
    "    head.yaw = headYaw * DEG_TO_RAD",
    "    head.pitch = headPitch * DEG_TO_RAD +",
    "        entity.poseNod(animationProgress, rear, swim, chargeTicks)",
    "    head.roll = 0.0f",
    "",
    "    // See UnicornModel: without the theta the tuft swings forward under the",
    "    // belly, because TAIL_LIFT is a model-space angle and the body has moved.",
    "    tail.pitch = theta + TAIL_LIFT + pose * TAIL_STREAM",
    "}",
    "",
    "// The charge. Read UnicornModel for the derivation; what differs here is only",
    "// the amplitudes. A foal gallops with more of everything -- it reaches further,",
    "// folds tighter and rocks harder than its parent, on legs half the length.",
    "//",
    "// A foal cannot charge yet: BabyUnicornEntity's move set is empty until the",
    "// `foal` phase. This runs the moment one is added, and no sooner.",
    "if (chargeTicks >= 0.0f) {",
    "    val gallop = Charge.gallopAmount(chargeTicks)",
    "    val paw = Charge.pawAmount(chargeTicks)",
    "",
    "    // Two recoveries over two windows: a run that ran out skids, a run that hit a",
    "    // wall lolls its head through a longer daze. See UnicornModel.",
    "    val bounced = entity.chargeBounced",
    "    val skid = if (bounced) 0.0f else Charge.skidAmount(chargeTicks)",
    "    val woozy = if (bounced) Charge.woozyAmount(chargeTicks) else 0.0f",
    "    val running = gallop + skid + woozy",
    "",
    "    val beat = Charge.beat(chargeTicks)",
    "    val fore = MathHelper.cos(beat)",
    "    val hind = MathHelper.cos(beat + GALLOP_SPLIT)",
    "",
    "    legFrontLeft.pitch = MathHelper.lerp(gallop, legFrontLeft.pitch, fore * GALLOP_REACH)",
    "    legFrontRight.pitch = MathHelper.lerp(gallop, legFrontRight.pitch, fore * GALLOP_REACH)",
    "    legBackLeft.pitch = MathHelper.lerp(gallop, legBackLeft.pitch, hind * GALLOP_DRIVE)",
    "    legBackRight.pitch = MathHelper.lerp(gallop, legBackRight.pitch, hind * GALLOP_DRIVE)",
    "",
    "    val knee = gallop * GALLOP_KNEE * (1.0f + fore) * 0.5f",
    "    val hock = -gallop * GALLOP_HOCK * (1.0f - hind) * 0.5f",
    "    legFrontLeftLower.pitch = knee",
    "    legFrontRightLower.pitch = knee",
    "    legBackLeftLower.pitch = hock",
    "    legBackRightLower.pitch = hock",
    "",
    "    val pawSwing = MathHelper.cos(animationProgress * WINDUP_PAW_RATE)",
    "    legFrontLeft.pitch += paw * (WINDUP_PAW_LEAN + pawSwing * WINDUP_PAW_SWING)",
    "    legFrontLeftLower.pitch += paw * (WINDUP_PAW_FOLD - pawSwing * WINDUP_PAW_FOLD)",
    "",
    "    legFrontLeft.pitch = MathHelper.lerp(skid, legFrontLeft.pitch, -SKID_BRACE)",
    "    legFrontRight.pitch = MathHelper.lerp(skid, legFrontRight.pitch, -SKID_BRACE)",
    "    legFrontLeftLower.pitch = MathHelper.lerp(skid, legFrontLeftLower.pitch, SKID_FETLOCK)",
    "    legFrontRightLower.pitch = MathHelper.lerp(skid, legFrontRightLower.pitch, SKID_FETLOCK)",
    "    legBackLeft.pitch = MathHelper.lerp(skid, legBackLeft.pitch, SKID_TUCK)",
    "    legBackRight.pitch = MathHelper.lerp(skid, legBackRight.pitch, SKID_TUCK)",
    "    legBackLeftLower.pitch = MathHelper.lerp(skid, legBackLeftLower.pitch, -SKID_HOCK)",
    "    legBackRightLower.pitch = MathHelper.lerp(skid, legBackRightLower.pitch, -SKID_HOCK)",
    "",
    "    // The woozy recovery, in place of the skid. See UnicornModel.",
    "    legFrontLeft.pitch = MathHelper.lerp(woozy, legFrontLeft.pitch, WOOZY_FORE)",
    "    legFrontRight.pitch = MathHelper.lerp(woozy, legFrontRight.pitch, WOOZY_FORE)",
    "    legFrontLeftLower.pitch = MathHelper.lerp(woozy, legFrontLeftLower.pitch, WOOZY_KNEE)",
    "    legFrontRightLower.pitch = MathHelper.lerp(woozy, legFrontRightLower.pitch, WOOZY_KNEE)",
    "    legBackLeft.pitch = MathHelper.lerp(woozy, legBackLeft.pitch, -WOOZY_HIND)",
    "    legBackRight.pitch = MathHelper.lerp(woozy, legBackRight.pitch, -WOOZY_HIND)",
    "    legBackLeftLower.pitch = MathHelper.lerp(woozy, legBackLeftLower.pitch, WOOZY_HOCK)",
    "    legBackRightLower.pitch = MathHelper.lerp(woozy, legBackRightLower.pitch, WOOZY_HOCK)",
    "",
    "    body.pitch = gallop * MathHelper.cos(beat + GALLOP_PITCH_PHASE) * GALLOP_PITCH -",
    "        skid * SKID_PITCH + woozy * WOOZY_SAG",
    "    body.yaw = MathHelper.lerp(running, body.yaw, 0.0f)",
    "    body.yaw -= woozy * Charge.lollYaw(chargeTicks) * WOOZY_SWAY",
    "    body.roll = MathHelper.lerp(running, body.roll, 0.0f)",
    "    body.pivotY = MathHelper.lerp(gallop, body.pivotY, MathHelper.cos(beat) * GALLOP_BOB)",
    "    // The sag toward the ground; hornTip subtracts the same distance. See UnicornModel.",
    "    body.pivotY += entity.woozySinkPixels(chargeTicks)",
    "    head.pivotY = NECK_Y + body.pivotY",
    "    tail.pivotY = TAIL_Y + body.pivotY",
    "",
    "    tail.pitch = MathHelper.lerp(running, tail.pitch, TAIL_LIFT + GALLOP_TAIL)",
    "    tail.pitch = MathHelper.lerp(woozy, tail.pitch, WOOZY_TAIL)",
    "    tail.yaw = MathHelper.lerp(running, tail.yaw, 0.0f)",
    "",
    "    // Exactly what HornedEntity.hornTip assumes, plus the head drop that levels the",
    "    // horn and the loll that ends a charge which hit something. The three-cosine",
    "    // fidget above would otherwise leave the sparkles off the tip. The loll is a yaw",
    "    // and a pitch, and the roll stays zero: hornTip does not model roll.",
    "    head.yaw = headYaw * DEG_TO_RAD + entity.poseTurn(chargeTicks)",
    "    head.pitch = headPitch * DEG_TO_RAD +",
    "        entity.poseNod(animationProgress, rear, swim, chargeTicks)",
    "    head.roll = 0.0f",
    "}",
]

CONSTS = [
    "const val DEG_TO_RAD = 0.017453292f  // PI / 180",
    "const val LEG_SWING = 0.8727f  // 50 deg, against the adult's 40",
    f"const val NECK_Y = {NECK_Y}f  // the withers; head.rp.y",
    f"const val TAIL_Y = {TAIL_Y}f  // the dock; tail.rp.y",
    "const val TAIL_LIFT = 0.35f  // flagged high, as foals carry it",
    "",
    "// The rear. The lean itself belongs to the running pose and is read through",
    "// entity.rearRadians(), not copied, because every angle below is measured",
    "// against it.",
    f"const val LEG_PX = {LEG_PX}f  // hip pivot to the ground, over two segments",
    "const val FORE_LEAN = 0.30f  // forearm, ahead of world vertical",
    "const val FORE_FOLD = 2.00f  // knee; tighter than the adult's 1.75",
    "const val PAW_SWING = 0.34f  // a foal paws harder than it needs to",
    "const val PAW_FOLD = 0.45f",
    "const val PAW_RATE = 0.45f  // and quicker than the adult's 0.33",
    "const val PAW_OFFSET = 2.1f  // a third of a cycle between the two forelegs",
    "const val SWAY_RATE = 0.11f",
    "const val SWAY_YAW = 0.14f",
    "const val SWAY_ROLL = 0.08f",
    "const val BREATH_RATE = 0.26f  // no common period with SWAY_RATE",
    "const val BREATH = 0.3f  // pixels; the barrel only, so no seam opens",
    "const val TAIL_STREAM = 0.25f  // less than the adult's; already flagged high",
    "",
    "// The paddle. The lean is HornedEntity.SWIM_MAX_RADIANS -- shared with the",
    "// adult, because a foal floats at the same angle even though it strokes harder.",
    "// See UnicornModel: the knee comes up and forward, or the leg reads as standing",
    "// on a floor that is not there. The foal folds tighter, as it does everywhere.",
    "const val HIND_OFFSET = 3.1f  // hind pair, near half a cycle behind the front",
    "const val SWIM_LEAN = 0.55f  // foreleg, ahead of world vertical; knee up",
    "const val SWIM_FOLD = 1.35f  // knee; folded tighter than the adult's 1.20",
    "const val HIND_TRAIL = 0.32f  // hind leg, behind world vertical",
    "const val HIND_FOLD = 0.55f  // hock, hoof drawn up under the belly",
    "const val STROKE_SWING = 0.50f  // it thrashes harder than it needs to, as ever",
    "const val STROKE_FOLD = 0.42f",
    "",
    "// The charge. Charge.kt owns the clock; these are the angles, and the foal",
    "// overdoes every one of them against the adult's. Its legs are half as long, so",
    "// the same ground costs it more stride, and a gambol is what a foal has instead",
    "// of a gallop.",
    "const val GALLOP_SPLIT = 3.14159f  // half a cycle: the hind pair against the front",
    "const val GALLOP_REACH = 1.10f  // against the adult's 0.95",
    "const val GALLOP_DRIVE = 1.00f",
    "const val GALLOP_KNEE = 1.40f  // folds tighter, as it does everywhere",
    "const val GALLOP_HOCK = 1.05f",
    "const val GALLOP_PITCH = 0.22f  // a light body rocks harder",
    "const val GALLOP_PITCH_PHASE = 1.5708f  // a quarter cycle behind the forelegs",
    "const val GALLOP_BOB = 1.9f  // pixels; it leaves the ground, as its trot does",
    "const val GALLOP_TAIL = 0.45f  // less: it is already flagged high",
    "",
    "// The windup's paw, quicker again than the adult's 0.55 -- a foal fidgets even",
    "// when it means it.",
    "const val WINDUP_PAW_RATE = 0.70f",
    "const val WINDUP_PAW_LEAN = -0.34f",
    "const val WINDUP_PAW_SWING = 0.42f",
    "const val WINDUP_PAW_FOLD = 0.50f",
    "",
    "// The skid.",
    "const val SKID_BRACE = 0.95f",
    "const val SKID_FETLOCK = 0.12f",
    "const val SKID_TUCK = 0.65f",
    "const val SKID_HOCK = 0.85f",
    "const val SKID_PITCH = 0.34f  // subtracted, so nose-up",
    "",
    "// The woozy recovery. More of everything than the adult's, as the gallop is.",
    "const val WOOZY_FORE = -0.58f",
    "const val WOOZY_KNEE = 1.18f",
    "const val WOOZY_HIND = 0.40f",
    "const val WOOZY_HOCK = 0.60f",
    "const val WOOZY_SAG = 0.36f  // added, so nose-down",
    "const val WOOZY_SWAY = 0.22f",
    "const val WOOZY_TAIL = 0.05f",
]

SPEC = {
    "package": "org.gamenet.minecraft.prismhoof.client.model",
    "class_name": "BabyUnicornModel",
    "mod_id": "prismhoof",
    "layer_path": "baby_unicorn",
    # setAngles asks the entity how far into its rear it is.
    "entity_bound": "org.gamenet.minecraft.prismhoof.entity.HornedEntity",
    # The hock angle is an arccos of the sink; MathHelper has no acos. Charge owns
    # the gallop's clock, which setAngles reads and never derives.
    "imports": ["kotlin.math.acos", "org.gamenet.minecraft.prismhoof.entity.Charge"],
    "source": "models/baby_unicorn.blend (previewed) and the box spec",
    "script": "models/gen_baby_unicorn_model.py",
    "tex_w": TEX_W,
    "set_angles": SET_ANGLES,
    "consts": CONSTS,
    "out": ("/home/minecraft/Blender/src/main/kotlin/org/gamenet/minecraft"
            "/prismhoof/client/model/BabyUnicornModel.kt"),
}

# The adult's palette, since it is the same animal: pale coat, pink mane and
# tail, gold horn, violet hooves. A per-box entry overrides its group's, which
# is the only way to paint the horn and the mane differently from the skull
# they share a part with. The (hue, sat) form lets an accent hold its colour
# against a coat desaturated to near-white.
#
# Note the keys must name real boxes -- `hue_of` looks up "group.box" verbatim,
# so gen_unicorn_model's "head.crest" silently matches nothing and its crest
# renders coat-coloured. Both crest boxes are keyed by name here.
#
# atlas_pixels derives value from PAINT["v_base"] and the box name's hash, with
# no per-box override, so the eyes cannot be painted dark. Saturating them hard
# is the closest the placeholder palette gets to a foal's big dark eye.
HUES = {
    "body": 0.60,
    "head": 0.60,
    "tail": (0.92, 0.45),
    "legFrontLeft": 0.60,
    "legFrontRight": 0.60,
    "legBackLeft": 0.60,
    "legBackRight": 0.60,
    "legFrontLeftLower": 0.60,
    "legFrontRightLower": 0.60,
    "legBackLeftLower": 0.60,
    "legBackRightLower": 0.60,

    "head.horn_base": (0.13, 0.70),
    "head.horn_nub": (0.13, 0.70),
    "head.mane_poll": (0.92, 0.45),
    "head.crest_mid": (0.92, 0.45),
    "head.crest_low": (0.92, 0.45),
    "head.forelock": (0.92, 0.45),
    # A near-white sclera, a pupil dark enough to read as one, and a pure white
    # glint. These are the only boxes in any of these atlases that pin their own
    # value; every other box takes the light band PAINT["v_base"] sets up, which
    # cannot go dark.
    "head.eye_l_bar_v": (0.60, 0.04, 0.97),
    "head.eye_l_bar_h": (0.60, 0.04, 0.97),
    "head.eye_r_bar_v": (0.60, 0.04, 0.97),
    "head.eye_r_bar_h": (0.60, 0.04, 0.97),
    "head.pupil_l": (0.66, 0.75, 0.14),
    "head.pupil_r": (0.66, 0.75, 0.14),
    "head.glint_l": (0.60, 0.00, 1.00),
    "head.glint_r": (0.60, 0.00, 1.00),

    # The hooves moved into the lower part with the leg split; a stale
    # "legFrontLeft.hoof" would match nothing and render coat-coloured.
    "legFrontLeftLower.hoof": (0.75, 0.40),
    "legFrontRightLower.hoof": (0.75, 0.40),
    "legBackLeftLower.hoof": (0.75, 0.40),
    "legBackRightLower.hoof": (0.75, 0.40),
}

PAINT = {"sat": 0.12, "light_sat": 0.06, "v_base": 0.82, "v_span": 0.08}

TEXTURE_OUT = ("/home/minecraft/Blender/src/main/resources/assets/prismhoof"
               "/textures/entity/baby_unicorn.png")


def pack():
    return modelgen.pack(GROUPS, TEX_W)


def main():
    return modelgen.emit(GROUPS, SPEC)


if __name__ == "__main__":
    main()
