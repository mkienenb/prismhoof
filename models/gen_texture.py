#!/usr/bin/env python3
"""Paint a placeholder entity atlas from gen_model.py's packed rects.

Each box gets a flat colour keyed off its group, with a lighter top edge so
face orientation is readable in game. Run through Blender's interpreter --
it uses bpy's image writer, not PIL.
"""
import colorsys
import importlib.util

import bpy

SPEC = "/home/minecraft/Blender/models/gen_model.py"
OUT = ("/home/minecraft/Blender/src/main/resources/assets/robot"
       "/textures/entity/robot.png")

# Hue per group, so limbs read as distinct in a render.
HUES = {
    "head": 0.58,
    "body": 0.33,
    "armLeft": 0.08,
    "armRight": 0.02,
    "legLeft": 0.75,
    "legRight": 0.83,
}


def load_spec():
    spec = importlib.util.spec_from_file_location("gen_model", SPEC)
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    return mod


def main():
    gm = load_spec()
    items, tex_h, used_h = gm.pack()
    w, h = gm.TEX_W, tex_h

    # RGBA, row 0 = bottom in Blender's buffer.
    px = [0.0] * (w * h * 4)

    def put(x, y, rgb):
        """(x, y) in MC texture space: origin top-left."""
        if not (0 <= x < w and 0 <= y < h):
            return
        by = h - 1 - y  # flip into Blender's bottom-up buffer
        i = (by * w + x) * 4
        px[i], px[i + 1], px[i + 2], px[i + 3] = rgb[0], rgb[1], rgb[2], 1.0

    for it in items:
        hue = HUES[it["g"]]
        # Vary value slightly per box so neighbours in a group stay separable.
        v = 0.55 + 0.30 * ((hash(it["b"]) % 5) / 4.0)
        base = colorsys.hsv_to_rgb(hue, 0.65, v)
        light = colorsys.hsv_to_rgb(hue, 0.35, min(1.0, v + 0.30))
        for dy in range(it["h"]):
            for dx in range(it["w"]):
                put(it["u"] + dx, it["v"] + dy, light if dy == 0 else base)

    img = bpy.data.images.new("robot_atlas", width=w, height=h, alpha=True)
    img.pixels[:] = px
    img.filepath_raw = OUT
    img.file_format = "PNG"
    img.save()
    bpy.data.images.remove(img)

    return {"atlas": f"{w}x{tex_h}", "rows_used": used_h, "boxes": len(items),
            "out": OUT}


if __name__ == "__main__":
    main()
