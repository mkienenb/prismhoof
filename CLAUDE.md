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

Version-sensitive API names, confirmed by compiling against 1.21.1. Several of these
were renamed in later 1.21.x, so do not copy snippets from newer tutorials:

- `EntityType.Builder.build("robot")` still takes a `String` id (a `RegistryKey` in
  1.21.2+).
- Attributes keep the `GENERIC_` prefix: `EntityAttributes.GENERIC_MAX_HEALTH`,
  `GENERIC_MOVEMENT_SPEED` (dropped in 1.21.5+).
- `object` is a Kotlin keyword, so it must be backtick-escaped in the Fabric API import
  path — the attribute registry lives under ``net.fabricmc.fabric.api.`object`.builder``.

A model only renders once three things are registered:

- `Registry.register(Registries.ENTITY_TYPE, ...)` plus
  `FabricDefaultAttributeRegistry.register(...)` in the **main** entrypoint.
- `EntityModelLayerRegistry.registerModelLayer(LAYER) { texturedModelData() }` and
  `EntityRendererRegistry.register(TYPE, ::Renderer)` in the **client** entrypoint.

There is no spawn egg; put one in the world with `/summon prismhoof:robot`.

## Render layers

Vanilla's own shaders and formats are the only authority here, and they are readable.
Loom caches the client jar at
`~/.gradle/caches/fabric-loom/1.21.1/minecraft-client.jar`; the shaders live under
`assets/minecraft/shaders/core/`. Read them with `unzip -p` rather than guessing —
`.claude/settings.local.json` already grants the access. Do not reason from memory
about which layer blends how; several of these differ from what tutorials describe.

Two traps, both of which have already cost a debugging cycle:

- **A layer's `VertexFormat` is not its shader's inputs.** `rendertype_beacon_beam.vsh`
  declares only `Position`, `Color`, `UV0`, but the layer's format also declares `UV2`
  and `Normal`, and `BufferBuilder` throws `IllegalStateException: Missing elements in
  vertex` on any element the format declares and you skip. Write every declared
  element; the shader is free to ignore them. Reading the `.vsh` tells you what the GPU
  consumes, never what the buffer requires.
- **The entity shaders have an alpha cutout, and it runs against the texture alone.**
  `rendertype_entity_translucent{,_emissive}.fsh` and `rendertype_energy_swirl.fsh` all
  open with `if (color.a < 0.1) discard;` *before* `vertexColor` is multiplied in. Any
  soft-edged texture loses its whole tail below alpha 0.1 and gains a hard contour
  there. Per-vertex alpha is unaffected, so fades driven by vertex colour are safe.
  `rendertype_beacon_beam` and `rendertype_lightning` have no cutout.

For anything meant to read as light rather than as a surface, prefer
`RenderLayer.getBeaconBeam(texture, true)`: no cutout, no lightmap sampler (so it is
emissive without asking), translucent blending, and it depth-*tests* while writing only
colour — so world geometry occludes it but it never occludes itself.

It **culls back faces** — verified against 1.21.1, and the opposite of what this note
used to claim. A quad wound clockwise as seen from the camera has its back face toward
the viewer and is discarded entirely: it renders nothing, not a doubled or dimmed
version. This already cost a full debugging cycle on the daze stars, which drew nothing
until the winding was reversed. So:

- A **camera-facing billboard** (`DazeStarsRenderer`) must order its four corners
  counter-clockwise as seen from the camera. One winding is correct — a billboard only
  ever presents one face — and a mirror would just be a culled back face, not a second
  visible quad.
- A **fixed-orientation ribbon or ring** (`RainbowRibbonRenderer`, `BillboardRingRenderer`)
  wound with a single winding is visible from one side only. To be seen from both, emit
  the quad twice with opposite windings, accepting that the translucent blend doubles the
  opacity where they overlap.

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

## Texture

`assets/prismhoof/textures/entity/robot.png` is a **placeholder** — flat per-group hues,
not real art. `models/gen_texture.py` regenerates it by importing `gen_model.py` and
reading the same packed rects, so colours can never drift from the UVs. Replace it with
hand-painted art, but keep painting *into* the generated rects.

- It writes through `bpy`'s image API; there is no PIL in Blender's interpreter.
- Blender's pixel buffer is **bottom-up**, MC's atlas is **top-left origin** — flip y.

