# Phase 1: Pose state machine

> Part of [Unicorn Attack Animations plan](./unicorn-attack-animations.md)

**User stories**: 32, 33, 34, 35, 36, 37, 38, 39, 40

## What to build

The rainbow is currently the only pose, and `poseTicks` is its private countdown. Replace
that with a pose state machine on `HornedEntity` that the rainbow is merely the first case
of, and change nothing a player can see.

The entity gains a tracked pose enum and a tracked tick counter that **counts up from
zero**. Each pose owns a rear specification — signed maximum angle, ramp, easing, hip sink
— and `rearAmount()` returns an unsigned `[0, 1]` curve saying how far through its rear the
current pose is. The rainbow's forty degrees and twenty-tick smoothstep move out of the
entity's constants and into the rainbow case's spec.

Every consumer of the old countdown is re-derived against the running pose's own duration,
including the two in generated code. `RainbowPairing`'s teardown splits into a completed
path that stamps the pair cooldown and an interrupted path that does not, and gains a
public entry point so later phases can interrupt a rainbow from outside.

This phase also stands up both test harnesses, before any combat code exists to need them.

**The counter reversal is the whole risk.** Four call sites read the field as a countdown
and every one of them still compiles after the change. `compileKotlin` will say nothing
about this phase. Watch a rainbow.

## Acceptance criteria

- [x] `HornedEntity` registers a third tracked value, an `INTEGER` pose ordinal, against
      `HornedEntity::class.java` alongside `PARTNER_ID` and `POSE_TICKS`.
- [x] The pose enum is `NONE, RAINBOW, CHARGE, STOMP, KICK` with `NONE` at ordinal zero,
      and a source comment says the ordinals are a wire format.
- [x] `POSE_TICKS` counts up from zero. `RainbowPairing.tickPose` increments and ends the
      pose at the pose's own duration.
- [x] `isPosing` is `pose != NONE` and is true on the first tick of a pose.
- [x] `isRainbow` exists and tests `pose == RAINBOW`. `RainbowPairing`'s per-tick handler
      and teardown gate on `isRainbow`; the partner-candidate filter still tests `!isPosing`.
- [x] `rearAmount(tickDelta)` returns a value in `[0, 1]` for every pose, and is unsigned.
- [x] `tiltRadians()` reads the running pose's `rearSpec.radians` rather than a single
      global `REAR_MAX_RADIANS`.
- [x] `fadeAmount()` is re-derived against the running pose's duration and still reads 0.0
      at pose start, rising to 1.0 as the pose ends.
- [x] Every `poseTicks - tickDelta` interpolation is now `poseTicks + tickDelta`.
- [x] The `HornedEntity` comment explaining why `swimTicks` needs `prevSwimTicks` and
      `poseTicks` does not is corrected to match the new arithmetic.
- [x] `models/gen_unicorn_model.py` and `models/gen_baby_unicorn_model.py` emit a `theta`
      derivation and a hock sink that both read the running pose's spec, not
      `HornedEntity.REAR_MAX_RADIANS` and not the rainbow's sink. Both models regenerated.
- [x] `RainbowPairing` has a public teardown entry point with a completed path (stamps
      `COOLDOWN_TICKS`) and an interrupted path (clears the pose, leaves the cooldown alone).
- [x] `src/test/kotlin` exists, `build.gradle.kts` calls `useJUnitPlatform()`, and Kotest
      `ShouldSpec` specs run under `./gradlew test`.
- [x] Kotest specs cover: `rearAmount` stays within `[0, 1]` across every pose and every
      tick of its duration; `swimAmount`'s `1 - rearAmount` factor never goes negative;
      `fadeAmount` reads 0.0 at pose start and 1.0 at pose end.
- [x] A Fabric gametest harness exists with a gametest entrypoint in `fabric.mod.json`, a
      Gradle task that runs it, and at least one passing in-world test.
- [x] A rainbow observed in `runClient` rears, holds, dissolves and hands off to its motes
      exactly as it does on `main`. The ribbon fades. The motes spawn only during the fade.
- [x] The horn sparkles stay attached to the horn throughout the rainbow's rear.

## Out of scope for this phase

- Any attack pose beyond its enum constant existing (see `charge-run`, `stomp`, `kick`).
- Interrupting a rainbow on damage or target acquisition — the entry point is built here,
  the callers arrive in `undead-hostility-and-anger`.
- The shared body-part-in-world-space helper (see `attack-volume-debug-viz`).
- Any change to what a rainbow looks like. If it looks different, that is a bug in this
  phase.

## Learnings

- The lean curves live in `RearSpec` in `entity/Pose.kt`, which imports nothing from
  Minecraft. That is deliberate and load-bearing: `HornedEntity` cannot be instantiated
  outside a running server, so `rearAmount`/`fadeAmount` would be unreachable from a unit
  test if the arithmetic stayed on the entity. `HornedEntity` now only adds
  `poseTicks + tickDelta` and delegates.
- `RearSpec.sink` is a **multiple** of the entity's own `Rear.sink`, not a distance. A
  pose that names blocks directly would sink an adult and a foal by the same amount.
- `Pose.RAINBOW` reads `RainbowPairing.DURATION_TICKS` and `RainbowPairing` reads
  `Pose.RAINBOW.rearSpec.durationTicks`. Not a class-init cycle: `DURATION_TICKS` is a
  `const val` and is inlined at compile time.
- A zero-`durationTicks` spec must short-circuit **before** dividing by `rampTicks`.
  `CHARGE`, `STOMP` and `KICK` all carry `RearSpec.STILL` until their own phases fill
  them in, and `amount()` is called on them by the `[0, 1]` sweep in `PoseSpec`.
