# Unicorn Attack Animations

## Problem Statement

The unicorn is a beautiful, inert ornament. It wanders, it swims, its horn throws
sparkles, and when two of them meet a rainbow arcs between their horns for ten
seconds. What it cannot do is act on the world or defend itself. A zombie can walk
up to a unicorn and beat it to death while the unicorn looks at the player and
wanders off. Nothing about the creature's anatomy — a horn held out in front like a
lance, a body that already knows how to rear back onto its hind legs — is doing any
work.

The rear that exists today is not even a pose in its own right. It is a side effect
of the rainbow's countdown timer: `poseTicks` counts down from 200, `rearAmount()`
reads that counter, and the renderer, the generated `setAngles`, and `hornTip()` all
read `rearAmount()`. There is exactly one rear, it lasts exactly ten seconds, and
the only thing that can cause it is a rainbow. A unicorn that wants to rear for any
other reason has nowhere to put the request.

The user wants a unicorn that fights, and wants the fighting to be *animated* — not
a damage number with a gesture attached, but three distinct, readable, physical
attacks whose geometry is the mechanic.

## Solution

A unicorn becomes a creature of life that opposes death. It is hostile on sight to
the undead, and toward players it is *territorial* rather than hostile: it will not
seek you out, but it has a patch of ground it considers its own, and it objects.

Each unicorn carries two radii around itself, dividing the world into three regions.
Outside both, it ignores you. Cross the outer radius and it turns, snorts, and paws — a
real warning with a real window to leave. Cross the inner one and it attacks, and it
calls every unicorn within charging distance, who target you from wherever they happen
to be standing.

That last clause is what makes the encounter. The unicorn you crowded is standing on
top of you, so the only moves its geometry permits are the stomp and the kick — it
shoves you off its patch. The unicorn a dozen blocks away has exactly the distance a
charge wants, and it uses it. Horns converge on you from the edge of the clearing while
the one you offended drives you back. No special case makes this happen; everyone runs
the same geometric attack rule and their positions do the rest.

Territorial alerting lapses. Get clear of every unicorn's bands and, after a moment's
grace, they forget you and go back to wandering. What does *not* lapse is what you
earn by hitting one: real anger, persistent, decaying slowly, contagious to the whole
herd the way a zombified piglin's is, and it pursues you across a field.

Toward the undead there is no such restraint. A unicorn that sees a skeleton crosses
the field to reach it, and crossing a field is what a charge is for. So the attacks
sort themselves by disposition without anyone deciding that they should: a territorial
unicorn, with the player already on top of it, stomps and kicks; an angry unicorn and
a unicorn hunting the dead both close the distance, and both charge.

And the charge does not care whose side you are on. Its horn damages everything it
passes through, target or not. Stand between a unicorn and the skeleton it has decided
to kill, and it will run you through on the way. Nothing about this angers it — it
never chose to hit you. Whether it becomes a fight is up to whether you swing back.

It fights with three attacks, and which one it uses is decided by where its enemy is
standing:

- **The horn charge**, for an enemy ahead and at distance. The unicorn plants, drops
  its head, and paws the ground for a full second — a tell long enough to read and
  dodge. Then it locks its heading, gallops in a committed straight line at better
  than twice its wander speed, horn leveled at chest height, and runs *through*
  whatever is in the way. Everything the horn passes takes a hit, each thing once, and
  is sent tumbling downrange — about eight blocks out and six blocks up, landing hard
  enough to cost two hearts. Those hearts are the bonus for a charge that connected at
  full gallop; a unicorn that clips you early throws you a fraction as far and you land
  unhurt. Then
  it overshoots, skids, and cannot turn for fifteen ticks. Those fifteen ticks are the
  price of the charge and the player's free hit.

- **The rear and stomp**, for an enemy ahead and adjacent. A steep rear — far steeper
  than the rainbow's dignified forty degrees — a hang at the top, and both forehooves
  driven down into the ground in front of it.

- **The rear kick**, for an enemy *behind*. The unicorn does not turn around. It
  rocks forward onto its forehand and fires both hind legs backward.

The kick is the design closing on itself. A unicorn turns slowly, so a player who
commits to circling can reach its flank and then its rear — and gets kicked. And a
unicorn that has just charged is, by construction, standing with its enemy behind it
and its heading locked for fifteen ticks. The recovery window that makes the charge
fair is the same window that makes the kick reachable. The charge does not need a
special rule to set up the kick; the kick is simply the move that is legal when a
charge ends.

Every attack is dodgeable. Damage lands into a volume placed where the striking part
actually is — a box at the horn tip, a box under the forehooves, a box behind the hind
hooves — and not at the unicorn's bounding box. For the stomp and the kick that volume
is live on exactly one authored tick; for the charge it is live on every tick of the
run. If you are not standing in that volume on that tick, nothing happens
to you. This is what makes the three attacks three attacks rather than one attack
with three animations.

A foal charges and bucks. It does not stomp: the stomp is a move about mass, and a
foal delivering it reads as a puppy jumping on you. A charging foal, horn lowered,
sprinting at a zombie, is exactly right.

## User Stories

### The mob's disposition

1. As a player, I want a unicorn to ignore me when I walk past it at a distance, so
   that a unicorn reads as a peaceful creature rather than as a monster.
2. As a player, I want a unicorn never to seek me out across a field unprovoked, so
   that a distant unicorn is scenery and not a threat.
3. As a player, I want a unicorn to attack a zombie it can see, so that unicorns feel
   like creatures of life that oppose death.
4. As a player, I want a unicorn to attack skeletons, husks, drowned, phantoms and
   wither skeletons — anything undead — so that the hostility has a theme rather than
   a whitelist.
5. As a player, I want a unicorn to leave creepers alone, so that a unicorn near my
   base is not a demolition hazard.
6. As a player, I want a unicorn to cross a field to reach an undead it has seen, so
   that its hostility toward death is something it acts on rather than waits for.
7. As a player, I want a unicorn to charge the undead, so that the attack that needs
   distance is the one its own pursuit creates the distance for.
8. As a player, I want a unicorn near my base to fight the mobs that come for me at
   night, so that keeping unicorns has a point beyond the rainbows.

### Territory

9. As a player, I want a unicorn to turn and face me when I get moderately close, so
   that I know it has noticed me.
10. As a player, I want it to snort and paw the ground while I am at that distance, so
    that I am warned before anything hurts me.
11. As a player, I want that warning to last long enough to retreat from, so that the
    territorial response is a rule and not an ambush.
12. As a player, I want to be attacked the moment I cross into its personal space, so
    that the warning had teeth and ignoring it cost me something.
13. As a player, I want the unicorn I crowded to stomp or kick me rather than charge,
    so that the move suits the range without anyone having decided that it should.
14. As a player, I want the *rest of the herd* to target me when I crowd one of them,
    so that a unicorn's personal space is defended by its family.
15. As a player, I want the distant herd members to charge me, so that crossing one
    unicorn's line brings horns at me from across the field.
16. As a player, I want the herd to lose interest once I am clear of every unicorn's
    territory, so that backing off is a real and immediate remedy.
17. As a player, I want a short grace period before they forget me, so that retreating
    is a decision I have to hold rather than a step I can take and undo.
18. As a player, I want a unicorn mid-charge to finish it even if I have stepped back
    over the line, so that the attack does not appear to break halfway through.
19. As a player, I want approaching a foal to anger any nearby adult, so that the herd
    protects its young.
20. As a player, I want the foal itself not to react to my approach, so that the
    adults' reaction is the one that reads.

### Anger

21. As a player, I want a unicorn that I hit to turn on me, so that striking one has
    consequences beyond the territorial shove.
22. As a player, I want *every other unicorn in earshot* to turn on me when I hit one,
    so that a herd is something I am careful around.
23. As a player, I want an angry unicorn to pursue me across a field, so that anger is
    plainly a different thing from territory.
24. As a player, I want an angry unicorn to charge me, so that the escalation from
    crowding to striking is legible in which attack I am facing.
25. As a player, I want a unicorn's anger to fade after a while if I leave it alone,
    so that one mistake does not make a region permanently hostile.
26. As a player, I want a unicorn to forgive me if I log out and return much later, so
    that anger does not persist across sessions in a way I cannot see or fix.
27. As a player, I want hurting a foal to anger the adults, so that the game tells me
    what kind of person I am being.
28. As a player, I want a foal to be angerable in its own right, so that the herd's
    reaction is not the only reaction.
29. As a developer, I want territorial targeting and anger to be distinct states, so
    that a player who wanders near a herd is not hunted by it forever afterward.
