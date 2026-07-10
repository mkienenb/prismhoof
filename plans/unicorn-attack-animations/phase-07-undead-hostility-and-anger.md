# Phase 7: Undead hostility and anger

> Part of [Unicorn Attack Animations plan](./unicorn-attack-animations.md)

**User stories**: 3, 4, 5, 6, 7, 8, 21, 22, 23, 24, 25, 26, 27, 28, 29

## What to build

The first real disposition. Until now the only source of a target has been the dev flag.

**Undead hostility** is a standard active-target goal. Its predicate is a named
unicorn-owned function that delegates to `EntityTypeTags.UNDEAD`. **There is no
`EntityGroup` in 1.21.1 and no `LivingEntity.getGroup()`** — both absences confirmed by
disassembling the Yarn-named jar. The tag is the replacement.

The tag is taken **as-is, with no carve-outs.** It contains zombified piglins, zoglins,
zombie horses and skeleton horses, and unicorns hunt every one. An exclusion list is a
whitelist wearing a tag's clothes. It excludes creepers, which is what story 5 wants.

It also contains **phantoms**, which fly and which a ground mob with a horizontal attack
cone can never reach. The intended behavior is the unmodified one: acquire, fail to make
approach progress, drop after roughly a hundred ticks, see it again, reacquire. The one
visible symptom is that a herd under a phantom-infested sky stands rigid all night with its
heads tracking something overhead. **That looks like a freeze and is not one. Do not exclude
phantoms to fix it** — pull that thread and the tag unravels back into the whitelist it was
chosen to replace.

An undead-hunting unicorn crosses the field. Crossing a field is what a charge is for, so
the attacks sort themselves by disposition without anyone deciding that they should.

**Anger** makes the unicorn `Angerable`. A `RevengeGoal` gives pigmen-style group anger.
Decay, target persistence and forgiveness of departed players come from the interface's own
machinery and are not reimplemented — but **`Angerable` is not self-starting.** Call
`tickAngerLogic` from `mobTick()` and wire `readAngerFromNbt` / `writeAngerToNbt` into the
entity's NBT methods. Omit them and anger never decays and never persists, and nothing about
the code looks wrong.

**`RevengeGoal` alerts the mob's concrete class**, and no parameter changes that:
`callSameTypeForRevenge()` scans `this.mob.getClass()`. A hurt foal would alert only foals.
Override `callSameTypeForRevenge()` on `HornedEntity` to scan `HornedEntity::class.java`,
inheriting vanilla's follow-range and spectator filtering. **Do not reach for
`setGroupRevenge`** — its `Class<?>...` parameter is the list of classes *excluded* from the
alert, so passing `HornedEntity` there exempts the entire herd and produces group anger that
appears simply not to work. The constructor's varargs are the same exclusion list. The
piglin reference is accurate about the behavior and points at the wrong mechanism.

Target priority is established here: **anger first, territorial targeting second, undead
hostility third.** Territory does not exist yet, so this phase wires the first and third and
leaves the slot.

A unicorn already inside an attack pose completes that pose against its committed geometry
before switching targets, and priority is re-evaluated immediately after the pose ends.
Attacks are non-interruptible once they begin.

**A rainbow is different.** It ends immediately when either anchor takes damage or acquires
a target — the arc snaps. Both anchors drop the pose. This calls the interrupted teardown
path built in `pose-state-machine`, which **must not stamp the pair cooldown.** Undead
hostility reaches the sixteen-block follow range, so at night near any zombie a two-hundred-
tick rainbow will essentially never complete, and stamping the cooldown on every failure
would lock the pair out for a further thirty seconds each time.

## Acceptance criteria

- [ ] A named unicorn-owned predicate decides what is undead. Its body delegates to
      `EntityTypeTags.UNDEAD`. `grep` finds no `EntityGroup` and no `getGroup()`.
- [ ] The predicate has no carve-outs. Phantoms, zombie horses and zombified piglins are all
      undead to a unicorn. A source comment records the phantom behavior so it is not
      rediscovered as a bug.
- [ ] Creepers are not targeted.
- [ ] An undead-hunting unicorn pursues across a field and charges when the range is legal.
- [ ] `HornedEntity` implements `Angerable`. `tickAngerLogic` is called from `mobTick()`.
- [ ] `readAngerFromNbt` and `writeAngerToNbt` are wired into the entity's NBT methods, and
      anger survives a save/load round trip.
- [ ] `callSameTypeForRevenge()` is overridden on `HornedEntity` and scans
      `HornedEntity::class.java`. `grep` finds no call to `setGroupRevenge`.
- [ ] Hitting a foal angers nearby adults. Hitting an adult angers nearby foals.
- [ ] Player-caused anger lasts 600 ticks and decays. An angry unicorn pursues and charges.
- [ ] Target priority is anger, then territory (slot present, unused), then undead.
- [ ] A unicorn inside an attack pose completes it before switching targets, and re-evaluates
      priority immediately after.
- [ ] A rainbow ends immediately when either anchor takes damage or acquires a target, and
      **both** anchors drop the pose.
- [ ] An interrupted rainbow leaves `pairCooldown` untouched. A completed one stamps it.
- [ ] Kotest specs cover: the undead predicate against representative entity types including
      phantom and creeper; the priority ordering as a pure function.
- [ ] Gametests cover: anger persisting across an NBT round trip; a hurt foal alerting an
      adult; an interrupted rainbow not stamping the cooldown; a completed one stamping it.
- [ ] In `runClient`: a unicorn near a base fights the mobs that come for it at night. A
      rainbow near a zombie snaps rather than running to completion, and the pair re-forms
      once the zombie is dead.

## Out of scope for this phase

- Territory in every form: the bands, the herd alert, the warning pose, the lapse timer
  (see `territory`). Only the priority slot is reserved.
- The reposition goal's disposition-dependent permissions (see `reposition`). Anger's
  pursuit is expressed through the existing goal here; its formal permission split lands
  there.
- Any unicorn-specific forgiveness rule for logout, dimension change, or death. `Angerable`'s
  own machinery is the whole of it.
- The dev flag, which stays and still does not write anger state.

## Learnings
