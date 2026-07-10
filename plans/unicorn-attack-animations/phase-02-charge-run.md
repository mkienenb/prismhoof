# Phase 2: Charge run

> Part of [Unicorn Attack Animations plan](./unicorn-attack-animations.md)

**User stories**: 30, 31, 41, 42, 43, 44, 45, 46, 47, 48, 49, 50, 51, 71, 72, 73, 74, 75,
78, 98, 101, 102, 103, 104

## What to build

A unicorn that charges you, misses, and skids. No damage yet — the horn passes through you
and nothing happens. Everything about the movement, the tell, the gait and the recovery is
built and looked at first.

The development flag lands here, because without it there is no way to make a unicorn
target anything. It is a constant on the entity marked `FORCED_FOR_TESTING_DO_NOT_COMMIT`
that forces players into active hostile targeting. It writes no anger state and exercises
no territorial lapse semantics; it exists to put a target in front of the attack goals.

The attack selector lands here too, as a pure function of range and relative bearing and
nothing else. It never consults why the unicorn has a target. It returns the legal attack
or nothing, and in this phase only the charge is in the move set.

The move set itself is an overridable attack-profile property on the entity, not a runtime
check on entity type. The foal will override it in `foal`.

The charge goal claims MOVE and LOOK the way `RainbowPoseGoal` does. Twenty ticks of
windup, holding roughly still: head dropped, one foreleg pawing, a snort or stamp sound,
and the horn sparkling more densely. The unicorn is not rooted during windup — it may turn
toward the target under the normal turn-rate clamp and step at up to walking speed to keep
a viable charge lane. On the last windup tick the heading is snapshotted and charge
legality is revalidated; if revalidation fails the unicorn drops into the ten-tick global
lockout and reselects.

Then thirty ticks of run. **Velocity is driven directly** along the snapshotted heading at
0.45 blocks per tick — an absolute named constant, never a multiple of an attribute. Not
pathfinding: the heading must be genuinely locked and the overshoot guaranteed rather than
smoothed away by a navigator slowing on arrival. The run ends early on solid frontal
collision, on major horizontal speed loss, or on entering swimming or deep water. Shallow
water and brush do not stop it.

Then fifteen ticks of recovery, in which the unicorn cannot turn and cannot start another
attack, with a skid pose: forelegs braced, barrel pitched back.

The generated `setAngles` crossfades the trot into a two-beat rocking-horse gallop, scaled
by the charge's own phase rather than by `limbDistance` — during a charge the speed is a
chosen constant, not something to read off the legs. Leg pairs swing front-together and
back-together. The barrel pitches. The head drops so the horn runs level at about chest
height, and `poseNod` carries that drop so `hornTip()` agrees with the drawn horn.

The fourth goal, at lower priority, repositions when nothing is legal — a unicorn with a
target and no legal attack turns, steps, or backs away rather than standing still. Its full
permission split by disposition arrives in `reposition`; here it only needs to exist and to
stop the unicorn freezing in the 4-to-6-block dead band.

## Acceptance criteria

- [x] The dev flag constant carries the exact token `FORCED_FOR_TESTING_DO_NOT_COMMIT`, and
      `grep -rn "FORCED" src/main/kotlin/` finds it.
- [x] The selector is a pure function taking range and relative bearing and returning a
      legal attack or none. It takes no entity, no target, and no disposition.
- [x] Front cone is within 60° of facing; rear cone within 60° of reverse facing; flank
      otherwise. Charge is legal only in the front cone between 6 and 12 blocks inclusive.
- [x] The move set is an overridable property on the entity. No `is UnicornEntity` or
      `entityType ==` check anywhere in the attack code.
- [x] Charge phases are 20 / 30 / 15 ticks, expressed as tick offsets into the pose, so the
      strike frame and the animation frame are the same number in the same place.
- [x] The charge speed is a named constant of 0.45 blocks/tick, with a source comment
      stating that it is absolute and not a ratio to `GENERIC_MOVEMENT_SPEED`, and why.
- [x] The run drives velocity directly. The navigation is stopped for its duration.
- [x] Heading is snapshotted on the final windup tick and never revised. A target that
      steps aside is charged past, not tracked.
- [x] The run ends early on frontal collision, major horizontal speed loss, or entering
      swimming/deep water — and every early end runs the same cleanup as a normal end.
- [x] Charge cooldown is 80 ticks and starts when the pose starts. The global attack
      lockout is 10 ticks and starts when the pose ends.
- [x] The charge requires the unicorn to be on ground when it starts.
- [x] `setAngles` in both generators crossfades trot into a two-beat gallop scaled by charge
      phase, with front legs paired and hind legs paired, plus a barrel pitch and a skid
      pose in recovery. Both models regenerated. Neither model hand-edited.