30. As a developer, I want a flag that makes unicorns hostile to players on sight, so
    that I can walk up to one and immediately see the attack animations without
    provoking anything.
31. As a developer, I want that flag to be marked in the source the way the repo's
    other forced-for-testing constants are, so that it cannot be committed on by
    accident.

### The pose system

32. As a developer, I want a single tracked pose enum on the horned entity, so that a
    unicorn is in exactly one of: no pose, rainbow, charge, stomp, or kick.
33. As a developer, I want a single tracked tick counter alongside that enum, so that
    every pose measures its own progress the same way.
34. As a developer, I want `rearAmount()` to mean "the rear component of whatever pose
    is currently running," so that the renderer, the model, and the horn-tip
    trigonometry keep asking one question and getting one answer.
35. As a developer, I want attacks and rainbows to be mutually exclusive by
    construction, so that a unicorn cannot gore someone in the middle of a rainbow and
    no code has to decide what the sum of those two poses looks like.
36. As a developer, I want the swim lean to keep yielding to the rear, so that the
    existing crossfade in `tiltRadians` survives having four rears instead of one.
37. As a developer, I want each attack pose to own its own rear amplitude, ramp, and
    hip sink, so that the stomp can go steep without disturbing the rainbow's tuned
    forty degrees.
38. As a developer, I want the pose enum and its tick counter replicated to the client as
    tracked data, so that the renderer reads the pose from ordinary entity state rather
    than from a bespoke packet of its own.
39. As a developer, I want each attack's phases — windup, strike, recovery — expressed
    as tick offsets into the pose, so that the strike frame and the animation frame
    are the same number in the same place.
40. As a developer, I want the state machine to live on the shared horned entity, so
    that the foal inherits the plumbing and overrides only the moves and the numbers.

### The horn charge

41. As a player, I want the unicorn to plant, drop its head, and paw the ground before
    it charges, so that I have a full second to see it coming.
42. As a player, I want an audible snort or stamp during the windup, so that I can hear
    a charge coming when I am not looking at it.
43. As a player, I want the horn to sparkle more densely during the windup, so that the
    tell is magical as well as anatomical.
44. As a player, I want the unicorn to gallop rather than trot while charging, so that
    the charge does not look like a mob with its movement speed cranked up.
45. As a player, I want the gallop's leg pairs to swing front-together and
    back-together, so that it reads as a gallop and not as a fast trot.
46. As a player, I want the gallop to crossfade into and out of the trot, so that the
    gait does not snap at the start and end of a charge.
47. As a player, I want the barrel to pitch as the unicorn gallops, so that the run has
    weight.
48. As a player, I want the unicorn to lower its head and level its horn while charging,
    so that it is unmistakably a *horn* charge and not a trample.
49. As a player, I want the horn tip to sit at roughly chest height during the run, so
    that the thing that will hit me is where I can see it.
50. As a player, I want the unicorn to commit to a straight line once the charge starts,
    so that I can dodge it by stepping aside.
51. As a player, I want the unicorn to charge past a target that moved, so that dodging
    is rewarded with a real miss and not with a course correction.
52. As a player, I want the charge to damage everything its horn passes through, so that
    a unicorn can skewer a line of zombies.
53. As a player, I want each thing to be hit only once per charge, so that standing
    inside a unicorn is not instantly fatal.
54. As a player, I want to be run through by a unicorn charging at something *else* if I
    am standing in its path, so that a charging unicorn is a physical hazard rather than
    a targeting system.
55. As a player, I want being trampled by a unicorn to anger nothing, so that a unicorn
    that ran me over while defending me from a skeleton is not thereby my enemy.
56. As a player, I want the herd to become angry only if I *retaliate* for being trampled,
    so that the escalation is mine to choose.
57. As a developer, I want the charge's hit set keyed per entity rather than per target, so
    that the indiscriminate rule falls out of the data structure rather than a check.
58. As a player, I want to be knocked back along the unicorn's heading rather than
    directly away from it, so that the hit sells the direction the horse was running.
59. As a player, I want to be sent *flying* rather than shoved, so that being hit by a
    galloping horse feels like being hit by a galloping horse.
60. As a player, I want to land about eight blocks downrange, so that the launch is a
    dramatic punctuation and not a trip to another biome.
61. As a player, I want to travel out somewhat farther than I travel up, so that the launch
    reads as a horse hitting me rather than as a catapult firing me.
62. As a player, I want two hearts of fall damage when a unicorn catches me at full gallop,
    so that a completed charge is worth more than an interrupted one.
63. As a player, I want no fall damage at all when a unicorn clips me early in its charge,
    so that the difference between a shove and a collision is something I feel.
64. As a player, I want the fall damage to be a bonus on top of the horn rather than the
    bulk of the hit, so that the horn remains the thing that hurt me.
65. As a developer, I want the fall damage to emerge from the impact-speed scaling rather
    than be computed as its own term, so that there is one number governing how hard a
    charge landed.
66. As a player, I want a glancing hit early in a charge to shove me and a full-speed hit
    to launch me, so that the unicorn's momentum is legible in what it does to my body.
67. As a player wearing armor with knockback resistance, I want to be moved less, so that
    the launch obeys the same rules every other impact does.
68. As a developer, I want the launch's horizontal and vertical components clamped
    separately, after the impact-speed scaling rather than before it, so that a charge
    which ever moves faster than intended cannot become a trebuchet.
69. As a developer, I want the fall-damage ceiling to be a consequence of the vertical
    clamp rather than a `min` call, and I want that clamp chosen well away from a `ceil`
    boundary, so that the bonus cannot flip by half a heart on a rounding difference.
70. As a developer, I want the launch to write velocity directly and set the
    velocity-modified flag, so that players are launched and not only mobs.
71. As a player, I want the unicorn to keep running for a moment after it hits, so that
    the charge has momentum rather than a decision at the end of it.
72. As a player, I want the unicorn to skid to a stop — forelegs braced, barrel pitched
    back — so that the end of a charge is a visible event.
73. As a player, I want the unicorn to be unable to turn for about fifteen ticks after a
    charge, so that dodging it earns me a free hit.
74. As a player, I want a unicorn that charges into a wall to stop, so that it does not
    grind along the stone for the rest of its run.
75. As a developer, I want the charge to drive velocity directly rather than to
    pathfind, so that the heading is genuinely locked and the overshoot is guaranteed
    rather than smoothed away by a navigator slowing down on arrival.
76. As a developer, I want the charge's hit volume derived from `hornTip()`, so that the
    damage and the drawn horn cannot drift apart.
77. As a developer, I want the hit volume inflated by a small margin, so that the attack
    feels fair across the client-server gap without lengthening the strike window and
    detaching the damage from the frame it landed on.
78. As a developer, I want the charge's maximum range to be strictly less than the
    distance its run covers, so that the overshoot and the skid are guaranteed rather
    than incidental.
79. As a developer, I want the horn's hit box never to be narrower than the charge's
    per-tick advance minus the narrowest target, so that sampling the box once per tick
    cannot let a target pass between two samples.

### The rear and stomp

80. As a player, I want the unicorn to rear steeply when it stomps, so that the strike
    reads as violence rather than as the rainbow's dignified posture.
81. As a player, I want the unicorn to hang for a beat at the top of the rear, so that I
    can see the stomp coming and step back.
82. As a player, I want both forehooves to come down together, so that it is a stomp
    rather than a paw.
83. As a player, I want the stomp to damage only what is in front of and under the
    forehooves, so that backing away is a real defense.
84. As a player, I want the ground to acknowledge the stomp — a sound, and particles at
    the hooves — so that the impact has a moment.
85. As a player, I want the stomp to be used when I am close and in front, so that
    crowding a unicorn is punished by the move that suits the range.
86. As a developer, I want the stomp's rear to use its own hip sink and its own hock
    treatment, so that the steeper angle does not run through the rainbow's hock
    derivation, which is already tuned to the edge of looking like a dog sitting down.
87. As a developer, I want the forehoof hit volume located by the same pivot-and-tilt
    trigonometry that locates the horn tip, so that there is one way to find a body part
    in world space.

### The rear kick

88. As a player, I want a unicorn to kick backward rather than turn around, so that
    standing behind a horse is a mistake.
89. As a player, I want the unicorn to rock forward onto its forehand as it kicks, so
    that the kick has a counterweight.
90. As a player, I want both hind legs to fire backward together, so that it is a buck.
91. As a player, I want the kick to damage only what is behind the hind hooves, so that
    the unicorn's rear is a distinct piece of space with a distinct rule.
