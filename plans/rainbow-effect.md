# Rainbow effect between paired unicorns

Two horned entities that stand far enough apart and square up to each other
occasionally rear up and throw a rainbow arc between their horn tips, for 10
seconds. The arc is a ribbon of light that dissolves into dust motes as it goes.

## Decisions

Settled before writing any code; recorded here because several of them are load
bearing and not obvious from the diff.

> **Status: all six phases built and committed. Phase 3 was then rebuilt, and the
> style cycle has since been removed.** The user saw the first rear in game and it
> was wrong: a rigid tip of a static model, hind legs not moving, front hooves
> never leaving the ground. It has been redone as a real articulated animation; see
> *The rear, rebuilt* below. The ribbon was then reworked to read as light rather
> than a painted plank, seen in game, and approved.

**One style: a ribbon that dissolves into motes.** The effect was built with three
render styles — motes, ribbon, both — cycled on each activation so they could be
compared in game. The comparison happened, and the ribbon won. The motes were then
demoted from a style of their own to the ribbon's *dissolve*: they spawn only over
the closing 20 ticks, coming up at exactly the rate the ribbon fades out.

That collapsed the remaining two styles into one, so `rainbowStyle`, its tracked
data, and the global `styleCounter` are all gone. Any future comparison should
reintroduce the cycle deliberately rather than assume the old scaffolding is still
there.

**The motes must not be gated on `rearAmount`.** It is `minOf(elapsed, remaining)`,
a symmetric smoothstep, so it reads the same value climbing and settling — 0.5748
at pose tick 190 and again at pose tick 12. Anything that must happen only at the
*end* has to read `poseTicks` directly. That is what `fadeAmount` is for, and why
it is written out longhand instead of as `1 - rearAmount`: the two coincide only on
the descending half, so the subtraction is a correct-looking line that silently
lights the motes on the way up.

A mote's ~1 second life is the particle engine's own — `DustParticleEffect` takes
only a colour and a scale — so the motes outlasting the ribbon is not something the
spawn site controls. Spawn *count* is the only dial; the tail follows for free, and
the user likes it. Do not chase it to zero.

**Freeze, rear up, and aim.** For the full 10 seconds the pair stop wandering,
turn to face each other, aim their horns, and rear. Freezing is not decoration:
the arc is anchored to two horn tips, and under `WanderAroundFarGoal` those
anchors drift, so the ribbon shears and snaps. Motes tolerate that; the quad
strip does not.

**Any two horned entities.** Pairing lives on `HornedEntity`, not
`UnicornEntity`, so adult-adult, foal-foal, and adult-foal all work, and any
future horned mob joins for free. `HornedEntity` already holds the tip
derivation and takes per-subclass measurements as a `Horn`; a mixed pair just
derives two tips from two different `Horn`s, which is the existing code path.

**Baby unicorns stay a separate entity type.** Vanilla has no baby entity types
at all — babyhood is `breedingAge` state on `PassiveEntity`, precisely because
babies grow up and an entity cannot change its `EntityType` at runtime. But
`BabyUnicornEntity` is not a scaled adult; it has its own geometry, which vanilla
never does. Merging buys breeding and growing-up and nothing else, and costs a
renderer that switches between two model layers. Defer it until breeding is
actually wanted. When that day comes, the thing that will bite is
`HornedEntity`'s `private val horn: Horn` constructor parameter — a mutable baby
flag makes the horn measurements mutable, so it has to become
`protected open fun horn(): Horn`. Nothing in this plan depends on which way that
goes.

**Trigger.** Tip-to-tip distance in `[8, 24]` blocks, each entity's `bodyYaw`
within 30 degrees of the bearing to the other, then a random roll, then a 30
second per-entity cooldown once the effect ends.

Distance is measured **tip to tip, not entity centre to entity centre**. A foal's
horn is much lower and shorter than an adult's, so a mixed pair gated on centre
distance would produce a visibly steeper, shorter arc than an adult pair at the
same range.

The facing test is mutual — A within 30 degrees of the bearing to B *and* B
within 30 degrees of the bearing to A. A one-sided test fires when one unicorn
happens to stare at another's flank. It reads `bodyYaw`, not `headYaw`: heads
swing constantly under `LookAtEntityGoal` and `LookAroundGoal`, so a headYaw test
would trip on a passing glance. Body orientation is what "squared up" means.

The roll is what makes this *occasional* rather than *whenever the geometry
permits*. Without it a lined-up pair fires the instant they line up and re-fires
the moment the cooldown lapses, and the effect turns ambient. Every trigger
constant sits at the top of `RainbowPairing.kt` so the roll can be set to 1.0
while tuning, then dialled back.

