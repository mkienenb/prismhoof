#!/usr/bin/env python3
"""Unicorn model spec: a quadruped, so almost nothing carries over from the
two bipeds in this repo.

Frame is the project's usual one: y grows downward, ground is y=24, and the
model faces -z. The horse-shaped decisions:

- Neck, skull, horn and mane are a single part hinged at the withers. modelgen
  can nest parts, but vanilla's horse groups these the same way, so `head.pitch`
  swings the whole neck and the animal grazes for free. Splitting them would buy
  a neck that bends, and cost `HornedEntity.hornTip` a second joint to re-derive.
- Each leg *is* split: a `leg*` femur with a `leg*Lower` cannon hung off it at
  the knee. A rear needs a hock that bends, and a bend needs a joint. The lower
  part overlaps a pixel up into the upper so the corner never opens as it folds.
- The neck is a two-box staircase rather than a rotated cuboid. ModelTransform
  gets only a pivot from modelgen, and any base rotation set in setAngles is
  clobbered the moment look-tracking assigns `head.pitch`. Stepping the boxes
  forward as they rise bakes the lean into the geometry, where nothing can
  overwrite it.
- Legs pair diagonally in the gait (front-left with back-right): a trot, not
  the biped's alternating stride.

Everything above the withers pivot is local to it, so the horn tip at local
y=-17 lands 2.375 blocks off the ground. That overhangs the 1.6-block hitbox,
which is fine -- a horse's head does too.

Packing, emission and the self-checks live in modelgen.py.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import modelgen  # noqa: E402

# Interpenetrating boxes that happen to share a face plane z-fight in game even
# though Blender's renderer resolves them. Each box in an overlapping set is
# shrunk by a hundredth of a pixel so no two faces are ever exactly coincident.
# Invisible at 16px/block; the alternative shimmers.
EPS = 0.01

# The withers. The head group's pivot y, needed again in setAngles because
# bobbing the body means reassigning pivotY, which would otherwise reset the
# neck to y=0 and bury the head in the chest.
NECK_Y = 3.0
TAIL_Y = 3.0

# name, (minx,miny,minz), (dx,dy,dz), delta
GROUPS = {
    "body": {
        "rp": (0.0, 0.0, 0.0),
        "boxes": [
            # Back at y=2 -> 22px above ground = 1.375 blocks at the withers.
            ("barrel", (-4, 2, -8), (8, 8, 16), 0.0),
            # Chest and croup are a half-pixel narrower and shallower than the
            # barrel on every side, so their faces never meet its faces. Each
            # butts against a barrel end cap: coincident planes, but the normals
            # oppose, so backface culling draws exactly one of them.
            ("chest", (-3.5, 2.5, -11), (7, 7, 3), -EPS),
            ("croup", (-3.5, 2.5, 8), (7, 6, 2), -EPS),
        ],
    },
    # Hinged at the withers: neck + skull + horn + mane, one part.
    "head": {
        "rp": (0.0, NECK_Y, -8.0),
        "boxes": [
            # Two boxes, the upper stepped 3px forward, which is the whole lean
            # of the neck. Keep them short: a neck as tall as the legs are long
            # reads as a llama, which is what the first pass rendered as. The
            # poll lands at 1.94 blocks, a shade under two, and the horn is
            # what makes up the height. neck0's base sinks into the chest so
            # the joint has no visible seam when the head turns.
            ("neck0", (-2.5, -5, -4), (5, 6, 6), 0.0),
            ("neck1", (-2, -9, -6), (4, 5, 4), -EPS),
            # Overlaps neck1 by a pixel rather than butting against it: a bare
            # butt joint at the poll creases when the head pitches down.
            ("skull", (-2.5, -10, -12), (5, 4, 7), -2 * EPS),
            # Dropped half a pixel below the skull's underside: sharing that
            # plane would z-fight along the jaw, which is exactly where the eye
            # goes looking.
            ("muzzle", (-2, -8.5, -14.5), (4, 3, 3), -3 * EPS),
            # A tenth of a pixel proud of the skull's cheeks.
            ("eye_l", (-2.6, -9, -10.5), (1, 1, 1), 0.0),
            ("eye_r", (1.6, -9, -10.5), (1, 1, 1), 0.0),
            ("ear_l", (-2, -12, -8), (1, 2, 1), 0.0),
            ("ear_r", (1, -12, -8), (1, 2, 1), 0.0),
            # Three tapering segments, each stepped forward, so the horn leans
            # out over the muzzle and reads as a spiral rather than a spike.
            ("horn_base", (-1, -12, -11), (2, 2, 2), 0.0),
            ("horn_mid", (-0.5, -15, -11.5), (1, 3, 1), -EPS),
            ("horn_tip", (-0.5, -17, -12), (1, 2, 1), -2 * EPS),
            # Between horn and ears, the only strip of skull crown left free.
            ("forelock", (-0.5, -12, -9), (1, 2, 2), 0.0),
            # The mane is a 1px fin, and it only exists where it clears the
            # neck's back face -- centred inside a 4px neck it would be wholly
            # interior and invisible. The neck's back steps from z=-2 (neck1)
            # to z=2 (neck0), so the fin steps with it: one box behind the
            # skull, one behind neck1, one behind neck0 sinking into the barrel.
            ("mane_poll", (-0.5, -10.5, -6), (1, 4, 4), 0.0),
            ("crest_mid", (-0.5, -9.5, -2), (1, 5, 4), -EPS),
            ("crest_low", (-0.5, -6, 2), (1, 6, 2), -2 * EPS),
        ],
    },
    "tail": {
        "rp": (0.0, TAIL_Y, 9.0),
        "boxes": [
            ("dock", (-1.5, -1, -1), (3, 3, 3), 0.0),
            ("switch", (-1, 2, -0.5), (2, 8, 2), -EPS),
            ("tuft", (-1.5, 9, -1), (3, 4, 3), -2 * EPS),
        ],
    },
    # Pivots inset to z=-5 / z=+5 rather than the barrel's own ends at -8 / +8:
    # a leg flush with an end cap shares that cap's plane and z-fights across
    # the whole shoulder. Legs are 1px proud of the barrel's sides, as a
    # horse's are.
    #
    # Each leg is two parts. The femur hangs off root at the hip (y=10); the
    # cannon hangs off the femur at the knee (y=17), which puts the joint at the
    # midpoint of a 14px leg -- so the two segments are equal, and the hock angle
    # that reaches a given hip height is symmetric. setAngles leans on that.
    #
    # The cannon starts a pixel *above* its own pivot, buried inside the 4px-wide
    # femur (it is only 3px wide), the same trick the femur uses at the shoulder.
    # A cannon that began exactly at the joint would open a wedge of daylight at
    # the front of the knee the moment it folded.
    "legFrontLeft": {
        "rp": (-3.0, 10.0, -5.0),
        "boxes": [
            # Starts a pixel above the pivot, sunk into the barrel, so swinging
            # the leg never opens a gap at the shoulder.
            ("upper", (-2, -1, -2), (4, 8, 4), 0.0),
        ],
    },
    "legFrontLeftLower": {
        "parent": "legFrontLeft",
        "rp": (0.0, 7.0, 0.0),
        "boxes": [
            ("lower", (-1.5, -1, -1.5), (3, 7, 3), -EPS),
            # Bottom face lands exactly on y=24. The cannon bone above it ends
            # a pixel inside, so it has no visible cap.
            ("hoof", (-2, 5, -2), (4, 2, 4), -2 * EPS),
        ],
    },
    "legFrontRight": {
        "rp": (3.0, 10.0, -5.0),
        "boxes": [
            ("upper", (-2, -1, -2), (4, 8, 4), 0.0),
        ],
    },
    "legFrontRightLower": {
        "parent": "legFrontRight",
        "rp": (0.0, 7.0, 0.0),
        "boxes": [
            ("lower", (-1.5, -1, -1.5), (3, 7, 3), -EPS),
            ("hoof", (-2, 5, -2), (4, 2, 4), -2 * EPS),
        ],
    },
    "legBackLeft": {
        "rp": (-3.0, 10.0, 5.0),
        "boxes": [
            ("upper", (-2, -1, -2), (4, 8, 4), 0.0),
        ],
    },
    "legBackLeftLower": {
        "parent": "legBackLeft",
        "rp": (0.0, 7.0, 0.0),
        "boxes": [
            ("lower", (-1.5, -1, -1.5), (3, 7, 3), -EPS),
            ("hoof", (-2, 5, -2), (4, 2, 4), -2 * EPS),
        ],
    },
    "legBackRight": {
        "rp": (3.0, 10.0, 5.0),
        "boxes": [
            ("upper", (-2, -1, -2), (4, 8, 4), 0.0),
        ],
    },
    "legBackRightLower": {
        "parent": "legBackRight",
        "rp": (0.0, 7.0, 0.0),
        "boxes": [
            ("lower", (-1.5, -1, -1.5), (3, 7, 3), -EPS),
            ("hoof", (-2, 5, -2), (4, 2, 4), -2 * EPS),
        ],
    },
}

# Hip pivot (y=10) to the ground (y=24). setAngles derives the hock angle from
# this and HornedEntity's sink; it is pure geometry, so it lives with the boxes.
LEG_PX = 24.0 - GROUPS["legBackLeft"]["rp"][1]

# The barrel alone is a 48px-wide rect; a 64px atlas would shelf it alone and
# stack everything else beneath it, wasting most of a 128px-tall texture.
TEX_W = 128

SET_ANGLES = [
    "// Neck, skull, horn and mane are one part hinged at the withers, so",
    "// tracking the look vector swings the whole head and neck together.",
    "head.yaw = headYaw * DEG_TO_RAD",
    "head.pitch = headPitch * DEG_TO_RAD",
    "",
    "// Trot, not a walk: the diagonal pairs move together.",
    "val phase = limbAngle * 0.6662f",
    "val swing = MathHelper.cos(phase)",
    "",
    "legFrontLeft.pitch = swing * LEG_SWING * limbDistance",
    "legBackRight.pitch = swing * LEG_SWING * limbDistance",
    "legFrontRight.pitch = -swing * LEG_SWING * limbDistance",
    "legBackLeft.pitch = -swing * LEG_SWING * limbDistance",
    "",
    "// Knees and hocks stay locked through the gait; only the rear folds them.",
    "// They are still assigned every frame, because one model instance serves",
    "// every unicorn on screen -- a knee left folded by the last entity rendered",
    "// would ride along onto the next one.",
    "legFrontLeftLower.pitch = 0.0f",
    "legFrontRightLower.pitch = 0.0f",
    "legBackLeftLower.pitch = 0.0f",
    "legBackRightLower.pitch = 0.0f",
    "",
    "// The barrel rises and falls twice per stride -- once per diagonal",
    "// beat. Legs keep their own pivots, so the hooves stay planted.",
    "val bob = MathHelper.cos(phase * 2.0f) * 0.6f * limbDistance",
    "body.pivotY = bob",
    "head.pivotY = NECK_Y + bob",
    "tail.pivotY = TAIL_Y + bob",
    "",
    "// A nod on every stride, and the head swings a little against the body.",
    "head.pitch += swing * 0.05f * limbDistance",
    "head.yaw += swing * 0.0524f * limbDistance",
    "body.yaw = -swing * 0.0349f * limbDistance",
    "",
    "// Tail carried clear of the croup, swishing on its own clock so it never",
    "// falls into step with the legs.",
    "tail.pitch = TAIL_LIFT + MathHelper.cos(phase * 2.0f) * 0.12f * limbDistance",
    "tail.yaw = MathHelper.cos(animationProgress * 0.13f) * 0.18f",
    "",
    "// Idle: a slow graze. Fades out as soon as it starts moving.",
    "val idle = MathHelper.cos(animationProgress * 0.06f) * (1.0f - limbDistance)",
    "head.pitch += idle * 0.18f",
    "head.roll = idle * 0.05f",
    "body.roll = idle * 0.01f",
    "",
    "// Rearing while a rainbow runs, and paddling while out of its depth. One",
    "// gesture at two amplitudes: the renderer has already swung the whole model",
    "// backward about the hip by `theta` and dropped it by `sink` -- head, tail and",
    "// legs all hang off root rather than off body, so no single part here could",
    "// have done it. What is left is to pose the joints against it.",
    "//",
    "// The one identity to keep in mind: a segment pitched by p in model space",
    "// ends up leaning (p - theta) backward in the world, because the model is",
    "// already tipped by theta. Every angle below is written as theta plus the",
    "// world lean it is meant to end at, so it reads as the pose you see.",
    "//",
    "// `swim` is already scaled by (1 - rear), so every `rear * A + swim * B` below",
    "// is a crossfade rather than a doubling, and a unicorn that starts a rainbow",
    "// while afloat rises out of the paddle into the rear instead of past it.",
    "val rear = entity.rearAmount(1.0f)",
    "val swim = entity.swimAmount(1.0f)",
    "if (rear > 0.0f || swim > 0.0f) {",
    "    val pose = rear + swim",
    "    // The lean is the running pose's, read off the entity rather than named",
    "    // here: a rear, a stomp and a kick each swing the body by a different",
    "    // signed angle, and every joint below is measured against whichever one",
    "    // the body is actually doing.",
    "    val theta = rear * entity.rearRadians() +",
    "        swim * HornedEntity.SWIM_MAX_RADIANS",
    "",
    "    // One clock drives all four legs. The forelegs sit a third of a cycle apart",
    "    // so the pair never reads as one welded limb, and the hind pair is offset",
    "    // again against the front -- what makes a paddle read as swimming rather",
    "    // than as four legs bicycling in unison.",
    "    val pawL = MathHelper.cos(animationProgress * PAW_RATE)",
    "    val pawR = MathHelper.cos(animationProgress * PAW_RATE + PAW_OFFSET)",
    "    val kickL = MathHelper.cos(animationProgress * PAW_RATE + HIND_OFFSET)",
    "    val kickR = MathHelper.cos(animationProgress * PAW_RATE + HIND_OFFSET + PAW_OFFSET)",
    "",
    "    // Hind legs, and the whole reason the leg is two parts. Rearing: the hip",
    "    // finishes (LEG_PX - sink) above the ground, and two equal segments span",
    "    // exactly that when each sits `delta` off the vertical -- femur behind it,",
    "    // cannon in front. So the hock breaks, the croup sits down, and the hoof",
    "    // stays planted directly under the hip for every value of rear rather than",
    "    // only at the two ends of the ramp. `delta` needs no `rear` factor of its",
    "    // own: it is an arccos of a sink that already carries one, so it vanishes",
    "    // with the rear.",
    "    //",
    "    // A swimming unicorn has nothing to plant on. The same two joints trail the",
    "    // leg behind the vertical and draw the hoof up under the belly instead.",
    "    //",
    "    // rearSinkPixels() is the running pose's sink, not the rainbow's: a pose",
    "    // that leans further drops the hip further, and the hock has to fold to",
    "    // match or the planted hoof leaves the ground.",
    "    val sink = entity.rearSinkPixels() * rear",
    "    val delta = acos((1.0f - sink / LEG_PX).coerceIn(-1.0f, 1.0f))",
    "    legBackLeft.pitch = theta + delta + swim * (HIND_TRAIL + kickL * STROKE_SWING)",
    "    legBackRight.pitch = theta + delta + swim * (HIND_TRAIL + kickR * STROKE_SWING)",
    "    legBackLeftLower.pitch = -2.0f * delta - swim * (HIND_FOLD + kickL * STROKE_FOLD)",
    "    legBackRightLower.pitch = -2.0f * delta - swim * (HIND_FOLD + kickR * STROKE_FOLD)",
    "",
    "    // Front legs hang clear of the ground and paw at the air. The paw rides",
    "    // on top of the fold rather than replacing it, so the knee stays bent",
    "    // through the whole stroke. Swimming reaches further out and folds far less:",
    "    // FORE_FOLD tucks the hoof up against the forearm for a strike, which under",
    "    // water would be a leg that never leaves the chest.",
    "    legFrontLeft.pitch = theta - rear * (FORE_LEAN + pawL * PAW_SWING) -",
    "        swim * (SWIM_LEAN + pawL * STROKE_SWING)",
    "    legFrontRight.pitch = theta - rear * (FORE_LEAN + pawR * PAW_SWING) -",
    "        swim * (SWIM_LEAN + pawR * STROKE_SWING)",
    "    legFrontLeftLower.pitch = rear * (FORE_FOLD + pawL * PAW_FOLD) +",
    "        swim * (SWIM_FOLD + pawL * STROKE_FOLD)",
    "    legFrontRightLower.pitch = rear * (FORE_FOLD + pawR * PAW_FOLD) +",
    "        swim * (SWIM_FOLD + pawR * STROKE_FOLD)",
    "",
    "    // The barrel sways and breathes on clocks that share no period, so ten",
    "    // seconds of holding never settles into a loop the eye can catch. Afloat it",
    "    // reads as the water working on the barrel, which is why it is scaled by the",
    "    // whole pose and not by the rear alone.",
    "    val sway = MathHelper.cos(animationProgress * SWAY_RATE) * pose",
    "    body.yaw = sway * SWAY_YAW",
    "    body.roll = sway * SWAY_ROLL",
    "    body.pivotY = MathHelper.cos(animationProgress * BREATH_RATE) * BREATH * pose",
    "",
    "    // Back to exactly what HornedEntity.hornTip assumes: the aimed head, plus",
    "    // the nod it shares with us. The graze idle above would otherwise swing the",
    "    // horn through angles hornTip cannot see, and the arc would anchor off the",
    "    // tip while looking almost right.",
    "    head.yaw = headYaw * DEG_TO_RAD",
    "    head.pitch = headPitch * DEG_TO_RAD + entity.poseNod(animationProgress, rear, swim)",
    "    head.roll = 0.0f",
    "",
    "    // The tail obeys the same identity as the legs, and it is the one place",
    "    // forgetting it is obvious: a pitch of TAIL_LIFT alone leans (TAIL_LIFT -",
    "    // theta) *forward* once the body is up, swinging the tuft under the belly",
    "    // and through the hind legs. Adding theta holds it vertical; TAIL_STREAM",
    "    // then carries it back, clear of the croup that has just dropped behind --",
    "    // or, afloat, streaming in the water astern.",
    "    tail.pitch = theta + TAIL_LIFT + pose * TAIL_STREAM",
    "}",
]

CONSTS = [
    "const val DEG_TO_RAD = 0.017453292f  // PI / 180",
    "const val LEG_SWING = 0.6981f  // 40 deg",
    f"const val NECK_Y = {NECK_Y}f  // the withers; head.rp.y",
    f"const val TAIL_Y = {TAIL_Y}f  // the dock; tail.rp.y",
    "const val TAIL_LIFT = 0.15f  // carried a little away from the croup",
    "",
    "// The rear. The lean itself belongs to the running pose and is read through",
    "// entity.rearRadians(), not copied, because every angle below is measured",
    "// against it.",
    f"const val LEG_PX = {LEG_PX}f  // hip pivot to the ground, over two segments",
    "const val FORE_LEAN = 0.35f  // forearm, ahead of world vertical",
    "const val FORE_FOLD = 1.75f  // knee, folding the hoof up and back",
    "const val PAW_SWING = 0.28f  // how far the paw carries the forearm",
    "const val PAW_FOLD = 0.40f  // and how much the knee opens with it",
    "const val PAW_RATE = 0.33f",
    "const val PAW_OFFSET = 2.1f  // a third of a cycle between the two forelegs",
    "const val SWAY_RATE = 0.07f",
    "const val SWAY_YAW = 0.10f",
    "const val SWAY_ROLL = 0.05f",
    "const val BREATH_RATE = 0.19f  // no common period with SWAY_RATE",
    "const val BREATH = 0.4f  // pixels; the barrel only, so no seam opens",
    "const val TAIL_STREAM = 0.30f  // behind vertical, once the rear is up",
    "",
    "// The paddle. The lean is HornedEntity.SWIM_MAX_RADIANS, again read from there",
    "// rather than copied. All four legs share PAW_RATE and PAW_OFFSET with the rear;",
    "// what differs is where they hang and how far the stroke carries them.",
    "//",
    "// SWIM_LEAN and SWIM_FOLD together are what stop this reading as a horse",
    "// standing in the sea. A foreleg that merely hangs is a leg looking for a floor,",
    "// however hard it swings. The knee has to come up and forward -- 34 degrees of",
    "// upper leg ahead of vertical, folded 69 degrees at the knee -- so the cannon",
    "// lies roughly level and the hoof paddles out in front of the chest.",
    "const val HIND_OFFSET = 3.1f  // hind pair, near half a cycle behind the front",
    "const val SWIM_LEAN = 0.60f  // foreleg, ahead of world vertical; knee up",
    "const val SWIM_FOLD = 1.20f  // knee, folding the cannon up toward level",
    "const val HIND_TRAIL = 0.35f  // hind leg, behind world vertical",
    "const val HIND_FOLD = 0.50f  // hock, hoof drawn up under the belly",
    "const val STROKE_SWING = 0.40f  // how far one stroke carries any limb",
    "const val STROKE_FOLD = 0.35f  // and how much its lower joint opens with it",
]

SPEC = {
    "package": "org.gamenet.minecraft.robot.client.model",
    "class_name": "UnicornModel",
    "mod_id": "robot",
    "layer_path": "unicorn",
    # setAngles asks the entity how far into its rear it is.
    "entity_bound": "org.gamenet.minecraft.robot.entity.HornedEntity",
    # The hock angle is an arccos of the sink; MathHelper has no acos.
    "imports": ["kotlin.math.acos"],
    "source": "models/unicorn.blend (previewed) and the box spec",
    "script": "models/gen_unicorn_model.py",
    "tex_w": TEX_W,
    "set_angles": SET_ANGLES,
    "consts": CONSTS,
    "out": ("/home/minecraft/Blender/src/main/kotlin/org/gamenet/minecraft"
            "/robot/client/model/UnicornModel.kt"),
}

# Pale coat, pink mane and tail, gold horn, violet hooves. A per-box entry
# overrides its group's, which is the only way to paint the horn and the mane
# differently from the skull they share a part with. The (hue, sat) form lets
# the horn and mane hold their colour against a coat desaturated to near-white.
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
    "head.horn_mid": (0.13, 0.70),
    "head.horn_tip": (0.13, 0.70),
    "head.mane_poll": (0.92, 0.45),
    "head.crest_mid": (0.92, 0.45),
    "head.crest_low": (0.92, 0.45),
    "head.forelock": (0.92, 0.45),
    "head.eye_l": (0.75, 0.55),
    "head.eye_r": (0.75, 0.55),

    # The hooves live in the lower part now, not the leg. `hue_of` looks up
    # "group.box" verbatim, so a stale "legFrontLeft.hoof" would match nothing
    # and the hooves would silently render coat-coloured.
    "legFrontLeftLower.hoof": (0.75, 0.40),
    "legFrontRightLower.hoof": (0.75, 0.40),
    "legBackLeftLower.hoof": (0.75, 0.40),
    "legBackRightLower.hoof": (0.75, 0.40),
}

PAINT = {"sat": 0.12, "light_sat": 0.06, "v_base": 0.82, "v_span": 0.08}

TEXTURE_OUT = ("/home/minecraft/Blender/src/main/resources/assets/robot"
               "/textures/entity/unicorn.png")


def pack():
    return modelgen.pack(GROUPS, TEX_W)


def main():
    return modelgen.emit(GROUPS, SPEC)


if __name__ == "__main__":
    main()
