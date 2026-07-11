#!/usr/bin/env python3
"""Stick figure model spec: a wooden artist's mannequin.

Same overall size as the robot (feet at y=24, head crown at y=-8, 0.6x1.95
entity box), so the two mobs read as the same height while looking nothing
alike.

Minecraft parts are axis-aligned cuboids, so nothing is literally round. The
figure gets its rounded read two ways:

- Every limb segment is two interpenetrating slabs -- one wide-and-shallow,
  one narrow-and-deep -- whose union is a square cross-section with the four
  corners cut off. An octagon at 16px/block is as round as a limb gets.
- The skull is the same trick in three axes: three 4px-thick slabs crossing at
  the centre, giving a 6px cube with every corner chamfered.

Ball joints (shoulder, elbow, hip, knee) sit at the pivots, which is what makes
it read as a poseable mannequin rather than a skeleton.

Packing, emission and the self-checks live in modelgen.py.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import modelgen  # noqa: E402

# Crossing slabs would otherwise share coplanar faces -- two skull slabs both
# have a face at z=+-2 -- which z-fights in game even though Blender's
# renderer resolves it. Each successive slab in a set is shrunk by a hundredth
# of a pixel so no two faces are ever exactly coincident. Invisible at
# 16px/block; the alternative shimmers.
EPS = 0.01


def chamfered(prefix, cx, cy, cz, s, t):
    """An s-cube with every edge and corner cut back to a t-wide core.

    Three crossing slabs, (s,t,t) / (t,s,t) / (t,t,s). A voxel survives only
    where at least two of its three axes are mid-range, so the edges (two
    axes extreme) and corners (all three) are exactly what drop away. From any
    face-on view the silhouette is a plus, which at 16px/block is as close to
    a sphere as a cuboid model gets.
    """
    h, m = s / 2.0, t / 2.0
    return [
        (f"{prefix}_x", (cx - h, cy - m, cz - m), (s, t, t), 0.0),
        (f"{prefix}_y", (cx - m, cy - h, cz - m), (t, s, t), -EPS),
        (f"{prefix}_z", (cx - m, cy - m, cz - h), (t, t, s), -2 * EPS),
    ]


def ball(prefix, cx, cy, cz, s=3, delta=0.0):
    """A joint knuckle. Left as a plain cube: at 3px a chamfer would carve
    away a third of it, and being slightly proud of the 2px limb is the whole
    point -- that read is what makes it a mannequin rather than a skeleton.
    """
    h = s / 2.0
    return [(prefix, (cx - h, cy - h, cz - h), (s, s, s), delta)]


def seg(prefix, cx, cy, cz, length, t=2):
    """A limb segment: two crossing slabs whose union is a t x t square
    cross-section with the four corners cut off. An octagon, near enough.

    Ends are deliberately left square -- every one is buried inside the ball
    joint at either end, so they are never seen.
    """
    h = t / 2.0
    return [
        (f"{prefix}_x", (cx - h, cy, cz - (t - 1) / 2.0), (t, length, t - 1), 0.0),
        (f"{prefix}_z", (cx - (t - 1) / 2.0, cy, cz - h), (t - 1, length, t), -EPS),
    ]


# name, (minx,miny,minz), (dx,dy,dz), delta
GROUPS = {
    "head": {
        "rp": (0.0, 0.0, 0.0),
        "boxes": [
            # 6px skull chamfered back to a 4px core, centred at y=-5.
            *chamfered("skull", 0, -5, 0, 6, 4),
            # Face sits proud of skull_z's front plane at z=-2.98.
            ("eye_l", (-2, -6, -3.4),   (1, 1, 1), 0.0),
            ("eye_r", (1, -6, -3.4),    (1, 1, 1), 0.0),
            ("mouth", (-1.5, -4, -3.4), (3, 1, 1), 0.0),
            # Runs up to y=-4, well inside the skull, so its cap is never seen.
            ("neck",  (-1, -4, -1),     (2, 5, 2), -3 * EPS),
        ],
    },
    "body": {
        # 4px wide, 3px deep. Narrow enough that the arms hang clear of it --
        # a 6px chest fuses with the shoulder balls into one barrel.
        "rp": (0.0, 0.0, 0.0),
        "boxes": [
            ("chest_x",  (-2, 0, -1),   (4, 6, 2), 0.0),
            ("chest_z",  (-1, 0, -1.5), (2, 6, 3), -EPS),
            # Collarbone. Arms pivot at x=+-5, well clear of the 2px-wide
            # chest, so without this spar they hang in space. It stops exactly
            # at each pivot: the end face's corners are 1.41px from the pivot,
            # inside the shoulder ball's 1.5px half-width, so the joint stays
            # buried through any rotation. Shrunk a hundredth -- its z faces at
            # +-1 are otherwise coplanar with chest_x's.
            ("clavicle", (-5, 1.5, -1),  (10, 2, 2), -EPS),
            # 2px waist, sunk into both chest and pelvis: the pinch is what
            # keeps a 4px torso from reading as one slab.
            ("waist",    (-1, 5, -1),   (2, 4, 2), -3 * EPS),
            ("pelvis_x", (-2, 8, -1),   (4, 4, 2), 0.0),
            ("pelvis_z", (-1, 8, -1.5), (2, 4, 3), -EPS),
        ],
    },
    "armLeft": {
        # Pivot at +-5.0, set by the hips rather than the chest: the 3px hip
        # ball reaches x=3.4, so a 3px hand at any nearer pivot welds onto it
        # and the pelvis reads as one slab. 5.0 puts the hand's inner face at
        # 3.5 -- a tenth of a pixel of daylight -- and the arm hangs free for
        # its whole length. The arm is then clear of the chest too, which is
        # what body.clavicle is for. Outer face at 6.5 overhangs the 0.6-block
        # entity box; so does every vanilla biped's arm.
        # Joints are 3px against 2px limbs, so every ball reads as a knuckle.
        # y=2.5 sinks the ball's crown to y=1, a pixel below the chest's top
        # plane: without that notch the two shoulders and the chest read as one
        # coat-hanger bar.
        "rp": (-5.0, 2.5, 0.0),
        "boxes": [
            *ball("shoulder", 0, 0, 0),
            *seg("upper", 0, 1, 0, 5),
            # A band, not a bead: a 3-cube elbow is as long as the segment it
            # joins, and the arm reads as a string of blocks.
            ("elbow", (-1.5, 5, -1.5), (3, 2, 3), 0.0),
            *seg("fore", 0, 6, 0, 5),
            ("hand", (-1.5, 10, -1), (3, 3, 2), -EPS),
        ],
    },
    "armRight": {
        "rp": (5.0, 2.5, 0.0),
        "boxes": [
            *ball("shoulder", 0, 0, 0),
            *seg("upper", 0, 1, 0, 5),
            # A band, not a bead: a 3-cube elbow is as long as the segment it
            # joins, and the arm reads as a string of blocks.
            ("elbow", (-1.5, 5, -1.5), (3, 2, 3), 0.0),
            *seg("fore", 0, 6, 0, 5),
            ("hand", (-1.5, 10, -1), (3, 3, 2), -EPS),
        ],
    },
    "legLeft": {
        # +-1.9, not +-2.0: coplanar inner faces z-fight in game.
        "rp": (-1.9, 12.0, 0.0),
        "boxes": [
            *ball("hip", 0, 0, 0),
            *seg("thigh", 0, 1, 0, 5),
            ("knee", (-1.5, 5, -1.5), (3, 2, 3), 0.0),
            # Runs to y=11, buried in the foot, so the shin has no visible cap.
            *seg("shin", 0, 6, 0, 5),
            # Shrunk: its sides are coplanar with the shin's where they overlap.
            ("foot", (-1, 10, -3), (2, 2, 4), -EPS),
        ],
    },
    "legRight": {
        "rp": (1.9, 12.0, 0.0),
        "boxes": [
            *ball("hip", 0, 0, 0),
            *seg("thigh", 0, 1, 0, 5),
            ("knee", (-1.5, 5, -1.5), (3, 2, 3), 0.0),
            *seg("shin", 0, 6, 0, 5),
            # Shrunk: its sides are coplanar with the shin's where they overlap.
            ("foot", (-1, 10, -3), (2, 2, 4), -EPS),
        ],
    },
}

TEX_W = 64

SET_ANGLES = [
    "// Head tracks the look vector.",
    "head.yaw = headYaw * DEG_TO_RAD",
    "head.pitch = headPitch * DEG_TO_RAD",
    "",
    "// Walk cycle: a looser, springier gait than the robot's --",
    "// legs +-45 deg, arms +-40 deg counter-phase, scaled by limbDistance.",
    "val phase = limbAngle * 0.6662f",
    "val swing = MathHelper.cos(phase)",
    "",
    "legLeft.pitch = swing * LEG_SWING * limbDistance",
    "legRight.pitch = -swing * LEG_SWING * limbDistance",
    "armLeft.pitch = -swing * ARM_SWING * limbDistance",
    "armRight.pitch = swing * ARM_SWING * limbDistance",
    "",
    "// Arms splay outward at the top of each swing; legs scissor slightly.",
    "armLeft.roll = -MathHelper.abs(swing) * 0.15f * limbDistance",
    "armRight.roll = MathHelper.abs(swing) * 0.15f * limbDistance",
    "legLeft.roll = swing * 0.05f * limbDistance",
    "legRight.roll = -swing * 0.05f * limbDistance",
    "",
    "// Counter-sway + double-frequency bob. The mannequin bounces harder",
    "// than the robot: it has no mass to speak of.",
    "body.yaw = -swing * 0.1047f * limbDistance",
    "head.yaw += swing * 0.0698f * limbDistance",
    "val bob = MathHelper.cos(phase * 2.0f) * 0.8f * limbDistance",
    "body.pivotY = bob",
    "head.pivotY = bob",
    "",
    "// Idle: a slow head loll and a faint sway, so it never looks frozen.",
    "val idle = MathHelper.cos(animationProgress * 0.067f) * (1.0f - limbDistance)",
    "head.roll = idle * 0.09f",
    "body.roll = idle * 0.02f",
    "armLeft.roll += idle * 0.06f",
    "armRight.roll += -idle * 0.06f",
]

CONSTS = [
    "const val DEG_TO_RAD = 0.017453292f  // PI / 180",
    "const val LEG_SWING = 0.7854f  // 45 deg",
    "const val ARM_SWING = 0.6981f  // 40 deg",
]

SPEC = {
    "package": "org.gamenet.minecraft.prismhoof.client.model",
    "class_name": "StickFigureModel",
    "mod_id": "prismhoof",
    "layer_path": "stick_figure",
    "source": "models/stick_figure.blend (previewed) and the box spec",
    "script": "models/gen_stick_model.py",
    "tex_w": TEX_W,
    "set_angles": SET_ANGLES,
    "consts": CONSTS,
    "out": ("/home/minecraft/Blender/src/main/kotlin/org/gamenet/minecraft"
            "/prismhoof/client/model/StickFigureModel.kt"),
}

# Wood, not ink: everything sits in the orange-brown band, with the torso
# darkest and the limbs a shade lighter, as if turned from different stock.
HUES = {
    "head": 0.075,
    "body": 0.065,
    "armLeft": 0.085,
    "armRight": 0.085,
    "legLeft": 0.070,
    "legRight": 0.070,
}

PAINT = {"sat": 0.62, "light_sat": 0.48, "v_base": 0.34, "v_span": 0.20}

TEXTURE_OUT = ("/home/minecraft/Blender/src/main/resources/assets/prismhoof"
               "/textures/entity/stick_figure.png")


def pack():
    return modelgen.pack(GROUPS, TEX_W)


def main():
    return modelgen.emit(GROUPS, SPEC)


if __name__ == "__main__":
    main()