92. As a player, I want the kick to be available during the unicorn's charge recovery,
    so that running past me is not a free escape.
93. As a player, I want a unicorn to turn slowly, so that I can circle to its flank and
    then its rear if I commit to it.
94. As a player, I want to be kicked when I get behind a unicorn by circling, so that the
    kick is a rule I can learn rather than a scripted follow-up to a charge.
95. As a player, I want the kick's knockback to throw me backward and up, so that a buck
    moves me the way a horse would.
96. As a developer, I want the kick's forward rock expressed as a negative rear amplitude
    on the pose rather than as a second, independent tilt source, so that `hornTip()` and
    the renderer's matrix keep reading one angle.
97. As a developer, I want the slow turn implemented with the same degrees-per-tick
    stepping idiom the rainbow pose goal already uses, so that there is one way to turn
    a unicorn's head in this codebase.

### Attack selection

98. As a player, I want a distant enemy in front to be charged, so that the charge is
    the answer to distance.
99. As a player, I want an adjacent enemy in front to be stomped, so that the stomp is
    the answer to proximity.
100. As a player, I want an enemy behind to be kicked, so that the kick is the answer to
     position.
101. As a player, I want each attack to have its own cooldown, so that a unicorn cannot
     chain charges into me.
102. As a player, I want a unicorn with no legal attack to reposition rather than to stand
     still, so that it does not freeze when I am at an awkward range.
103. As a player, I want a unicorn too far away to charge to hold its ground rather than
     walk toward me, so that a territorial unicorn never crosses the field.
104. As a developer, I want attack selection to be a pure function of range and relative
     bearing, so that the geometry the animation expresses is the same geometry the
     behavior consults.

### The foal

105. As a player, I want a foal to charge, so that it can fight at all.
106. As a player, I want a foal to buck, so that it can defend its rear.
107. As a player, I want a foal not to stomp, so that the adult's stomp keeps its weight.
108. As a player, I want a foal's charge to do very little damage, so that it reads as
     bluster.
109. As a player, I want a foal's charge to still knock me back, so that being run down by
     a foal is embarrassing rather than harmless.
110. As a player, I want a foal's rear to be shallow, so that it never borrows the adult
     stomp's silhouette.
111. As a developer, I want the foal to inherit the pose state machine and override only
     the move set and the constants, so that adding an attack to the adult does not
     silently add one to the foal.

### Verification

112. As a developer, I want the attacks previewed in Blender before they are trusted in
     game, so that the poses can be looked at rather than reasoned about.
113. As a developer, I want the horn sparkles to keep tracking the horn tip through every
     attack pose, so that the sparkles remain the tell-tale that proves the entity's
     trigonometry and the renderer's matrix agree.
114. As a developer, I want the attack volumes visualizable during development, so that a
     miss can be distinguished from a bug.
115. As a developer, I want to know that a clean `runClient` means nothing threw, and not
     that the charge looked right, so that the two claims are never conflated in a commit
     message.

## Implementation Decisions

**Disposition.** Two independent dispositions toward players, plus one toward the undead.

*Undead hostility* is a standard active-target goal. Its predicate is
`getType().isIn(EntityTypeTags.UNDEAD)` rather than a class whitelist — one tag covers
zombies, husks, drowned, skeletons, wither skeletons, the wither and phantoms, and excludes
creepers. **There is no `EntityGroup` in 1.21.1 and no `LivingEntity.getGroup()`**; the tag
is the replacement. Both absences were confirmed by disassembling the Yarn-named jar, and
an earlier draft of this document specified the nonexistent API.

The tag is taken **as-is, with no carve-outs.** It also contains zombified piglins, zoglins,
zombie horses and skeleton horses, and unicorns hunt every one of them. Story 4 asks for a
theme rather than a whitelist, and an exclusion list is a whitelist wearing a tag's clothes.
A unicorn killing a zombie horse is on-theme. Zombified piglins group-anger back at whoever
strikes one, but they live in the Nether, where unicorns do not spawn.

The tag also contains **phantoms**, which fly, and which a ground mob with a horizontal
attack cone can never reach. The intended behaviour is the unmodified one: the unicorn
acquires the phantom, fails to make approach progress, drops it after roughly a hundred
ticks, sees it again, and acquires it again. This is harmless and it is not a carve-out. Its
one visible symptom is that a unicorn holding a target does not wander, so a herd under a
phantom-infested sky stands rigid all night with its heads tracking something overhead. That
looks like a freeze and is not one. This paragraph exists so it is not rediscovered as a bug,
and so that nobody excludes phantoms to fix it — pull that thread and the tag unravels back
into the whitelist it was chosen to replace.

*Anger* makes the unicorn `Angerable`. A `RevengeGoal` gives the pigmen-style group anger;
anger decay, target persistence, and forgiveness of departed players come from the
interface's own machinery and are not reimplemented. Adults and foals are both angerable,
and both must alert the other, so that hurting a foal reaches the adults. Angry unicorns
pursue.

**`RevengeGoal` alerts the mob's concrete class, and there is no parameter that changes
that.** `callSameTypeForRevenge()` scans `this.mob.getClass()`. So a hurt `BabyUnicornEntity`
alerts other foals and nothing else, and a hurt `UnicornEntity` alerts other adults and
nothing else — which is not what stories 22 and 27 ask for, and which nothing about the
configured goal will look wrong about.

Do **not** reach for `setGroupRevenge` to fix this. Its `Class<?>...` parameter is the list
of classes *excluded* from the alert, not the class to scan for; passing `HornedEntity` there
exempts the entire herd and produces group anger that appears simply not to work. The
constructor's varargs are the same exclusion list. And the piglin reference, while accurate
about the behavior, points at the wrong mechanism: zombified piglins get their group anger
from `UniversalAngerGoal` plus a hand-rolled scan of their own class, not from `RevengeGoal`.

The fix is to override `callSameTypeForRevenge()` on the shared horned base to scan
`HornedEntity::class.java`, inheriting vanilla's follow-range and spectator filtering. This is
the same argument, and the same resolution, as the tracked data: `PARTNER_ID` and
`POSE_TICKS` are registered against `HornedEntity` and not the subclasses precisely so that a
mixed adult/foal pair reads the same ids on both ends. A herd is mixed for exactly the same
reason. Alert on the base class or the foal screams and only foals come.

`Angerable` is **not self-starting.** Not reimplementing its machinery is correct, but the
machinery still has to be called: `tickAngerLogic` from `mobTick()`, and
`readAngerFromNbt` / `writeAngerToNbt` wired into the entity's NBT methods. Omit them and
anger never decays and never persists — stories 25 and 26 silently do not happen, and
nothing about the code looks wrong.

*Territory* is separate from anger and must not be implemented on top of it. Each unicorn
has **two** concentric radii, which divide the world into three regions. Beyond the outer,
a player is ignored. Between outer and inner, the unicorn holds position, faces the player,
and performs the warning — snort, paw, ears back — which is the charge's windup animation
running as an idle rather than as a prelude. Inside the inner radius the player becomes a
target, and the unicorn alerts every other horned entity within a herd radius, who take the
same target. The herd radius is not a third band: it selects unicorns, not players, and is
not a region around anything the player crosses.

The first-pass territory constants are part of the contract, not placeholders hidden in
code: warning begins at ten blocks, attack begins at four blocks, herd alert reaches
**twelve** blocks, and territorial targeting is forgotten after forty ticks outside every
nearby unicorn's bands. These values are tunable after in-game testing, but the initial
implementation, tests, and debug notes should all name the same defaults.

The herd radius is twelve because that is the charge's maximum range, and the equality is
deliberate rather than coincidental. An alerted unicorn must have a legal move from where
it stands. Alert a unicorn from twenty-four blocks — as an earlier draft did — and it
acquires a target it can neither attack (the charge is out of range) nor approach (territory
does not pursue), so it stands and stares.

The equality is **necessary and not sufficient**, and an earlier draft claimed otherwise.
Setting the two equal forecloses paralysis at the *top* of the charge's range and does
nothing at all about the bottom of it. The selector's legal ranges are zero to four for the
stomp and six to twelve for the charge, so a unicorn alerted at **five blocks** has no legal
attack, and a territorial reposition that may not close distance leaves it turning in place
forever. That is the same paralysis, four blocks nearer.

