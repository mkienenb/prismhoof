#!/usr/bin/env python3
"""Paint placeholder entity atlases from each model spec's packed rects.

Each box gets a flat colour keyed off its group, with a lighter top edge so
face orientation is readable in game. Colours can never drift from the UVs
because the rects come from the same pack() the Kotlin was generated from.

Run through Blender's interpreter -- it uses bpy's image writer, not PIL.
"""
import importlib.util
import os

import bpy

import sys

MODELS = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, MODELS)

import modelgen  # noqa: E402

SPECS = ["gen_model.py", "gen_stick_model.py", "gen_unicorn_model.py",
         "gen_baby_unicorn_model.py"]


def load(path):
    spec = importlib.util.spec_from_file_location(
        os.path.basename(path)[:-3], path)
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    return mod


def paint(mod):
    items, tex_h, used_h = mod.pack()
    w, h = mod.TEX_W, tex_h
    px = modelgen.atlas_pixels(items, w, h, mod.HUES, **getattr(mod, "PAINT", {}))

    name = os.path.basename(mod.TEXTURE_OUT)[:-4] + "_atlas"
    img = bpy.data.images.new(name, width=w, height=h, alpha=True)
    img.pixels[:] = px
    img.filepath_raw = mod.TEXTURE_OUT
    img.file_format = "PNG"
    img.save()
    bpy.data.images.remove(img)

    return {"atlas": f"{w}x{tex_h}", "rows_used": used_h,
            "boxes": len(items), "out": mod.TEXTURE_OUT}


def main():
    return {"painted": [paint(load(os.path.join(MODELS, s))) for s in SPECS]}


if __name__ == "__main__":
    main()
