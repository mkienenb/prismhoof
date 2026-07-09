#!/usr/bin/env python3
"""Pack MC entity-model box UVs and emit a 1.16 EntityModel class.

A ModelRenderer box of size (dx,dy,dz) occupies a UV footprint of
width 2*(dz+dx), height dz+dy in the texture atlas.
"""
import math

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


def footprint(dim):
    dx, dy, dz = (int(v) for v in dim)
    return 2 * (dz + dx), dz + dy


def pack():
    """Shelf-pack, tallest-first, into a TEX_W-wide atlas."""
    items = []
    for gname, g in GROUPS.items():
        for bname, mn, dim, delta in g["boxes"]:
            w, h = footprint(dim)
            items.append({"g": gname, "b": bname, "w": w, "h": h,
                          "min": mn, "dim": dim, "delta": delta})
    items.sort(key=lambda i: (-i["h"], -i["w"]))

    x = y = shelf_h = 0
    for it in items:
        if x + it["w"] > TEX_W:
            x, y, shelf_h = 0, y + shelf_h, 0
        it["u"], it["v"] = x, y
        x += it["w"]
        shelf_h = max(shelf_h, it["h"])
    height = y + shelf_h
    tex_h = 1 << (height - 1).bit_length()   # round up to power of two
    return items, tex_h, height


def f(v):
    return f"{float(v):.1f}f"


def main():
    items, tex_h, used_h = pack()
    by_group = {}
    for it in items:
        by_group.setdefault(it["g"], []).append(it)
    # keep declaration order stable / readable
    order = {g: [b[0] for b in GROUPS[g]["boxes"]] for g in GROUPS}
    for g in by_group:
        by_group[g].sort(key=lambda i: order[i["g"]].index(i["b"]))

    L = []
    A = L.append
    A("package org.gamenet.minecraft.robot.client.model")
    A("")
    A("import com.mojang.blaze3d.matrix.MatrixStack")
    A("import net.minecraft.client.renderer.IVertexBuilder")
    A("import net.minecraft.client.renderer.entity.model.EntityModel")
    A("import net.minecraft.client.renderer.model.ModelRenderer")
    A("import net.minecraft.entity.Entity")
    A("import net.minecraft.util.math.MathHelper")
    A("")
    A("/**")
    A(" * Generated from robot.blend. Do not hand-edit box coordinates;")
    A(f" * regenerate with models/gen_model.py. Texture: {TEX_W}x{tex_h}")
    A(" * (packed rows use {}px of {}px).".format(used_h, tex_h))
    A(" */")
    A("class RobotModel<T : Entity> : EntityModel<T>() {")
    A("")
    for g in GROUPS:
        A(f"    private val {g}: ModelRenderer")
    A("")
    A("    init {")
    A("        // textureWidth/Height must be set before any addBox call: ModelRenderer")
    A("        // resolves UVs against them at box-construction time.")
    A(f"        textureWidth = {TEX_W}")
    A(f"        textureHeight = {tex_h}")
    A("")
    for g, gd in GROUPS.items():
        rp = gd["rp"]
        A(f"        {g} = ModelRenderer(this)")
        A(f"        {g}.setRotationPoint({f(rp[0])}, {f(rp[1])}, {f(rp[2])})")
        for it in by_group[g]:
            mn, dim = it["min"], it["dim"]
            A(f"        {g}.setTextureOffset({it['u']}, {it['v']})  // {it['b']}")
            A(f"        {g}.addBox({f(mn[0])}, {f(mn[1])}, {f(mn[2])}, "
              f"{int(dim[0])}, {int(dim[1])}, {int(dim[2])}, {f(it['delta'])})")
        A("")
    A("    }")
    A("")
    A("    private val parts = listOf(head, body, armLeft, armRight, legLeft, legRight)")
    A("")
    A("    override fun setRotationAngles(")
    A("        entity: T, limbSwing: Float, limbSwingAmount: Float,")
    A("        ageInTicks: Float, netHeadYaw: Float, headPitch: Float,")
    A("    ) {")
    A("        // Head tracks the look vector.")
    A("        head.rotateAngleY = netHeadYaw * DEG_TO_RAD")
    A("        head.rotateAngleX = headPitch * DEG_TO_RAD")
    A("")
    A("        // Walk cycle. Mirrors the 20-frame loop authored in robot.blend:")
    A("        // legs +-35 deg, arms +-28 deg counter-phase, scaled by limbSwingAmount.")
    A("        val phase = limbSwing * 0.6662f")
    A("        val swing = MathHelper.cos(phase)")
    A("")
    A("        legLeft.rotateAngleX = swing * LEG_SWING * limbSwingAmount")
    A("        legRight.rotateAngleX = -swing * LEG_SWING * limbSwingAmount")
    A("        armLeft.rotateAngleX = -swing * ARM_SWING * limbSwingAmount")
    A("        armRight.rotateAngleX = swing * ARM_SWING * limbSwingAmount")
    A("")
    A("        // Counter-sway + double-frequency vertical bob, as authored.")
    A("        body.rotateAngleY = swing * 0.0698f * limbSwingAmount")
    A("        head.rotateAngleY += -swing * 0.0524f * limbSwingAmount")
    A("        val bob = MathHelper.cos(phase * 2.0f) * 0.4f * limbSwingAmount")
    A("        body.rotationPointY = bob")
    A("        head.rotationPointY = bob")
    A("")
    A("        // Idle: slow antenna-led hover so the robot never looks frozen.")
    A("        val idle = MathHelper.cos(ageInTicks * 0.08f) * (1.0f - limbSwingAmount)")
    A("        head.rotateAngleZ = idle * 0.035f")
    A("        armLeft.rotateAngleZ = idle * 0.05f")
    A("        armRight.rotateAngleZ = -idle * 0.05f")
    A("    }")
    A("")
    A("    override fun render(")
    A("        stack: MatrixStack, buffer: IVertexBuilder,")
    A("        packedLight: Int, packedOverlay: Int,")
    A("        red: Float, green: Float, blue: Float, alpha: Float,")
    A("    ) {")
    A("        parts.forEach {")
    A("            it.render(stack, buffer, packedLight, packedOverlay, red, green, blue, alpha)")
    A("        }")
    A("    }")
    A("")
    A("    private companion object {")
    A("        const val DEG_TO_RAD = 0.017453292f  // PI / 180")
    A("        const val LEG_SWING = 0.6109f  // 35 deg")
    A("        const val ARM_SWING = 0.4887f  // 28 deg")
    A("    }")
    A("}")

    src = "\n".join(L) + "\n"
    with open("/home/minecraft/Blender/models/RobotModel.kt", "w") as fh:
        fh.write(src)

    print(f"atlas: {TEX_W}x{tex_h} (rows used: {used_h})")
    print(f"boxes packed: {len(items)}")
    # sanity: no overlaps
    bad = 0
    for i, a in enumerate(items):
        for b in items[i + 1:]:
            if (a["u"] < b["u"] + b["w"] and b["u"] < a["u"] + a["w"]
                    and a["v"] < b["v"] + b["h"] and b["v"] < a["v"] + a["h"]):
                bad += 1
                print(f"OVERLAP {a['g']}.{a['b']} vs {b['g']}.{b['b']}")
    print("overlaps:", bad)
    over = [it for it in items if it["u"] + it["w"] > TEX_W]
    print("out-of-bounds:", len(over))


if __name__ == "__main__":
    main()