The unicorn that was actually crowded is never caught by this: its own territorial target is
acquired inside its four-block inner radius, where the stomp is already legal. Only *alerted
herd members* inherit a target from a neighbour and can be standing anywhere out to twelve —
including the dead band. Stories 14 and 15 are about exactly those unicorns. What forecloses
paralysis is the real invariant: **every alerted unicorn has a legal move from wherever it
stands**, which needs the herd radius to bound the charge's maximum *and* the reposition goal
to cover the gap below its minimum. See that goal's permissions below, which grant territory
the right to retreat for this reason.

Territorial targeting is *not* anger. It writes no anger timer and it does not pursue: a
territorially-targeting unicorn drops the target once the player is outside every nearby
unicorn's bands, after a grace period of a couple of seconds. The grace exists so that
retreating is a decision the player has to hold rather than a step they can take and
undo, and — separately — a unicorn already inside an attack pose runs that pose to
completion regardless, since a charge that evaporates mid-gallop because its target
stepped backward reads as a bug.

The consequence to preserve: a territorially-alerted herd contains one unicorn adjacent
to the player and several at range. The attack selector is a pure function of range and
bearing, so the near one stomps or kicks and the far ones charge, with no branch anywhere
that mentions territory. Anger, by contrast, pursues until it closes — so an angry herd
charges first and then stomps.

*The foal's territory.* A foal has no bands and does not react to approach. Instead,
adults' inner-radius test also fires on a player approaching a nearby foal. This is one
extra predicate on the adult's territorial goal, not a goal on the foal.

The territorial target check must call an explicit exemption predicate even though it
initially always returns false. Taming, ownership, calming items, and calming effects are
out of scope for this PRD, but they should later plug into that predicate rather than
requiring the territorial goal to be rewritten.

The always-target-players development flag is a constant on the entity, marked with the
exact grep-friendly token `FORCED_FOR_TESTING_DO_NOT_COMMIT`. Its purpose is to exercise
the attacks without walking the disposition ladder; it is never the shipped behavior. The
token exists so a pre-commit hook or manual review can catch any forced testing behavior
before it ships.

**Attributes.** Only `GENERIC_ATTACK_DAMAGE` is genuinely absent from the unicorn and foal
attribute builders, and it is the only one that must be added.
`LivingEntity.createLivingAttributes()` already registers `GENERIC_ATTACK_KNOCKBACK` and
`GENERIC_KNOCKBACK_RESISTANCE`, both defaulting to zero, and `MobEntity.createMobAttributes()`
already adds `GENERIC_FOLLOW_RANGE` at sixteen. Those need registering only if a non-default
value is wanted. "Follow speed" is not an attribute and does not exist; an earlier draft of
this document named it. Verified against the Yarn-named jar.

The charge's speed is not a movement-speed modifier — it is a velocity the charge applies
directly.

The first-pass damage values are: adult charge horn hit six damage, adult stomp five
damage, adult kick four damage, foal charge one damage, and foal kick one damage. The
full-speed charge's landing bonus remains emergent fall damage, expected to top out at
two hearts from the roughly six-and-a-half-block apex rather than as a separate damage
term. The horn's six damage therefore stays half again as large as the landing's four,
and the charge remains the primary damage.

**Pose state machine.** The horned base entity carries two tracked values: a pose enum and
a tick counter. The existing `poseTicks` becomes that counter and the rainbow becomes one
case of the enum.

The enum travels as an `INTEGER` ordinal, registered against `HornedEntity` alongside
`PARTNER_ID` and `POSE_TICKS`, because `TrackedDataHandlerRegistry` has no enum handler.
That makes the ordinals a **wire format**: reordering the constants is a compatibility
change, not a tidy-up, and `NONE` must be ordinal zero so that the tracker's default value
is the absence of a pose. Give `NONE` any other ordinal and a freshly-spawned unicorn is born
mid-pose on the client until the first update arrives — a unicorn that flickers into a rear
as it appears, with nothing in the source looking wrong.

**That counter reverses direction, and the reversal is not a detail.** `poseTicks` today
counts *down* from two hundred; the shared counter counts *up* from zero, because four poses
with four durations cannot share a countdown unless every consumer already knows which pose
is running and how long it lasts — which is the coupling the enum exists to remove. Counting
up is correct. But four call sites presently read the field as a countdown, and every one of
them still compiles after the change:

- `isPosing` is `poseTicks > 0`. Under count-up the counter is zero on the *first* tick of
  every pose, so the predicate is false exactly when a pose begins. It must become a test on
  the enum, `pose != NONE`. This is not cosmetic: `isPosing` is what stops a charging unicorn
  from being chosen as a rainbow partner, and what tells the ribbon renderer to draw.
- `fadeAmount()` computes `remaining = poseTicks - tickDelta` and returns 1.0 once that goes
  non-positive. Under count-up it reads 1.0 at pose start and 0.0 forever after: the arc
  spawns its dissolve motes during the rear-*up* and then never fades. It must be re-derived
  against the running pose's own duration.
- `RainbowPairing.tickPose` decrements and ends the pose at `<= 0`. It increments and ends at
  the pose's duration.
- Every `poseTicks - tickDelta` interpolation becomes `poseTicks + tickDelta`. The comment in
  `HornedEntity` explaining why `swimTicks` needs a `prevSwimTicks` and `poseTicks` does not —
  "unlike `poseTicks` this counter runs in both directions, so a renderer cannot recover the
  previous value by subtracting `tickDelta`" — stays true in its conclusion and false in its
  arithmetic. Fix the comment with the code.

None of these are compiler errors. A one-tick hole in `isPosing` and a ribbon that never
dissolves are both found by watching a rainbow, never by building one. Per this document's
own closing rule: `compileKotlin` will say nothing whatsoever about this change.

Each pose owns a rear specification: a **signed** maximum angle in radians, a ramp, an
easing, and a hip sink. `rearAmount()` dispatches on the enum and returns an **unsigned**
curve in `[0, 1]` — how far through its rear the current pose is, not how far the body has
rotated. The sign and the amplitude live in the spec; the curve carries neither. The
rainbow's forty degrees and twenty-tick smoothstep become the rainbow case's spec rather
than the entity's constants.

This is the arrangement that lets the kick rock *forward* — a negative `rearSpec.radians` —
and lets the stomp rear far steeper than forty degrees, without either one corrupting the
crossfade. Because the curve stays within `[0, 1]`, `swimAmount()`'s `1 - rearAmount()`
survives untouched and so does `poseNod()`'s `rear <= 0` guard. Had `rearAmount()` returned
a signed value, the kick's negative rear would have *amplified* the swim lean instead of
yielding to it, and would have lifted the model off the ground through `tiltSink`. Had it
returned an unbounded one, the stomp's steeper rear would have driven the swim negative.
Both were live defects in the previous draft of this document, and both are invisible until
a unicorn kicks while swimming.

**Six functions dispatch on the pose, not two — and two of them are not in the entity.**

`rearAmount()` and `tiltSink()` are the obvious pair.

Two more hide in `HornedEntity` itself. `tiltRadians()` presently multiplies the rear amount
by a single global `REAR_MAX_RADIANS`, which makes per-pose amplitude impossible; it must
read the pose's `rearSpec.radians` instead. And `poseNod()` carries the charge's lowered
head — it is the third member of the rear family and the one `hornTip()` must agree with, or
the sparkles detach. Rewriting only the first two leaves every attack pose silently sharing
the rainbow's amplitude, which is the exact bug story 37 exists to prevent.

A fifth is `fadeAmount()`. It reads `poseTicks` directly, and it drives the ribbon's dissolve
and the mote gate. It cannot be expressed in terms of `rearAmount()`, and its own comment in
the source says why: `rearAmount` takes `minOf(elapsed, remaining)`, so it reads the same
value twice — once climbing, once settling — and cannot tell rise from fall. Anything that
must happen only at the *end* of a pose has to consult the counter itself. That makes it a
dispatch site in its own right, and the one most likely to be mistaken for a helper.

**The last two are in generated code, which is why a grep of `HornedEntity.kt` finds four
sites and stops.** `setAngles` does not call `tiltRadians()` — it re-derives the lean, as
`val theta = rear * HornedEntity.REAR_MAX_RADIANS + swim * HornedEntity.SWIM_MAX_RADIANS`,
and writes every joint angle beneath it relative to `theta`. And it feeds `rearSinkPixels()`,
which returns the *rainbow's* sink, straight into the hock derivation. Both must become
pose-dependent. Both are emitted from `models/gen_unicorn_model.py` and
`models/gen_baby_unicorn_model.py`, which this document forbids hand-editing, so the fix is
in the generators or it does not exist.

Fix `tiltRadians()` and leave `setAngles` alone and a stomping unicorn's drawn body leans
forty degrees while `hornTip()` leans steeper. The sparkles come off the horn — the tell-tale
firing correctly, on precisely the bug this section was written to prevent.