When forcing the effect, raise `ACTIVATION_CHANCE` but **leave `COOLDOWN_TICKS`
alone**. With both forced, the next pairing begins before the previous one's
dissolve has finished and the two run together, which makes the start and end of
the effect — the only part worth watching — impossible to read.

## Architecture

### Pairing state (server authoritative)

On `HornedEntity`:

- `partnerId: TrackedData<Int>` — the partner's entity id, or `-1` for none.
- `poseTicks: TrackedData<Int>` — counts down from `DURATION_TICKS = 200`.

Tracked data because the client needs both: the arc needs the partner to find its
far anchor, and the countdown to fade in and out at the ends. Plain server fields
would leave the client unable to draw anything. A third, `style`, existed while the
three styles were being compared and has been removed with them.

The server scans for candidates on an interval (not every tick — the scan is
`O(nearby entities)` and 10 Hz is plenty for something gated behind a rare roll).
On a successful pair it stamps both entities with each other's id and the duration.

### Only one entity draws the arc

Both partners know about the pair, so a naive implementation draws the ribbon
twice — doubling its alpha and z-fighting with itself. The entity with the lower
entity id owns the draw; the other renders nothing. Motes have the same problem
in a subtler form: double the density.

### Horn tip extraction

`HornedEntity.spawnHornSparkles` currently derives the tip inline. Pull that out
to `fun hornTip(tickDelta: Float): Vec3d` and have the sparkle code call it. The
arc needs the same value for both entities, and there is no other way to get a
`ModelPart`'s world transform.

`tickDelta` is new. Sparkles spawn on a tick boundary and never noticed, but the
ribbon is drawn every frame and must interpolate, or the arc will visibly stutter
against the smoothly-rendered unicorns at anything under 20 fps per tick.

### Rearing, and why it moves the horn

`UnicornModel` hangs `head`, `tail`, and all four legs off `root`, **not** off
`body`. Pitching `body` therefore rotates the barrel and leaves the head, legs,
and tail standing where they were. Rearing has to rotate the whole model, in the
renderer's `setupTransforms`.

**Consequence:** `hornTip()` must apply the same transform while posing. Rearing
by 40 degrees swings an adult's horn tip up and back by the better part of a
block. Skip this and the ribbon anchors to where the horn was standing, floating
visibly off the tip — and it will look *almost* right, which is the worst kind of
wrong to debug.

`setAngles` needs to read the pose state, so the generated models change from
`<T : Entity>` to `<T : HornedEntity>`. That is a change to the **generators**,
per the model conventions — never to the generated `.kt`.

### The rear, rebuilt

The first version rotated the whole model about the **entity origin** and nudged
four leg pitches. That is what the user saw, and it was three bugs at once: the
origin sits at ground level under the barrel's centre, so the hind hooves sank a
fifth of a block into the ground; `BACK_LEG_BEND` came to six degrees, which is
invisible; and `FRONT_LEG_TUCK` left the forelegs eighteen degrees *forward* of
vertical, still reaching for a floor that was no longer under them.

Underneath all three: each leg was a single `ModelPart` holding `upper`, `lower`
and `hoof` as sibling cuboids. **There was no knee and no hock**, so `pitch` could
only swing a straight stick. No tuning of those constants could have worked.

What it is now:

- `modelgen.py` grew a `"parent"` key. A group may hang off another group, and
  its boxes and pivot are then relative to the parent's. Legs are split into a
  `leg*` femur and a `leg*Lower` cannon hinged at the knee, at the exact midpoint
  of the leg, so the two segments are equal. `RobotModel` and `StickFigureModel`
  regenerate byte-for-byte; so do their textures.
- **The pivot is the hip**, not the entity origin and not the hind hooves. The
  origin buries the hooves. The hooves are worse than they sound: pivoting there
  throws the hip most of a block backward, and the only hind-leg pose that still
  reaches the planted hoof slants steeply forward — a collapsing stool, not a
  rear. The hip stays put, the barrel and neck sweep up in front of it, the hocks
  fold beneath it.
- The folded leg is shorter than the straight one, so the model then **sinks** by
  `Rear.sink` and the croup sits down. Given a sink `S` over a leg of length `L`,
  two equal segments span the gap when each sits `delta = acos(1 - S/L)` off the
  vertical — femur behind, cannon in front. That plants the hoof at *every* point
  in the ramp, not merely at the two ends.
- One identity governs everything: **a segment pitched by `p` in model space ends
  up leaning `p - theta` backward in the world**, because the renderer has already
  tipped the model by `theta`. Every angle in the rear block is written as `theta +
  <the world lean it wants>`. Forgetting it is what sent the tail swinging forward
  under the belly on the first attempt at this rewrite.
