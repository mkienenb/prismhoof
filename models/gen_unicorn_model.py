#!/usr/bin/env python3
"""Unicorn model spec: a quadruped, so almost nothing carries over from the
two bipeds in this repo.

Frame is the project's usual one: y grows downward, ground is y=24, and the
model faces -z. The horse-shaped decisions:

- Neck, skull, horn and mane are a single part hinged at the withers, because
  modelgen only emits root children -- there is no nesting -- and a head that
  is not a child of the neck cannot follow it. Vanilla's horse groups them the
  same way, so `head.pitch` swings the whole neck and the animal grazes for
  free.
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
    "legFrontLeft": {
        "rp": (-3.0, 10.0, -5.0),
        "boxes": [
            # Starts a pixel above the pivot, sunk into the barrel, so swinging
            # the leg never opens a gap at the shoulder.
            ("upper", (-2, -1, -2), (4, 8, 4), 0.0),
            ("lower", (-1.5, 7, -1.5), (3, 6, 3), -EPS),
            # Bottom face lands exactly on y=24. The cannon bone above it ends
            # a pixel inside, so it has no visible cap.
            ("hoof", (-2, 12, -2), (4, 2, 4), -2 * EPS),
        ],
    },
    "legFrontRight": {
        "rp": (3.0, 10.0, -5.0),
        "boxes": [
            ("upper", (-2, -1, -2), (4, 8, 4), 0.0),
            ("lower", (-1.5, 7, -1.5), (3, 6, 3), -EPS),
            ("hoof", (-2, 12, -2), (4, 2, 4), -2 * EPS),
        ],
    },
    "legBackLeft": {
        "rp": (-3.0, 10.0, 5.0),
        "boxes": [
            ("upper", (-2, -1, -2), (4, 8, 4), 0.0),
            ("lower", (-1.5, 7, -1.5), (3, 6, 3), -EPS),
            ("hoof", (-2, 12, -2), (4, 2, 4), -2 * EPS),
        ],
    },
    "legBackRight": {
        "rp": (3.0, 10.0, 5.0),
        "boxes": [
            ("upper", (-2, -1, -2), (4, 8, 4), 0.0),
            ("lower", (-1.5, 7, -1.5), (3, 6, 3), -EPS),
            ("hoof", (-2, 12, -2), (4, 2, 4), -2 * EPS),
        ],
    },
}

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
    "// Rearing, while a rainbow runs. The renderer swings the whole model about",
    "// the feet -- head, tail and legs all hang off root rather than off body, so",
    "// there is no single part here that could do it. What is left is the legs:",
    "// front ones would otherwise point straight out ahead of the chest, so",
    "// counter-rotate them most of the way back down, staggered so the pair does",
    "// not read as one welded limb. The tail drops clear of the ground the barrel",
    "// is now leaning over.",
    "val rear = entity.rearAmount(1.0f)",
    "if (rear > 0.0f) {",
    "    val rearRad = rear * REAR_MAX_RAD",
    "    legFrontLeft.pitch = rearRad * FRONT_LEG_TUCK",
    "    legFrontRight.pitch = rearRad * (FRONT_LEG_TUCK - FRONT_LEG_STAGGER)",
    "    legBackLeft.pitch = rearRad * BACK_LEG_BEND",
    "    legBackRight.pitch = rearRad * BACK_LEG_BEND",
    "    tail.pitch = TAIL_LIFT - rearRad * TAIL_DROP",
    "}",
]

CONSTS = [
    "const val DEG_TO_RAD = 0.017453292f  // PI / 180",
    "const val LEG_SWING = 0.6981f  // 40 deg",
    f"const val NECK_Y = {NECK_Y}f  // the withers; head.rp.y",
    f"const val TAIL_Y = {TAIL_Y}f  // the dock; tail.rp.y",
    "const val TAIL_LIFT = 0.15f  // carried a little away from the croup",
    "",
    "// 40 deg, matching HornedEntity.REAR_MAX_DEGREES. Duplicated because a",
    "// const val cannot compute a conversion, and nothing links the two.",
    "const val REAR_MAX_RAD = 0.6981f",
    "const val FRONT_LEG_TUCK = 0.55f  // of the rear angle, folded back under",
    "const val FRONT_LEG_STAGGER = 0.18f  // so the forelegs are not welded",
    "const val BACK_LEG_BEND = 0.15f  // hocks give a little under the load",
    "const val TAIL_DROP = 0.45f",
]

SPEC = {
    "package": "org.gamenet.minecraft.robot.client.model",
    "class_name": "UnicornModel",
    "mod_id": "robot",
    "layer_path": "unicorn",
    # setAngles asks the entity how far into its rear it is.
    "entity_bound": "org.gamenet.minecraft.robot.entity.HornedEntity",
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

    "head.horn_base": (0.13, 0.70),
    "head.horn_mid": (0.13, 0.70),
    "head.horn_tip": (0.13, 0.70),
    "head.mane_poll": (0.92, 0.45),
    "head.crest_mid": (0.92, 0.45),
    "head.crest_low": (0.92, 0.45),
    "head.forelock": (0.92, 0.45),
    "head.eye_l": (0.75, 0.55),
    "head.eye_r": (0.75, 0.55),

    "legFrontLeft.hoof": (0.75, 0.40),
    "legFrontRight.hoof": (0.75, 0.40),
    "legBackLeft.hoof": (0.75, 0.40),
    "legBackRight.hoof": (0.75, 0.40),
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