The invariant worth remembering once the list above is stale: **the body's lean angle is
computed in exactly two places — `tiltRadians()` and the generated `setAngles` — and they
must agree.** The sink is computed in exactly two places, `tiltSink()` and
`rearSinkPixels()`, and they must agree, across the pixel/block unit boundary that
`rearSinkPixels()` exists to cross exactly once.

The stomp's rear takes its own sink and its own hock derivation rather than pushing a
steeper angle through the rainbow's, which is already tuned to within a pixel and a half of
looking wrong.

**Poses are mutually exclusive, but "posing" and "rainbowing" are different questions and
need different predicates.** `isPosing` keeps its current meaning — *any* pose is running.
A new `isRainbow` tests the enum. The rainbow's own per-tick handler and its teardown gate
on `isRainbow`, because a charging unicorn that reaches the rainbow's tick handler is
treated as a partnerless rainbow and ended on its first tick, stamping a pair cooldown on
the way out. The rainbow's partner-candidate filter, by contrast, keeps testing `!isPosing`,
which is already the behavior wanted: a charging unicorn must not be selected as a rainbow
partner. Narrowing `isPosing` to mean "rainbow" would fix the first call site and silently
break the second. Getting this backwards is the likeliest way to spend a session debugging
an attack that plays for exactly one tick.

A rainbow in progress ends immediately when its unicorn takes damage or acquires a target —
the arc snaps, which is the visible consequence of interrupting one. Both ends of the pair
drop the pose, because a rainbow has two anchors and one of them is now rearing at a
skeleton.

**Interruption must not stamp the pair cooldown.** The rainbow's teardown currently sets a
six-hundred-tick cooldown on both anchors, which exists to stop a *completed* rainbow from
immediately repeating. Applied to an interrupted one it becomes a punishment: undead
hostility reaches as far as the sixteen-block follow range, so at night, near any zombie, a
two-hundred-tick rainbow will essentially never run to completion — and every failure would
lock the pair out for a further thirty seconds. The teardown therefore splits into a
completed path, which stamps the cooldown, and an interrupted path, which clears the pose
and leaves the cooldown alone, so the pair may re-form as soon as the skeleton is dead. The
teardown is also currently private with a single caller, and needs a public entry point
regardless, since the attack goals must be able to interrupt a rainbow from outside.

**Attack goals.** One goal per attack, each claiming MOVE and LOOK the way the rainbow
pose goal does, each with its own cooldown, plus a short global lockout after any attack
finishes. The first-pass cooldowns are eighty ticks for charge, thirty-five ticks for
stomp, thirty ticks for kick, and a ten-tick global attack lockout. A selector decides
which is legal from range and relative bearing and nothing else — never from why the
unicorn has a target.

A fourth goal, at lower priority, repositions when nothing is legal. **Both dispositions
have this goal; they differ in what it is permitted to do.** A territorially targeting
unicorn may turn in place, take short steps to bring the trespasser into a legal cone, and
**back away to open a charge lane** — but it may not close distance. An angry or
undead-hunting unicorn may do all of that and pursue and strafe besides. Territory therefore
never crosses the field and anger does, and the difference lives in the goal's permissions
rather than in its presence. An earlier draft of this document said in one place that a
territorial unicorn has no reposition goal, in another that it takes short steps, and in a
third that the presence of the goal was the entire difference between the dispositions. The
first and third are withdrawn.

**Retreat is a territorial permission, and it is not pursuit.** It is what rescues an alerted
herd member stranded in the four-to-six-block dead band, and it cannot smuggle in the thing
territory exists to forbid, because it moves the unicorn *away* from the trespasser. The
charge's twelve-block cap still bounds where a unicorn ends up once it does fire. And it
reads correctly on screen: a horse that finds you too close to lower its horn at you backs
up, and then lowers its horn at you. An earlier draft listed backing out as an anger-only
permission, which left the dead band with no escape that territory was allowed to take.

The dead band is not closed by widening the attacks, and the temptation should be named so it
is not acted on. A stomp legal out to six blocks is a forehoof landing three blocks from
anything it hits. A charge legal from four has no room to reach speed, and the impact-speed
scaling that the whole launch section rests on would collapse to a shove. The gap is honest
geometry. It wants an escape, not an erasure.

The selector's first-pass geometry is exact. A target is in front if it is within sixty
degrees of the unicorn's facing, behind if it is within sixty degrees of the reverse
facing, and on the flank otherwise. Charge is legal only in the front cone **between six and
twelve blocks**. Stomp is legal only in the front cone at four blocks or less. Kick is legal
only in the rear cone at three blocks or less. A flank target, or a target in any gap
between legal ranges, makes the unicorn reposition or turn rather than fire an attack from
the wrong anatomy.

The charge's **upper** bound is load-bearing and is not a matter of taste. The run lasts
thirty ticks at the charge speed of **0.45 blocks per tick**, so it covers about thirteen
and a half blocks. A maximum charge range of twelve
therefore guarantees the overshoot that stories 71, 72 and 78 depend on: the unicorn always
runs past its victim and skids, rather than arriving spent. Without the bound the charge is
legal at any distance, and a territorial unicorn alerted from far away would charge, land
several blocks closer, and charge again — crossing the field in hops. That is pursuit,
smuggled in through the attack, and it would break the one invariant this design most needs.

The two gaps are real and are exactly what the reposition goal exists to escape: four to six
blocks in the front cone, and three to six in the rear. A unicorn with a target and no legal
attack turns, takes a short step, or backs away until a charge is legal. It never stands
still — and note that for a territorial unicorn, backing away is the *only* one of those
three that can escape a range gap, since the other two change bearing and not distance.

Body turn rate is clamped, using the same degrees-per-tick stepping the rainbow pose goal
already uses.

**The charge.** Windup of roughly twenty ticks, holding position: head dropped, one
foreleg pawing, sound and densified horn sparkles. On the last windup tick the heading is
snapshotted and thereafter is not revised. The run drives velocity directly along that
heading at the charge speed for about thirty ticks, or until it collides. During
the run the generated `setAngles` crossfades the trot into a two-beat gallop scaled by the
charge's own phase rather than by `limbDistance`, since during a charge the speed is a
chosen constant and not something to be read off the legs. The head pitches so the horn
runs level at about chest height.

**The charge speed is an absolute constant, not a multiple of anything.** It is 0.45 blocks
per tick, written as its own named value, and the run drives velocity to exactly that. It is
*not* expressed as a ratio to the unicorn's wander velocity, and this is deliberate rather
than incidental. Every safety property in this section is derived from the absolute number:
the thirteen-and-a-half-block run, the twelve-block maximum range that guarantees the
overshoot, and the anti-tunneling invariant below. Code it as `2.2 × wanderSpeed` and all
three become hostage to an attribute — `GENERIC_MOVEMENT_SPEED` is 0.35 on the adult and
`WanderAroundFarGoal` multiplies it by 1.2 — whose product in blocks per tick nobody has
measured. If that product is not about 0.2, then the ratio silently violates the invariant
this document spends the next paragraph warning about, and the horn begins to tunnel.

The unicorn's actual wander velocity is **unmeasured**, and the "roughly 2.2× wander speed"
that earlier drafts used to describe the charge is therefore an unverified gloss, not a
specification. It survives only in the narrative section, as flavor. Measure the wander
velocity in game once, write it down, and correct the flavor — never the constant. A stale
parenthetical is a documentation bug; a speed derived from an attribute is an attack that
misses for reasons no one can see.

The authored phase timings are twenty ticks of windup, thirty ticks of run, and fifteen
ticks of recovery. Terrain stops the run when normal movement collision reports a solid
frontal obstruction or when the charge suffers major horizontal speed loss. Shallow water,
brush-like blocks, and other terrain that does not normally block movement should not stop
the charge merely because the unicorn passed through it.

Every tick of the run, a box around the horn tip — located by the existing `hornTip()`,
inflated by a small forgiveness margin — is tested against nearby entities. Anything
inside that is not already in a per-charge hit set takes damage and is added to it.
Knockback is applied along the charge heading. The set clears when the pose ends.

The box is **sampled once per tick and is not swept**, which is sufficient — but the reason
must be recorded, because it is a property of the numbers rather than of the design. The
horn advances 0.45 blocks per tick — the charge speed itself, which is why that number is a
constant and not a derivation — while the box plus the width of even a narrow target spans
well over a block, so nothing can pass between two consecutive samples. The
invariant is that **the box must never be narrower than the charge's per-tick advance minus
the narrowest target's width.** Raise the charge speed without widening the box and the horn
silently begins to tunnel through players — an attack that inexplicably misses, arriving
through a door nobody checked. If that margin is ever lost, sweep `hornTip(t-1)` to
`hornTip(t)` instead.