- Life, per the user's choice: the forelegs paw a third of a cycle apart, the
  barrel sways and breathes on clocks with no common period, the head nods.

`REAR_MAX_RAD` is **gone** from both generated models. They read
`HornedEntity.REAR_MAX_RADIANS` off the companion instead, so the duplication
hazard the old plan warned about no longer exists. The head nod likewise lives in
`HornedEntity.rearNod`, called by both `setAngles` and `hornTip`, because a cosine
copied into the model would drift the horn away from the arc's anchor the first
time anyone tuned it.

### Freezing the AI

Do not reach into `goalSelector` to disable goals. Add a `RainbowPoseGoal` at
priority 0 whose `canStart()` is "am I posing", holding the `MOVE`, `LOOK`, and
`JUMP` control flags. The goal selector's existing machinery then preempts
wandering and look-around for free, which is what those flags are for. The goal's
`tick()` aims `bodyYaw`/`headYaw`/`pitch` at the partner and stops navigation.

## Files

Changed:

- `entity/HornedEntity.kt` — tracked data, `hornTip(tickDelta)`, pose accessors,
  rear-angle helper shared with the renderer.
- `entity/UnicornEntity.kt`, `entity/BabyUnicornEntity.kt` — register
  `RainbowPoseGoal`.
- `models/gen_unicorn_model.py`, `models/gen_baby_unicorn_model.py` — legs split
  at the knee; the articulated rear pose in `setAngles`; generic bound to
  `HornedEntity`. Regenerate both, then repaint with `gen_texture.py`.
- `models/modelgen.py` — an `entity_bound` spec key, so narrowing the generic is a
  generator change and not a hand-edit of generated source; a `"parent"` key for
  child parts; an `"imports"` key for what `setAngles` needs beyond the stock set.
- `client/render/UnicornEntityRenderer.kt`,
  `client/render/BabyUnicornEntityRenderer.kt` — reparented onto a shared
  `HornedEntityRenderer` that carries the rear rotation.
- `client/RobotModClient.kt` — register the ribbon renderer.

New:

- `entity/RainbowPairing.kt` — trigger constants, candidate scan, pair activation.
- `entity/RainbowPoseGoal.kt`
- `entity/RainbowArc.kt` — the shared curve between two tips, and the hue along it.
  One source of geometry; the ribbon and the motes both consume it.
- `client/render/HornedEntityRenderer.kt` — the rear rotation, shared by both
  unicorn renderers.
- `client/render/RainbowRibbonRenderer.kt` — the ribbon.
- `models/gen_rainbow_texture.py` → `assets/robot/textures/entity/rainbow.png`.

Motes spawn from `HornedEntity.tick()` on the client, alongside the existing
sparkle code, sampling `RainbowArc` — but only during the fade, gated on
`fadeAmount` and never on `rearAmount`.

Four things the plan got wrong, corrected as built:

**The rear does not turn about the feet.** This document said the entity origin
"sits at the feet, so the unicorn pivots up onto its hind hooves the way a real
rear works." Both halves are wrong: the origin is at ground level under the
barrel's *centre*, and a rear turns about the hip, not the hooves. See *The rear,
rebuilt*.

**The arc bows upward.** This document called it a sagging catenary throughout. A
rainbow is not a hanging rope. `RainbowArc.point` uses `4t(1-t)`, which peaks at 1
halfway along and vanishes at both ends, so the curve leaves each horn tip exactly
and crowns at 0.32 of the span.

**The ribbon is not a `FeatureRenderer`.** A feature renderer runs inside the
model's matrix stack — y pointing down, x mirrored, the rearing rotation already
applied — so world-space arc points would have to be dragged back through all of
it. `WorldRenderEvents.AFTER_ENTITIES` gives a world-space stack where the only
transform is a translation by the camera. It is also the honest home for a thing
that spans two entities and belongs to neither one's renderer.

**`RainbowArc` lives in `entity/`, not `client/render/`.** The mote spawner is in
`HornedEntity`, which is common code; the arc is pure maths over `Vec3d` and can
sit below both, rather than have common reach up into client.

## Phases

Each phase compiles and is worth a commit. `compileKotlin` proves the Yarn names
and nothing else; per the project conventions, whether pivots and arcs *look*
right needs `runClient` and a human at the screen. The phase ordering exists so
that the thing needing visual verification is small and isolated each time.

1. **Extract `hornTip(tickDelta)`.** Pure refactor, no behaviour change. Verify by
   confirming the sparkle halo is unchanged in game.