- [x] `GENERIC_ATTACK_DAMAGE` is added to both attribute builders. Nothing else is added —
      `createLivingAttributes()` already registers knockback and knockback resistance, and
      `createMobAttributes()` already registers follow range.
- [x] Kotest specs cover: selector bearings and ranges at and either side of every boundary
      (60°, 4, 6, 12 blocks); charge phase timing; that the run's 13.5-block reach strictly
      exceeds the 12-block maximum charge range.
- [x] A gametest confirms the charge goal starts, snapshots a heading, and displaces the
      unicorn along it.
- [x] In `runClient`, with the dev flag on: a unicorn plants, drops its head, paws for a
      full second with an audible cue and denser horn sparkles, gallops past a player who
      steps aside, skids, and cannot turn for about fifteen ticks. Say in the commit
      message that this was observed, not that it compiled.
- [x] The horn sparkles remain attached to the horn through windup, run and skid.
- [x] A unicorn that charges into a wall stops rather than grinding along it.

## Final steps: the impact recovery is a head shake, not a skid

Added after the run was watched in `runClient`. A skid is the recovery of a charge that
*ran out*, and it reads correctly then — braced forelegs, weight back, sliding to a halt.
A charge that ends by hitting a wall plays the same skid, and it reads wrong: nothing was
slid, the unicorn simply stopped, and the pose says otherwise.

So the recovery gets a second animation, chosen by **how the run ended**:

- The run ends on frontal collision (`horizontalCollision`) → **woozy**: the unicorn shakes
  its head off the impact.
- The run ends any other way — full length, stall, deep water → **skid**, unchanged.

This is animation only. Same 15-tick window, same envelope, same velocity kill, same
lockout, same cooldown. Nothing about which attacks are legal, when, or for how much
changes; the physics of an early end were already correct.

- [x] The run's end reason is recorded, not just the fact of it. `runEnds()` returns which
      of the three ends fired rather than a bare boolean, and only frontal collision sets
      the flag. A stall — a fence corner, a mob that would not push — is not an impact.
- [x] The flag is tracked data on `HornedEntity`, beside `pose` and `poseTicks`, because the
      client draws the recovery and the server decides it. It is cleared when a charge
      starts, never read outside `Pose.CHARGE`.
- [x] `Charge.lollYaw(elapsed)` / `Charge.lollPitch(elapsed)` are a damped oscillation over
      the recovery window (the recovery pose is the head-loll plus an orbiting daze star
      ring): zero before `RECOVERY_BEGINS`, zero at `RECOVERY_BEGINS` itself (the head starts
      centred), zero from `DURATION_TICKS` on. Bounded in [-1, 1] and monotonically decaying
      in amplitude. No Minecraft imports — `Charge` stays a pure clock, unit-tested directly.
- [x] **The shake is a head *yaw*, and it goes through `poseNod`'s sibling rather than
      straight into `setAngles`.** `hornTip` reconstructs the horn from `headYaw` and
      `pitch`; a yaw the model adds and `hornTip` does not know about detaches the sparkles
      from the horn, and in `charge-impact` it would put the hit volume somewhere the horn
      is not. Both call sites read one function.
- [x] **No head roll.** `hornTip` does not model roll, and the charge block already zeroes
      it for that reason. A loll about the muzzle's own axis would move the tip and `hornTip`
      would not follow.
- [x] The body recoils and sags rather than pitching back; the forelegs buckle rather than
      bracing; the tail drops rather than streaming. Both generators. Neither model
      hand-edited.
- [x] Kotest specs cover `lollYaw`/`lollPitch`: their window, their zero at both ends, their
      bound, and that their amplitude decays.
- [x] A gametest charges a unicorn into a wall and confirms the run ends, the flag is set,
      and the pose still runs its full 84 ticks and clears.
- [x] A gametest confirms a run that ends *without* hitting anything leaves the flag clear.
- [x] In `runClient`: a unicorn that charges into a wall shakes its head off it, and one
      that charges past a target still skids. Say in the commit message which was observed.

## Out of scope for this phase

- Any damage, hit volume, hit set, or knockback (see `charge-impact`).
- Drawing the hit volume (see `attack-volume-debug-viz`).
- The stomp and the kick (see `stomp`, `kick`) — the move set contains only the charge.
- The reposition goal's disposition-dependent permissions (see `reposition`); it exists
  here with a single behavior.
- Territory, anger, and undead hostility. The dev flag is the only source of a target.
- The foal's move set and constants (see `foal`).

## Learnings