**The launch.** A charge does not knock its victims back; it sends them flying, downrange
and up, and they land about eight blocks away. That is not `takeKnockback`. That method is
horizontal by construction — it clamps the vertical component to 0.4 regardless of the
strength passed, so calling it with a large number produces a long slide and no arc, and
the natural conclusion is that the hit did not register. Instead the charge writes velocity
directly and sets the entity's velocity-modified flag, which is what makes the server send
a velocity update to a **player**; without that flag mobs fly and players do not, and the
attack appears to miss half the things it hits. The hoglin does exactly this and is the
reference — though note the hoglin uses `addVelocity`, and a launch wants `setVelocity`, or
a victim who is already falling eats the arc.

The impulse is aimed along the charge heading, and **its vertical component is the larger
one.** This is counterintuitive, and it is the single easiest thing in this document to get
backwards. Minecraft's air drag is not isotropic: `LivingEntity.travel` multiplies
horizontal velocity by 0.91 each tick and vertical by 0.98, against a gravity of 0.08. So
horizontal speed bleeds roughly five times faster than vertical, and an arc that *looks*
balanced — travelling out about as far as it goes up — is produced by a velocity that is
markedly vertical. An impulse that is "mostly downrange with a smaller vertical term" does
not yield a flatter version of the intended arc; it yields a shove with no airtime at all.
Simulated against Minecraft's own constants, an impulse of `(0.9, 0.4)` reaches an apex
of just 0.75 blocks and inflicts no fall damage whatsoever. An earlier draft of this
document specified exactly that, and then warned the reader against the correction.

The impulse scales with the unicorn's *actual velocity at the moment of impact* rather than
with a constant, so a glancing hit early in a charge shoves and a full-speed hit launches.
Both components are then clamped, separately, **after** scaling. Clamping the output rather
than the input is deliberate — a charge that ever moves faster than expected, for any
reason, must not become a trebuchet. The clamps are the contract:

- horizontal ≤ **0.85**
- vertical ≤ **1.15**

> **⚠ DISPUTED AND UNPROVEN. Do not treat the vertical clamp, the apex, or the fall-damage
> figure as settled.** This section has now been derived twice, from two simulations that
> disagree, and *neither has been observed in game.* No unicorn has ever launched anything.
>
> The disagreement is over where `move()` sits in the tick, not over gravity versus drag.
> Vanilla's `LivingEntity.travel()` calls `move()` with the current velocity **before**
> applying gravity and drag, so the victim's first tick displaces by the full launch
> velocity. Simulating that order:
>
> | order | apex | downrange | `ceil(apex - 3)` |
> |---|---|---|---|
> | gravity applied before the move | 6.44 | 7.85 | 2 hearts |
> | move applied first (believed to be vanilla) | 7.59 | 8.77 | **2.5 hearts** |
>
> If the second row is right, then 1.15 overshoots the 7.0 seam and this document violates
> its own *never aim at a boundary* rule three paragraphs below. A clamp of **1.05** would
> land at apex 6.46, downrange 8.63, squarely two hearts. Suggestively, 6.4 — the apex this
> document has always claimed — is exactly what 1.05 yields under the move-first order,
> which is what a transposed simulation would look like.
>
> It is also possible the reviewer's simulation is the wrong one. The claim below that the
> result is "stable under either order of applying gravity and drag" is true and is *not*
> the axis in dispute; it should not be read as evidence that the table has been checked
> against the real thing.
>
> **Resolution is empirical, not arithmetical.** Launch a player, read the actual fall
> damage, and write down which clamp produced it. Until then the constants here are a
> starting point for that experiment and nothing more. Whichever way it falls, delete this
> block and say in the commit message that the number was *observed*, not simulated.

Simulated, and stable under either order of applying gravity and drag within a tick — but
see the dispute above, and note that neither simulation has been checked against the game:

| impact | downrange | apex | fall damage |
|---|---|---|---|
| full gallop | 7.9 blocks | 6.4 blocks | 2 hearts |
| half-speed clip | 3.0 blocks | 1.6 blocks | none |
| grazed | 1.0 block | 0.4 blocks | none |

A player who dodges into a glancing hit is shoved three blocks and stands up unhurt; a
player who eats the full charge is thrown eight blocks and lands hard. Nobody writes that
rule. It is what a clamped, speed-scaled impulse does on its own, and it is the whole of
stories 63 and 66.

The two clamps are **not** symmetric knobs. The horizontal clamp does not affect the apex at
all, so the vertical clamp alone governs fall damage. The vertical clamp *does* affect
downrange, because a higher arc buys more airtime for the horizontal velocity to keep
bleeding out. Tune vertical first, for the ceiling; tune horizontal second, for the throw.

**Fall damage is the bonus for a charge that was actually completed**, and it falls out of
the impact-speed scaling rather than being computed as its own term. Minecraft deals
`ceil(fallDistance - 3)` points, so the vertical clamp *is* the ceiling:

- apex under 5.0 blocks → at most **1 heart** (vertical clamp ≤ 1.00)
- apex under 7.0 blocks → at most **2 hearts** (vertical clamp ≤ 1.20)

The chosen clamp of 1.15 yields an apex near 6.4, which sits more than half a block below
the seam at which the bonus would tip to two and a half hearts. **This sentence is the one
under dispute — see the annotation above.** Under the move-first tick order it is false: the
apex is 7.59, the seam has already been crossed, and the bonus is two and a half hearts.
**Never aim at a boundary.**
An apex of exactly 5.0 or exactly 7.0 is the worst possible target, because `ceil` makes the
damage depend on whether the arithmetic lands a hair above or below — and an earlier draft,
asking for "an apex of about five blocks," was aiming at precisely such a seam. Any future
retune states the apex as a band, never as a point.

The horn's damage remains the attack and the landing is punctuation: three hearts from the
horn against two from the ground. Tune the launch first and the horn's damage afterward, or
the collision will be counted twice and lowering the arc will mysteriously weaken the charge.

**The two-heart ceiling holds on flat ground only, and this is intended.** The clamps bound
the *apex*, not the *fall*. Fall damage is measured from the apex to wherever the victim
lands, not to wherever they were struck, so a victim launched off the lip of a ravine falls
to the bottom of it and takes whatever Minecraft gives them. No choice of impulse can
prevent that: an earlier draft's claim that one heart was "a ceiling by arithmetic" was true
on a plain and false everywhere else. Being charged off a cliff is supposed to be worse than
being charged across a meadow. A genuinely hard ceiling would require marking the victim as
unicorn-launched and capping fall damage on their next landing — a mixin, a per-entity
marker with a lifecycle to get wrong, and a direct violation of the no-separate-damage-term
rule above. It is deliberately not built. This paragraph exists so the terrain case is never
rediscovered as a bug.

Knockback resistance is applied by hand, because leaving `takeKnockback` means nothing
applies it for you. An armored player or an iron golem must be moved less.

The charge is **indiscriminate** except for horned entities. The horn's volume damages every
non-horned entity it contains, not only the unicorn's target — a player standing between a
unicorn and the skeleton it is charging gets run through. Other unicorns and foals are
excluded from unicorn attack damage so a herd does not kill itself during the fight. This
still makes the horn a physical object rather than a targeting system, and it establishes
one rule the player can learn from any angle: do not stand in front of a charging unicorn,
whoever it is charging at. The once-per-entity hit set is therefore genuinely per-entity
and not per-target.

Collateral damage does not anger anything. Anger is caused by damage a unicorn *receives*,
never by damage it deals, so a trampled bystander has no standing with the herd. If that
bystander swings back, they have now hit a unicorn, and the herd's response is the ordinary
one. The escalation is the player's to choose.

The stomp and the kick are *not* indiscriminate in the same way only because their volumes
are small and adjacent; they use the same "everything in the box" test, and anything
standing inside a stomp is stomped.

Recovery is roughly fifteen ticks in which the unicorn cannot turn and cannot start
another attack, with a skid pose: forelegs braced, barrel pitched back. During recovery
the kick's precondition is naturally satisfied for anything the charge ran past, which is
how the kick becomes the charge's finisher without a rule saying so.

**The stomp.** A steep rear — materially steeper than the rainbow's — with a hold at the
top, then a fast descent. Damage lands on one authored tick near the bottom of the
descent, into a box in front of and beneath the forehooves. That box is located by the
same pivot-and-tilt trigonometry that locates the horn tip: rotate about the hip, then
apply the sink. Impact sound and particles at the hooves.

