#!/usr/bin/env python3
"""Shared UV packing and Kotlin emission for MC entity models.

A cuboid of size (dx,dy,dz) occupies a UV footprint of
width 2*(dz+dx), height dz+dy in the texture atlas.

Each model lives in its own gen_*.py, which supplies a GROUPS spec and a
ModelSpec, then calls emit(). The packer is shared so every model gets the
same overlap / out-of-bounds self-checks.
"""
import colorsys


def footprint(dim):
    dx, dy, dz = (int(v) for v in dim)
    return 2 * (dz + dx), dz + dy


def pack(groups, tex_w):
    """Shelf-pack, tallest-first, into a tex_w-wide atlas."""
    items = []
    for gname, g in groups.items():
        for bname, mn, dim, delta in g["boxes"]:
            w, h = footprint(dim)
            items.append({"g": gname, "b": bname, "w": w, "h": h,
                          "min": mn, "dim": dim, "delta": delta})
    items.sort(key=lambda i: (-i["h"], -i["w"]))

    x = y = shelf_h = 0
    for it in items:
        if x + it["w"] > tex_w:
            x, y, shelf_h = 0, y + shelf_h, 0
        it["u"], it["v"] = x, y
        x += it["w"]
        shelf_h = max(shelf_h, it["h"])
    height = y + shelf_h
    tex_h = 1 << (height - 1).bit_length()   # round up to power of two
    return items, tex_h, height


def check(items, tex_w):
    """Report UV overlaps and out-of-bounds rects. Returns (overlaps, oob)."""
    bad = 0
    for i, a in enumerate(items):
        for b in items[i + 1:]:
            if (a["u"] < b["u"] + b["w"] and b["u"] < a["u"] + a["w"]
                    and a["v"] < b["v"] + b["h"] and b["v"] < a["v"] + a["h"]):
                bad += 1
                print(f"OVERLAP {a['g']}.{a['b']} vs {b['g']}.{b['b']}")
    over = [it for it in items if it["u"] + it["w"] > tex_w]
    return bad, len(over)


def f(v):
    """Kotlin float literal, keeping every significant digit.

    Formatting to one decimal silently rounded the sub-pixel Dilation deltas
    that keep coplanar faces from z-fighting straight to -0.0f, disarming them.
    Trailing zeros are still trimmed so whole pixels stay readable as -2.0f.
    """
    s = f"{float(v):.4f}".rstrip("0")
    return (s + "0" if s.endswith(".") else s) + "f"


def _by_group(items, groups):
    out = {}
    for it in items:
        out.setdefault(it["g"], []).append(it)
    # keep declaration order stable / readable
    order = {g: [b[0] for b in groups[g]["boxes"]] for g in groups}
    for g in out:
        out[g].sort(key=lambda i: order[i["g"]].index(i["b"]))
    return out


def _parents(groups):
    """Resolve each group's parent, and which groups are somebody's parent.

    A group may name another as `"parent"`, in which case its boxes and its
    pivot are expressed relative to that parent's pivot and it follows the
    parent's rotation. This is the only way to get a joint: a bent hock needs
    the cannon to be a child of the femur, not its sibling.

    The parent must be declared first -- emission walks GROUPS in order and a
    ModelPartData has to exist before anything can be hung off it.
    """
    owner, has_children = {}, set()
    for g, gd in groups.items():
        p = gd.get("parent")
        if p is None:
            owner[g] = "root"
            continue
        if p not in owner:
            raise ValueError(f"group {g!r} names parent {p!r}, "
                             "which is not declared before it")
        owner[g] = p
        has_children.add(p)
    return owner, has_children