## Running the mod

Two paths, and they differ in what they prove:

- `./gradlew runClient` — fastest loop. Loom puts Fabric API and fabric-language-kotlin
  on the classpath automatically. First run downloads assets (~3 min). Needs an X
  display; `DISPLAY=:0` works here.
- PrismLauncher (`~/Apps/PrismLauncher-Linux-x86_64.AppImage`) — tests the real jar.
  Needs a **Fabric** 1.21.1 instance; the existing 1.21.1 instance is NeoForge and
  cannot host this. Java 21 is already present as `azul_zulu_jre21`.

`modImplementation` does **not** bundle dependencies — the built jar has no nested jars.
For Prism, drop Fabric API and fabric-language-kotlin into the instance's `mods/`
alongside `prismhoof-<version>.jar`, or the Kotlin entrypoint adapter won't resolve and the
mod silently fails to load.

`runClient` is **the user's session**, not a probe to be run and reaped. Launch it when
asked, then leave it alone — no rebuilds, no `--stop`, no gradle or java invocations
that might disturb it — until the user says they are done looking. A background
`tail -f` of the log filtered for `Game crashed|Missing elements|Exception` catches a
crash without touching the running game. Only the user can drive to the state under
test, and only the user can see it.

That filter matches two things on **every** run here, neither of which is a fault, and
both of which will otherwise be re-diagnosed each session:

- `Narrator$InitializeException: Failed to load library flite`, with a suppressed
  `IOException` naming `libflite.so` and dumping the entire classpath. Text-to-speech
  has no native library on this box.
- Four `ERROR ... No data fixer registered for <robot|stick_figure|unicorn|baby_unicorn>`
  lines. Vanilla says this about any modded entity type.

Grep the log with `grep -viE "flite|libflite|Narrator|text2speech|resource path"` before
concluding anything threw. And note the converse: an exit code of 0 from `runClient` is
the user quitting the game normally, not evidence that the thing under test looked right.

When an effect is gated behind a random roll or a cooldown, forcing it to fire is a
**working-tree edit that must be reverted before committing**. Mark each forced constant
with a `// FORCED FOR TESTING` comment naming the value to restore, then `grep -rn
"FORCED" src/main/kotlin/` before `git add`. Force the roll and leave the cooldown alone:
zeroing both runs the next activation into the tail of the last one, which hides the
start and end of the effect — usually the only part worth looking at.

## Verifying

Render to `tmp/` and actually look at the image before claiming something works;
several bugs here (merged silhouettes, mis-aimed cameras) were only visible in a render.
Mod source is checked with `./gradlew compileKotlin` — run it rather than reasoning
about whether an API call is right. Yarn names shift between versions and the compiler
is the only reliable source. If a stale daemon holds a deleted `tmp/gradle-dl`
distribution, `./gradlew --stop` first.

Compiling proves the API names; it says nothing about whether pivots, UVs, or the walk
cycle look right. Only `runClient` plus a human looking at the screen shows that.

Nor does a clean `runClient` mean the effect is correct — it means nothing threw. The
rainbow ribbon compiled, loaded, and ran for eight minutes while drawing an opaque slab
with razor edges. Separate "it did not crash" from "it looks right" in every report,
and say which one you actually have.

When backgrounding a command, tail the file you actually redirected to. Redirecting
gradle to a log and then monitoring the task's own output file yields silence, which
reads identically to "no errors."

## Shell and git

Shell commands must be **statically analyzable** — no `$(...)` command substitution,
no heredocs, no `find`/`unzip` piped into each other in one line. Run the `find`
first, read the path, then use it literally in the next command.

**Never edit a file with `sed -i`, `awk`, `perl -i`, or a shell redirect.** Use the
Edit and Write tools. An in-place `sed` is unreviewable, silently matches zero lines
or more lines than intended, and its regex is one unescaped character away from
mangling the file. The same goes for reading: prefer Read and Grep over `cat`, `head`,
`tail`, and `sed -n`.

Commit with repeated `git commit -m` flags, one per paragraph. Not a heredoc.

Say in every commit message what was verified and what was not. `compileKotlin`
passing means the Yarn names are real; it means nothing about whether the thing
looks right on screen.
