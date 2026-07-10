# Phase 10: Foal

> Part of [Unicorn Attack Animations plan](./unicorn-attack-animations.md)

**User stories**: 105, 106, 107, 108, 109, 110, 111

## What to build

A foal that charges and bucks, and never stomps.

The stomp is a move about mass, and a foal delivering it reads as a puppy jumping on you. A
charging foal, horn lowered, sprinting at a zombie, is exactly right.

The foal has inherited the whole pose state machine from `HornedEntity` since
`pose-state-machine`, and every attack goal since. What this phase does is override the
**move set** and the **constants**, and nothing else. The move set is an overridable property
on the entity — established in `charge-run` — precisely so that adding a move to the adult
does not silently add one to the foal. If this phase finds itself writing an
`is BabyUnicornEntity` check anywhere, the property was built wrong and the fix belongs
upstream, not here.

The foal's rear amplitude is **the kick's, never the stomp's**, so its silhouette can never
be mistaken for the adult's stomp. Its charge damage is nominal — one point, bluster — but
its charge knockback is not: being run down by a foal should be embarrassing rather than
harmless. Its kick damage is one.

Everything visual is authored in `models/gen_baby_unicorn_model.py` and emitted into the
generated `setAngles`. The generated model is not hand-edited. The Blender scene is updated
in parallel for preview, and the Blender action remains the reference while `setAngles` is
what runs.

Note what the foal already has and this phase does not touch. It is angerable in its own
right (`undead-hostility-and-anger`), it alerts adults when hurt because
`callSameTypeForRevenge()` scans `HornedEntity`, and it has no territorial bands of its own —
an adult's inner-radius test fires on a player approaching it (`territory`).

Note also that a foal's move set gives it different dead bands than the adult's: with no
stomp, the front cone is dead everywhere below six blocks. The reposition goal handles it
with the permissions it already has.

## Acceptance criteria

- [ ] The foal's move set is `CHARGE` and `KICK`. It is expressed as an override of the
      attack-profile property.
- [ ] `grep -rn "BabyUnicornEntity" src/main/kotlin/` finds no occurrence inside any attack
      goal, the selector, or the volume geometry.
- [ ] A foal never enters the `STOMP` pose, at any range or bearing.
- [ ] The foal's rear spec amplitude equals the kick's in magnitude and is shallow. It is
      never the stomp's.
- [ ] Foal charge damage is 1. Foal kick damage is 1.
- [ ] Foal charge knockback is not scaled down to nominal along with its damage — a player
      run down by a foal is knocked back.
- [ ] `GENERIC_ATTACK_DAMAGE` is present on the foal's attribute builder.
- [ ] The foal's charge, gallop, skid and buck are authored in
      `models/gen_baby_unicorn_model.py` and the model is regenerated. It is not hand-edited.
- [ ] A foal with a target in the front cone at three blocks repositions rather than
      attacking, because it has no stomp. It does not stand still.
- [ ] Kotest specs cover: the selector returning nothing for a foal at every range and
      bearing where the adult would stomp; foal and adult profiles differing only in move set
      and constants.
- [ ] Gametests cover: a foal charging an undead; a foal bucking something behind it; a foal
      never stomping.
- [ ] Blender preview of the foal's shallow rear rendered to `tmp/` and looked at beside the
      adult's stomp rear, to confirm the two silhouettes cannot be confused.
- [ ] In `runClient`: a foal charges a zombie with its horn lowered. Its rear is visibly
      shallower than an adult's stomp. The horn sparkles stay on its horn through both poses.

## Out of scope for this phase

- Any new attack, for either entity.
- Any change to the adult's constants. If the foal's numbers require touching the adult's,
  the profile abstraction is wrong.
- Breeding, growth, or `isBaby()`. The foal remains its own entity type with no
  `PassiveEntity` in its ancestry.
- Attack animations for the robot and the stick figure. They share nothing with the horned
  entity's pose plumbing.

## Learnings
