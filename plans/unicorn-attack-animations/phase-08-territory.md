# Phase 8: Territory

> Part of [Unicorn Attack Animations plan](./unicorn-attack-animations.md)

**User stories**: 1, 2, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20

## What to build

The disposition that makes the encounter. Two concentric radii around each unicorn divide
the world into three regions: outside both, it ignores you; between them, it warns; inside
the inner one, it attacks and calls the herd.

**Territory is not anger and must not be implemented on top of it.** It is very tempting to
implement "player came too close" by setting the anger timer, because `Angerable` is right
there and it already targets and alerts. Doing so silently gives the unicorn pursuit, anger
decay, and cross-session persistence, so a player who once walked past a herd is hunted
across the map by creatures that were, a moment earlier, ornaments. Territory targets and
alerts; it writes no anger timer; it does not pursue.

Constants, which are part of the contract and not placeholders: warning begins at **10**
blocks, attack at **4**, herd alert reaches **12**, and territorial targeting is forgotten
**40** ticks after the player is outside every nearby unicorn's bands.

**The herd radius is 12 because that is the charge's maximum range.** An alerted unicorn
must have a legal move from where it stands. The equality is necessary and *not sufficient*
— it forecloses paralysis at the top of the charge's range and does nothing about the
bottom. A unicorn alerted at five blocks has no legal attack. That gap is `reposition`'s to
close; do not close it here by widening an attack.

Territory is personal-space defense, not ownership of a plot. The bands are measured from
the unicorn's current body position and travel with it. Targeting is caused by player
**intrusion**, not by a unicorn idly wandering into a player. The goal tracks previous band
state per nearby non-exempt player; crossing inward is intruding. If passive wandering
creates overlap, the unicorn warns and avoids rather than attacking; if the player remains
inside the inner radius for forty ticks while avoidance cannot restore space, the overlap
becomes targeting.

In the warning band the unicorn **holds its ground**, faces the player, and runs the charge's
windup animation as an idle rather than as a prelude — snort, paw, ears back. It does not
continue wandering toward the player while warning.

Inside the inner radius the player becomes a target and the unicorn alerts every horned
entity within the herd radius, who take the same target from wherever they happen to be
standing. **The herd radius is not a third band**: it selects unicorns, not players, and is
not a region around anything the player crosses. This is the whole design — the unicorn you
crowded is on top of you and can only stomp or kick; the one a dozen blocks away has exactly
the distance a charge wants. No branch anywhere mentions territory. The selector is a pure
function of range and bearing and their positions do the rest.

The target check calls an **explicit exemption predicate** even though it initially always
returns false, so taming, ownership, calming items and calming effects can later plug into
it rather than requiring a rewrite.

**The foal has no bands and does not react to approach.** Instead, an adult's inner-radius
test also fires on a player approaching within four blocks of a nearby foal. That is one
extra predicate on the adult's territorial goal, not a goal on the foal.

Warning-band behavior does not interrupt a rainbow and is suppressed while a paired rainbow
is active. Crossing into the inner radius does interrupt it. A unicorn already inside an
attack pose runs that pose to completion regardless, since a charge that evaporates
mid-gallop because its target stepped backward reads as a bug.

## Acceptance criteria

- [ ] Warning radius 10, attack radius 4, herd alert radius 12, lapse 40 ticks — all named
      constants in the central gameplay contract, referenced by name from the tests.
- [ ] An invariant test asserts the herd alert radius does not exceed the charge's maximum
      range.
- [ ] Territorial targeting writes **no** anger timer. `grep` shows the territorial goal
      touching no `Angerable` state.
- [ ] A territorially targeting unicorn never closes distance on the player.
- [ ] Territorial targeting is dropped 40 ticks after the player is outside every nearby
      unicorn's bands — unless an attack pose is in progress, which completes first.
- [ ] The goal tracks previous band state per nearby non-exempt player. Crossing inward
      triggers; a unicorn wandering into a stationary player warns and avoids instead.
- [ ] A player who remains inside the inner radius for 40 ticks while the unicorn cannot
      restore space through avoidance becomes a territorial target.
- [ ] A player who crosses into the inner radius by their own intrusion becomes a target
      immediately, without first spending time in the warning band.
- [ ] In the warning band the unicorn holds position, faces the player, and runs the charge's
      windup animation as an idle. It does not wander toward the player.
- [ ] Crossing the inner radius alerts every horned entity within 12 blocks, which take the
      same target.
- [ ] In multiplayer each unicorn targets the closest non-exempt player inside its own inner
      radius; alerted herd members inherit the triggering player unless they personally have
      a closer inner-radius trespasser.
- [ ] An explicit exemption predicate is called by the territorial target check. It currently
      always returns false and has a comment saying what will plug into it.
- [ ] `BabyUnicornEntity` has no territorial goal. An adult's inner-radius test also fires on
      a player within four blocks of a nearby foal.
- [ ] Territorial warning may occur across a visible barrier; territorial attack requires a
      reachable player. Targets are not acquired through solid walls.
- [ ] Spectator players are ignored.
- [ ] Warning does not interrupt a rainbow and is suppressed while one is active. Crossing
      the inner radius does interrupt it, via the interrupted teardown path.
- [ ] Kotest specs cover: band classification at and either side of 4 and 10 blocks; the
      inward-crossing rule against a stationary player; lapse timing; herd-radius selection.
- [ ] Gametests cover: a crowded unicorn alerting the herd; alerted members taking the same
      target; targeting lapsing after 40 ticks; territorial targeting leaving anger state
      untouched.
- [ ] In `runClient`: walking past a herd at 15 blocks is ignored. At 8 blocks the nearest
      unicorn turns, snorts and paws with a real window to leave. At 3 blocks it stomps and
      horns converge from across the clearing. Backing off makes them forget you.

## Out of scope for this phase

- The dead band between 4 and 6 blocks in front, and 3 and 6 behind (see `reposition`). An
  alerted herd member stranded there may stand paralysed until that phase lands. Say so in
  the commit message.
- Taming, ownership, riding, calming items and calming effects. Only the predicate they will
  plug into is built.
- Anger, which already exists and keeps its own rules. Territory neither reads nor writes it.
- Persistent herd ids. Herd membership is radius-based at the moment of alert.

## Learnings
