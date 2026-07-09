# Project conventions

Blender ⇄ MCP experiments, plus Minecraft entity models authored in Blender and
compiled down to mod source. See `README.md` for the MCP setup itself.

## Where things go

- `models/` — durable work: `.blend` files and generator scripts.
- `src/main/kotlin/` — mod source, including the generated model. `gen_model.py` writes
  straight into it so Gradle compiles the output.
- `tmp/` — scratch only: renders, screenshots, throwaway scripts. Create it if absent.

Never write working files to `/tmp` or another system temp dir. Everything stays in
the cwd.

## Running Python

Run Python through **Blender's interpreter**, not the system `python3` — use the
`execute_blender_code` MCP tool. Scripts that don't import `bpy` still go through it:

```python
import runpy
runpy.run_path("/home/minecraft/Blender/models/gen_model.py")["main"]()
```

The MCP tool requires `result` to be a `dict`. `print()` output comes back on `stdout`.

Blender here is **5.1**. Actions are slotted, so `action.fcurves` no longer exists —
reach f-curves via `action.layers[...].strips[...].channelbag(slot)`.

## Minecraft mod code

- Target **Minecraft 1.21.1** (Fabric, Yarn mappings, `ModelPart` / `TexturedModelData`).
- **Kotlin, not Java.** Requires the `kotlin("jvm")` Gradle plugin and
  `fabric-language-kotlin`, with `"adapter": "kotlin"` on each `fabric.mod.json`
  entrypoint so Loader resolves the `object` rather than calling a constructor.
- Base package `org.gamenet.minecraft` (never `com.example`).

Fabric/Yarn notes for entity models:

- Geometry is declared once in a `TexturedModelData` (a static `texturedModelData()`),
  not built imperatively in the constructor. Texture size is an argument to
  `TexturedModelData.of`, so the old "set `textureWidth` before `addBox`" ordering trap
  is gone.
- Extend `SinglePartEntityModel<T>` and override `getPart()`. Plain `EntityModel` leaves
  `render` abstract and its constructor wants a `Function<Identifier, RenderLayer>`.
- Field renames from Forge: `rotateAngleX/Y/Z` → `pitch`/`yaw`/`roll`,
  `rotationPointX/Y/Z` → `pivotX/Y/Z`, `setRotationAngles` → `setAngles`.
- `Identifier` has a private constructor — use `Identifier.of(namespace, path)`.
- `const val` needs a compile-time constant, so no `(Math.PI / 180.0).toFloat()`.
- The model must be registered against its `EntityModelLayer` before it renders; that
  needs an entity type + renderer, which this repo does not yet have.

## Entity model conventions

`RobotModel.kt` is **generated** — edit `models/gen_model.py` and regenerate.
Do not hand-edit box coordinates, texture offsets, or the package line in the output.

- Author on a 16-pixel-per-block grid; 1 Blender metre = 1 block = 16 texture px.
- Blender → MC coords: `mcx = x`, `mcy = 24 - z`, `mcz = y` (MC's Y grows downward from
  24px above the feet). Model faces `-Y` in Blender.
- Set each part's Blender origin at its **joint pivot**, so it maps straight onto
  `ModelTransform.pivot` and animates without rework.
- Box dimensions must be **whole pixels** — UVs are derived from integer dims. For a
  shell sitting on a parent surface, keep integer dims and inflate with `Dilation`
  rather than using fractional sizes.
- Mirrored limbs that would meet at `x=0` need pivots at `±1.9`, not `±2.0`; coplanar
  inner faces z-fight in game. Vanilla's biped does the same.
- `gen_model.py` shelf-packs the texture atlas and self-checks for UV overlaps and
  out-of-bounds rects. Trust that over hand-assigned `.uv(...)` values.

Animation is authored in Blender for preview, but the Blender action is the reference
and `setAngles` is what actually runs. Keep the two in sync by hand.

## Verifying

Render to `tmp/` and actually look at the image before claiming something works;
several bugs here (merged silhouettes, mis-aimed cameras) were only visible in a render.
Mod source is checked with `./gradlew compileKotlin` — run it rather than reasoning
about whether an API call is right. Yarn names shift between versions and the compiler
is the only reliable source. If a stale daemon holds a deleted `tmp/gradle-dl`
distribution, `./gradlew --stop` first.
