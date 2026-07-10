# Phase 6: Kick

> Part of [Unicorn Attack Animations plan](./unicorn-attack-animations.md)

**User stories**: 88, 89, 90, 91, 92, 93, 94, 95, 96, 97, 100

## What to build

The move for an enemy behind. The unicorn does not turn around: it rocks forward onto its
forehand and fires both hind legs backward.

The forward rock is expressed as a **negative rear amplitude** on the pose, not as a second
independent tilt source. That is what keeps `hornTip()` and the renderer's matrix reading
one angle. It is also why `rearAmount()` returns an unsigned curve and the spec carries the
sign: had the curve been signed, the kick's negative rear would have *amplified* the swim
lean instead of yielding to it, and would have lifted the model off the ground through
`tiltSink`. That defect is invisible until a unicorn kicks while swimming.

Timing is eight ticks of rock-forward windup, damage on tick twelve, ten ticks of recovery
— a twenty-two-tick pose. One authored strike tick, so no hit set, under the same rule the
stomp follows.

Damage lands into a box behind the hind hooves, located by the shared helper. Knockback is
backward and upward — an authored physical impulse, reduced by knockback resistance, tuned
independently from final damage.

The kick is legal in the rear cone at three blocks or less. This phase also lands the slow
body turn that makes the kick reachable: a clamped turn rate, using the same
degrees-per-tick stepping idiom `RainbowPoseGoal` already uses, so a player who commits to
circling can reach the flank and then the rear.

The kick's precondition is naturally satisfied during charge recovery — the unicorn is
standing with its enemy behind it and its heading locked for fifteen ticks. **Write no rule
for this.** The kick is simply the move that is legal when a charge ends. If you find
yourself adding a special case that chains a kick onto a charge, the geometry is wrong
somewhere else.

A kick may make a small hindquarter alignment correction during windup without turning
around. The anatomy moves; the damage box is never retargeted independently.

## Acceptance criteria

- [ ] `KICK`'s rear spec carries a **negative** `radians`. There is no second tilt source
      anywhere in the entity.
- [ ] `rearAmount()` returns a value in `[0, 1]` during a kick. `poseNod()`'s `rear <= 0`
      guard and `swimAmount()`'s `1 - rearAmount` factor both behave.
- [ ] A unicorn kicking while swimming does not lift off the ground and its swim lean is not
      amplified. This is checked, not assumed.
- [ ] Kick phases are 8 / (strike at 12) / 10, a 22-tick pose, expressed as tick offsets.
- [ ] Both hind legs fire backward together. It reads as a buck.
- [ ] The hind-hoof volume is located by the shared pivot-and-tilt helper. Nothing in front
      of the unicorn is damaged by a kick.
- [ ] The volume is live on exactly one tick and there is no hit set.
- [ ] Everything living and non-exempt inside the volume is damaged. Adult kick damage is 4.
- [ ] Knockback is backward and upward, reduced by knockback resistance, and tuned
      independently of final damage.
- [ ] Kick is legal only in the rear cone at three blocks or less. Its cooldown is 30 ticks
      and starts when the pose starts. It requires the unicorn to be on ground.
- [ ] Body turn rate is clamped using the same degrees-per-tick stepping idiom
      `RainbowPoseGoal` uses. `grep` finds one such idiom, not two.
- [ ] **No source anywhere chains a kick onto a charge.** The kick becomes the charge's
      finisher because the selector says so and for no other reason.
- [ ] The debug overlay draws the hind-hoof box from the shared helper.
- [ ] Kotest specs cover: the kick's rear curve staying in `[0, 1]` despite the negative
      amplitude; strike-tick activation at exactly tick 12; hind-hoof volume placement; that
      the selector returns `KICK` for a target at 2 blocks and 175° bearing and nothing for
      one at 2 blocks and 90°.
- [ ] A gametest confirms a unicorn in charge recovery kicks an entity standing behind it,
      with no charge-specific code involved.
- [ ] Blender preview of the forward rock and hind-leg extension rendered to `tmp/` and
      looked at.
- [ ] In `runClient`: circling a unicorn to its rear gets you kicked. Standing behind one
      that just charged past you gets you kicked. The horn sparkles stay on the horn through
      the forward rock.

## Out of scope for this phase

- The foal's kick constants (see `foal`), though the foal's rear amplitude will be this
  pose's rather than the stomp's.
- Any hit set for the kick. One authored strike tick means one is not needed.
- The reposition goal's escape from the 3-to-6-block rear dead band (see `reposition`).

## Learnings
