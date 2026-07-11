"""Generate the rainbow ribbon's texture.

Not a model atlas -- there is no geometry to pack against. It is a white glow
profile: RGB stays white and only alpha varies, down v, from nothing at the band's
edges to a bright narrow core down its middle.

The colour comes from vertex colours, not from here. Painting the hue into the
texture would fix the rainbow's gradient to one texture axis, and the ribbon is
drawn as a strip whose length runs along the arc -- so the hue would then depend on
how many segments the strip happened to use. RainbowArc.color(t) owns the hue, and
this file owns nothing but the falloff that keeps the band from reading as a solid
painted plank.

The falloff runs down **v**, the height axis. Every column is identical; the ribbon
renderer pins u mid-texel and sweeps v across the band. Do not swap the axes without
changing RainbowRibbonRenderer.quad to match -- sampling this along the wrong axis
yields a flat, opaque, hard-edged band, which is exactly the bug this shape fixes.

The renderer draws on the beacon-beam layer, whose shader has no alpha cutout, so
the tail of this profile survives all the way down to zero. It must stay on a layer
without one: the entity shaders discard any texel under alpha 0.1, *before* vertex
colour is applied, which would slice the halo off partway down and put back the hard
edge in a fainter colour.

Run through Blender's interpreter; there is no PIL here.
"""

import math

import bpy

# Only one column's worth of information exists, but a 1px-wide texture is a
# nuisance to inspect and costs nothing to widen. The height is what carries the
# profile, and it wants enough rows that the core does not stair-step.
WIDTH = 8
HEIGHT = 64

OUT = ("/home/minecraft/Blender/src/main/resources/assets/prismhoof"
       "/textures/entity/rainbow.png")

# Half-widths, as a fraction of the band's half-width, of the two gaussians.
CORE_SIGMA = 0.30
HALO_SIGMA = 0.70

# What the halo contributes down the middle, relative to the core.
HALO_WEIGHT = 0.35


def profile(d):
    """Alpha at distance [d] from the band's centre line, d=0 middle, d=1 edge.

    A bright narrow core inside a wide dim halo, rather than one flat band. Light
    seen through air falls off this way; a single hard-shouldered band reads as a
    physical object no matter how translucent it is.

    Both gaussians are still slightly above zero at d=1, so the sum is windowed to
    reach zero exactly at the band's edge, and to reach it at *zero slope* -- a
    gaussian simply truncated there would leave a step, and a step in alpha is a
    visible line.

    The window is (1-d^6)^2 rather than the obvious (1-d^2)^2. The gentler one only
    bites near the edge; (1-d^2)^2 starts pulling the halo down from the middle
    outward and strangles it at half the band's width, which is most of the glow.
    """
    core = math.exp(-((d / CORE_SIGMA) ** 2))
    halo = HALO_WEIGHT * math.exp(-((d / HALO_SIGMA) ** 2))
    window = (1.0 - d ** 6) ** 2
    return (core + halo) * window


def pixels():
    # Blender's buffer is bottom-up and MC's atlas is top-left origin. The profile
    # is symmetric about its centre so the flip is invisible here, but do it anyway
    # -- the next person to make this asymmetric should not have to discover it.
    peak = profile(0.0)
    rows = []
    for y in range(HEIGHT):
        v = (HEIGHT - 1 - y + 0.5) / HEIGHT
        # v runs 0..1 across the band; d is distance from its centre line.
        d = min(1.0, abs(v - 0.5) * 2.0)
        a = profile(d) / peak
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
