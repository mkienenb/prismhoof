# Phase 5: Stomp

> Part of [Unicorn Attack Animations plan](./unicorn-attack-animations.md)

**User stories**: 80, 81, 82, 83, 84, 85, 86, 87, 99

## What to build

The move for an enemy that is close and in front. A steep rear — materially steeper than
the rainbow's dignified forty degrees — a hang at the top, a fast descent, and both
forehooves driven into the ground together.

The stomp is added to the adult's move set and to the selector's legal ranges: front cone,
four blocks or less. It is the first pose to exercise the per-pose rear specification for
real, and that is the point of the phase. Its rear takes **its own amplitude, its own hip
sink, and its own hock treatment.** It does not push a steeper angle through the rainbow's
hock derivation.

That derivation is `acos(1 - sink / leg)`, and cosine is flat near zero, so every pixel of
hip sink costs several degrees at the hock. Three pixels of sink produced −76° and read as a
dog sitting down; one and a half gives −53°. The existing source carries this warning. Heed
it before choosing the stomp's angle.

Timing is twelve ticks to rear up, eight ticks of hold, damage on tick twenty-four, ten
ticks of recovery — a thirty-four-tick pose. The strike is live on **exactly one authored
tick**, so no hit set is needed. If the stomp ever gains a second damaging tick it must
adopt the charge's per-pose hit-set pattern before shipping.

Damage lands into a box in front of and beneath the forehooves, located by the shared
pivot-and-tilt helper from `attack-volume-debug-viz` — rotate about the hip, then apply the
sink. Everything in the box is stomped, subject to the shared exemption predicate. Not only
the target. Impact sound and particles at the hooves.

The stomp may keep turning its chest toward a front-cone target under the normal turn-rate
clamp until the forehooves descend. The anatomy moves; the damage box is never retargeted
independently. Damage lands only in the final forehoof volume on the authored strike tick.

If the attack ever feels unfair, **inflate the volume rather than lengthening the window.**
A longer window detaches the damage from the frame that caused it; a bigger box just feels
generous.

## Acceptance criteria

- [ ] `STOMP` has its own rear spec: its own signed amplitude, its own ramp, its own easing,
      and its own hip sink. Changing it does not disturb the rainbow's tuned forty degrees.
- [ ] The generated `setAngles` derives the stomp's hock fold from the stomp's own sink, by
      its own treatment, not by pushing a steeper angle through the rainbow's derivation.
      Both generators updated; both models regenerated; neither hand-edited.
- [ ] `rearAmount()` still returns a value in `[0, 1]` during a stomp, so `swimAmount`'s
      `1 - rearAmount` factor never goes negative.
- [ ] Stomp phases are 12 / 8 / (strike at 24) / 10, a 34-tick pose, expressed as tick
      offsets into the pose.
- [ ] Both forehooves come down together. It reads as a stomp, not a paw.
- [ ] The forehoof hit volume is located by the same shared pivot-and-tilt helper that
      locates the horn tip. `grep` finds no second copy of that math.
- [ ] The volume is live on exactly one tick. There is no hit set, and a source comment says
      what to do if a second damaging tick is ever added.
- [ ] Everything living and non-exempt inside the volume is damaged, not only the target.
      Adult stomp damage is 5.
- [ ] Backing away out of the volume before the strike tick is a complete defense.
- [ ] Stomp is legal only in the front cone at four blocks or less. Its cooldown is 35 ticks
      and starts when the pose starts. It requires the unicorn to be on ground.
- [ ] An impact sound plays and particles spawn at the hooves on the strike tick.
- [ ] The debug overlay draws the forehoof box from the shared helper.
- [ ] Kotest specs cover: the stomp's rear curve staying in `[0, 1]`; strike-tick activation
      at exactly tick 24; forehoof volume placement at the strike frame.
- [ ] A gametest confirms an entity inside the volume on tick 24 is damaged once, and an
      entity that leaves before tick 24 is not.
- [ ] Blender preview of the stomp rear and hock fold rendered to `tmp/` and looked at.
- [ ] In `runClient`: a unicorn rears steeply, hangs, and drives both forehooves down. The
      hock does not read as a dog sitting down. The horn sparkles stay on the horn through
      the steep rear.

## Out of scope for this phase

- The kick (see `kick`), including the negative rear amplitude it needs.
- The foal, which never stomps (see `foal`). The move set makes this an override, not a
  type check.
- Any hit set for the stomp. One authored strike tick means one is not needed.

## Learnings
