# Rainbow effect between paired unicorns

Two horned entities that stand far enough apart and square up to each other
occasionally rear up and throw a rainbow arc between their horn tips, for 10
seconds. The arc is drawn in one of three styles, cycled on each activation so
they can be compared side by side.

## Decisions

Settled before writing any code; recorded here because several of them are load
bearing and not obvious from the diff.

**Three render styles, cycled.** Particle motes, then a textured ribbon, then
both, in rotation. The cycle counter lives on the **server** and the chosen
style is synced to clients. Choosing it client-side would let two players
watching the same pair see different styles, and would reroll on reconnect.
The counter is global to the world rather than per-pair: a per-pair counter
would force you to find the same two unicorns again to advance the cycle, which
defeats the point of comparing.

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
same range — and arc shape is the thing being compared across the three styles.

The facing test is mutual — A within 30 degrees of the bearing to B *and* B
within 30 degrees of the bearing to A. A one-sided test fires when one unicorn
happens to stare at another's flank. It reads `bodyYaw`, not `headYaw`: heads
swing constantly under `LookAtEntityGoal` and `LookAroundGoal`, so a headYaw test
would trip on a passing glance. Body orientation is what "squared up" means.

The roll is what makes this *occasional* rather than *whenever the geometry
permits*. Without it a lined-up pair fires the instant they line up and re-fires
the moment the cooldown lapses, and the effect turns ambient. Every trigger
constant sits at the top of `RainbowPairing.kt` so the roll can be set to 1.0
while evaluating the three styles, then dialled back.

## Architecture

### Pairing state (server authoritative)

On `HornedEntity`:

- `partnerId: TrackedData<Int>` — the partner's entity id, or `-1` for none.
- `style: TrackedData<Int>` — `0` motes, `1` ribbon, `2` both.
- `poseTicks: TrackedData<Int>` — counts down from `DURATION_TICKS = 200`.

Tracked data because the client needs all three: the arc needs the partner to
find the far anchor, the style to know what to draw, and the countdown to fade
in and out at the ends. Plain server fields would leave the client unable to draw
anything.

The server scans for candidates on an interval (not every tick — the scan is
`O(nearby entities)` and 10 Hz is plenty for something gated behind a rare roll).
On a successful pair it stamps both entities with each other's id, the current
style, and the duration, and increments the global style counter once.

### Only one entity draws the arc

Both partners know about the pair, so a naive implementation draws the ribbon
twice — doubling its alpha and z-fighting with itself. The entity with the lower
entity id owns the draw; the other renders nothing. Motes have the same problem
in a subtler form: double the density, which would make style 0 and style 2 look
different for the wrong reason.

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
and tail standing where they were. Rearing has to rotate the whole model.

Do it in the renderer's `setupTransforms`, rotating about the entity origin —
which sits at the feet, so the unicorn pivots up onto its hind hooves the way a
real rear works. Then pose the front legs forward in `setAngles` so they hang
rather than pointing at the ground.

**Consequence:** `hornTip()` must apply the same rotation while posing. Rearing
by 40 degrees swings an adult's horn tip up and back by the better part of a
block. Skip this and the ribbon anchors to where the horn was standing, floating
visibly off the tip — and it will look *almost* right, which is the worst kind of
wrong to debug.

`setAngles` needs to read the pose state, so the generated models change from
`<T : Entity>` to `<T : HornedEntity>`. That is a change to the **generators**,
per the model conventions — never to the generated `.kt`.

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
- `models/gen_unicorn_model.py`, `models/gen_baby_unicorn_model.py` — front-leg
  rear pose in `setAngles`; generic bound to `HornedEntity`. Regenerate both.
- `client/render/UnicornEntityRenderer.kt`,
  `client/render/BabyUnicornEntityRenderer.kt` — `setupTransforms` rear rotation;
  attach the ribbon feature renderer.
- `client/RobotModClient.kt` — register the rainbow `RenderLayer`.

New:

- `entity/RainbowPairing.kt` — trigger constants, candidate scan, pair activation,
  global style counter.
- `entity/RainbowPoseGoal.kt`
- `client/render/RainbowArc.kt` — the shared catenary between two tips. One
  source of geometry; all three styles consume it.
- `client/render/RainbowFeatureRenderer.kt` — styles 1 and 2.
- `assets/robot/textures/entity/rainbow.png` — gradient for the ribbon.

Motes (style 0) spawn from `HornedEntity.tick()` on the client, alongside the
existing sparkle code, sampling `RainbowArc`.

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
5. **Style 1, ribbon.** `RenderLayer`, texture, feature renderer, lower-id
   ownership.
6. **Style 2 and the cycle.** Style 2 is the union of 4 and 5. Confirm three
   consecutive activations produce three different styles.

Phase 3 is the one to expect trouble in. The rear rotation exists in two places —
the renderer's matrix stack and `hornTip`'s trigonometry — and they must agree.
The sparkle halo is the tell-tale.

## Open questions

- The 24-block upper bound assumes both entities are inside every relevant
  client's tracking range. Confirm the actual range against the `EntityType`
  builder rather than trusting the number.
- The rear angle is guessed at 40 degrees. It wants a look in game; too far and
  the barrel clips the ground behind, too little and it reads as a stumble.
- Whether motes are dense enough to read as a rainbow at 8 blocks, or whether the
  particle count needs to scale with arc length. Deliberately left to phase 4
  rather than guessed at now.
