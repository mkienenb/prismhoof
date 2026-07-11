#!/usr/bin/env python3
"""Robot model spec: box UVs are packed and emitted as Fabric/Yarn source.

Packing, emission and the self-checks live in modelgen.py.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import modelgen  # noqa: E402

# name, (minx,miny,minz), (dx,dy,dz), delta
GROUPS = {
    "head": {
        "rp": (0.0, 0.0, 0.0),
        "boxes": [
            ("head",        (-4, -8, -4),      (8, 8, 8), 0.0),
            ("visor",       (-3.5, -6, -4.5),  (7, 3, 1), 0.0),
            ("eye_l",       (-3, -5, -4.8),    (2, 1, 1), 0.0),
            ("eye_r",       (1, -5, -4.8),     (2, 1, 1), 0.0),
            ("ear_l",       (-5, -5.5, -1.5),  (1, 3, 3), 0.0),
            ("ear_r",       (4, -5.5, -1.5),   (1, 3, 3), 0.0),
            ("antenna",     (-0.5, -12, 1.5),  (1, 4, 1), 0.0),
            ("antenna_tip", (-1, -14, 1),      (2, 2, 2), 0.0),
        ],
    },
    "body": {
        "rp": (0.0, 0.0, 0.0),
        "boxes": [
            ("body",       (-4, 0, -2),    (8, 12, 4), 0.0),
            ("chestplate", (-3, 1, -3),    (6, 5, 1), 0.0),
            ("core",       (-1, 2.5, -3.5),(2, 2, 1), 0.0),
            ("backpack",   (-3, 2.5, 2),   (6, 7, 3), 0.0),
            ("waist",      (-4, 10, -2),   (8, 2, 4), 0.1),
        ],
    },
    "armLeft": {
        "rp": (-5.5, 2.0, 0.0),
        "boxes": [
            ("arm",      (-1.5, 1, -1.5), (3, 10, 3), 0.0),
            ("shoulder", (-2, -1, -2),    (4, 3, 4), 0.0),
            ("piston",   (-2.1, 3, -2.1), (1, 6, 1), 0.0),
            ("hand",     (-2, 11, -2),    (4, 3, 4), 0.0),
            ("claw_a",   (-2, 14, -1.5),  (1, 3, 3), 0.0),
            ("claw_b",   (1, 14, -1.5),   (1, 3, 3), 0.0),
        ],
    },
    "armRight": {
        "rp": (5.5, 2.0, 0.0),
        "boxes": [
            ("arm",      (-1.5, 1, -1.5), (3, 10, 3), 0.0),
            ("shoulder", (-2, -1, -2),    (4, 3, 4), 0.0),
            ("piston",   (1.1, 3, -2.1),  (1, 6, 1), 0.0),
            ("hand",     (-2, 11, -2),    (4, 3, 4), 0.0),
            ("claw_a",   (-2, 14, -1.5),  (1, 3, 3), 0.0),
            ("claw_b",   (1, 14, -1.5),   (1, 3, 3), 0.0),
        ],
    },
    "legLeft": {
        "rp": (-1.9, 12.0, 0.0),
        "boxes": [
            ("leg",  (-2, 0, -2),    (4, 10, 4), 0.0),
            ("knee", (-1.5, 4, -2.6),(3, 2, 1), 0.0),
            ("foot", (-2, 10, -4),   (4, 2, 6), 0.0),
        ],
    },
    "legRight": {
        "rp": (1.9, 12.0, 0.0),
        "boxes": [
            ("leg",  (-2, 0, -2),    (4, 10, 4), 0.0),
            ("knee", (-1.5, 4, -2.6),(3, 2, 1), 0.0),
            ("foot", (-2, 10, -4),   (4, 2, 6), 0.0),
        ],
    },
}

TEX_W = 128

SET_ANGLES = [
    "// Head tracks the look vector.",
    "head.yaw = headYaw * DEG_TO_RAD",
    "head.pitch = headPitch * DEG_TO_RAD",
    "",
    "// Walk cycle. Mirrors the 20-frame loop authored in robot.blend:",
    "// legs +-35 deg, arms +-28 deg counter-phase, scaled by limbDistance.",
    "val phase = limbAngle * 0.6662f",
    "val swing = MathHelper.cos(phase)",
    "",
    "legLeft.pitch = swing * LEG_SWING * limbDistance",
    "legRight.pitch = -swing * LEG_SWING * limbDistance",
    "armLeft.pitch = -swing * ARM_SWING * limbDistance",
    "armRight.pitch = swing * ARM_SWING * limbDistance",
    "",
    "// Counter-sway + double-frequency vertical bob, as authored.",
    "body.yaw = swing * 0.0698f * limbDistance",
    "head.yaw += -swing * 0.0524f * limbDistance",
    "val bob = MathHelper.cos(phase * 2.0f) * 0.4f * limbDistance",
    "body.pivotY = bob",
    "head.pivotY = bob",
    "",
    "// Idle: slow antenna-led hover so the robot never looks frozen.",
    "val idle = MathHelper.cos(animationProgress * 0.08f) * (1.0f - limbDistance)",
    "head.roll = idle * 0.035f",
    "armLeft.roll = idle * 0.05f",
    "armRight.roll = -idle * 0.05f",
]

CONSTS = [
    "const val DEG_TO_RAD = 0.017453292f  // PI / 180",
    "const val LEG_SWING = 0.6109f  // 35 deg",
    "const val ARM_SWING = 0.4887f  // 28 deg",
]

SPEC = {
    "package": "org.gamenet.minecraft.prismhoof.client.model",
    "class_name": "RobotModel",
    "mod_id": "prismhoof",
    "layer_path": "robot",
    "source": "robot.blend",
    "script": "models/gen_model.py",
    "tex_w": TEX_W,
    "set_angles": SET_ANGLES,
    "consts": CONSTS,
    "out": ("/home/minecraft/Blender/src/main/kotlin/org/gamenet/minecraft"
            "/prismhoof/client/model/RobotModel.kt"),
}

# Hue per group, so limbs read as distinct in a render.
HUES = {
    "head": 0.58,
    "body": 0.33,
    "armLeft": 0.08,
    "armRight": 0.02,
    "legLeft": 0.75,
    "legRight": 0.83,
}

TEXTURE_OUT = ("/home/minecraft/Blender/src/main/resources/assets/prismhoof"
               "/textures/entity/robot.png")


def pack():
    return modelgen.pack(GROUPS, TEX_W)


def main():
    return modelgen.emit(GROUPS, SPEC)


if __name__ == "__main__":
    main()
