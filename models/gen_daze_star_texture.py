"""Generate the sprite for one of the stars that orbit a dazed unicorn's head.

A five-pointed star: white RGB, with the whole shape carried in alpha. The colour
comes from vertex colours in `DazeStarsRenderer`, as the rainbow's does -- see
`gen_rainbow_texture.py` for why a glow texture must not paint its own hue.

Two layers of alpha, and they do different jobs. The **body** is the star itself:
opaque inside its boundary, feathered over the last fifth of the way out so the
points do not stair-step at 32 pixels. The **glow** is a plain radial gaussian
centred on the star, which is what stops the five points from reading as five
separate triangles and gives the sprite something to bloom into.

The star's boundary is a triangle wave in polar angle rather than the more obvious
`cos(5t)`. A cosine rounds every point into a petal, and five petals is a flower.

Drawn on the beacon-beam layer, which has no alpha cutout, so the glow's tail
survives to zero. On any of the entity layers the shader's `if (color.a < 0.1)
discard;` would slice the halo off at a hard contour and put a visible pentagon of
an edge around the star. See CLAUDE.md.

Run through Blender's interpreter; there is no PIL here.
"""

import math

import bpy

# 32 is enough for a shape this simple, and the sprite is never more than about
# 0.4 blocks across on screen. The feathering below is what buys the smooth edge,
# not the resolution.
SIZE = 32

OUT = ("/home/minecraft/Blender/src/main/resources/assets/prismhoof"
       "/textures/entity/daze_star.png")

POINTS = 5

# Radii of the star's points and of the valleys between them, as a fraction of the
# sprite's half-width. OUTER leaves a margin so the feathered edge is not clipped
# by the texture's own border; INNER is the classic pentagram ratio, near enough.
OUTER = 0.86
INNER = 0.38

# How much of the way in from the boundary the body spends fading. Purely an
# anti-aliasing width: at 32px a hard boundary is a staircase.
FEATHER = 0.20

# The bloom the star sits in. SIGMA is in the same fraction-of-half-width units.
GLOW_SIGMA = 0.42
GLOW_WEIGHT = 0.40


def boundary(theta):
    """Distance from the centre to the star's edge at angle [theta].

    Linear in angle between a valley and the next point, which draws the straight
    flanks a star is supposed to have. `wedge` is the angle from the nearest point,
    normalised so 0 is on a point and 1 is in the middle of a valley.
    """
    span = math.tau / POINTS
    wedge = abs(((theta % span) / span) * 2.0 - 1.0)  # 1 on a point, 0 in a valley
    return INNER + (OUTER - INNER) * wedge


def smoothstep(e):
    e = min(1.0, max(0.0, e))
    return e * e * (3.0 - 2.0 * e)


def alpha(x, y):
    """Alpha at [x],[y], each running -1..1 across the sprite."""
    r = math.hypot(x, y)
    if r < 1.0e-6:
        return 1.0

    edge = boundary(math.atan2(y, x))
    # 1 well inside the star, 0 at its boundary, feathered across the last slice.
    body = smoothstep((edge - r) / (FEATHER * edge))
    glow = GLOW_WEIGHT * math.exp(-((r / GLOW_SIGMA) ** 2))

    # Window everything to zero at the sprite's corner, so no texel on the border
    # carries alpha. A sprite that is opaque at its edge shows its own quad.
    window = smoothstep((1.0 - r) / 0.12)
    return min(1.0, body + glow) * window


def pixels():
    # Blender's buffer is bottom-up and MC's atlas is top-left origin, so row y
    # here is row (SIZE - 1 - y) there. The star has a horizontal mirror line but
    # not a vertical one -- one point up, two down -- so this flip is real.
    rows = []
    for py in range(SIZE):
        ty = SIZE - 1 - py
        y = ((ty + 0.5) / SIZE) * 2.0 - 1.0
        # atan2 measures from +x; rotate a quarter turn so a point aims at +v,
        # which is "up" once the renderer maps v to the billboard's up vector.
        for px in range(SIZE):
            x = ((px + 0.5) / SIZE) * 2.0 - 1.0
            rows.extend([1.0, 1.0, 1.0, alpha(y, -x)])
    return rows


def main():
    name = "daze_star_gen"
    if name in bpy.data.images:
        bpy.data.images.remove(bpy.data.images[name])
    img = bpy.data.images.new(name, width=SIZE, height=SIZE, alpha=True)
    img.pixels[:] = pixels()
    img.filepath_raw = OUT
    img.file_format = "PNG"
    img.save()
    return {"out": OUT, "size": [SIZE, SIZE]}


if __name__ == "__main__":
    main()