2. **Pairing and freeze, no rainbow.** Tracked data, `RainbowPairing`,
   `RainbowPoseGoal`. Verify: two summoned unicorns stop, turn, and stare at each
   other for 10 seconds, then resume wandering; a third unicorn is unaffected.
   Nothing is drawn yet. This is where the trigger geometry gets tuned.
3. **Rear-up.** Generator edits, regenerate, `setupTransforms`, and the `hornTip`
   rear correction. Verify: they rear, and the existing horn sparkles still track
   the tip *while reared* — which is a free check on the tip correction, since the
   sparkle halo is already known-good and will visibly detach if the rotation is
   wrong.
4. **Style 0, motes.** `RainbowArc` plus particle sampling.
5. **Style 1, ribbon.** `RenderLayer`, texture, world render event, lower-id
   ownership.
6. **Style 2 and the cycle.** Style 2 is the union of 4 and 5, and fell out for
   free: the motes run when the style is not `RIBBON`, the ribbon when it is not
   `MOTES`. Confirm three consecutive activations produce three different styles.

Phases 4-6 are history. The cycle did its job — the ribbon was chosen, the motes
were demoted to its dissolve, and all three style constants were deleted. See *One
style* above.

Phase 3 was the one to expect trouble in, and it delivered: it was built, seen in
game, found wrong, and rebuilt from the joints up. The rear transform exists in two
places — the renderer's matrix stack and `hornTip`'s trigonometry — and they must
agree. The sparkle halo is the tell-tale. `tmp/check_rear.py` is the cheaper one.

## Verifying

**Nothing here has been seen in game.** `compileKotlin` passes, which pins the Yarn
names and says nothing about whether any of it looks right.

The rear alone has been checked two ways short of that, both in `tmp/`:

- `tmp/check_rear.py` replicates the renderer's matrix chain, the model's joint
  angles, and `hornTip`'s trigonometry *independently*, then asks whether the hind
  hooves land on `y = 0` and whether the two horn-tip derivations agree. They do:
  hoof height is exactly zero at every point in the ramp for both models, with no
  fore-aft slide, and the two horn tips agree to floating point including the nod.
  Note this validates the **maths**, not the Kotlin — the constants were copied
  across by hand, so it cannot catch a typo in a `const val`.
- `tmp/render_rear.py` builds the posed model out of `GROUPS` and renders it against
  a ground plane. That is what caught the tail swinging forward under the belly. The
  side camera must stay exactly level, or the ground slab opens into a band and any
  hoof looks like it is inside it.

The list below is still what a `runClient` session is for. To force the effect, set
`ACTIVATION_CHANCE` to 1.0f and `COOLDOWN_TICKS` to 0 in `RainbowPairing`, then
summon two unicorns about ten blocks apart and face them at each other.

- **The horn sparkles while reared.** The single most informative check, and the
  reason phase 3 came before any rainbow. The halo is known-good and already tracks
  the tip, so if the renderer's rear transform and `hornTip`'s disagree in sign,
  magnitude, or *order* — rotate about the un-sunk hip, then sink — the sparkle
  cloud visibly detaches from the horn the moment a unicorn rears. If it stays
  glued, both are right and the arc's anchors are too.
- **The rear angle**, guessed at 40 degrees, and the **sink**, guessed at 3px of the
  adult's 14. The sink is the dial that sets how hard the hocks break: `delta =
  acos(1 - sink/leg)`, so 3px gives 38 degrees. Raise it and the unicorn squats.
- **Whether the paw reads as pawing** or as a twitch. `PAW_RATE` and `PAW_SWING`.
- **Mote density**, one per four blocks of arc per tick. Whether that reads as a
  rainbow at both 8 and 24 blocks.
- **Ribbon winding.** Every quad is emitted twice, so it should be visible from all
  sides. If it is visible from only one, the double-winding is not doing what I
  think it is.
- **Whether an emissive band over 48 segments reads as a rainbow or as a
  fluorescent tube.** `HALF_WIDTH` and the layer choice are the dials.

## Open questions

- ~~Whether 24 blocks is inside entity tracking range.~~ Resolved: no
  `maxTrackingRange` is set on any of these types, so they take the builder default
  of 5 chunks — 80 blocks. 24 is comfortably inside it.
- ~~The `styleCounter` outlives the world, since it is a field on a Kotlin
  `object`.~~ Resolved by deletion: there is no style cycle any more.
- Mote density in the dissolve is `BLOCKS_PER_MOTE = 4.0`, carried over unchanged
  from when the motes ran for the full ten seconds. The dissolve is 18 ticks, so
  this is the first dial to reach for if the tail reads as too sparse or too busy.