The stomp's first-pass authored timing is twelve ticks to rear up, eight ticks of hold,
damage on tick twenty-four, and ten ticks of recovery, for a thirty-four-tick pose.

**The kick.** The body rocks forward about the forehand while both hind legs extend
backward. Damage lands on one authored tick at full extension, into a box behind the hind
hooves. Knockback is backward and upward.

The kick's first-pass authored timing is eight ticks of rock-forward windup, damage on
tick twelve, and ten ticks of recovery, for a twenty-two-tick pose.

**The foal.** Charge and kick only. Its rear amplitude is the kick's, never the stomp's.
Charge damage is nominal; charge knockback is not. The move set is expressed as an
overridable property of the entity, not as a runtime check on entity type, so that adding
a move to the adult does not silently add it to the foal.

**Model generation.** The gallop, the skid, the steep stomp rear and its hock fold, and
the kick's extension are all authored in `models/gen_unicorn_model.py` and
`models/gen_baby_unicorn_model.py` and emitted into the generated `setAngles`. The
generated model files are not hand-edited. The Blender scene is updated in parallel for
preview, and the Blender action remains the reference while `setAngles` is what runs.

**Debug visualization.** Attack volume visualization is required for the initial
implementation, gated behind the repo's existing development/debug convention. The drawn
horn, stomp, and kick boxes must come from the same geometry helpers that real damage uses,
not from duplicated debug-only math, so a visible mismatch is a bug in the attack rather
than in the overlay.

## Out of Scope

**Trample as a fourth attack.** The charge is the trample, with a horn on the front. A
separate trample is either the same animation renamed — which players will not
distinguish — or a genuinely different move, which is the stomp.

**The charge's secondary body hit.** The charge could deal a small hit to anything its
bounding box passes through, on top of the horn's large one, so that a player who dodges
the horn but not the horse still gets clipped. It is cheap and it is tempting. It is left
out because it doubles the hit-set bookkeeping and it muddies the tell the twenty-tick
windup was built to establish. Recorded here so it is not rediscovered as a new idea.

**Calming items and calming effects.** An item or status effect that suppresses the
territorial response, letting a player walk up to a unicorn unharmed. The mechanic it
suppresses is built here, so this is now only one step out rather than two — but what the
item *is* has not been designed, and designing it is not this PRD's job.

**Taming, ownership, and riding.** No ownership concept exists in this codebase: no
taming, no owner UUID, no tameable entity. Territory is written as a property of every
unicorn precisely because there is no wild/tamed distinction to condition it on. When
ownership arrives, exempting a tamed unicorn's owner from its bands is the obvious hook,
and the territorial goal is structured so that the exemption is a predicate rather than a
rewrite.

**Hostility toward players on sight.** Retained solely as a development flag for
exercising the animations, not as the shipped disposition.

**Hostility toward non-undead monsters.** Creepers are excluded deliberately.

**Real four-beat gait.** The gallop is a two-beat rocking-horse gallop. A true
four-beat gallop is not worth the fidelity at sixteen pixels per block.

**Attack animations for the robot and the stick figure.** They share nothing with the
horned entity's pose plumbing.

## Further Notes

### Review clarifications

When multiple target sources are valid, target priority is anger first,
territorial targeting second, and undead hostility third. Anger represents
deliberate harm and may pursue; territorial targeting represents immediate
personal-space defense and lapses when the player retreats; undead hostility is
the baseline ambient hostility toward death. A unicorn already inside an attack
pose completes that pose before switching targets, and target priority is
re-evaluated immediately after the pose ends.

Attacks are non-interruptible once they begin. New anger, territory, or undead
targets may be recorded while the pose is running, but the current pose finishes
against its committed geometry before the next target-selection pass. A rainbow
is different: it is a paired social pose, and if either anchor is interrupted by
damage, target acquisition, or another real threat, both anchors clear their
rainbow pose immediately. Warning-band behavior does not interrupt a rainbow and
is suppressed while the paired rainbow pose is active; crossing into the inner
attack radius does interrupt it.

Territorial behavior is personal-space defense, not ownership of a fixed plot.
The warning and attack bands are measured from the unicorn's current body
position. Territorial targeting is caused by player intrusion, not by a unicorn
idly walking into a player. For each nearby non-exempt player, the territorial
goal tracks previous band state. A player crossing inward into warning or inner
range is intruding. If passive wandering creates overlap, the unicorn first
warns and avoids rather than attacking; if the player remains inside the inner
radius for forty ticks while the unicorn cannot restore space through avoidance,
the overlap becomes territorial targeting.

In the warning band, a unicorn holds its ground, faces the player, and performs
warning animation without advancing. It does not continue idle wandering toward
the player while warning. A player who crosses into the inner radius by their
own intrusion can become a territorial target immediately, even if they did not
spend time in the warning band first. In multiplayer, each unicorn targets the
closest non-exempt player inside its own inner attack radius; alerted herd
members inherit the triggering player unless they personally have a closer
inner-radius trespasser.

Herd membership is radius-based at the moment of alert. There are no persistent
herd ids in this PRD. Foal protection uses the same model: approaching within
four blocks of a foal creates territorial targeting, not anger, for adults
within the twelve-block herd radius. Hurting a foal creates anger through
the normal damage path.

Attack selection remains a pure function of range and relative bearing.
Repositioning is where disposition matters. A territorially targeting unicorn
holds its defended area and uses local turning, short steps, or backing away to
bring the trespasser into a legal front or rear cone at a legal range; it never
closes distance, and the charge's twelve-block maximum range is what stops the
attack itself from becoming a way to close it. Backing away is available to
territory as well as to anger — it is what an alerted herd member stranded in the
four-to-six-block dead band uses, and moving away from a trespasser is not
pursuit. An angry unicorn or undead-hunting unicorn may additionally pursue and
strafe to create legal attack geometry.
Cooldowns are per unicorn, not shared by the herd. Attack-specific cooldowns start
when the pose starts; the global lockout starts when the pose ends.

During charge windup, the unicorn is not rooted. It may make small preparatory
alignment corrections while pawing and lowering its head: turning toward the
target under the normal turn-rate clamp and stepping at up to normal walking
speed to preserve a viable charge lane. These corrections are non-damaging and
slower than pursuit. The heading is snapshotted on the final windup tick, and
charge legality is revalidated then. If revalidation fails, the unicorn drops
into the ten-tick global attack lockout and then reselects. Entity hits never
stop the charge; only terrain, major speed loss, entering swimming or deep
water, or run duration does.

Stomp and kick may make constrained anatomical alignment corrections during
windup. A stomp may continue turning its chest toward a front-cone target under
the normal turn-rate clamp until the forehooves descend. A kick may make a small
hindquarter alignment correction without turning around. These adjustments move
the anatomy; the damage box is never retargeted independently. Damage lands only
in the final forehoof or hindhoof volume on the authored strike tick.

All three attacks use physical attack volumes. They damage every living,
non-exempt entity inside the authored active volume, not only the current
target. Horned entities are currently the only attack-damage exemption, and
charge, stomp, and kick all call a shared attack-exemption predicate so future
ownership, riding, calming, or passenger rules can extend it. Stomp and kick do
not need persistent hit sets in the first implementation because each has exactly
one authored strike tick. If either later gains multiple damaging ticks, it must
adopt the charge's per-pose hit-set pattern before shipping.

All unicorn attack damage is attributed to the attacking unicorn, including
collateral hits against bystanders. Damage attribution records who physically
caused the hit; it does not imply target intent. Ordinary damage-source side
effects such as death messages, kill credit, combat statistics, and retaliation
therefore apply to collateral hits. Territorial targeting and anger are updated
only by their own rules: position and proximity for territory, and damage
received by a unicorn for anger. A unicorn dealing collateral damage to a player
does not by itself create anger, territorial targeting, or special awareness.

Collateral damage does not distinguish hostile, neutral, passive, or player
targets. Villagers, pets, livestock, golems, and other living non-exempt
entities can be hit if they stand in the wrong place, and ordinary retaliation
may follow. Unicorns are therefore not safe automated village guards in this
PRD. Their hostility toward undead makes them useful near a base, but their
attacks are physical volumes with honest collateral risk unless a future
calming, ownership, or guard-mode feature changes it.

