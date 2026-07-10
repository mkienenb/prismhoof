# Phase 9: Reposition

> Part of [Unicorn Attack Animations plan](./unicorn-attack-animations.md)

**User stories**: 102, 103

## What to build

The goal that stops a unicorn standing still when it has a target and no legal attack.

The selector's legal ranges are 0–4 in front for the stomp, 6–12 in front for the charge,
and 0–3 behind for the kick. So there are two dead bands: **four to six blocks in the front
cone, and three to six in the rear.** They are honest geometry and they are not to be closed
by widening the attacks — a stomp legal out to six blocks is a forehoof landing three blocks
from anything it hits, and a charge legal from four has no room to reach speed, collapsing
the impact-speed scaling the whole launch rests on. The gap wants an escape, not an erasure.

A skeleton of this goal exists from `charge-run`. This phase gives it the permission split
that is the entire observable difference between the two dispositions.

**Both dispositions have the goal.** A territorially targeting unicorn may turn in place,
take short steps to bring the trespasser into a legal cone, and **back away to open a charge
lane** — but it may not close distance. An angry or undead-hunting unicorn may do all of
that, and pursue, and strafe.

**Retreat is a territorial permission and it is not pursuit.** It is what rescues an alerted
herd member stranded in the four-to-six-block dead band, and it cannot smuggle in the thing
territory exists to forbid, because it moves the unicorn *away* from the trespasser. Note
that for a territorial unicorn, backing away is the *only* one of the three moves that can
escape a range gap — turning and stepping change bearing, not distance.

Territory therefore never crosses the field and anger does, and the difference lives in the
goal's permissions rather than in its presence.

There is a second, less obvious channel through which territory could learn to pursue: the
charge moves the unicorn a long way downrange, so an unbounded charge is a pursuit vector
wearing an attack's clothes. That is why the charge has a maximum range at all, and why the
herd radius equals it. **If a future change raises one, it must raise the other.**

## Acceptance criteria

- [ ] One reposition goal, at lower priority than the attack goals, used by both
      dispositions.
- [ ] Its permissions are data, not a branch on disposition inside the movement code:
      territory may turn, step, and back away; anger and undead hostility may additionally
      pursue and strafe.
- [ ] A territorially targeting unicorn never reduces its distance to the trespasser under
      this goal.
- [ ] An alerted herd member standing five blocks in front of a trespasser backs away until
      the charge is legal, then charges. It does not stand still and it does not step forward.
- [ ] A unicorn with a target in the rear cone at five blocks turns, steps, or backs away. It
      never fires an attack from the wrong anatomy.
- [ ] A unicorn with a flank target repositions rather than attacking.
- [ ] A territorial unicorn too far away to charge holds its ground rather than walking
      toward the player.
- [ ] No attack's legal range is widened by this phase. The selector's ranges are byte-for-
      byte what `kick` left them.
- [ ] A source comment near the charge's maximum range and the herd radius states that the
      two must be raised together, and why.
- [ ] Kotest specs cover: that every point in the front and rear cones out to the herd radius
      admits either a legal attack or a permitted reposition move, for both permission sets;
      that the territorial permission set contains no move which decreases range.
- [ ] Gametests cover: a territorial unicorn stranded at five blocks backing away and then
      charging; a territorial unicorn at fifteen blocks holding its ground; an angry unicorn
      at fifteen blocks pursuing.
- [ ] In `runClient`: no unicorn with a target is ever observed standing still and turning in
      place indefinitely, at any range inside twelve blocks, under either disposition.

## Out of scope for this phase

- Any change to the selector's legal ranges or cones.
- Any change to the charge's maximum range or the herd radius.
- The foal's move set, which leaves it with a different set of dead bands (see `foal`).

## Learnings
