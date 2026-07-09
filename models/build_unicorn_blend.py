#!/usr/bin/env python3
"""Build models/unicorn.blend from gen_unicorn_model.GROUPS, then render it.

The .blend is a *view* of the spec, never the other way round: this script
wipes the scene and rebuilds it, so the only way to change the model is to edit
gen_unicorn_model.py and re-run. That keeps the preview honest -- what you see
is what the generated Kotlin contains.

One mesh object per MC part, with its Blender origin placed at the part's joint
pivot, per the project convention. Boxes inside a part are welded into that
part's mesh in local coordinates.

Run through Blender's interpreter. WARNING: replaces the open file.
"""
import colorsys
import importlib.util
import math
import os

import bmesh
import bpy

MODELS = os.path.dirname(os.path.abspath(__file__))
SPEC = os.path.join(MODELS, "gen_unicorn_model.py")
BLEND = os.path.join(MODELS, "unicorn.blend")
TMP = os.path.join(os.path.dirname(MODELS), "tmp")


def load(path):
    s = importlib.util.spec_from_file_location("gen_unicorn_model", path)
    m = importlib.util.module_from_spec(s)
    s.loader.exec_module(m)
    return m


def mc_to_blender(mcx, mcy, mcz):
    """Project convention, inverted: mcx=x, mcy=24-z, mcz=y (pixels -> metres)."""
    return (mcx / 16.0, mcz / 16.0, (24.0 - mcy) / 16.0)


def mc_delta(dx, dy, dz):
    """Same mapping for a vector relative to a pivot: MC +y is Blender -z."""
    return (dx / 16.0, dz / 16.0, -dy / 16.0)


def group_material(name, hue, sat, paint):
    mat = bpy.data.materials.new(name)
    v = paint["v_base"] + paint["v_span"] * 0.5
    r, g, b = colorsys.hsv_to_rgb(hue, sat, v)
    mat.diffuse_color = (r, g, b, 1.0)
    mat.roughness = 0.75
    return mat


def build_part(gname, gdata, mat):
    """One object per part; origin at the pivot, boxes welded in local space."""
    mesh = bpy.data.meshes.new(gname)
    bm = bmesh.new()
    for bname, mn, dim, _delta in gdata["boxes"]:
        # Local MC bounds of this box, relative to the part pivot.
        lo = mc_delta(mn[0], mn[1] + dim[1], mn[2])       # MC max-y -> Blender min-z
        hi = mc_delta(mn[0] + dim[0], mn[1], mn[2] + dim[2])
        ctr = [(lo[i] + hi[i]) / 2.0 for i in range(3)]
        size = [abs(hi[i] - lo[i]) for i in range(3)]

        cube = bmesh.new()
        bmesh.ops.create_cube(cube, size=1.0)
        bmesh.ops.scale(cube, vec=size, verts=cube.verts)
        bmesh.ops.translate(cube, vec=ctr, verts=cube.verts)
        tmp_mesh = bpy.data.meshes.new("_box")
        cube.to_mesh(tmp_mesh)
        cube.free()
        bm.from_mesh(tmp_mesh)
        bpy.data.meshes.remove(tmp_mesh)

    bm.to_mesh(mesh)
    bm.free()

    obj = bpy.data.objects.new(gname, mesh)
    obj.location = mc_to_blender(*gdata["rp"])
    obj.data.materials.append(mat)
    return obj


def add_camera(scene, name, loc, rot, ortho_scale=None):
    cam = bpy.data.objects.new(name, bpy.data.cameras.new(name))
    cam.location = loc
    cam.rotation_euler = rot
    if ortho_scale:
        cam.data.type = "ORTHO"
        cam.data.ortho_scale = ortho_scale
    scene.collection.objects.link(cam)
    return cam


def main():
    gm = load(SPEC)

    bpy.ops.wm.read_homefile(use_empty=True)
    scene = bpy.context.scene

    root = bpy.data.objects.new("Unicorn_Root", None)
    root.empty_display_size = 0.2
    scene.collection.objects.link(root)

    for gname, gdata in gm.GROUPS.items():
        # Materials are per part, so a part's *group* hue wins here even where
        # gen_unicorn_model overrides single boxes -- the horn reads gold in
        # the atlas but coat-coloured in this preview. The preview is for
        # silhouette and joints; gen_texture.py is where colour is judged.
        h = gm.HUES[gname]
        hue, sat = h if isinstance(h, tuple) else (h, gm.PAINT["sat"])
        mat = group_material(f"coat_{gname}", hue, sat, gm.PAINT)
        obj = build_part(gname, gdata, mat)
        scene.collection.objects.link(obj)
        obj.parent = root

    sun = bpy.data.objects.new("Sun", bpy.data.lights.new("Sun", type="SUN"))
    sun.data.energy = 4.0
    sun.rotation_euler = (math.radians(50), 0.0, math.radians(-40))
    scene.collection.objects.link(sun)

    # A quadruped is wider than it is tall, so the bipeds' portrait frames are
    # wrong. The model runs from the muzzle at Blender y=-1.41 to the tail at
    # y=+0.69, and from the ground to the horn tip at z=2.375; midpoint of that
    # box is (0, -0.36, 1.19).
    #
    # ortho_scale spans the render's *longer* axis, which differs per camera
    # here: the side view is landscape, so 3.6 is its width and it sees 2.7 of
    # height; the front view is portrait, so 2.9 is its height. Sizing both off
    # the horn (the tallest thing, and well outside the hitbox) is what keeps
    # the tip and the hooves in frame -- the first pass scaled off the width
    # and clipped both ends.
    cams = {
        "side":  ((4.0, -0.36, 1.19), (math.radians(90), 0.0, math.radians(90)),
                  3.6, (1024, 768)),
        "front": ((0.0, -4.0, 1.19), (math.radians(90), 0.0, 0.0),
                  2.9, (768, 900)),
        # Aimed at that midpoint and backed off to 5.4m, which is the model's
        # 1.62m bounding-sphere radius over the tangent of the vertical
        # half-FOV. Hand-picked angles kept sliding the horn out of frame.
        "persp": ((3.66, -4.20, 2.21),
                  (math.radians(79.1), 0.0, math.radians(43.7)),
                  None, (900, 760)),
    }
    for name, (loc, rot, ortho, _res) in cams.items():
        add_camera(scene, f"Cam_{name}", loc, rot, ortho)

    scene.render.engine = "BLENDER_WORKBENCH"
    scene.display.shading.color_type = "MATERIAL"
    scene.render.image_settings.file_format = "PNG"

    os.makedirs(TMP, exist_ok=True)
    outs = []
    for name, (_loc, _rot, _ortho, res) in cams.items():
        scene.camera = bpy.data.objects[f"Cam_{name}"]
        scene.render.resolution_x, scene.render.resolution_y = res
        scene.render.filepath = os.path.join(TMP, f"unicorn_{name}.png")
        bpy.ops.render.render(write_still=True)
        outs.append(scene.render.filepath)

    scene.camera = bpy.data.objects["Cam_persp"]
    bpy.ops.wm.save_as_mainfile(filepath=BLEND)

    return {"blend": BLEND, "parts": len(gm.GROUPS), "renders": outs}