Shield blocking and other mitigation are handled through the normal damage
system for the unicorn's damage source. If a shield, invulnerability frame, or
other mechanic fully cancels the hit, the launch or hoof impulse does not apply.
If the hit succeeds but damage is reduced, the impulse still applies. Charge
launch scales with actual impact speed and knockback resistance, not final
damage dealt. Stomp and kick use authored physical impulses, reduced by
knockback resistance, and tuned independently from final damage.

Launch and hoof impulses do not stack additively with existing velocity. A later
successful charge, stomp, or kick may replace or strengthen velocity only where
the new impulse is stronger along the attack direction or vertical component.
Final horizontal and vertical clamps still apply. Fall damage after a charge
remains ordinary Minecraft fall damage; the unicorn owns the horn hit and launch
impulse, not a custom delayed landing damage source.

Undead hostility is expressed through a named unicorn-owned predicate that
initially delegates to `EntityTypeTags.UNDEAD`. Target
acquisition requires ordinary perception: undead and territorial targets are not
acquired through solid walls. Partial obstacles use the engine's ordinary
perception and pathing behavior rather than custom block categories. Territorial
warning may occur across visible barriers, but territorial attack requires a
reachable or physically accessible player. Visible undead may be acquired before
a complete path is proven, but unreachable undead should not produce attacks into
barriers and may be dropped after roughly one hundred ticks of failed pathing or
no meaningful approach progress.

Player-caused anger uses a first-pass duration of six hundred ticks and follows
normal `Angerable` persistence, UUID retention, player-death behavior, dimension
validity, and decay. Logging out, disconnecting, changing dimensions, or dying
does not get a unicorn-specific forgiveness rule in this PRD. Territorial
targeting is live-position state only and clears when the player entity
disappears, unless an attack pose is already in progress, in which case the pose
completes against committed geometry and then cleans up.

Territorial targeting, anger targeting, and active targeting respect ordinary
player targetability rules. Spectator players are ignored. Creative players are
ignored or targetable according to the engine's normal rules for the relevant
targeting path. The always-target-players development flag forces players into
active hostile targeting equivalent to anger pursuit for testing, but it does
not write anger state, persist anger timers, or exercise territorial lapse
semantics.

The PRD does not introduce custom difficulty scaling or a special Peaceful-mode
aggression gate. First-pass damage, cooldowns, radii, and behavior are the same
across difficulties except where the existing Minecraft damage system already
applies difficulty-specific behavior or prevents combat.

Attack gameplay is server-authoritative. Target selection, pose start and end,
strike ticks, damage application, velocity impulses, cooldowns, anger, and
territorial state all run on the server. The client renders from the tracked
pose enum and pose tick counter and does not make gameplay decisions. The shared
pose tick counter counts up from zero for every pose; each pose owns its
duration and interprets the counter as elapsed pose time. Poses end by central
duration cleanup by default, with explicit early-end paths for charge terrain
collision, major speed loss, and failed charge revalidation. Early ends must run
the same cleanup responsibilities as normal ends.

Charge, stomp, and kick require the unicorn to be on ground when the attack
starts. Swimming variants are out of scope. A charge that begins on land may
continue through shallow water or other pass-through terrain that does not
normally stop movement, but entering swimming or deep water ends the charge
early through the normal cleanup path.

First-pass gameplay constants are grouped centrally by concept: territorial
radii and lapse timers, target priority values, attack timings, cooldowns,
damage, launch and impulse caps, and selector geometry. Tests should reference
the same named defaults as the implementation. Adult and foal differences are
expressed through move-set or attack-profile data rather than scattered
entity-type checks. Animation-generation constants may live near model
generation when they are purely visual, but any value that affects gameplay
belongs to the shared gameplay contract.

Attack volume visualization is a developer/debug aid, not a player-facing
feature. It is gated behind the repo's existing debug convention and does not
introduce a new item, command, or tester UI. The visualization must draw from
the same geometry helpers used by real damage. Verification is split by what can
be proven automatically and what requires a human eye: automated tests should
cover every deterministic part of attack geometry and combat behavior that can be
computed without visual judgment, including selector bearings and ranges, pose
phase timing, horn and hoof volume placement from shared helpers, strike tick
activation, per-charge hit-set behavior, damage attribution, attack exemption
predicates, velocity flagging, cooldowns, anger and territory side effects, and
invariants such as the territorial herd radius not exceeding the maximum
territorial charge range. Blender preview plus in-game debug visualization remain
required for animation readability, pose appeal, hoof and horn alignment, gallop
and skid feel, and visible hit-volume agreement, but they are not a substitute for
automated checks where the math is deterministic. Attack selection and priority
logic should be factored into testable helpers rather than buried entirely inside
entity goals; in-world integration tests should cover wiring, damage, velocity
updates, anger and territory side effects, and debug geometry agreement.

The most load-bearing observation in this document is that the charge's recovery
window and the kick's precondition are the same fifteen ticks. The charge is fair because
it leaves the unicorn helpless; the kick is reachable because the charge leaves the
unicorn facing away. Neither was designed to serve the other. Build the charge first, and
the kick will already have a reason to exist.

The second is that territory and anger must stay separate all the way down. It is very
tempting to implement "player came too close" by setting the anger timer, because
`Angerable` is right there and it already targets and alerts. Doing so silently gives the
unicorn pursuit, anger decay, and cross-session persistence — so a player who once walked
past a herd is hunted across the map by creatures that were, a moment earlier, ornaments.
Territory targets and alerts; it does not anger, and it does not pursue.

The observable difference is what the reposition goal is *permitted* to do — both
dispositions have the goal, and only anger's may close distance. And there is a second,
less obvious channel through which territory can learn to pursue: the charge moves the
unicorn a long way downrange, so an unbounded charge is a pursuit vector wearing an attack's
clothes. That is why the charge has a maximum range at all, and why the herd radius equals
it. If a future change raises one, it must raise the other, or territorial unicorns will
begin crossing the field in charge-hops and nobody will connect the behavior to the
constant that caused it.

Three facts about knockback will each cost a debugging session if rediscovered rather than
read. `LivingEntity.takeKnockback` clamps its vertical component to 0.4 no matter what
strength it is handed, so it physically cannot launch anything — a big number buys a long
slide and a small hop, which looks like a hit that didn't land properly. A velocity
written server-side onto a **player** does nothing at all unless the velocity-modified flag
is set, because the client owns player movement and the server only sends a velocity packet
when that flag says to. Mobs will fly; players will stand there. Note that the entity has
*two* such booleans — `velocityModified` and `velocityDirty` — and only the former makes the
tracker send the packet, while `takeKnockback` sets the latter. The hoglin gets all of this
right and is worth reading before writing the launch.

The third is the drag asymmetry, and it is the one that reads as a design failure rather
than as a bug. Horizontal velocity decays at 0.91 per tick and vertical at 0.98, so a
launch's horizontal component evaporates about five times faster than its vertical one. Any
intuition that a "mostly downrange" impulse produces a long flat throw is wrong: it produces
a short shove with no airtime. The arc you want and the velocity that produces it do not
resemble each other. Simulate before tuning — the entire launch section of this document was
once specified backwards, and the symptom would have been an emergent fall-damage mechanic
that silently never fired, sending someone hunting through `computeFallDamage`.

The horn sparkles are the best debugging instrument in this codebase and were built by
accident. Because `hornTip()` re-derives the tip from the same pivot, tilt, and sink the
renderer's matrix uses, a sign error in either one makes the sparkles visibly detach from
the horn. Every new pose that moves the head or the body must keep them attached. If they
drift, the pose's trigonometry disagrees with the pose's matrix, and the attack volumes
that share that trigonometry are also wrong — which would otherwise show up as an attack
that inexplicably misses.

The existing code contains a warning worth heeding before choosing the stomp's rear
angle. The hock fold is `acos(1 - sink / leg)`, and cosine is flat near zero, so every
pixel of hip sink costs several degrees at the hock. Three pixels of sink produced −76°
and read as a dog sitting down; one and a half gives −53°. The stomp's steeper rear
cannot simply be a larger angle fed through that same derivation.

Two of the three attacks are dodgeable in a way Minecraft mobs generally are not, and
that is the point. It also means the strike tick has to be *legible* — the player must
be able to see the hoof come down and understand that that frame was the moment. When an
attack feels unfair, inflate the volume rather than lengthening the window. A longer
window detaches the damage from the frame that caused it; a bigger box just feels
generous.

Finally, and per this repo's standing rule: `compileKotlin` passing will prove the Yarn
names are real and will prove nothing whatsoever about whether the gallop looks like a
gallop. Only `runClient` and a human watching a unicorn skewer a line of zombies can
establish that. Say which of the two you have.
