"""Generate the rainbow ribbon's texture.

Not a model atlas -- there is no geometry to pack against. It is a soft-edged
white band: RGB stays white and only alpha varies, across v, from nothing at the
band's edges to solid down its middle.

The colour comes from vertex colours, not from here. Painting the hue into the
texture would fix the rainbow's gradient to the texture's u axis, and the ribbon
is drawn as a strip whose u runs along the arc -- so the hue would then depend on
how many segments the strip happened to use. RainbowArc.color(t) owns the hue, and
this file owns nothing but the falloff that keeps the band's edges from being a
hard line.

Run through Blender's interpreter; there is no PIL here.
"""

import math

import bpy

WIDTH = 8
HEIGHT = 16

OUT = ("/home/minecraft/Blender/src/main/resources/assets/robot"
       "/textures/entity/rainbow.png")


def alpha(v):
    """Solid down the middle of the band, vanishing at both edges.

    cos^2 rather than a linear ramp: it leaves at zero slope, so the band fades
    out instead of ending on a visible edge where the gradient stops.
    """
    return math.cos((v - 0.5) * math.pi) ** 2


def pixels():
    # Blender's buffer is bottom-up and MC's atlas is top-left origin. The band is
    # symmetric about its centre so the flip is invisible here, but do it anyway --
    # the next person to make this asymmetric should not have to discover it.
    rows = []
    for y in range(HEIGHT):
        v = (HEIGHT - 1 - y + 0.5) / HEIGHT
        a = alpha(v)
        rows.extend([1.0, 1.0, 1.0, a] * WIDTH)
    return rows


def main():
    name = "rainbow_gen"
    if name in bpy.data.images:
        bpy.data.images.remove(bpy.data.images[name])
    img = bpy.data.images.new(name, width=WIDTH, height=HEIGHT, alpha=True)
    img.pixels[:] = pixels()
    img.filepath_raw = OUT
    img.file_format = "PNG"
    img.save()
    return {"out": OUT, "size": [WIDTH, HEIGHT]}


if __name__ == "__main__":
    main()
