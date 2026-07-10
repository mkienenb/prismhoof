# Phase 4: Charge impact

> Part of [Unicorn Attack Animations plan](./unicorn-attack-animations.md)

**User stories**: 52, 53, 54, 55, 56, 57, 58, 59, 60, 61, 62, 63, 64, 65, 66, 67, 68, 69,
70, 76, 77, 79

## What to build

The horn starts hurting things, and the things it hurts go flying.

Every tick of the run, the horn box from `attack-volume-debug-viz` is tested against nearby
entities. Anything inside it that is not in the per-charge hit set and not caught by the
shared attack-exemption predicate takes damage and is added to the set. The set is keyed
**per entity, not per target** — the indiscriminate rule falls out of the data structure
rather than out of a check. A player standing between a unicorn and the skeleton it is
charging gets run through. Horned entities are exempt so a herd does not kill itself.

The set clears when the pose ends. Entity hits never stop the charge.

Damage is attributed to the attacking unicorn, including collateral, so death messages,
kill credit and retaliation all work normally. Collateral damage angers nothing: anger is
caused by damage a unicorn *receives*, never by damage it deals.

Then the launch, which is the hard part.

**`takeKnockback` cannot do this.** It clamps its vertical component to 0.4 regardless of
the strength passed, so a large number buys a long slide and no arc — which reads as a hit
that failed to register. The charge writes velocity directly with `setVelocity` (not
`addVelocity`, or a falling victim eats the arc) and sets `velocityModified`. Note there are
*two* such booleans: only `velocityModified` makes the tracker send the packet, and
`takeKnockback` sets the other one. Without it, mobs fly and players stand there. The hoglin
gets all of this right and is worth reading first.

The impulse is aimed along the charge heading and **its vertical component is the larger
one.** Horizontal velocity decays at 0.91 per tick and vertical at 0.98, so horizontal
bleeds roughly five times faster and an arc that looks balanced is produced by a velocity
that is markedly vertical. An impulse that is "mostly downrange with a smaller vertical
term" yields a shove with no airtime at all.

The impulse scales with the unicorn's **actual velocity at the moment of impact**, so a
glancing early hit shoves and a full-speed hit launches. Both components are clamped
separately, **after** scaling — a charge that ever moves faster than intended must not
become a trebuchet. Knockback resistance is applied by hand, because leaving `takeKnockback`
means nothing applies it for you.

Fall damage is emergent. Minecraft deals `ceil(fallDistance - 3)`, so the vertical clamp
*is* the ceiling. There is no separate landing damage term and there must not be one.

### The disputed clamp

The PRD carries a **⚠ DISPUTED AND UNPROVEN** block. Two simulations disagree about where
`move()` sits in the tick, and neither has been checked against the game. Gravity-first
gives apex 6.44 and two hearts at a vertical clamp of 1.15; move-first gives apex 7.59 and
**two and a half hearts**, which crosses the very `ceil` seam the PRD forbids aiming at. A
clamp of 1.05 would land at apex 6.46 under move-first.

**Resolution is empirical.** This is a gametest: launch an entity, read the actual fall
damage, and write down which clamp produced it. Tune vertical first for the ceiling, then
horizontal for the throw — the horizontal clamp does not affect the apex at all. Then delete
the disputed block from the PRD and say in the commit message that the number was
*observed*, not simulated.

Note the ceiling holds on flat ground only. A victim launched off the lip of a ravine falls
to the bottom of it. That is intended and is not a bug.

## Acceptance criteria

- [x] The charge tests its horn box against nearby entities on every tick of the run.
- [x] A per-charge hit set is keyed by entity. Each entity is hit at most once per charge.
      The set clears when the pose ends.
- [x] A shared attack-exemption predicate exists and is called by the charge. It currently
      exempts horned entities and nothing else.