def render_kotlin(groups, spec, items, tex_h, used_h):
    """Emit the SinglePartEntityModel subclass source for one model."""
    by_group = _by_group(items, groups)
    owner, has_children = _parents(groups)
    uses_dilation = any(float(it["delta"]) != 0.0 for it in items)

    L = []
    A = L.append
    A(f"package {spec['package']}")
    A("")
    # Anything a model's setAngles needs beyond the stock set. Split around
    # "net." so the block stays alphabetical whichever package an extra is in.
    extras = sorted(spec.get("imports", ()))
    for imp in (e for e in extras if e < "net."):
        A(f"import {imp}")
    if uses_dilation:
        A("import net.minecraft.client.model.Dilation")
    A("import net.minecraft.client.model.ModelData")
    A("import net.minecraft.client.model.ModelPart")
    A("import net.minecraft.client.model.ModelPartBuilder")
    A("import net.minecraft.client.model.ModelTransform")
    A("import net.minecraft.client.model.TexturedModelData")
    # setAngles can only read entity state that the generic bound admits. Models
    # whose animation is driven purely by the stock limbAngle/headYaw arguments
    # leave this at Entity; the horned ones narrow it so they can ask about the
    # rearing pose. Imports stay sorted, so a non-vanilla bound lands last.
    bound = spec.get("entity_bound", "net.minecraft.entity.Entity")
    A("import net.minecraft.client.render.entity.model.EntityModelLayer")
    A("import net.minecraft.client.render.entity.model.SinglePartEntityModel")
    if bound.startswith("net.minecraft."):
        A(f"import {bound}")
    A("import net.minecraft.util.Identifier")
    A("import net.minecraft.util.math.MathHelper")
    for imp in (e for e in extras if e >= "net." and not e.startswith("net.")):
        A(f"import {imp}")
    if not bound.startswith("net.minecraft."):
        A(f"import {bound}")
    A("")
    A("/**")
    A(f" * Generated from {spec['source']}. Do not hand-edit box coordinates;")
    A(f" * regenerate with {spec['script']}. Texture: {spec['tex_w']}x{tex_h}")
    A(" * (packed rows use {}px of {}px).".format(used_h, tex_h))
    A(" */")
    A(f"class {spec['class_name']}<T : {bound.rsplit('.', 1)[1]}>"
      "(private val root: ModelPart) :")
    A("    SinglePartEntityModel<T>() {")
    A("")
    for g in groups:
        A(f"    private val {g} = {owner[g]}.getChild(\"{g}\")")
    A("")
    A("    override fun getPart(): ModelPart = root")
    A("")
    A("    override fun setAngles(")
    A("        entity: T, limbAngle: Float, limbDistance: Float,")
    A("        animationProgress: Float, headYaw: Float, headPitch: Float,")
    A("    ) {")
    for line in spec["set_angles"]:
        A(("        " + line).rstrip())
    A("    }")
    A("")
    A("    companion object {")
    for line in spec["consts"]:
        A(("        " + line).rstrip())
    A("")
    A("        val LAYER: EntityModelLayer =")
    A(f"            EntityModelLayer(Identifier.of(\"{spec['mod_id']}\", "
      f"\"{spec['layer_path']}\"), \"main\")")
    A("")
    A("        fun texturedModelData(): TexturedModelData {")
    A("            val modelData = ModelData()")
    A("            val root = modelData.root")
    A("")
    for g, gd in groups.items():
        rp = gd["rp"]
        # Only bind a name for a group something else hangs off; a leaf keeps the
        # bare `root.addChild(` the other models already generate.
        bind = f"val {g} = " if g in has_children else ""
        A(f"            {bind}{owner[g]}.addChild(")
        A(f"                \"{g}\",")
        A("                ModelPartBuilder.create()")
        for it in by_group[g]:
            mn, dim = it["min"], it["dim"]
            dil = "" if float(it["delta"]) == 0.0 else f", Dilation({f(it['delta'])})"
            A(f"                    .uv({it['u']}, {it['v']})")
            A(f"                    .cuboid({f(mn[0])}, {f(mn[1])}, {f(mn[2])}, "
              f"{f(dim[0])}, {f(dim[1])}, {f(dim[2])}{dil})  // {it['b']}")
        A("                ,")
        A(f"                ModelTransform.pivot({f(rp[0])}, {f(rp[1])}, {f(rp[2])}),")
        A("            )")
        A("")
    A(f"            return TexturedModelData.of(modelData, {spec['tex_w']}, {tex_h})")
    A("        }")
    A("    }")
    A("}")
    return "\n".join(L) + "\n"


def emit(groups, spec):
    """Pack, write the Kotlin source, and print the self-check summary."""
    items, tex_h, used_h = pack(groups, spec["tex_w"])
    src = render_kotlin(groups, spec, items, tex_h, used_h)
    with open(spec["out"], "w") as fh:
        fh.write(src)

    print(f"atlas: {spec['tex_w']}x{tex_h} (rows used: {used_h})")
    print(f"boxes packed: {len(items)}")
    overlaps, oob = check(items, spec["tex_w"])
    print("overlaps:", overlaps)
    print("out-of-bounds:", oob)
    return {"atlas": f"{spec['tex_w']}x{tex_h}", "rows_used": used_h,
            "boxes": len(items), "overlaps": overlaps, "out_of_bounds": oob}


def hue_of(hues, group, box, sat):
    """Resolve a box's (hue, sat, value); value is None to mean "derive it".

    `hues` is keyed by group name, and optionally by "group.box" for a single
    box that must differ from its group -- a unicorn's gold horn and pink mane
    live in the same part as its skull, and parts are the only grouping the
    packer knows about. An entry may be

        hue                 -- take the group's saturation, derive the value
        (hue, sat)          -- an accent that keeps its saturation against a
                               coat desaturated to near-white
        (hue, sat, value)   -- pin the value too. Derived values span only
                               v_base..v_base+v_span, which is a light band, so
                               this is the only way to paint something dark: a
                               foal's pupil against the white of its eye.

    A key naming a box that does not exist matches nothing and silently falls
    back to the group -- check spelling against the GROUPS box names.
    """
    v = hues.get(f"{group}.{box}", hues[group])
    if not isinstance(v, tuple):
        return v, sat, None
    if len(v) == 2:
        return v[0], v[1], None
    return v


def atlas_pixels(items, w, h, hues, sat=0.65, light_sat=0.35,
                 v_base=0.55, v_span=0.30):
    """Flat per-group placeholder colours, lighter top edge, as an RGBA list.

    Row 0 is the bottom row (Blender's buffer order); MC's atlas is top-left
    origin, so writes flip y.
    """
    px = [0.0] * (w * h * 4)

    def put(x, y, rgb):
        if not (0 <= x < w and 0 <= y < h):
            return
        by = h - 1 - y
        i = (by * w + x) * 4
        px[i], px[i + 1], px[i + 2], px[i + 3] = rgb[0], rgb[1], rgb[2], 1.0

    for it in items:
        hue, s, v_pin = hue_of(hues, it["g"], it["b"], sat)
        # The lighter top edge keeps its group's ratio of light_sat to sat, so
        # an accent box washing out to white is not the price of a pale coat.
        ls = light_sat if s == sat or not sat else light_sat * (s / sat)
        # Vary value slightly per box so neighbours in a group stay separable,
        # unless the spec pinned one. `hash` of a str is salted per process, so
        # a derived value is not stable across runs -- only pinned ones are.
        v = v_base + v_span * ((hash(it["b"]) % 5) / 4.0) if v_pin is None else v_pin
        base = colorsys.hsv_to_rgb(hue, s, v)
        light = colorsys.hsv_to_rgb(hue, min(1.0, ls), min(1.0, v + 0.30))
        for dy in range(it["h"]):
            for dx in range(it["w"]):
                put(it["u"] + dx, it["v"] + dy, light if dy == 0 else base)
    return px
