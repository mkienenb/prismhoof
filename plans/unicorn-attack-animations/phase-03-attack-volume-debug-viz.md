# Phase 3: Attack volume debug viz

> Part of [Unicorn Attack Animations plan](./unicorn-attack-animations.md)

**User stories**: 113, 114

## What to build

One helper that locates a body part in world space, and a wireframe that draws the box
around it.

`hornTip()` already does this trigonometry: interpolate position, swing the head pivot with
`bodyYaw`, aim the horn with `headYaw` and pitch plus `poseNod`, rotate the whole thing
about the hip by `tiltRadians`, then subtract `tiltSink`. Generalize that into a shared
helper that takes an offset expressed relative to a pivot and returns a world position, and
re-express `hornTip()` in terms of it. The forehoof and hind-hoof volumes in `stomp` and
`kick` will use the same helper, so there is exactly one way to find a body part in world
space.

Then a debug overlay, gated behind the repo's existing development/debug convention, that
draws the charge's horn box. **It must call the same geometry helper the real damage will
call.** No duplicated debug-only math — the whole value of the overlay is that a visible
mismatch is a bug in the attack rather than in the overlay.

Nothing takes damage in this phase. This is the phase where you watch a box travel down the
horn through a full charge and satisfy yourself that it is where the horn is.

## Acceptance criteria

- [x] A shared helper locates a body part in world space from a pivot, an offset, the body
      yaw, the pose's tilt, and the pose's sink, and interpolates by `tickDelta`.
- [x] `hornTip()` is re-expressed in terms of that helper and its output is unchanged —
      the horn sparkles do not move by a pixel.
- [x] The charge's horn box is derived from `hornTip()` and inflated by a small named
      forgiveness margin. The margin widens the box; it does not lengthen any window.
- [x] The box's width satisfies the anti-tunneling invariant: never narrower than the
      charge's per-tick advance (0.45 blocks) minus the narrowest target's width. A source
      comment states the invariant and says to sweep `hornTip(t-1)` to `hornTip(t)` if the
      margin is ever lost.
- [x] A debug overlay draws the horn box, gated behind the existing debug convention, and
      introduces no new item, command, or tester UI.
- [x] The overlay calls the shared geometry helper. `grep` finds no second copy of the
      pivot-and-tilt math.
- [x] Kotest specs cover volume placement from the shared helper at representative body
      yaws, pitches and tilt amounts, including a full rear.
- [x] A gametest asserts the drawn box and the box the charge will test against are the same
      box.
- [ ] In `runClient`: the drawn box sits on the horn tip through windup, through the whole
      gallop, and through the skid. It does not detach when the head drops.
      <!-- NOTE: the overlay is gated behind `HornBoxDebugRenderer.FORCED_FOR_TESTING_DO_NOT_COMMIT`
      (committed `false`); flip it to `true` in runClient to observe, then revert before committing. -->

## Out of scope for this phase

- Damage, hit sets, and knockback (see `charge-impact`).
- The forehoof and hind-hoof volumes (see `stomp`, `kick`) — only the helper they will use
  is built here.
- Any player-facing visualization. This is a developer aid.

## Learnings

- The runtime debug overlay (`HornBoxDebugRenderer`) was **removed after Phase 4
  (`charge-impact`) in-client validation** as no longer needed. It served its purpose —
  the horn box was watched travelling down the horn through a full charge and confirmed to
  sit on the tip. The acceptance criteria above stay checked because the overlay was
  genuinely built and used. What remains is the shared `hornTip()` / pivot-and-tilt helper
  the overlay exercised, which is still the single source of the damage volume for the real
  charge attack (`chargeHornBox`). The renderer-agreement gametest that pinned "drawn box ==
  damage box" was removed with the overlay; `HornBoxSpec` (Kotest) continues to cover the
  box geometry.