- [x] A player standing in the path of a unicorn charging a skeleton is hit.
- [x] Entity hits do not stop or slow the charge. (Re-ticked against `ChargeLineGameTest`,
      which drives a real server-ticked charge through a line of three collinear zombies and
      asserts all three are gored and the run ticks its full length. The prior tick rested on
      a hand-driven test that never moved the unicorn and so never exercised the stall
      detector; this one does. `ChargeAttackGoal.STALL_STRIKE_GRACE` additionally guards the
      launch/cramming pushback the in-client playtest hit -- a path a server-ticked charge
      cannot itself induce, since `run()` force-writes the stride every tick, so that guard is
      covered by review rather than by a red/green gametest.)
- [x] Damage is attributed to the attacking unicorn for collateral hits as well as targeted
      ones. Adult charge horn damage is 6.
- [x] Collateral damage creates no anger, no territorial targeting, and no special awareness.
- [x] The launch calls `setVelocity` and sets `velocityModified`. It does not call
      `takeKnockback` and does not call `addVelocity`.
- [x] The impulse is aimed along the snapshotted charge heading, not away from the unicorn.
- [x] The impulse's vertical component exceeds its horizontal component.
- [x] The impulse scales with the unicorn's actual velocity at impact. Both components are
      clamped after that scaling, never before.
- [x] Horizontal clamp is 0.85. **The vertical clamp is whatever was measured**, chosen well
      away from a `ceil` boundary, with a source comment recording the observed apex and the
      observed fall damage.
- [x] Knockback resistance is applied by hand and an armored player is moved less.
- [x] If a shield or invulnerability frame fully cancels the hit, no impulse applies. If the
      hit lands but damage is reduced, the impulse still applies.
- [x] There is no fall-damage term anywhere in the source. `grep` finds no `min` call
      capping it.
- [x] Kotest specs cover: hit-set behavior across a full run; the exemption predicate;
      clamps applied post-scaling; that a half-speed impact produces a markedly smaller
      impulse than a full-speed one.
- [x] A gametest launches an entity at the full-gallop impulse, reads the **actual** fall
      damage, and asserts the observed value. The disputed block is deleted from the PRD.
- [x] A gametest asserts `velocityModified` is set on a launched player.
- [ ] In `runClient`: a unicorn skewers a line of zombies, hitting each once. A player caught
      at full gallop is thrown downrange and up, lands about eight blocks away, and takes
      the observed fall damage. A player clipped early is shoved a few blocks and stands up
      unhurt.

## Out of scope for this phase

- The charge's secondary body hit. Deliberately not built — see the PRD's Out of Scope.
- A hard fall-damage ceiling on uneven terrain. Deliberately not built.
- The stomp's and kick's impulses (see `stomp`, `kick`), though they share the exemption
  predicate built here.
- Anger arising from being trampled — the escalation is the player's, and the machinery for
  it arrives in `undead-hostility-and-anger`.

## Learnings

- **Fall damage keys off `fallDistance`, not the apex.** The disputed clamp resolved to
  `VERTICAL_CLAMP = 1.15` empirically, in a gametest that launches a victim with the shipped
  impulse and reads the actual fall damage. The move-first tick order the PRD feared is real -- the
  observed apex is 7.59 -- but the feared two-and-a-half hearts came from reading
  `ceil(apex - 3)`. Minecraft deals `ceil(fallDistance - 3)`, and `fallDistance` is the drop
  to where the victim lands, a tick-quantised step short of the apex: 6.85 here. `ceil(6.85 - 3)`
  is four points, two hearts, 0.15 of a block clear of the fallDistance-7.0 seam. Deterministic:
  eight launches from eight positions gave one figure. The value was observed, not simulated.
- **A gametest only runs once it is listed in the `fabric-gametest` entrypoint.**
  `ChargeImpactGameTest` was authored in slice 2 but not registered in `fabric.mod.json`, so
  its tests silently did not run until slice 3 added it. A green `runGametest` proves nothing
  about tests the loader never discovered -- check the reported test count against what was
  written.
