# Unicorn Modpack — "Restore the Rainbow"

## Problem Statement

I want to play Minecraft with friends on a LAN, but as a unicorn — not wearing a unicorn
skin, and not morphing into one on demand. A unicorn from first spawn to the end of the
game, where being a unicorn actually changes what I can do.

Every existing option fails this in a specific way. Resource packs can only repaint the
player; the rig underneath is still a biped, so a unicorn is a painted Steve. Cosmetic
model mods draw an arbitrary body but do not move the hitbox and do not gate a single
ability, so the unicorn is a costume. Morph mods change the hitbox and grant abilities,
but their entire design centres on *changing* form — the toggle, the identity list, the
UI for picking one. If I am always a unicorn, I am importing a large dependency in order
to switch off its main feature.

Underneath that is a design problem nobody has solved for me. **A unicorn has no hands**,
and Minecraft's whole verb set is hands: mine, place, craft, hold, swing, draw, eat,
climb, row. Mods that put you in a quadruped body either ignore this and render a sword
floating at a wrist that does not exist, or they hand-wave it. I do not want to ignore
it. I want the absence of hands to be the premise the rest of the game is built on.

And I want the world to be *about* something. A pack where I am a unicorn but the goal is
still to kill the ender dragon is a pack where the unicorn is decoration. I want the
species and the objective to be the same idea.

## Solution

**A total-conversion Fabric modpack for Minecraft 1.21.1 in which every player is a
unicorn, magic replaces hands, and the world has been drained of colour.**

The primary audience is a local friends group on a shared LAN or dedicated server. Public
distribution may happen later, but v1 design choices optimise for that group's coherent
long-running world, not for anonymous first-session retention.

This PRD covers the full intended modpack, not only the first playable milestone. Milestones
and spikes may slice the work, but they should not quietly narrow the product described here.

You spawn as a unicorn. There is no human form, no transformation, no toggle, no UI for
picking a shape. The species is not a state the game tracks; it is what a player *is*.

**A unicorn is a body with three ways to touch the world.** Hooves kick soft things
down — wood, sand, gravel — and cost nothing. The mouth carries a single item at a time,
and costs nothing. Everything else is the horn: stone, ore, transformation, healing, war.
The horn costs mana. That hierarchy is the whole early game and it has no tech tree in
it. A unicorn drained to zero mana in a strange land can always kick a tree, and build
back up from there.

Magic is carried as **spell foci** — physical attuned items, slotted into locked hotbar
slots exactly where tools used to sit. Number keys select, clicks cast. It reads as
Minecraft because it *is* Minecraft's input model, wearing new fiction. Ordinary items do
not go in those slots. The mouth is the only early carried-item slot, and it holds exactly
one item, picked up deliberately. Your first magic is **transmutation**: cast on items
lying on the ground and they become other things. There is no crafting table, because a
creature without hands cannot work a grid — until its telekinesis is fine enough. **The
3×3 is a spell you earn.**

The world you wake up in is grey. **Corruption is the default state and colour is the
exception** — every bright thing in the world is somewhere a unicorn has been. Progress
is not a number on a screen. It is the map, and you can see it from a hilltop.

There are five ways to push back the grey, one for each way a person likes to play:

- **Explore.** Ring the bell in an abandoned village, and colour spreads from the square
  where its people used to gather. You cannot fit through a single one of their doors.
- **Fight.** The grey came up through the ruined portals, and each one is an anchor with
  something guarding it. Kill the guardian, break the anchor.
- **Or besiege it.** Never fight at all: encircle the anchor with colour, and its guardian
  starves into dormancy. Every other lane is a siege weapon.
- **Build.** Raise a prism — a multiblock, in the shape of a beacon — and it radiates
  colour outward, permanently. It is also where you respawn. It is home.
- **Collect.** Seven hues, one per band of the rainbow. They are the reagents the
  strongest spells eat, and they are what a prism drinks to deepen its light.

**And bring a friend.** Two unicorns square up, eight to twenty-four blocks apart, and
each channels. The channelling horn blazes — that glow is the invitation, seen across a
valley — and when both are holding, a rainbow arcs between them and everything beneath it
heals at once. It is the fastest verb in the game and a single unicorn physically cannot
perform it. Alone, you have a narrow single-horn beam, slower and thinner, and you are
never locked out.

Mana regenerates slowly everywhere and quickly in colour. **The land you have healed is
the team's shared power supply**, and its extent is what raises everyone's ceiling — so a
friend who joins in month two is not behind, and nobody grinds to catch up. Your
colour-islands are not trophies. They are your larder, your mana, your respawn, and the
only place the night can be skipped.

Because a unicorn is horse-sized, it fits nowhere a person built. It cannot enter a house
or a mineshaft, and caves are miserable, cramped, low-mana wounds rather than loot routes.
So **you do not explore caves; you seal them.** When you want to go down, you bore your
own hall, unicorn-scale, and light it with your own prism. And since the grey is thickest
at depth and mana returns slowest there, nothing stops your descent but arithmetic: *can I
still afford to dig my way home?*

## User Stories

### Being a unicorn

1. As a player, I want to spawn into a new world already a unicorn, so that I never have
   to think about a transformation step or an identity menu.
2. As a player, I want there to be no human form anywhere in the game, so that the species
   reads as a premise rather than a power I could lose.
3. As a player, I want to see other players rendered as unicorns too, so that a shared
   world is consistent.
4. As a player, I want to gallop, rear, and move like a quadruped, so that the body feels
   inhabited rather than worn.
5. As a player, I want my horn to sparkle, so that the source of my power is visible on my
   own body.
6. As a player, I want a third-person view that frames a quadruped well, so that I can see
   the creature I am playing.
7. As a player, I want first person to show something coherent where hands would be, so
   that the illusion does not break the moment I look down.
8. As a player, I want no sword, pickaxe, or bow to render at a hand position, so that the
   game never contradicts its own premise.
9. As a player, I want to jump several blocks unaided, so that a horse-sized body traverses
   terrain a person would have had to climb.

### The three interaction surfaces

10. As a player, I want to kick down wood, sand, and gravel with my hooves at no cost, so
    that a drained unicorn can always begin again.
11. As a player, I want the mouth to carry exactly one item at a time, so that the body's
    limitations are felt and not merely described.
12. As a player, I want mouth pickup to be intentional rather than automatic, so that random
    drops never clog the only physical item slot I have.
13. As a player, I want ordinary items to be kept out of my hotbar, so that the hotbar
    remains a row of attuned foci rather than a hidden backpack.
14. As a player, I want the horn to break stone, ore, and everything harder, so that the
    hardness of a block is the natural gate on my magic.
15. As a player, I want telekinesis to lift whole stacks for mana, so that the free option
    and the costly option extend consistently into inventory handling.
16. As a player, I want to see items float beside my horn when I move them, so that
    telekinesis reads instantly without a tutorial.
17. As a player, I want casting to cost mana while hooves and mouth never do, so that I
    understand the economy without reading a wiki.

### Spells and foci

18. As a player, I want to slot spell foci into my hotbar, so that selecting and casting
    uses the muscle memory I already have.
19. As a player, I want to cast with a click, so that mining and fighting feel immediate
    rather than menu-driven.
20. As a player, I want a break-spell for hard blocks, so that I can gather what hooves
    cannot reach.
21. As a player, I want a place-spell, so that I can build.
22. As a player, I want a bore-spell that carves a passage wide enough for my body, so
    that I can go underground at all.
23. As a player, I want offensive foci, so that combat is mine rather than borrowed from a
    biped.
24. As a player, I want spell foci to be physical items I can craft, drop, store, and lose,
    so that they have weight in the world's economy.
25. As a player, I want to hand a focus to a friend, so that we can specialise and share.
26. As a player, I want higher-tier foci to cost more mana, so that my cheap old
    stone-breaker never becomes worthless.
27. As a player, I want to see a focus's power on its tooltip and in its glint, so that I
    can compare two of them without a wiki.
28. As a player, I want foci found by healing to be better than foci I make, so that the
    pack's central act is also its best reward.
29. As a player, I want to break an obsolete focus down into pigments, so that nothing I
    carry is ever dead weight.
30. As a player, I want no enchanting table or anvil to touch my foci, so that progression
    stays inside the systems the pack actually cares about.

### Transmutation and crafting

31. As a player, I want to cast on items lying on the ground and transform them, so that a
    handless creature can still make things.
32. As a player, I want transmutation to be my only crafting at the start, so that early
    play has its own texture rather than being vanilla with extra steps.
33. As a player, I want to watch a friend transmute, so that making things is a visible
    event in the world rather than a menu I disappear into.
34. As a player, I want to earn a spell that lets me work a crafting grid, so that
    unlocking vanilla crafting is itself a milestone.
35. As a player, I want every vanilla recipe to remain craftable once I have that spell, so
    that the rest of Minecraft's economy opens up at once.
36. As a player, I want hand-built outputs like boats, ladders, beds, rails, anvils, and
    enchanting tables to be unusable or recontextualised rather than silently deleted, so
    that vanilla objects can still become decoration, materials, or transmutation inputs.

### Mana

37. As a player, I want a mana gauge where the XP bar used to be, so that I can read my
    reserves precisely and instantly.
38. As a player, I want mana to regenerate slowly even in corrupted land, so that I am
    never stranded with no way to act.
39. As a player, I want mana to regenerate much faster in healed land, so that colour is
    mechanically valuable and not merely pretty.
40. As a player, I want the team's total healed territory to raise everyone's mana ceiling,
    so that our progress is shared and a late-joining friend is never behind.
41. As a player, I want defeated corrupted creatures to drop mana, so that fighting has a
    resource lane of its own.
42. As a player, I want a dropped mana orb to look like magic rather than like an experience
    orb, so that the pack's most-seen pickup does not read as borrowed.
43. As a player, I want smelting iron not to refill my horn, so that mana comes from the
    world's colour and its creatures, not from a furnace.
44. As a player, I want to see a friend's horn dim as they run low, so that I know when to
    cover them without them having to say so.
45. As a player, I want to know why a spell failed — out of mana, out of reagent — so that
    I can fix it.

### The seven hues

46. As a collector, I want seven pigments, one per band of the rainbow, so that the set is
    inherent to the fiction rather than an arbitrary number.
47. As a collector, I want each hue to be found in particular places, so that my collection
    is a map of where I have been.
48. As a collector, I want hues to be the reagents the strongest spells consume, so that my
    collection is a resource and not a shelf.
49. As a collector, I want to feed hues to a prism to deepen its colour, so that the
    explorer supplies the builder and we need each other.
50. As a collector, I want rare hues in dangerous places, so that the set has a difficulty
    curve.

### The corrupted world

51. As a player, I want to spawn into a world uniformly drained of colour, so that the
    premise is legible in the first five seconds.
52. As a player, I want corrupted land to look and sound dead, so that being in it feels
    like being somewhere wrong.
53. As a player, I want to see a healed region from far away, so that progress is a thing I
    can point at across a valley.
54. As a player, I want the border between grey and colour to be organic rather than
    square, so that the world does not look like graph paper.
55. As a player, I want land to hold a *depth* of colour rather than a yes-or-no flag, so
    that long-held territory is visibly and mechanically stronger than a fresh frontier.
56. As a player, I want healed land to stay healed while I am offline, so that a night away
    does not cost me a week.
57. As a player, I want corrupted regions to contain things worth going in for, so that the
    grey is a frontier rather than a wasteland.

### Healing: explore

58. As an explorer, I want to find abandoned villages standing in the grey, so that
    wandering is rewarded on its own terms.
59. As an explorer, I want to ring a village bell and watch colour spread from the square,
    so that discovery itself is a healing verb.
60. As an explorer, I want to be unable to enter any of the houses, so that the world tells
    me, wordlessly, that it was not built for me.
61. As an explorer, I want activated shrines to remain as landmarks, so that the map
    accumulates a history of where I have been.

### Healing: fight

62. As a fighter, I want ruined portals to be the anchors of corruption, so that the world's
    existing scars explain where the grey came from.
63. As a fighter, I want each anchor to be guarded, so that there is an enemy to find and a
    reason to fight.
64. As a fighter, I want to kill the guardian and break the anchor by force, so that a
    direct player has a direct route.
65. As a fighter, I want a co-op rainbow to serve as a burst finisher on an anchor, so that
    bringing a friend makes the fight better rather than trivial.
66. As a fighter, I want cleansing an anchor to heal its region, so that winning has visible
    territorial consequence.
67. As a fighter, I want anchors to escalate in difficulty, so that combat has a progression
    of its own.

### Healing: besiege

68. As a player, I want a route to an anchor that never requires me to fight it, so that a
    peaceful playstyle is genuinely viable and not merely tolerated.
69. As a player, I want a guardian to feed on the corruption around it, so that starving it
    is a coherent tactic rather than a special-case rule.
70. As a player, I want prisms, shrines, and hues to weaken a nearby anchor, so that every
    other lane doubles as a siege weapon against the same objective.
71. As a player, I want to cleanse a starved anchor at leisure, so that patience is a real
    win condition.
72. As a peaceful player, I want a starved guardian to become dormant rather than die, so
    that the siege route keeps its non-combat promise.
73. As a solo player, I want both the combat route and the siege route available to me
    alone, so that being without friends never closes off a way to play.

### Healing: build

74. As a builder, I want to raise a prism as a multiblock structure, so that construction
    skill converts directly into power.
75. As a builder, I want a bigger prism of rarer materials to radiate further, so that ores
    and hues have a construction sink.
76. As a builder, I want prisms to keep radiating while I am away, so that patience is
    rewarded and I am not obliged to babysit them.
77. As a builder, I want my base to sit inside its own colour, so that home is where my mana
    returns fastest.
78. As a builder, I want to plant a prism underground, so that a deep expedition can
    establish a beachhead.

### Healing: together

79. As a player, I want to square up with a friend and channel, so that the pack's signature
    image is something we make deliberately.
80. As a player, I want my horn to blaze while I channel, so that my invitation is visible
    across a valley without a single line of UI.
81. As a player, I want the rainbow to fire only when both of us are channelling, so that we
    never trigger it by accident while standing around talking.
82. As a player, I want everything beneath the arc to heal at once, so that cooperating is
    dramatically faster than working alone.
83. As a solo player, I want a narrow single-horn beam, so that I am never blocked when my
    friends are offline.
84. As a player, I want to see a friend's rainbow from across the map, so that I know where
    the group is working.

### Underground

85. As a player, I want caves and mineshafts to be painful, cramped, and low-mana routes, so
    that entering them feels like forcing a body where it does not belong.
86. As a player, I want to seal cave mouths from the surface, so that the underground is
    something I answer rather than something I loot.
87. As a player, I want to bore my own halls at my own scale, so that the underground is a
    place I make rather than a place I find.
88. As a player, I want corruption to be thickest at depth, so that descending is genuinely
    dangerous.
89. As a player, I want mana to return slowest in the deep grey, so that the limit on how
    far I dig is whether I can still afford to dig home.
90. As a player, I want vanilla ore distribution to be unchanged, so that diamonds are deep
    in the grey where they belong.

### Combat

91. As a player, I want a horn charge and a hoof kick that cost no mana, so that a drained
    unicorn is never defenceless.
92. As a player, I want the charge to rear the body first, so that the attack has weight and
    a tell.
93. As a player, I want offensive spells that compete with mining for the same mana, so that
    "fight or flee" is a real economic question.
94. As a player, I want vanilla hostile mobs to still spawn, so that the world is dangerous
    from day one.
95. As a player, I want corrupted variants of familiar mobs, so that the grey feels
    different without a whole bestiary being invented at once.

### Death

96. As a player, I want my foci to behave like inventory items when I die, so that they are
    valuable objects in the world rather than protected character flags.
97. As a player, I want my loot, including foci, to drop into my cairn, so that death costs
    something material without deleting progression outright.
98. As a player, I want my death to leave a grey cairn that must be cleansed to open, so
    that recovering my things is a small quest rather than a race against a despawn timer.
99. As a player, I want my death to corrupt the land around where I fell, so that dying has
    a consequence the world can see.
100. As a player, I want deep colour to absorb that corruption almost entirely, so that dying
    at home never destroys home.
101. As a player, I want dying on the frontier to cost the group ground, so that the grey
    stays frightening.
102. As a player, I want to respawn at my last prism, so that the structure I built is also
    where I return.
103. As a player, I want to earn a spell that sets a respawn point anywhere, so that mobility
    is something I unlock.

### Rest, food, and traversal

104. As a player, I want to sleep standing, anywhere, so that a quadruped is never asked to
    tuck itself into a one-block bed.
105. As a player, I want to skip the night only while resting in colour, so that the dark is
    something the grey makes me endure.
106. As a player, I want anyone resting in colour to be able to skip the night for the
     group, so that one friend down a bore hole never holds the server hostage.
107. As a player, I want to graze on grass to feed myself, so that a horse eats like one.
108. As a player, I want grazing in the grey to be slow but possible, so that I never starve
     to death at the bottom of a hole.
109. As a player, I want special foods to grant buffs, so that farming and cooking stay
     worth doing without becoming mandatory.
110. As a player, I want to swim, so that water is crossable from the first day.
111. As a player, I want boats, ladders, vines, minecarts, and rails to be unavailable, so
     that the world's transport was built for hands and it shows.
112. As a player, I want raft, water-walking, and frost-walking as spells, so that water
     becomes a progression gate rather than a wall.
113. As a player, I want levitation and flight as late-game spells, so that verticality is
     something I earn.

### Playing with friends

114. As a host, I want to run a dedicated server, so that my friends can play when I am not
     online.
115. As a host, I want the server to reject clients with a mismatched protocol/content
     version, so that a hitbox-changing mod never desyncs someone into a wall.
116. As a player, I want healing done by anyone to be permanent and shared, so that the
     world is a common project.
117. As a player, I want to see what my friends have healed, so that we can divide the map
     between us.
118. As a player, I want a friend who joins late to be as powerful as we are, so that nobody
     grinds to catch up.
119. As a group, I want a third friend to be useful at an anchor, so that a full party has
     something to do that a pair does not.

### Performance and packaging

120. As a player, I want Sodium and Lithium in the pack, so that a world rendering colour
     boundaries still runs well.
121. As a player, I want the pack to be one file I import, so that I never assemble Fabric
     API and the Kotlin adapter by hand.
122. As a developer, I want to distribute in-progress builds over a local git service or
     shared filesystem, so that my group can test before anything is published.
123. As a maintainer, I want to publish to Modrinth eventually, so that other people can
     play it.
124. As a maintainer, I want mod versions pinned, so that a dependency update never silently
     breaks a session.
125. As a developer, I want the corruption rendering approach settled by a prototype before
     any content depends on it, so that a late failure never forces a rewrite.

## Implementation Decisions

### The player

**Build the player-as-unicorn stack directly rather than depending on a morph mod.** The
"always a unicorn" constraint removes the only thing Identity or Walkers would have
contributed. There is no transformation state machine, no toggle, no form-sync, no
pre-unicorn phase. The player renderer and player dimensions are overridden
unconditionally, for all players, at all times.

**No morph-state to sync.** Because the species is universal and constant, no per-player
"am I a unicorn" flag needs to exist, be tracked, persisted, or networked. This deletes an
entire class of desync bug, which is precisely the class that usually bites hitbox-altering
mods. The pack is required on both server and every client; the server enforces this at
handshake.

**Horse-sized hitbox, roughly 1.4 blocks wide, and the world is designed around it.** A
unicorn cannot pass a 1-wide door, corridor, cave mouth, or mineshaft, and no crouch
narrows a hitbox. Large natural cave mouths are not blocked by invisible walls; caves are
soft-forbidden by bad navigation, hostile geometry, thick corruption, and weak mana return.
This is content, not a defect. Client and server must agree on dimensions at every instant,
so dimensions derive from a single authority consulted identically on both sides.

**Sneak remains careful movement, not a smaller body.** Sneaking may prevent edge falls,
slow movement, or modify future interactions, but it never narrows or lowers the unicorn
hitbox and no crouch animation may imply a smaller collision body.

**Movement is non-human from the first playable.** Unicorns jump higher than a vanilla
player and move slightly faster while sprinting or galloping, but the first values are
conservative until terrain, hitbox, camera, combat, and server sync have been played
together. Movement should help a horse-sized body cross the overworld without replacing
later traversal spells.

**Three interaction surfaces, in a strict free/costly hierarchy.** Hooves break soft blocks
(wood, sand, gravel) at zero cost. The mouth carries one item at zero cost. The horn does
everything else and costs mana. Block hardness is therefore the natural gate on early
progression, and no tech tree is needed to express it. A drained unicorn is never stuck.

**Hoof breaking is tag-driven, narrow, and physical.** Hooves break blocks in a
`hoof_breakable` tag at no mana cost. V1 seeds that tag with logs, leaves, sand, and
gravel. Hoof breaking produces normal block drops and is balanced by a short custom
windup/cooldown rather than alternate loot. Exact timing is playtest tuning.

**The hotbar is an attunement bar, not a backpack.** Locked hotbar slots accept foci in v1,
with baubles and future unicorn equipment deferred until those systems exist. They do not
accept ordinary blocks, resources, food, or tools.
Number keys still select those slots, preserving the input model without implying hands.
The mouth is the only ordinary carried-item slot in the opening game, it holds exactly one
item, and pickup is intentional only. Walking over drops does not fill the mouth.

**The ordinary inventory exists, but early play cannot use it as hidden hands.** The player
inventory data and screen remain available for persistence, debugging, containers, and later
telekinesis progression, but ordinary items do not enter it through walking pickup and
cannot be manipulated in ways that bypass the mouth slot or unlocked spells.

**Normal container interaction waits for telekinesis.** Chests and other containers may
exist in the world, but early unicorns cannot use them as hand-operated storage. Attempts
to open them before the relevant telekinesis capability should fail with clear feedback.

**The attunement bar keeps the normal hotbar shape.** The UI preserves Minecraft's
number-key muscle memory, but locked slots are visually marked and reject ordinary items
with clear feedback. The bar should read as focus attunement, not a hidden backpack.

**The first playable starts with three unlocked attunement slots, but only transmute filled.**
The player begins with a transmute focus already attuned, then uses deterministic onboarding
transmutation recipes to create the break and place foci. Once created, those foci occupy
the other two starter slots. The remaining hotbar positions are visible but locked. Later
progression can unlock more focus capacity. Debug commands may bypass this for testing.
The break/place focus recipes remain available forever so lost starter tools can be
recreated through transmutation rather than recovered through hidden character flags.
Recreated starter foci are identical to the originals; higher-tier foci carry the meaningful
loss and replacement economy later. Starter focus recipes use common corrupted-overworld
materials and do not require healed land, so a player can recover basic verbs before the
first prism exists or after it is lost.

**Intentional mouth pickup uses a dedicated keybind.** Looking at an item entity and
pressing the mouth key picks up one stack if the mouth is empty; pressing it while holding
an item drops that stack. Walking over drops never picks them up. Automatic item pickup is
disabled entirely until telekinesis exists.

**The mouth slot has a small dedicated HUD indicator from the first playable.** It shows
the single mouth-held stack without behaving like a second hotbar. This makes placement
failures, pickup state, and transmutation setup readable without opening inventory.

**The first telekinesis is only a pull-to-mouth assist.** The first playable lets a player
spend a little mana to pull a nearby item stack into mouth range or directly into an empty
mouth slot. It does not move items into inventory, storage, or hotbar slots. Full inventory
telekinesis is a later capability.

**Vanilla item-in-hand rendering is suppressed entirely**, not repositioned. No code path
exists in which a player interacts with a block via a held tool.

**First person shows the body without inventing hands.** Idle view is restrained: a subtle
muzzle edge appears only when the camera angle makes it natural, and the horn tip or horn
glow appears mainly during casting. Hooves are not a default first-person overlay, and
foci are not rendered as hand-held items. A mouth-carried item appears near the lower
centre or side as something held in the mouth. The selected focus is expressed as a small
horn aura or sigil, not as a floating tool.

**The first playable includes minimal sound feedback for core verbs.** Placeholder sounds
are acceptable, but hoof kick, spell failure, channel start/cancel/complete, mouth pickup/
drop, and prism activation must not be silent. Final sound design is a later polish pass.

**The first playable uses readable placeholder VFX, not final signature polish.** Casting,
channeling, transmutation completion, mouth carrying, hoof impact, mana pickup, and prism
activation need clear visual feedback. The final prism/colour-restoration spectacle waits
until the corruption renderer path is settled.

**Feedback strings use localization keys from the start.** V1 may ship English-only text,
but spell failure, locked-slot, mouth-slot, rest, prism, and debug feedback should not be
hardcoded into gameplay code.

**Third-person camera framing is part of the body work.** The first playable must frame the
horse-sized model well enough that movement, kicking, casting, and mouth carrying are
readable. This is not final camera polish, but the default third-person view must not clip
through or awkwardly bisect the quadruped body.

### Magic

**Spell foci are physical attuned items.** They occupy locked hotbar slots, drop on death,
can be traded, and use vanilla item rendering where that does not imply a hand. This buys
the inventory, hotbar, item-stack, and network layers for free, while preserving the core
distinction: a focus is equipped magic, not ordinary carried loot. Container use still waits
for telekinesis where the no-hands premise requires it.

**The starter transmute focus is physical, non-despawning, and indestructible in the first
playable.** It can be dropped and misplaced like a real item, but the initial transmute
focus cannot be destroyed by lava, fire, explosions, cactus, void cleanup, or ordinary item
despawn until death cairns or another recovery rule exists. Operator debug recovery remains
the fallback if it physically exists somewhere unreachable. This protection applies only to
the starter transmute focus; break and place foci are ordinary physical items because they
can be recreated through transmutation.

**Other foci get a longer despawn timer in v1, but not indestructibility.** Non-starter foci
remain valuable physical objects that can be lost or destroyed, but they should not vanish
on the ordinary item despawn timer before death cairns exist. The starter transmute focus is
the only indestructible focus exception.

**Casting reuses vanilla's input model.** Number keys select; clicks cast. No radial menu.
No compose-at-cast-time glyph grammar.

**Foci are tiered items, and mana cost rises with tier.** The obsidian-breaker is expensive
to cast, so the cheap stone-breaker keeps a permanent niche. Low tiers never obsolete, and
"do I carry both?" is a genuine choice rather than a trap. Transmutation can break an
obsolete focus down into pigments.

**The vanilla enchantments component is used as a storage and display format, not as a
gameplay system.** It provides per-item state that is serialised, synced, and tooltip-
rendered, plus the enchanted glint and loot-table integration — all of which "levelling in
place" or a bespoke socket system would otherwise force us to build. Spells read the level
integer and branch; no vanilla enchantment *effects* are inherited.

**Foci are deliberately not enchantable.** Without the enchantability component, an
enchanting table cannot touch them and an anvil cannot combine them, while our own code can
still write enchantments via healing rewards, transmutation, and loot. Progression stays
inside the pack's systems. No hand verbs, no GUIs, no XP currency. *(This is a 1.21.x API
claim and must be settled by compiling, not by trusting a design document.)*

**An enchantment level on a focus is, structurally, a socketed pigment.** The planned v2
socket system therefore lands as content on an existing data structure rather than as a new
subsystem, and it retroactively makes low-tier foci interesting again.

**Transmutation is the first crafting.** Cast on items lying on the ground; they transform.
No GUI, visible to other players, coherent with a handless body.

**Starter transmutation costs mana, but cannot softlock recovery.** The first playable uses
small mana costs even for onboarding recipes so horn magic is costly from minute one.
Those costs must be low enough that slow grey regeneration can always recover the player
into another attempt.

**Failed transmutation consumes neither mana nor ingredients in v1.** Missed targeting,
invalid recipes, and failed recipe matches produce clear feedback but do not spend resources.
Advanced recipes may add stricter failure costs later.

**Valid transmutation completes after a short visible channel.** Inputs are consumed and
outputs appear only when the channel completes. During the channel, particles, sound, and
item motion make world-crafting visible to nearby players. Exact channel timing and
interruption rules are playtest tuning.

**Matched transmutation inputs are locked during the channel.** While a valid recipe is
channeling, the matched item entities cannot be picked up, moved by players, or merged away.
If the channel is cancelled, those same inputs are released unchanged.

**V1 transmutation channels cancel on danger or broken attention.** Taking damage, changing
focus, explicit cancellation, or moving out of cast range cancels the channel. Small normal
movement is tolerated so the action does not feel brittle during onboarding.

**V1 transmutation charges mana only on completion.** A cancelled channel spends no mana and
consumes no ingredients. Later high-tier recipes may introduce upfront or partial costs.

**Starter transmutation recipes are hinted without using the vanilla recipe book.** The
first break, place, and onboarding-prism recipes appear through focus tooltip text,
attunement hints, or another minimal in-game hint. These starter hints are explicit recipes
in the first playable; mystery can return after the base verbs are familiar. The full recipe
book remains out of the first playable.

**The starter transmute focus carries the starter recipe hints.** Because it is the
protected focus, its tooltip or attunement hint is the reliable place to show how to create
or recreate the break focus, place focus, and onboarding prism core.

**Transmutation recipes are data-driven JSON recipes.** They use a custom
`unicorn:transmutation` recipe type, with Minecraft's recipe and data-pack machinery reused
where practical. A recipe matches one or more item stacks lying near the target point,
supports item tags, and may require a catalyst such as focus tier, hue, healed-land state,
or mana threshold. The output is an item stack or item entity replacement in the world. This
keeps early progression tunable without recompiling and makes future pack customization
possible, while preserving the visible world-crafting verb.

**The 3×3 crafting grid is unlocked by a spell.** Until the unicorn's telekinesis is fine
enough to hold nine things at once, there is no crafting table. After it, vanilla recipes
remain craftable, but outputs that contradict the body fantasy are unusable by unicorns or
recontextualised as decoration, materials, transmutation inputs, or prism sinks. Crafting
is thus a progression gate — which almost no pack does, because almost no pack has a reason
to.

**In v1, the crafting-grid spell unlocks from the first anchor cleanse.** After the player
validates the onboarding-prism loop and resolves the first ruined-portal anchor by combat or
siege, a deterministic transmutation chain produces the crafting-grid focus. This makes the
first campaign restoration functionally important and keeps vanilla crafting behind the
pack's core restore-colour verb rather than behind arbitrary material collection. The exact
chain is tunable, but it must not require killing the guardian because siege is an equal
route.

**V1 unlock endpoint is a flag, not craftable content.** In narrow v1 the first-anchor cleanse
flips a single shared, persisted "crafting-grid focus recipe known/available" flag. The
transmute chain that produces the crafting-grid focus and the focus item itself are stubbed
and deferred to the next milestone — v1 does not require the player to obtain or use the
crafting-grid focus. The deterministic contract v1 must satisfy and test is: cleansing the
first anchor sets the flag, the flag persists across reload, and the flag is what gates the
recipe's later availability. This keeps the unlock as the release endpoint and the bridge into
the next milestone without pulling any crafting-grid content into v1.

**The broader spellbook stays unorganised until after narrow v1.** Break, bore, place,
transmute, telekinesis, crafting-grid, heal-beam, rainbow, two attack spells, water-walk,
and jump are the expected early campaign verbs, but narrow v1 only commits to the spells
called out in its release scope. Schools are deferred to v2, at which point the seven hues
become the organising axis retroactively.

**The first playable has break, place, and transmute foci, but not the crafting-grid
spell.** Break, place, and transmute are separate spells from the start, even if the place
focus initially supports only a small block set. The place focus places from the mouth-held
stack; if the mouth is empty, the spell fails with clear feedback. The 3x3 crafting-grid
spell is the first major unlock after the body/input/mana/healing loop has been validated,
not part of the first playable.

**The first prism is an onboarding prism.** It is intentionally cheap and exists to prove
the loop, not final campaign balance. The player starts with transmute, kicks trees, uses
early transmutation on dropped items to create the break focus, the place focus, and then a
basic prism core, places it with magic, and activates the first healed radius. Later prisms
require stronger materials, hues, and more deliberate construction.

**The onboarding prism is a single placed core.** The first playable does not require a
multiblock to create the initial healed area. Beacon-pattern multiblocks begin with
higher-tier prisms after the basic body/input/mana/healing loop is proven.

**Prism activation is deliberate.** Placing a prism core creates the object; a short
activation channel creates the healing source. The activation moment carries the first
colour-restoration visuals and sound, and it prevents accidental activation while moving or
testing cores.

**Prism activation costs a small amount of mana in the first playable.** If the player lacks
mana, activation waits or fails with clear feedback but does not consume or damage the prism
core. Slow grey regeneration must always allow another attempt.

**Prism activation follows the same channel contract as transmutation.** Taking damage,
changing focus, explicit cancellation, or moving out of range cancels activation. A
cancelled activation spends no mana and leaves the prism core unchanged.

**Basic prism benefits apply immediately inside the restored radius.** Once activation
completes, the initial area counts as healed for faster mana regeneration, standing rest,
and respawn. Larger or higher-tier prisms may add growth-over-time later.

**The onboarding-prism recipe remains reusable.** It always produces a small basic prism,
useful for recovery and simple outposts but limited enough that higher-tier prisms still
matter. Cheap prism spam is controlled through radius, source limits, and later progression,
not by making the first recipe one-time-only.

**Overlapping basic prisms do not stack past basic colour depth in v1.** Multiple basic
prisms can expand coverage, but they cannot deepen land beyond the basic tier. Stronger
colour depth comes from higher-tier prisms, hues, anchors, shrines, or later systems.
Basic prisms have no hard minimum spacing in v1; overlap is allowed and the field rule caps
the result.

**The onboarding prism is not storage.** In the first playable it provides colour, faster
mana regeneration, standing rest, and respawn, but it does not act as a chest or inventory
proxy. Storage waits for telekinesis and container rules.

**Healed land modestly extends ordinary item lifetime.** Items lying in healed land last
longer than vanilla despawn in the first playable, giving players room to stage materials
near a prism without adding early storage. This is not permanent ground storage, and the
extension must remain bounded to avoid item clutter and server cost. The extension applies
to ordinary item entities only; mana orbs, foci, and future special entities use their own
despawn and recovery rules.

**Corrupted land keeps vanilla item despawn in v1.** The grey does not accelerate item loss
in the first playable; its pressure comes from mana, visuals, mobs, and lack of safe rest.

### Mana

**Mana replaces the XP bar, and XP orbs become mana orbs.** XP has no job in this pack — no
enchanting table, no anvil. The bar is a continuous horizontal gauge with a numeric readout,
already wired and already positioned above the hotbar. Reusing the orb entity inherits
pickup, magnetism, merging, despawn, sound, and network sync at no cost, and gives the
fighter a mana lane to match the collector's pigments. The armour bar is rejected: it is
twenty discrete icons with no numeric readout, and barding may later want it.

**Mana *is* the player's experience value; the orb is vanilla's, recoloured.** A single
mixin into the orb renderer changes its colour and removes the time-based sine pulse that
makes an XP orb legible as an XP orb at a glance. Everything else stays vanilla. This is
deliberately the cheapest rung that still yields a distinct-looking orb.

**Mana orbs are luminous white in v1, with at most a faint rainbow edge or glint.** White
reads as raw magic rather than as one of the seven pigment hues, which matters because v1
does not track per-orb hue. The pickup effect, pulse, and render treatment must distinguish
it from ordinary XP light without implying a specific colour reagent.

**Only hostile and corrupted conflict grants mana orbs in v1.** Hostile mob kills,
corrupted mob kills, and guardians are deliberate mana-orb sources.
Passive, industrial, and mining XP sources are pruned: furnace and smelting XP, ore-breaking
XP, breeding XP, fishing XP, trading XP, bottles o' enchanting, and advancement-style XP
where it would function as gameplay income. Smelting iron, breeding animals, mining coal,
or running a villager loop should not refill a horn. Peaceful play is supported by healed
land regeneration, prisms, hues, and siege pressure rather than by preserving vanilla XP
economies.

**Per-orb colour is explicitly *not* taken.** Orbs carrying the hue of whatever dropped them
would need extra tracked data on a vanilla entity — a mixin plus injected tracked data,
which is exactly the shape that fights other mods. At that point writing our own orb entity
is cleaner than the mixin, not cheaper. That is the rung where "free" stops being true, and
it is where the idea is set down. See *Still open*.

**Horn glow is the diegetic readout for other players.** The existing sparkle-rate mechanism
scales with the caster's reserves, so a partner running dry is visible across a valley
without any UI.

**Mana regenerates slowly everywhere, quickly in healed land, and slowest in the deep grey.**
Rejecting "no regen in corruption" avoids a bootstrap deadlock in a world that begins wholly
corrupted. The depth gradient is not a separate system; it falls out of corruption being
thickest at depth.

**The team's healed territory sets the shared mana ceiling; individual foci set what you can
do with it.** Progression is therefore split: world-scoped and shared for capacity,
individual and carried for capability. A late-joining friend inherits the ceiling and is
never behind.

**The first playable uses a fixed mana cap.** Healed land changes regeneration rate, not
maximum capacity, until the healing field, persistence, pruning, and multiplayer
synchronization have been validated. The shared healed-territory mana ceiling comes after
that foundation.

**Seven hues, one per rainbow band, are the reagents for top-tier spells** and the fuel a
prism drinks to deepen its colour. Routine casting is never taxed by logistics.

**Hue distribution is thematic but deliberately redundant.** Each hue belongs to a broad
place-family rather than a single biome, structure, mob, or depth band, and every hue has at
least one alternate source so a bad world seed cannot brick progression. Red appears near
heat, combat, ruined portals, and lava. Orange appears in dry, exposed, stony, and sunset
places. Yellow appears anywhere the world reads as open, bright, social, or sun-touched:
plains, flowers, bee country, villages, bell shrines, beaches, and exposed high daylight.
Green appears in growth-heavy places such as forests, jungles, lush caves, and grazing-rich
regions. Blue appears around water, rain, rivers, oceans, snowmelt, and cold wet places.
Indigo appears in depth, night, ancient places, and dense grey. Violet appears in height,
rarity, late anchor tiers, and places that feel magically overcharged.

### Corruption

**Corruption is the world's default state.** Colour is created, shared, server-authoritative,
persistent, and never regresses except at a death.

**The first playable starts fully grey.** It is not a normal world with a test patch. The
first prism creates the first visible colour around home, and that colour must persist
across server restart/reload.

**Healed-ness is a scalar with a few discrete levels** — grey, touched, bright, radiant —
rather than a boolean. This yields gradient borders, gives prisms ongoing work (deepening,
not merely flipping), and lets death-corruption be resisted by established territory with no
"is this a base?" special case.

**The authoritative store is a sparse list of point sources; the dense lattice is a derived
cache.** Every healing verb is radial: a prism is a point with a time-growing radius, a
shrine a point with a fixed one, a cleansed anchor a point covering its region, a rainbow a
point at the arc's centre with a radius of roughly half its span, and a death a negative
point whose magnitude is computed once, at the moment it happens.

This gives a tiny save file, perfectly round organic borders, and retroactive tunability —
change the prism radius formula and the whole world updates. Critically, **prism growth
needs no ticking and no lazy-timestamp workaround**: radius is a function of elapsed time,
which is what a source *is*. The cost is an invalidation path, and unbounded source growth
over long play, which needs pruning.

**Source-list pruning must preserve the colour field.** The authoritative source list is
pruned only when the resulting field is provably unchanged or meaningfully equivalent within
a small tolerance. Nearby same-sign sources may merge when their combined effect remains
equivalent. Death-corruption sources may expire after the affected area has been restored
past their effect. Active prisms, shrines, cleansed anchors, and other major persistent
landmarks remain named and inspectable sources. Pruning runs on save/load or infrequent
maintenance, never every tick, and the derived lattice is rebuilt from the pruned source
list.

**Pruning is not required in the first playable, but the hook is.** With only onboarding
prisms creating sources, full compaction can wait. The save format, source identifiers, and
corruption store must still expose a pruning/compaction hook so later merging, expiry, and
equivalence rules do not force a breaking rewrite.

**The derived cache lives on the 4×4×4 lattice the game already uses for biome storage.**
Four discrete levels is two bits; sixty-four cells per section; sixteen bytes before palette
compression. Sampling and interpolating that lattice yields curved borders. Gameplay queries
and the renderer read only the cache, never the source list.

**Corruption has a vertical dimension and is thickest at depth.** Caves are wounds, best
sealed from the surface rather than navigated. This is not a workaround for the hitbox; it
is the pack's cosmology — the grey came up through the ruined portals.

### Rendering

**Corruption rendering is a Phase 1 spike with a hard decision gate.** Per-block tinting is
the highest-value and highest-risk element in the design: it is the only option that lets a
player see the border between grey and colour from across a valley, and the only one that
touches the chunk-build path Sodium reimplements. The spike answers a single testable
question: *can we drive Sodium's chunk bake from the colour-depth lattice, and re-bake
promptly when a rainbow rewrites it?*

The tint spike passes only if a real client world with Sodium can show a colour boundary
from at least twelve chunks away, apply a healing recolour without relogging or restarting,
show that recolour within two seconds of the healing event, and hold a stable 60 FPS on the
target test machine at a twelve-chunk render distance. If those criteria fail, Phase 1
takes the biome-swap fallback before downstream content depends on visual tinting.

**The fallback is biome swap, and it costs nothing extra.** Because the lattice sits on the
biome storage resolution, the data layout does not change if the spike fails — only the
renderer does. Corrupted and healed land become genuinely different biomes with different
foliage, water, and block palettes, healed by a server-side biome swap. Fully data-driven,
unbreakable by Sodium.

**Nothing downstream of Phase 1 may assume the tint approach.** Every healing lane expresses
its result as "these sources now exist"; the renderer decides what that looks like.

**Performance mods are a day-one constraint, not a later integration.** Sodium and Lithium
ship in the pack. Retrofitting Sodium compatibility onto a vanilla-renderer implementation is
the failure mode this decision exists to prevent.

### The five lanes and the anchor

**Anchors are ruined portals; shrines are village bells.** Repurposing vanilla structures is
not a stopgap — it is thematically correct and it yields free density, placement, and
variety across every biome and depth. Ruined portals supply the origin story: the grey came
through them. A village bell is outdoors, central, and literally a *call*; ringing it spreads
colour from the square while the unicorn stands unable to enter a single house. Pillager
outposts and temples supply guarded anchors and pigment caches. Bespoke structures are added
only after an anchor fight has been played.

**One anchor, two routes, both available solo and paired.**

- *Combat route.* Kill the guardian, break the anchor by force. After v1, a co-op rainbow
  over the anchor is a burst finisher, not a bypass.
- *Siege route.* The guardian feeds on the corruption around it. Encircle the anchor with
  prisms, shrines, and hues; the guardian starves into a dormant non-combat state; cleanse
  the anchor at leisure.

The siege route makes the builder, explorer, and collector lanes into siege weapons against
the fighter's objective. The five lanes are not five parallel progressions — they are five
ways to apply pressure to the same thing.

**In v1 the siege is powered by basic-prism colour field alone.** The full-campaign phrasing
above — "prisms, shrines, and hues" — describes the eventual siege. Narrow v1 defers the hue
economy and treats shrines as pre-placed exploration landmarks, not deployable siege tools,
so the v1 siege weapon a solo player actually holds is the colour field they raise by ringing
the anchor with onboarding/basic prisms. Colour field from a nearby exploration shrine
contributes passively if the anchor happens to sit within its reach, but the player cannot
place or feed shrines, and hue feeding and campaign prism multiblocks are out of the v1 siege
loop entirely. The guardian's starve condition is therefore defined in v1 as a single
quantity — colour-field coverage around the anchor — which is what the automated siege-
coverage tests assert and what keeps "completable solo by siege" honest against the deferred
hue economy.

**The first post-prism anchor is a surface ruined portal with a small clearing arena.** It
uses one guardian, no minions, and a deliberately slow pulse rhythm. The site should be
close enough to reach after the onboarding prism, but far enough that extending colour
toward it matters. This first anchor teaches the whole loop plainly: fight the guardian or
starve it, wait out the anchor pulse, then cleanse the ruined portal. Later anchors can
escalate through underground arenas, minions, faster pulses, deeper corruption, bespoke
structures, and special resistances.

**Siege progress is measured by colour coverage in a visible anchor ring.** The first
anchor exposes a readable siege radius around the ruined portal. Prisms, shrines, hues, and
other healing sources contribute by healing land inside that ring; siege does not count the
number of placed objects. If enough of the ring is healed and remains healed for long
enough, the guardian's starvation meter rises until it becomes dormant. This keeps the rule
fictional and visual: the guardian feeds on grey, so healed land starves it. The
implementation should read from the colour-field/source model rather than maintaining a
separate object-count system.

**First-anchor dormancy is sticky once earned.** Before starvation completes, siege progress
can stall or slowly decay if the ring falls back into grey. Once the starvation meter fills,
the guardian stays dormant until the player cleanses the anchor, even if nearby colour
sources are later removed or disrupted. Later anchor tiers may introduce unstable dormancy,
but the first anchor treats a completed siege as a real win.

**First-anchor cleansing is one uninterrupted channel through the pulse rhythm.** After the
guardian is killed or made dormant, the player targets the ruined portal's anchor core and
channels a cleanse. The anchor continues to emit a visible and audible corruption pulse on a
slow fixed rhythm; if the pulse lands during the channel, the attempt is cancelled without
spending the full cleanse cost. The first anchor requires one clean uninterrupted channel,
so the player succeeds by starting just after a pulse. Later anchors may retain partial
progress, add safe positions, use co-op rainbow as a faster finisher, or vary pulse rhythms,
but the first anchor keeps the rule legible.

**The first guardian is a leash-bound portal warden.** It stays near the ruined portal
rather than chasing the player across the world. Its first combat pattern teaches spacing,
line of sight, and interruption: slow corruption bolts, clear attack tells, and occasional
short-lived corruption patches in the clearing. A hit interrupts channeling and pressures
mana, but the fight does not require swords, melee weapon logic, or a hand-based combat
loop. The player beats it with early offensive horn magic and positioning around the arena
edge. The tether also supports the siege fiction: the guardian is bound to the anchor it
feeds from.

**Spark bolt is the first required offensive focus.** Before the first anchor, the player
unlocks a simple low-damage, mid-range horn projectile with visible travel time, a clear
mana cost, and readable impact feedback. It damages corrupted mobs and the portal warden,
but it is not a mining tool, not a block breaker, and not the whole ranged combat upgrade
path. Break, place, and transmute foci should not become accidental weapons; spark bolt
exists to make the first combat route playable while leaving later combat foci room to
define richer builds.

**Spark bolt is an early defense spell, not only an anchor key.** It damages hostile mobs
generally, with bonus or required effectiveness against corrupted entities. By default in
v1, it does not damage passive animals or other players. Neutral mobs, bosses, and future
modded hostile categories need explicit rules before broad content expansion, but the first
implementation should make spark bolt understandable as "small hostile-targeting horn
damage" rather than a spell that only works on one bespoke enemy.

**Spark bolt unlocks from a post-prism transmutation recipe.** After the onboarding prism
is active, minor corrupted mobs become the first combat resource. The player transmutes a
basic focus ingredient, ordinary early materials, and one small corruption shard or
equivalent drop into the spark bolt focus. Combat players get shards faster from minor
corrupted mobs. Peaceful players can gather the same shard more slowly from non-combat
corruption crusts or grey splinters near corrupted patches, ruined portal outskirts, or
cave mouths. This makes the first anchor not be the player's first combat interaction,
keeps strict no-kill siege viable, and avoids shrines, hues, rare structures, Nether
materials, or End materials as prerequisites.

**One simple minor corrupted mob exists before the first anchor.** It spawns outside the
first anchor arena in grey territory or near corruption crusts after the onboarding prism is
active. Its job is narrow: provide the faster combat source of the small corruption shard
and give players a safer target for spark bolt practice before the portal warden. It should
not harass the onboarding base aggressively, and it does not appear as a minion in the first
guardian fight.

**The first minor corrupted mob starts from an altered vanilla baseline.** The first
implementation should use familiar movement and AI with corruption-specific presentation:
grey desaturation, coloured cracks or leaks, shard drops, particles, sounds, and at most one
simple behavior tweak. It must not read as a bare reskin or placeholder, but fully bespoke
corrupted creatures can wait until spark bolt, spawning, drops, and first-anchor combat are
proven.

**The first minor corrupted mob uses a zombie-like baseline.** It should be a predictable
ground threat that teaches spark bolt timing without introducing skeleton-style ranged duels
or spider-style climbing and low-profile hit issues. Movement can be slower than a vanilla
zombie if needed, and spark bolt may briefly stagger it to make the first combat resource
loop readable for a horse-sized player.

**The first anchor cleanse unlocks the crafting-grid focus.** Cleansing the first ruined
portal heals a meaningful region around it and unlocks the next body-verb milestone: fine
telekinesis expressed as a 3x3 crafting-grid focus. The reward is not raw vanilla loot as
the headline. The headline is that the map changes and the unicorn can now perform a kind
of careful magical manipulation that was impossible at spawn. In v1, the first anchor gives
no direct mana payout or material loot payout; combat and siege routes grant the same world
restoration and shared recipe unlock.

**The crafting-grid focus is unlocked as a recipe, not directly granted.** The first anchor
cleanse reveals or enables a deterministic transmutation recipe for the crafting-grid focus.
The player still makes the focus through transmutation using post-anchor materials,
including a recoverable or repeatable component from cleansed-anchor progression. This keeps
the anchor as the gate while preserving transmutation as the way new magic becomes physical.
The recipe must support multiplayer groups and later joiners; one cleanse must not create a
single irreplaceable focus for one player only.

**A cleansed anchor becomes a permanent regional colour source, not a respawn point.** When
the first anchor is cleansed, the ruined portal's negative corruption source is removed and
a stable positive source is added in its place. Its restored region should be larger and
more consequential than the onboarding prism's radius, so cleansing a world scar visibly
changes the map even if nearby prisms are later moved. Unlike prisms, cleansed anchors do
not set player respawn or serve as home infrastructure; their role is campaign-scale
territory restoration.

**Cleansed ruined portals remain inert landmarks in v1.** Cleansing an anchor may transform
the ruined portal visually into a coloured, glassy, overgrown, or otherwise healed scar, but
it does not restore vanilla Nether travel and does not allow the frame to be lit as a normal
portal. This preserves the existing v1 decision that the Nether and End are disabled or
inert, while leaving cleansed anchors as future hooks for a later corruption-themed
reinterpretation of dimensions.

**The onboarding prism gives local guidance to the first anchor.** After activation, the
first prism should reveal or imply the direction of a nearby first-tier ruined-portal anchor
through in-world feedback rather than a map, quest log, or global marker. A faint directional
pulse, distant grey surge, or simple anchor-sense ping are acceptable expressions. The
selection logic must prefer a reachable surface anchor and avoid making the first campaign
objective depend on water travel, vertical travel upgrades, or hostile terrain that the
bootstrap kit cannot reasonably cross.

**The first-tier anchor is guaranteed or normalized near spawn.** The first campaign anchor
uses ruined-portal aesthetics and fiction, but it should not trust arbitrary vanilla portal
placement. World generation may create a special first-tier portal variant near spawn, or
select a nearby candidate and normalize its clearing, reachability, and arena readability.
Later anchors can lean harder on natural ruined-portal variety; the first one must be
reliable enough to tune, test, and find.

**The anchor core is guardian-locked until resolution.** While the guardian is active, the
core cannot be broken, cleansed, exploded, or bypassed by terrain manipulation. Attempts to
interact with it should produce clear feedback: the tether flares, the core rejects the
action, and the player learns that the guardian must be killed or starved first. Once the
guardian is killed or dormant, the core becomes cleanse-channelable rather than physically
breakable by hooves or ordinary mining. "Break the anchor" is the combat fiction; magical
cleansing is the actual objective verb.

**The first anchor allows terrain play, but the core rapidly corrupts blocks that cheese
it.** Players may place blocks, dig cover, and reshape the edge of the clearing; building is
part of Minecraft and should remain a valid way to prepare. The immediate core and guardian
tether area, however, should visibly corrupt temporary player blocks that would seal,
smother, pillar-lock, or trivialize the encounter. Rapid corruption is preferred over broad
placement denial because it teaches that the anchor is actively pushing back. The guardian's
slow bolts may arc, splash, or reposition within its leash enough that a simple dirt wall is
not a complete solution.

**The first guardian resets only after full disengagement.** If every engaged player leaves
the clearing or leash area for a short grace period, the guardian returns to the anchor and
regenerates to full health. It does not passively regenerate during active combat. This
prevents kiting and half-dead permanent bosses without punishing normal dodging,
repositioning, or multiplayer roles inside the arena. Siege starvation is tracked
separately; stepping away from combat does not erase siege progress unless colour coverage
itself drops.

**Siege feedback is diegetic, with debug numbers for tuning.** Normal play should show
starvation through the anchor and guardian rather than through a progress bar: a dimming
core tether, slower or weaker idle pulse, faded bolt colour, visible starvation cracks, and
a dormant posture when the meter completes. The visible siege ring and healed/grey contrast
should make the player's territorial work readable. Debug or admin commands should expose
coverage percentage, starvation meter, and dormancy state so the system can be tuned and
tested without guessing from visuals alone.

**Basic prisms alone can siege the first anchor.** The first peaceful anchor route should
not depend on bell shrines, hues, or later exploration economy. A player who has completed
the onboarding prism loop can build and place enough basic prisms to heal the visible siege
ring and starve the first guardian. Bell shrines and hues may accelerate siege or become
important for later anchors, but they are not prerequisites for the first anchor's no-kill
route.

**Bell shrines are discovered village bells, not crafted infrastructure.** A shrine begins
as a naturally generated village bell in a village-like point of interest. The player cannot
pick it up, craft it, or relocate it into a base. The exploration lane therefore rewards
finding the old world rather than extending the builder lane with another placeable colour
source. Placed bells made through later crafting or loot are decoration unless explicitly
converted by a future ritual.

**Shrine candidates are detected from village structure and bell context.** A bell becomes
eligible only when it belongs to a generated village or accepted abandoned-village variant,
is outdoors or in an open central gathering space, and has not already been activated.
Detection should prefer Minecraft's village/point-of-interest data where it is reliable,
then validate nearby structure context with simple spatial checks: roads, meeting area,
village blocks, and enough open space for a horse-sized player to approach. A lone bell in a
loot chest, player base, or copied block palette must not become a free shrine.

**The first shrine implementation uses abandoned existing villages rather than bespoke
structures.** Villages in corrupted land should read as emptied, grey settlements: no active
villager economy, no usable house interiors for unicorns, and no guaranteed loot loop. The
bell square is the important space. Bespoke shrine ruins can be added later if natural
village density, biome coverage, or readability is poor, but the first pass should answer
whether repurposed villages carry the fantasy on their own.

**Bell activation is a horn-and-bell channel from outside the doorway problem.** A
horse-sized player activates a shrine by targeting the bell and holding a channel at close
range from an outdoor approach. The horn rings the bell magically; the unicorn does not need
hands, a rope, a GUI, or a human-sized interior. Taking damage, changing focus, explicit
cancellation, or moving out of range cancels the channel. A cancelled activation spends no
mana and leaves the shrine eligible.

**Shrine activation costs attention, not rare materials.** The first exploration shrine
costs a moderate amount of mana and no hue reagent. The cost should be high enough that
arriving exhausted in the grey may require waiting, grazing, or retreating to colour, but
low enough that discovery is the main achievement. Later shrine tiers or special village
types may ask for a matching hue, but ordinary bell shrines are not collector gates.

**Activated shrines create fixed colour sources.** A shrine adds a named, persistent,
positive source at the bell square with a fixed radius and fixed colour depth. Unlike a
prism, it does not grow over time, does not set respawn, does not accept hue feeding, and
does not become storage or home infrastructure. Unlike a cleansed anchor, it does not remove
a negative world scar. It is a landmark: found once, rung once, healed forever.

**Shrine radius is wider than an onboarding prism but shallower than an anchor cleanse.**
The target feel is a village-sized patch of colour: the square, roads, nearby fields, and
some surrounding approach terrain, large enough to be visible from a hill and useful as a
travel rest stop. It should not replace campaign prisms as a way to colour a base, and it
should not make a cleansed anchor's regional restoration feel small. Exact radius and depth
remain tuning values, but the ordering is fixed: onboarding prism < bell shrine < cleansed
anchor for area consequence.

**Shrine healing is vertically modest.** A bell shrine primarily heals the surface
settlement and immediate approach. Its source should affect a limited vertical band around
the village rather than drilling deep into caves beneath it. This keeps the exploration lane
from solving the underground mana problem by accident. Deep work still belongs to bore
spells and underground prisms.

**Shrines are yellow-leaning without becoming hue faucets.** Bell shrines belong to the
yellow theme of daylight, social spaces, and villages. In v1, activation grants colour, a
landmark, and travel utility only: no pigment payout, no material payout, and no optional
reward roll. Later shrine tiers may add one-time hue-weighted rewards after the hue economy
exists, but ordinary bell shrines must not become repeatable pigment farms.

**Shrines contribute to siege only through the colour field.** If a shrine's fixed source
overlaps an anchor's visible siege ring, it helps starve the guardian exactly as any other
healing source does. There is no separate "nearby shrine" counter and no special anchor
shortcut. This preserves the rule that siege reads from healed coverage, while letting
explorers matter by discovering useful terrain.

**Activated shrines remain visibly rung landmarks.** After activation, the bell, square,
and nearby village pieces should change state: colour returns, the bell gains a persistent
glow or ribbon, and the village becomes a named source in debug/inspection tools. The bell
should still be ringable for feedback or navigation flavour, but it must not create more
sources, deepen the field repeatedly, or pay repeated rewards.

**Shrine state is explicit saved world state.** The world persists shrine identity,
activation state, source id, and activation time. The source list remains authoritative for
healing, but shrine state must survive block/entity reloads and support debug repair if a
bell is broken, regenerated, or migrated. Operators need commands to list shrine candidates,
inspect activation, force activation/deactivation, and rebind a shrine to a replacement bell
block.

**Discovered anchors can starve while players are away.** Once the first anchor has been
found or initialized, siege progress does not require a player to stand nearby. If the
visible siege ring remains sufficiently healed, the starvation meter can advance over
server/world time while players build, explore, or log off. This should be implemented from
source-field state and timestamps or checkpoints, not by constantly ticking every anchor.
Returning players need clear diegetic feedback if the guardian became dormant while they
were away.

**Anchor lifecycle is explicit saved state; siege coverage is derived.** The world should
persist anchor identity, discovered or initialized state, guardian alive/killed/dormant
state, starvation meter and timestamps, cleanse completion, reward unlocks, and which
anchor is the guaranteed first-tier anchor. It should not persist a separate list of siege
objects or placed contributors. Coverage comes from the colour-field/source model at the
anchor ring. Debug or admin commands must be able to inspect and repair anchor state so a
bad entity, block, or migration bug cannot strand campaign progression.

**Neutralizing the guardian is the cleanse (v1).** Reaching `guardian killed` (combat) or
`guardian dormant` (siege starvation) is terminal and equivalent: either one directly fires
cleanse completion — the restored region plus the shared crafting-grid recipe-unlock flag.
There is no separate player-triggered cleanse step in v1; the two routes are symmetric by
design. The explicit v1 anchor transition table:

- `undiscovered` → `discovered/initialized` : a player finds or the world initializes the
  guaranteed first anchor.
- `discovered` → `guardian killed` : players defeat the guardian in combat.
- `discovered` → `guardian dormant` : the siege starvation meter completes over server/world
  time while the ring stays sufficiently healed (advances even with no player nearby).
- `guardian killed` and `guardian dormant` are both terminal-neutralized and both fire
  `cleanse complete` on entry.
- `cleanse complete` (entry action) : mark restored region, set the shared recipe-unlock flag,
  record reward unlocks. Sticky — never re-fires, never pays twice.
- Debug commands may force any transition (locate, force guardian state, reset, recompute
  coverage, spawn/despawn guardian, force/revoke unlock) under permission gating.

All transitions are deterministic and covered by automated lifecycle/persistence tests
(each edge, sticky reward, persistence across reload).

**The first anchor is shared world progression.** The guaranteed first-tier anchor belongs
to the world or LAN team, not to individual players. Any player can discover, fight, siege,
or cleanse it, and cleansing it unlocks the crafting-grid focus recipe for the shared
progression state. Individual players still craft and attune their own focus, and late
joiners must be able to access the unlocked recipe without replaying a private tutorial
anchor.

**First-anchor debug commands are required.** Admin or debug tooling must be able to locate
the guaranteed first anchor, inspect lifecycle state, force guardian state, reset the anchor,
recompute siege coverage, spawn or despawn the guardian, and force or revoke the
crafting-grid recipe unlock. These commands need permission gating, but they are part of the
milestone rather than optional polish because anchor bugs can strand world progression.

**First-anchor numbers are tuning ranges, not fixed PRD constants.** The design should name
the fields and target feel: a short overland trip from the onboarding area, a slow pulse
with a readable tell, a cleanse channel that fits between pulses when timed well, a siege
duration that rewards patience without asking players to AFK, and guardian health that one
spark-bolt user can finish. Exact radius, seconds, damage, coverage threshold, starvation
rate, and mana costs should remain configurable tuning values validated in client play.

**The first anchor is balanced solo first.** Guardian health, bolt cadence, siege threshold,
starvation time, and cleanse channel length must all be completable by one player with the
post-onboarding kit. Co-op should make the encounter faster and more forgiving through split
attention, recovery, and rainbow cleanse acceleration, but it should not introduce a
required mechanic for the first anchor. Later anchors can lean harder into co-op-specific
pressure once the baseline loop is proven.

**Full co-op rainbow is not part of the first anchor.** The first anchor must be completable
with the solo cleanse path. The anchor milestone still exposes integration hooks for later
channel acceleration, two-player interruption, and future rainbow validation, but the
baseline anchor loop must not wait on the full co-op system or the solo heal beam.

**First-anchor multiplayer scaling is light.** Guardian health and siege coverage
thresholds stay fixed regardless of player count. With multiple players present, the
guardian may switch targets more intelligently, punish obvious channel attempts, or apply
slightly more interruption pressure, but it should not gain a large health multiplier. The
first anchor should welcome LAN friends without making the encounter feel worse because
they joined.

**The first anchor has no special death penalty before death cairns are designed.** A failed
combat attempt may reset the guardian after disengagement, and the player still has to
recover according to the current respawn and item rules, but the anchor does not add a
bespoke death punishment in this milestone. Placed prisms and valid siege progress remain
world state. Death-corruption and cairn cleansing are deferred to their own design pass so
the first anchor can prove combat, siege, and cleansing without stacking unresolved systems.

**A rainbow cannot be cast while anyone is being hit**, since both participants must be
channelling and neither can tank. The guardian must therefore be resolved before the anchor
cleanse, but resolved does not mean killed: the combat route kills it, and the siege route
starves it dormant. Once the guardian is down or dormant, the anchor itself pulses
corruption on a rhythm that breaks a channel it lands on; positioning and timing are the
puzzle. Solo, the single-horn beam channels slower and eats more pulses.

**Campaign prisms are multiblock structures on the beacon pattern.** Above the onboarding
core, prism size and materials set the radius. They radiate permanently, without ticking.
They are the default respawn point. They work underground, which is what makes a deep
expedition survivable.

**Basic prisms do not require open sky.** The onboarding prism works indoors and
underground from the start, so v1 does not teach a rule that contradicts later deep
beachhead play. Underground danger is preserved through radius, depth pressure, mana return,
and material progression rather than sky access.

**Prisms can be removed or moved, but only deliberately.** Breaking a prism requires a
magic interaction, not casual hoof damage. When a prism is removed, its source stops
contributing and the field is immediately recomputed from remaining sources. If no source
covers the area, it returns to grey. Slow colour decay is deferred.

**If a respawn prism is invalidated, respawn falls back immediately.** Removing,
invalidating, or obstructing a player's current respawn prism clears that custom respawn and
falls back to vanilla world spawn with clear feedback. Later prism networks or portable
respawn spells can add nuance; v1 keeps the rule direct.

**Guardians use one scaling archetype in v1, not one bespoke creature per tier.** Higher
tier anchors escalate through abilities, visuals, corruption depth, arena context, pulse
timing, minions, and resistances before they escalate through entirely new mobs. This keeps
the first implementation focused on proving the anchor loop, while leaving bespoke guardian
creatures as later content once the loop has been played.

### Combat

**Offensive foci plus a free melee.** A horn charge and a hoof kick cost no mana, extending
the free/costly hierarchy into combat so that a drained unicorn is never defenceless. The
charge rears the body first — the rear animation already exists and is the natural windup.
Offensive spells draw on the same mana pool as mining, making "fight or flee" an economic
question.

**The first playable includes a zero-mana hoof kick, but no offensive foci.** The hoof kick
is emergency defense, not a primary combat build. Damage, knockback, windup, and cooldown
are tuning values. Mana combat arrives in the combat milestone after the body/input/mana/
healing loop has been validated.

**Vanilla hostile mobs to start; corrupted presentation before corrupted mechanics.** The
first playable uses vanilla hostile mobs with a lightweight corrupted visual treatment:
tint, overlay, emissive eyes, or texture variant. Their AI, health, damage, pathing,
spawning, and drops remain vanilla unless explicitly routed to mana orbs. Mechanical
corrupted variants and bespoke creatures come later.

### Death, rest, and traversal

**Drop foci with the rest of the loot, leave a grey cairn.** Foci are inventory items, not
protected character progression. The grave marker is built into the mod rather than imported:
a cairn that must be cleansed before it opens. This turns recovery into a small quest instead
of a race against a despawn timer, and it keeps the pack free of a third-party content mod in
a design whose stated rule is to have none.

**The first playable uses vanilla death drops.** Foci drop normally in the first playable;
death cairns, death-corruption, and cleanse-to-recover arrive after the core healing field
is proven.

**The mouth-slot carried item drops on death (v1).** The mouth slot is the handless
creature's hands, and its contents are ordinary carried items, not a privileged keep slot. On
death it drops with the rest of the inventory under vanilla death-drop rules rather than
surviving respawn, so v1 adds no keep-inventory carve-out. This is deliberately distinct from
disconnect: on disconnect nothing is lost and the carried item rides along with the player's
persisted mouth-slot state, whereas death is an actual loss event and applies vanilla loss
semantics.

**Death corrupts a radius, attenuated by the colour depth already present.** Deep colour
absorbs it; frontier colour is reclaimed by the grey. Home is safe without any "is this a
base?" check. Respawn is at the last prism; a later spell sets a respawn point anywhere.

**The first playable supports narrow last-activated prism respawn.** Activating a prism sets
that player's respawn point to the prism. Last activated wins. If the prism is invalid or
obstructed, respawn falls back to vanilla world spawn. No cairn, death-corruption, or
portable respawn spell is included in this milestone.

**Unicorns sleep standing, anywhere.** Resting in colour offers the night skip; resting in
the grey never does. Anyone resting in colour can skip for the group, so a friend deep in a
bore hole never vetoes it. The group's ability to skip the dark therefore depends on someone
holding territory.

**Standing rest replaces beds from the first playable.** Beds are unusable by unicorn
players. Standing rest is always physically possible, but only healed land grants night
skip. In corrupted land, resting shows the posture and feedback only; it grants no recovery
benefit and does not skip the server night. In healed land, standing rest can skip night for
the group.

**Grazing feeds a unicorn anywhere grass grows, slowly in the grey.** This mirrors the mana
rule and prevents starvation deadlock underground. Special foods remain as buffs, keeping
farming worthwhile without making it mandatory.

**Grazing is a short stationary action.** V1 uses a narrow `grazeable` tag seeded with
grass blocks, short grass, and tall grass. Grass-block grazing does not destroy the block by
default; short and tall grass may be consumed. Flowers, crops, hay, special foods, and buffs
are deferred. Hunger and mana remain separate resources.

**Swimming works. Boats, ladders, vines, minecarts, and rails do not.** Native multi-block
jump replaces climbing. Raft, water-walking, and frost-walking are spells; levitation and
flight are late-game spells. Water and verticality are therefore progression gates rather
than walls, and the map opens as the spellbook does.

**Swimming uses the existing unicorn animation stack with vanilla mechanics.** Water is
crossable from day one. The custom swim animation, water-depth detection, swim ramp, and
model sink are presentation, not a new traversal system. Boats, ladders, vines, minecarts,
and rails are unusable by unicorn players from the first playable.

**The basic bore spell is a surface-cut spell, not normal mining.** It creates a 3-wide,
3-high unicorn-passable path and places no free light. Its cheap mode is for open-air or
mostly open terrain cuts. Before casting, the spell samples the surrounding volume using
terrain-mass block tags and an openness threshold. If the route is materially enclosed,
especially by stone, dirt, sand, gravel, clay, mud, or similar earth blocks, the cast is
blocked or upgraded to an expensive covered-bore spell. The implementation does not track
whether a block was naturally generated or player-placed.

### Packaging

**Distribution is phased.** During development, a dedicated server plus a matching client
pack, distributed over a local git service or shared filesystem, with the server rejecting
mismatched clients by a declared protocol/content version handshake. The handshake covers
the required mod ids and versions plus the unicorn mod's own protocol/content version; it
does not attempt full asset hashing in v1. Publication target: a Modrinth `.mrpack` with
pinned mod versions.

**The first playable includes the simple handshake.** The server rejects clients missing the
unicorn mod or using a mismatched unicorn protocol/content version. Full asset hashing and
complete modpack verification wait for packaging.

**Handshake match rule (v1: exact-match, pinned).** The server accepts a client only when the
client's unicorn protocol/content version string equals the server's exactly, AND every
required mod id in the server's list is present on the client at its pinned version. Any
missing required mod, extra version drift on a required mod, or unicorn protocol/content
mismatch is a rejection. No semantic-range or ">= minimum" comparison in v1 — the pinned pack
means every participant runs identical builds, so exact equality is the whole contract.
Rejection returns a named-mismatch disconnect message identifying which check failed (missing
mod id, mod version mismatch, or unicorn protocol/content mismatch). This is a deterministic
contract and is covered by automated tests (accept-on-match, reject-on-each-failure-mode).

**Extras are allowed, not policed (v1).** The handshake enforces only the required-mod list
and the unicorn protocol/content version. A client running additional mods not on that list
— a client-side minimap, an accessibility overlay, a shaderpack — is not rejected for the
extras alone. Those additions are unsupported, meaning the pack makes no promise they work
and offers no help if they break, but they cannot desync shared progression as long as they
do not touch the enforced protocol, so v1 tolerates them rather than trying to police every
client. This keeps rejection reserved for the mismatches that actually corrupt shared state.

**The server is authoritative for all gameplay outcomes; the client only presents (v1).**
Corruption and colour are already server-authoritative; v1 extends the same rule to the rest
of the runtime contract. Mana totals, spell success and failure, mouth-slot contents, focus
selection, and prism/anchor/shrine lifecycle transitions are decided on the server. The
client may predict motion and play immediate audiovisual tells for responsiveness, but it
never owns an outcome: a predicted cast that the server rejects (insufficient mana, invalid
target, wrong lifecycle state) is reconciled to the server's result. This is what makes the
best-effort two-client sync tests meaningful and keeps a mispredicting or modified client
from diverging shared state.

**Disconnect resolves to a safe server state; reconnect rebuilds from the server (v1).** A
client that drops mid-action does not leave partial effects: any in-progress channel or cast
is cancelled server-side with no half-applied result, and the player's mouth-slot contents
persist with them through the versioned persistence path rather than dropping into the world.
On reconnect the client reconstructs current shared state — corruption field, anchor and
shrine lifecycle, recipe unlocks, its own mana and mouth-slot state — from the authoritative
server, so a reconnecting player always sees the world as it actually is, not as it was when
they left.

**Beyond Sodium, Lithium, Fabric API and the Kotlin adapter, no third-party mods in v1.**

**Sodium is the hard renderer gate; Lithium ships from the start.** The first playable is
accepted only under the intended pack with Sodium, Lithium, Fabric API, and the Kotlin
adapter installed. Sodium compatibility is the critical rendering gate. Lithium blocks
acceptance only if it causes behavior, sync, AI, or world-state bugs.

**The generated-model pipeline is retained.** Blender-authored geometry compiled to Kotlin by
the existing generator scripts remains the source of truth for the unicorn body.
Regeneration, not hand-editing, is how the model changes.

**The unicorn mod is Kotlin from the start.** Java remains acceptable for mixin interop when
it is materially simpler, but the project should not begin in Java and migrate later. The
first playable uses the Blender-to-Kotlin generated model pipeline even if the geometry is
placeholder-quality.

**Debug commands ship behind operator permission.** Developer-only commands may grant/remove
foci, set mana, inspect mouth state, place/remove/list corruption sources, rebuild the
derived lattice, inspect prism state, and force renderer/cache refreshes. They are
unsupported survival tools and may change between versions, but they are available in
packaged builds for LAN administration and bug diagnosis.

**Source-list debug commands are part of first-playable acceptance.** Because player-facing
map and compass tools are deferred, operators must be able to list, inspect, and remove
corruption sources while validating prism placement, persistence, and renderer refresh.

## First Playable Milestone

The first playable milestone is a narrow vertical slice, not a miniature version of the
whole campaign. It must prove the body/input/mana/healing loop before anchors, guardians,
hues, death cairns, cave systems, full telekinesis, offensive foci, crafting-grid access,
or co-op rainbows are built.

It includes:

- Always-unicorn player rendering, horse-sized hitbox, modest unicorn movement, basic
  third-person camera framing, and minimal first-person body cues.
- Locked attunement hotbar for spell foci. Baubles are future-compatible slot content, not
  v1 accepted items.
- Suppressed vanilla held-item rendering.
- Hoof breaking for the narrow `hoof_breakable` tag, with normal drops and a short
  windup/cooldown.
- A zero-mana hoof kick against mobs.
- One-item intentional mouth pickup/drop on a dedicated keybind, with automatic item pickup
  disabled.
- Minimal pull-to-mouth telekinesis assist.
- Mana replacing XP, including the bar, basic regeneration, and recoloured vanilla XP orbs
  routed as mana orbs.
- A fixed mana cap, with faster regeneration in healed land.
- The starter transmute focus, already attuned and protected from destruction.
- One break focus, enough to gather what hooves cannot.
- One place focus that places from the mouth-held stack.
- Explicit starter transmutation recipes for break focus, place focus, and onboarding prism
  core, performed on item entities in the world.
- A cheap onboarding prism built through hoof, mouth, transmutation, and place-focus verbs.
- Persistent corruption state using sparse point sources and a derived 4x4x4 lattice cache.
- Full-world corruption from spawn, with the onboarding prism creating the first colour.
- Narrow last-activated prism respawn.
- Normal survival pressure: hostile mobs, hunger, grazing, night, and standing rest in
  healed land.
- Vanilla hostile mobs with lightweight corrupted visual treatment and mana-orb drops.
- Vanilla swimming mechanics using the existing unicorn swim animation stack.
- Boats, ladders, vines, minecarts, rails, and beds disabled for unicorn players.
- Two-client server validation, including the simple protocol/content version handshake.
- Debug commands behind operator permission.
- The Phase 1 corruption renderer decision, using the acceptance criteria above.

It excludes anchors, guardians, hues, death cairns, death-corruption, cave sealing, the
crafting-grid spell, offensive foci, full inventory telekinesis, custom swim physics,
water-walking, raft spells, frost-walking, levitation, flight, and the co-op rainbow until
the foundation has been played in a real client.

### First playable acceptance criteria

The first playable is accepted only when a two-client server session can complete the
onboarding loop end to end under the intended v1 pack: Sodium, Lithium, Fabric API, and the
Kotlin adapter installed.

The session must demonstrate that a player can spawn as a unicorn, move with the
horse-sized hitbox, use the camera without obvious clipping, kick `hoof_breakable` blocks,
intentionally pick up and drop mouth items, use the starter transmute focus to create break
and place foci plus an onboarding prism core, use break and place foci, build and activate
an onboarding prism, see colour restored, reload the server with that colour still present,
regenerate mana faster in healed land, rest standing in healed land to skip night, graze to
survive hunger, and survive normal hostile pressure with hoof kick available.

Both connected clients must agree on unicorn rendering, hitboxes, locked hotbars,
mouth-slot state, focus selection, mana state, prism activation, respawn assignment, and the
corrupted/healed visual boundary.

### First playable manual test script

1. Start a dedicated server with the intended v1 pack and connect two clients.
2. Confirm both players spawn as unicorns with horse-sized collision and no vanilla held
   item rendering.
3. Confirm the world is corrupted from spawn and both clients see the same grey/healed
   boundary after changes.
4. Kick a `hoof_breakable` block and confirm the hoof windup, sound, normal drops, and
   multiplayer sync.
5. Pick up and drop an item with the mouth key; confirm walking over drops does not pick
   them up and the mouth HUD updates.
6. Use the starter transmute focus to create the break focus, place focus, and onboarding
   prism core from explicit hinted recipes.
7. Use break/place foci and confirm place uses the mouth-held stack.
8. Place and activate the onboarding prism; confirm mana is spent only on completion and
   interrupted activation leaves the core unchanged.
9. Confirm healed land grants faster mana regeneration, standing rest night skip, prism
   respawn, and modestly extended ordinary item lifetime.
10. Restart the server and confirm prism source data, healed colour, respawn assignment,
   and debug source-list commands still work.
11. Kill a vanilla hostile mob with corrupted presentation and confirm mana-orb behavior.
12. Validate grazing, swimming animation with vanilla swim mechanics, disabled boats/
   ladders/vines/minecarts/rails/beds, and zero-mana hoof kick under normal survival
   pressure.

### First anchor acceptance criteria

The first anchor milestone is accepted only when a solo player can complete the first
guaranteed ruined-portal anchor after the onboarding prism by either combat or siege, and a
two-client server session can smoke-test shared state, synchronization, and co-op hooks.

The session must demonstrate that the onboarding prism gives local in-world guidance to a
reachable first-tier anchor; the anchor arena is a surface ruined portal with a readable
clearing, one leash-bound portal warden, no minions, a visible siege ring, and a pulse rhythm
with clear audiovisual tells; the anchor core rejects break, cleanse, explosion, and bypass
attempts while the guardian is active; and player-placed cheese blocks near the core or
tether visibly corrupt fast enough that terrain can help without solving the encounter.

The combat route must demonstrate that a post-prism spark bolt focus can be unlocked through
transmutation, using either a faster minor-corrupted-mob shard or a slower non-combat
corruption crust/splinter source; spark bolt damages hostile mobs, is especially effective
against corrupted entities, does not damage passive animals or players by default, and lets
one player defeat the portal warden without swords, hand-held weapons, or passive guardian
regeneration during active combat.

The siege route must demonstrate that basic prisms alone can heal enough of the visible
anchor ring to starve the guardian, that starvation progress is based on colour coverage
rather than object counts, that progress can continue while players are away after the
anchor is discovered, and that completed first-anchor dormancy is sticky until cleanse.
Normal play feedback must be diegetic, while debug commands expose coverage percentage,
starvation meter, dormancy state, and lifecycle state.

The cleanse and reward flow must demonstrate that, once the guardian is killed or dormant,
the anchor core can be cleansed by one uninterrupted solo channel timed between pulses; pulse
interruption cancels the attempt without spending the full cleanse cost; the anchor exposes
the guardian-resolved and pulse-interruption hooks that a later co-op rainbow will reuse; the
cleansed anchor removes its negative source, becomes a permanent positive regional colour
source without respawn behaviour, remains an inert non-Nether landmark, and unlocks a shared
crafting-grid focus recipe rather than directly granting a single focus.

Persistence and recovery must demonstrate that anchor identity, first-anchor selection,
guardian state, starvation state, cleanse completion, reward unlocks, and the resulting
colour source survive server restart. Operator/debug commands must be able to locate the
first anchor, inspect and repair state, force guardian state, reset the anchor, recompute
coverage, spawn or despawn the guardian, and force or revoke the crafting-grid recipe
unlock.

### First anchor manual test script

1. Complete the first-playable onboarding loop through onboarding prism activation.
2. Confirm the onboarding prism gives local in-world guidance toward a reachable first-tier
   ruined-portal anchor without opening a map, quest log, or global marker.
3. Travel to the anchor and confirm the surface clearing, visible siege ring, leash-bound
   portal warden, clear pulse tell, and inert protected anchor core are synchronized across
   two clients.
4. Attempt to break, explode, cleanse, or bypass the core while the guardian is active;
   confirm rejection feedback and tether flare.
5. Place blocks near the core/tether to create cover and to attempt cheese; confirm ordinary
   terrain play remains possible at the edge while trivializing blocks rapidly corrupt.
6. Gather a small corruption shard from a minor zombie-like corrupted mob and separately
   gather one from a non-combat corruption crust or grey splinter.
7. Transmute the spark bolt focus from the post-prism recipe and confirm the recipe does
   not require shrines, hues, rare structures, Nether materials, or End materials.
8. Use spark bolt on a hostile mob, a corrupted mob, a passive animal, and another player;
   confirm the intended target rules, feedback, mana cost, and shard loop.
9. Complete the combat route solo: fight the portal warden with spark bolt, confirm no
   passive health regeneration during active combat, leave until it resets, then return and
   defeat it.
10. After guardian death, attempt the cleanse channel at a bad pulse timing and confirm the
   pulse cancels the attempt without full cost; then time the channel correctly and cleanse
   the anchor.
11. Reset the anchor with debug commands, then complete the siege route without killing the
   guardian: place enough basic prisms to heal the siege ring, inspect coverage/starvation
   debug output, leave the area or restart/log off long enough for away progress, return, and
   confirm sticky dormancy.
12. Cleanse the dormant anchor and confirm the negative source is removed, a permanent
   positive regional source is added, the portal remains inert, no respawn point is set, and
   the crafting-grid focus recipe unlocks for shared world progression.
13. Restart the server and confirm anchor lifecycle state, guardian resolved state,
   dormancy/cleanse state, colour source data, inert portal state, and recipe unlock persist.
14. Connect a second client or late joiner and confirm the shared recipe unlock is available
   while each player still needs to craft and attune their own crafting-grid focus.
15. Confirm the anchor exposes the debug or integration hooks needed for a later co-op
   rainbow to accelerate post-resolution cleanse while respecting pulse interruption.

### Exploration shrine acceptance criteria

The exploration shrine milestone is accepted only when a player can find an abandoned
village in corrupted land, activate its bell from an outdoor horse-sized approach, and
create a persistent fixed colour source that is mechanically distinct from a prism.

The session must demonstrate that shrine candidates come from generated village context
rather than player-placed bells; eligible bells are reachable without entering one-block
houses; activation uses a cancellable horn-and-bell channel with clear audiovisual feedback;
cancelled activation spends no mana and grants no reward; successful activation spends the
configured mana cost, marks the shrine activated, and adds exactly one named source at the
bell square.

The healed result must demonstrate the intended role ordering: wider than an onboarding
prism, smaller than a cleansed anchor, fixed rather than growing, surface-biased rather than
deep-cave-cleansing, no respawn assignment, no storage behaviour, no hue feeding, no
pigment reward, and no repeatable reward. If the shrine overlaps an anchor siege ring, starvation contribution must
come only from the resulting colour-field coverage.

Persistence and recovery must demonstrate that shrine activation state, source id, and debug
inspection survive server restart. Operator/debug commands must be able to list candidates,
inspect an activated shrine, force activation or
deactivation, remove/rebuild its source, and rebind state to a replacement bell if world
generation or block loss invalidates the original bell.

### Exploration shrine manual test script

1. Generate or locate a corrupted village with a candidate bell and confirm no player-placed
   bell nearby is treated as a shrine.
2. Approach the bell as a unicorn and confirm the route does not require entering a
   one-block doorway or using a human interaction.
3. Start shrine activation, then cancel it by moving away, changing focus, explicit cancel,
   and taking damage; confirm no mana spend, no source creation, and clear feedback.
4. Activate the shrine successfully from the outdoor approach and confirm the bell rings,
   colour spreads from the square, mana is spent on completion, and the shrine cannot be
   activated for a second source or repeat reward.
5. Inspect the source with debug commands and confirm it is named, fixed-radius,
   fixed-depth, non-growing, non-respawn, and surface-biased.
6. Compare the healed footprint against an onboarding prism and a cleansed anchor test
   source to confirm the intended size ordering.
7. Place or initialize an anchor whose siege ring overlaps the shrine footprint; confirm
   siege coverage changes only according to the healed field, with no shrine-count shortcut.
8. Restart the server and confirm shrine state, source data, activated visuals, and debug
   commands still agree across two clients.
9. Break or replace the bell with operator tools in a test world, then use debug repair to
   rebind or deactivate the shrine without corrupting the source list.

## V1 Release Scope

V1 is narrow. It is the first coherent LAN-playable release, not the full campaign. It
ships only the systems needed to prove the unicorn body, the no-hands interaction model,
the corruption field, one campaign anchor, and one exploration shrine.

The first-playable, first-anchor, and exploration-shrine manual test scripts are v1 release
gates. If any required step fails in the intended dedicated-server pack with two connected
clients, v1 is not ready.

Automated tests are required wherever v1 behavior can be made deterministic and practical to
run repeatedly. At minimum this covers source-field math, transmutation matching, versioned
persistence codecs, anchor lifecycle transitions, config validation, and any client/server
state sync that can be exercised without subjective visual judgment. Dedicated-server
startup and protocol/content mismatch rejection need automated smoke coverage. Automated
two-client sync tests are best-effort in v1, not a release gate: where the harness supports
them they should cover mouth-slot state, mana state, focus selection, prism activation,
anchor lifecycle state, shrine activation state, and recipe unlock visibility, but the
two-client manual scripts remain the actual gate for cross-client behavior. Persistence
round-trip tests must cover prisms, anchors,
shrines, recipe unlocks, player attunement state, and mouth-slot state. Automated renderer
smoke checks, such as screenshot or pixel checks that a grey/healed boundary renders and
updates under Sodium, are best-effort in v1, not a release gate: they can prove the tint
changes across the boundary but cannot judge readability, so where the harness supports them
they act as a regression tripwire only, and the manual Sodium gate remains the real blocker.
Manual gates remain
for irreducible client validation: renderer readability under Sodium, camera/body feel,
animation legibility, audio/visual timing, and two-client play flow.

V1 includes:

- The full first playable milestone and its acceptance criteria.
- The first guaranteed ruined-portal anchor, completable solo by combat or siege.
- Spark bolt, the minor corrupted mob/shard loop, and the non-combat shard fallback needed
  for the first anchor.
- First-anchor cleansing as shared world progression.
- The shared crafting-grid focus recipe unlock from first-anchor cleansing.
- Late-joiner support for core v1 progression: new players spawn with the starter
  transmute focus, inherit shared recipe unlocks, and can recreate starter foci through
  transmutation without operator help.
- Exploration bell shrines in generated abandoned villages.
- No active villager economy in v1 corrupted villages; shrine villages are landmarks and
  healing sites, not trading hubs.
- Operator/debug repair tools for corruption sources, prisms, anchors, first-anchor
  guidance state, shrines, protocol mismatch, recipe unlock state, and an explicit reset for
  persisted state whose declared shape a build cannot load.
- Basic data versioning for persisted v1 state: corruption sources, lattice cache version,
  prisms, anchors, shrines, recipe unlocks, player attunement state, and mouth-slot state.
  LAN v1 does not promise full automatic migration across breaking builds, but saved data
  must declare its shape. The read-side rule splits derived state from authoritative state.
  Derived cache state, such as the lattice cache, is regenerated silently from its sources on
  any shape or cache-version mismatch, since it is disposable by definition. Authoritative
  progression state, such as anchor lifecycle, prisms, shrines, recipe unlocks, player
  attunement, and mouth-slot state, fails loud rather than silently: on a shape it cannot
  handle the whole server refuses to start and logs a clear version-mismatch error instead of
  booting with an authoritative slice missing, which would let a group play on top of a hole
  and diverge shared progression. An explicit operator/debug command is the only
  path to reset mismatched authoritative state to defaults, so destructive recovery is always
  a deliberate admin choice.
- Dedicated server support as the v1 acceptance target, validated with two connected
  clients. Integrated LAN hosting may work, but it is not the primary validation path.
- LAN-only packaging with pinned versions for Fabric API, Kotlin adapter, Sodium, Lithium,
  and the unicorn mod, distributed through a shared filesystem or local git service.
- LAN admin notes covering install/run steps, protocol mismatch diagnosis, operator repair
  commands, and intentional constraints such as the horse-sized hitbox and disabled
  hand-based verbs.
- Basic redundant feedback for gameplay-critical states: spell failure reasons, anchor
  pulse timing, channel cancellation, low mana, shrine activation, and prism activation must
  not be visual-only. Full accessibility settings are post-v1.
- Normal Minecraft keybinding entries for v1 actions such as mouth pickup/drop, rest,
  explicit channel cancellation, and debug-only test actions where relevant.
- Configurable v1 tuning values: datapack JSON for content shape such as transmutation
  recipes, tags, and generated-source definitions where appropriate; server config for
  global balance numbers such as mana costs, regeneration rates, healing radii, channel
  timings, cooldowns, siege thresholds, starvation rates, guardian health, and item lifetime
  extensions.

V1 does not include using the crafting-grid focus after it is unlocked. The unlock is the
release endpoint and the bridge into the next milestone. Crafting-grid use, normal
container telekinesis, hand-built output recontextualisation, and broader vanilla recipe
access are post-v1 work.

V1 also excludes campaign prism multiblocks, seven-hue economy, hue feeding, death cairns,
death-corruption, full inventory telekinesis, co-op rainbow, solo heal beam as a general
restoration tool, water-walk, raft, frost-walk, levitation, flight, deep bore upgrades,
basic bore, baubles, later anchor tiers, bespoke guardian variants, public Modrinth
packaging, public-facing documentation, public minimaps, custom dimensions, Nether
progression, and End progression.

## Out of Scope

**Morphing, shapeshifting, or any second player form.** No human form exists. Notably, a
"shrink to fit in caves" spell is ruled out on these grounds — it would reintroduce
shapeshifting through the back door, and caves being closed to us is the point.

**A compose-at-cast-time glyph grammar.** Spells are discrete foci with fixed effects.
Combinatorial spellcrafting would become the pack's identity in place of the corruption
theme. A plausible v2; the focus-as-item model does not preclude it.

**Sockets.** Deferred to v2, where they land on the enchantment-component data structure
already shipped, with the seven hues as the organising axis.

**Vanilla progression.** The Nether, the End, and the ender dragon are not the objective.
In v1, the Nether and End are disabled or inert. Ruined portals are corruption anchors, not
travel devices. End portals either do not generate, are inert, or are visibly corrupted/
incomplete. No required focus, prism, hue, crafting-grid unlock, anchor cleanse, or core
progression recipe may require Nether-only or End-only materials, mobs, structures, or boss
drops. Those dimensions may return later only as reinterpreted corruption content.

**Custom dimensions and multi-stage boss encounters.** Anchors are guarded and escalate; they
are not phased bosses with bespoke arenas.

**PvP balance.** Unicorns are not designed to duel, and stealing foci from another player is
not a supported mechanic.

**Iris and shaderpacks.** Sodium is required; shader compatibility on top of a custom
world-tint is a second compatibility surface and not a v1 goal.

**Armour, elytra, and capes on a quadruped.** No biped equipment rendering. Barding is a
possible future use of the armour bar, which is why mana does not take it.

**Enchanting tables, anvils, and XP-as-XP.** The enchantment *component* is used; the
enchantment *machinery* is not.

**Boats, ladders, vines, minecarts, rails, beds, and vanilla caving.** These may remain
craftable objects, decorations, materials, or transmutation inputs, but they are
deliberately unavailable as ordinary verbs to a horse-sized, handless body.

**Hand-painted art.** Textures remain generator-produced placeholders until the mechanics are
proven.

**A kitchen-sink pack.** Every added mod multiplies the compatibility surface against a mod
that rewrites the player.

**Player-facing minimaps and territory overlays in v1.** Progress should be visible in the
world first. Debug source commands exist for operators, but no player-facing minimap,
territory map overlay, or compass-to-prism system is part of v1.

## Further Notes

**Phase 1 exists to answer one question, and it may change the pack.** If per-block tinting
proves unworkable under Sodium, the fallback is not a lesser version of the same thing —
biome swap produces a differently-coloured world rather than a desaturated one, and the art
direction shifts with it. Everything downstream is written to be indifferent to which wins,
but the pack's screenshots are not. Do not build healing lanes against a rendering approach
that has not passed its gate.

**The riskiest thing in this document is not the unicorn.** It is the intersection of a
custom player renderer, a non-standard player hitbox, a world-wide colour effect, and a
mandatory Sodium. Any three of those are routine. All four together is where packs die. Two
things mitigate it: the hitbox and renderer have no morph-state to sync, which removes the
usual source of desync; and the colour effect has a data-driven escape hatch.

**The depth-pressure loop was not designed; it emerged.** Corruption is thickest at depth,
mana returns slowest in the grey, and boring costs mana. Nothing therefore limits a descent
except whether you can still afford to dig your way home — and the answer to that is a prism,
planted deep, as a beachhead. Every piece was already implied by an earlier decision. Resist
the urge to add an explicit depth mechanic on top; it is already there.

**The single-horn solo beam is a balance dial, not a feature.** It exists so a friend logging
off cannot block progression. Slow enough that players want to coordinate; fast enough that a
solo session is not pointless. Expect it to be the most-argued number in the pack.

**Source-list growth is the sleeper performance problem.** Every death appends a negative
source, forever. Prisms accumulate. A LAN server over years is a lot of discs. Pruning —
merging fully-absorbed sources, expiring old death-marks once their radius is re-healed — is
not optional, and it is easier to design now than to retrofit.

**Verification cannot be done by compiling.** Per the project's own conventions, a successful
build proves the Yarn names are real and nothing else. Whether the hitbox feels right,
whether the grey border reads from a hilltop, and whether the anchor pulse rhythm is tense or
merely irritating are answerable only by running the client and looking. The co-op verbs are
answerable only by two people running it at once. Budget for that; it is the only test that
matters for feel, rendering, and multiplayer experience.

**Deterministic behaviour still needs automated tests.** Manual release gates do not replace
automated coverage for rules that can be asserted without judging feel. Future implementation
plans should include automated tests for recipe matching, locked hotbar and mouth-slot
contracts, item pickup rules, mana source pruning, corruption source-list and lattice
derivation, persistence serialization and data versions, protocol/content handshake
validation, anchor and shrine lifecycle state machines, debug
command state changes, and v1 inclusion/exclusion rules. Client screenshots and two-client
manual scripts remain the acceptance gates for camera feel, rendered colour boundaries,
audiovisual legibility, movement feel, anchor timing feel, and real multiplayer UX.

**Siege coverage testing is deferred to its implementation phase (deliberate).** Because the
siege coverage→starvation numbers (ring geometry, threshold, coverage formula, starvation
rate) are unpicked playtest tuning in v1, this PRD sets no siege test contract. The phase that
builds siege coverage owns its own test decision. This is an intentional carve-out from the
automated-testing policy above, not an oversight — recorded so it is not mistaken for a silent
gap during planning.

**The horse-sized hitbox will generate bug reports that are actually design.** "I can't get
into my house" is working as intended. Say so in the pack description, before the first
player finds out the hard way.

### Future design work

The first-playable pass deliberately closes the bootstrap loop. These are the later-campaign
design decisions that should guide the next implementation plans. They are intentionally
less numeric than the milestone sections above; exact radii, timers, costs, and drop rates
remain playtest tuning.

**Later anchors escalate the same loop, not a new loop.** The first anchor teaches combat,
siege, pulse timing, and cleanse reward. Later anchors keep those four verbs and increase
pressure through arena context, corruption depth, pulse variation, guardian abilities,
minions, and resource requirements. They do not abandon the solo/no-kill contract; every
required anchor tier must still have a combat route and a siege route. Co-op rainbow,
shrines, hues, and higher-tier prisms make the later routes faster, safer, or more efficient,
but they must not become hidden requirements unless that anchor is explicitly optional
challenge content.

**Anchor tiers are world scars with regional themes.** Surface ruined portals remain the
baseline. Later tiers may include buried portals in thick grey, drowned portals near oceans,
mountain portals exposed to storms, fortress-like ruined sites, and overgrown portals inside
abandoned settlements. The arena theme changes the approach, sightlines, hazards, and hue
associations; the objective remains guardian resolution followed by cleansing the core.
Custom structures are allowed after the first anchor only when vanilla ruined-portal
placement cannot carry the tier's readability.

**Guardian escalation is archetype-plus-modifiers.** V1 uses one portal warden archetype.
Later anchors add modifier packages before adding bespoke bosses: minion caller, shielded
until nearby corruption knots are cleansed, mobile tether within a wider arena, pulse
accelerator, hue-resistant shell, terrain-corrupting bolt, and anti-channel pressure. A new
guardian creature is justified only when a tier's fiction or silhouette cannot be expressed
as a modifier on the warden.

**Later siege gets stricter by asking for deeper colour, not more object counting.** The
anchor ring still reads the colour field. Higher tiers may require more of the ring covered,
a minimum colour depth, multiple separated ring sectors, or sustained coverage across
several pulse cycles. The implementation must never count "number of prisms" or "number of
shrines"; if a shrine, hue, prism, or rainbow matters, it matters because it changed the
field the guardian feeds from.

**Dormancy becomes less stable only after the first anchor.** The first anchor's dormancy is
sticky once earned. Later anchors may slowly wake if the siege ring collapses, may require a
brief cleanse window after dormancy, or may resume pulsing at a weakened rhythm, but they
must communicate that instability diegetically before the player commits to the cleanse.

**Later shrines remain found landmarks, not crafted colour sources.** Basic bell shrines
prove whether abandoned villages carry the exploration lane. If they do, later shrine
content should add special village conditions before bespoke structures: storm bells,
orchard bells, frozen bells, buried bells, cliff bells, or market-square bells. Player-placed
bells remain decoration unless a later ritual explicitly converts one, and that ritual
should be expensive enough that it reads as building a shrine, not moving a discovered one.

**Shrine progression is about routing and hue flavour.** Advanced shrines may reveal a
nearby anchor, point toward a same-hue landmark, deepen an existing village source, or grant
a one-time hue-weighted reward. They should not become repeatable pigment faucets, portable
respawn points, storage, or base infrastructure. Their job is to make wandering valuable and
to create travel rests that can incidentally support sieges.

**The seven hues are items, reagents, and prism fuel, not seven XP tracks.** Hues are
physical pigment items with normal stack, drop, storage, trade, and transmutation behavior.
They are consumed by high-tier focus recipes, top-tier spell casts, focus breakdown, and
prism feeding. A player does not have a red level or a violet level; the team's colour
progress is still the world field, and hues are the rare materials that let the team bend
that field harder.

**Every hue has a primary fantasy and at least two practical sources.** Red comes from heat,
combat, ruined portals, and lava-adjacent corruption. Orange comes from dry exposed stone,
badlands-like places, sunsets, and weathered ruins. Yellow comes from daylight, villages,
flowers, bees, beaches, and bell shrines. Green comes from forests, jungles, lush caves,
grazing-rich terrain, and living growth. Blue comes from rivers, rain, oceans, snowmelt, and
cold wet places. Indigo comes from depth, night, ancient structures, dense grey, and
underground anchors. Violet comes from height, rarity, overcharged magic, late anchors, and
dangerous skyward places. Each hue must have at least one structure/source route and one
terrain or mob route so a bad seed cannot block progression.

**Hue acquisition is mostly one-time or bounded.** Hues may appear as structure rewards,
anchor rewards, shrine side rewards, rare mob drops, corruption-node cleanses, or
transmutation products from local materials. They should not be farmable from ordinary
passive loops, furnace loops, villager loops, or automated mob grinders. Repeatable sources
need low rates, local danger, or world-state costs so high-tier magic stays tied to travel
and restoration.

**Higher-tier prisms are beacon-pattern multiblocks.** The onboarding prism remains a
single core. Campaign prisms use a core plus a pyramidal or beacon-like base, with material
quality setting maximum radius and hue feeding setting colour depth. The multiblock must be
readable as a built object in a unicorn-scale base or bore hall, and it must not require
one-block interior access, GUI manipulation, or hand-only placement.

**Prism growth is source math, not ticking.** A campaign prism source stores activation time,
tier, fed hues, owner or team metadata where needed, and multiblock identity. Radius and
depth are derived from those fields and elapsed world time. Removing or invalidating the
multiblock removes or downgrades the source and rebuilds the field. Growth-over-time is
therefore cheap, restart-safe, and inspectable through the same source debug tools as the
onboarding prism.

**Hue feeding deepens before it expands.** Feeding a prism first raises local colour depth,
mana regeneration, death-corruption resistance, and siege usefulness inside its existing
footprint. Larger material tiers increase the possible radius. This keeps hue feeding from
being just "more circles" and makes a fortified home meaningfully different from a chain of
cheap outposts.

**Underground prisms are allowed but pressured.** They work without open sky. At depth,
their radius or growth may be lower, activation costs may be higher, and indigo-heavy
feeding may be especially useful, but the rule should be expressed through corruption
pressure and materials rather than a ban. A deep prism is the intended answer to "can I dig
home?", not an exploit.

**The crafting-grid focus is the first careful-telekinesis milestone.** The first anchor
does not hand out a focus; it unlocks a repeatable transmutation recipe. That recipe should
use a cleansed-anchor component, post-prism materials, and at least one item that proves the
player has performed world-crafting rather than bypassing it. It must be craftable for every
player in a LAN group and for late joiners after the shared unlock.

**Crafting-grid use is magical work, not a normal table.** The focus opens or projects a
3x3 grid only while selected and usable. It costs mana to craft or to maintain the fine
telekinetic manipulation, with low costs for ordinary recipes and higher costs for heavy,
precise, or body-contradicting outputs. Vanilla recipes remain craftable unless explicitly
blocked by the unicorn body contract.

**Hand-built outputs become objects, materials, or spells.** Boats, ladders, beds, rails,
minecarts, anvils, enchanting tables, shields, bows, crossbows, fishing rods, and similar
hand-dependent outputs are not silently deleted. They may be craftable as decoration,
transmutation inputs, prism materials, trade goods, or future ritual components, but unicorn
players cannot use them as ordinary verbs. Where a vanilla verb matters, the spellbook owns
the replacement: raft, water-walk, standing rest, focus repair, spark bolt, and so on.

**Full telekinesis unlocks ordinary inventory in stages.** Pull-to-mouth is first. The
crafting-grid focus proves precise manipulation. After that, a carry-stack focus can move
one nearby stack into or out of accessible storage, then a storage focus unlocks normal
container interaction at range. Ordinary inventory becomes a magical buffer only after those
unlocks; before then, it remains persistence and debugging infrastructure, not hidden hands.

**Storage is a world object interaction, not a backpack fantasy.** Chests, barrels, and
future unicorn storage can be opened only through telekinesis and only when the player has
line of sight or a short magical reach. Bulk sorting, shift-clicking, and drag-splitting are
allowed only after full telekinesis because they imply many simultaneous fine movements.
Containers in one-block interiors may still be unreachable if the player cannot get a horn
line or magic reach to them.

**Some hand verbs stay impossible.** Telekinesis can move, arrange, and place objects, but
it does not make a unicorn a biped at a distance. Rowing boats, climbing ladders, wearing
elytra, swinging swords, drawing bows, using shields, and sleeping in beds stay unavailable
unless a later spell reimagines the verb as unicorn magic.

**Death cairns replace despawn anxiety with a recovery quest.** After the cairn milestone,
player death stores dropped inventory and foci in a cairn entity or block at the death
location, creates a negative corruption source attenuated by local colour depth, and marks
the cairn locked until cleansed. Items do not scatter or despawn while inside the cairn.
The grey cairn should be visible, mapless but findable, and frightening on the frontier.

**Cairn cleansing follows the same channel language.** The player channels at the cairn; the
channel can be interrupted by damage, movement out of range, focus change, or explicit
cancel. Cleansing costs mana, may be faster in healed land, and removes or weakens the death
corruption source before opening the stored items. Deep colour may make the cairn almost
trivial; dying at home is a stumble, dying in deep grey is a rescue mission.

**Cairn access is generous for LAN but not anonymous PvP.** By default, the dead player can
open the cleansed cairn, and operators can repair it. Trusted-party access may be enabled
for LAN recovery, but stealing another player's foci is not a supported progression loop.
The design optimises for friends recovering each other, not for public-server grave raiding.

**The migration away from focus exceptions happens with cairns.** The protected starter
transmute focus and extended focus despawn timers are first-playable scaffolding. Once
cairns exist and have survived restart testing, foci can use the cairn path on death and
ordinary world-loss rules elsewhere, with only the starter transmute focus retaining narrow
anti-softlock protection outside death.

**Combat builds are focus builds.** The emergency hoof kick remains free, short-range, and
modest. Real combat comes from offensive foci that compete with mining and movement for
mana: spark bolt as the starter projectile, lance beam as sustained single-target pressure,
ward flare as a defensive interrupt, prism snare as area denial in healed land, and hue-fed
late spells for high cost. These are examples of roles, not a required final spell list.

**Horn charge is a body attack and should align with the attack-animation PRD.** If the
player gets a horn charge, it must use the same physical-volume philosophy as unicorn mobs:
a readable windup, committed movement, honest collision, recovery, and no invisible biped
sword logic. It costs no mana only if it remains a risky body commitment; a magical boosted
charge can cost mana as an upgraded focus effect.

**Corrupted mobs escalate presentation first, mechanics second.** The first corrupted mob is
zombie-like. Later corrupted variants should add one clear rule at a time: leaving temporary
grey patches, draining mana on hit, resisting non-hue attacks, splitting into splinters,
shielding near anchors, or fleeing into dark terrain. Avoid a broad bestiary until the shard,
mana, and anchor loops prove they need more enemies.

**Mana drops are source-qualified.** Hostile kills, corrupted kills, and guardian resolution
can produce mana. Later anchor cleanses may produce mana after the reward economy exists,
but the v1 first-anchor cleanse does not. Passive animals, farming, breeding, furnace loops,
mining XP, villager loops, and ordinary automation cannot. Drop rates should be tuned so
fighting can fund fighting for a skilled player without becoming the best way to fund every
spell in the pack.

**Co-op rainbow is an intentional two-body ritual.** Two unicorns must face each other from
a valid range band with line of sight and both channeling. The invitation is the horn blaze,
not a party UI. When both hold long enough, the arc forms between horns and heals the field
under its span. The valid range should be wide enough to bridge a road, ravine, or anchor
ring sector, but narrow enough that positioning is a real act.

**The rainbow footprint is an arc source, not thousands of block edits.** Completion creates
one temporary or persistent healing source centred under the arc, with radius and shape
derived from participant positions and channel duration. The renderer and gameplay field
consume the same source/lattice path as prisms and shrines. This keeps the signature visual
from becoming a special-case terrain system.

**Rainbow is fast restoration, not free victory.** It can accelerate shrine activation,
anchor cleansing after guardian resolution, siege recovery, cairn cleansing, and frontier
healing. It cannot bypass an active guardian, ignore pulse interruption, create permanent
deep colour without source rules, or replace the need for prisms in long-term bases. The
solo beam uses the same channel language with slower rate, narrower footprint, and higher
mana pressure.

**Third and later players amplify, stabilize, or defend.** A third participant should not
be required for core progression. Later design can let extra unicorns widen the arc,
stabilize the channel against pulses, feed mana, defend against mobs, or chain multiple arcs
into a larger restoration, but the baseline pair remains the iconic verb and the solo beam
remains the fallback.

**Travel spells open terrain without shrinking the body.** Raft creates or summons a
unicorn-scale floating platform, water-walk lets hooves treat water as temporary footing,
frost-walk freezes a broader path and creates risks in warm biomes, levitation handles
short vertical moves, and flight is late, costly, and bounded by mana or colour. None of
these make one-block doors, ladders, or human interiors valid.

**Bore upgrades separate surface cutting from deep tunnelling.** The basic bore is a
surface-cut spell. Covered bore, deep bore, wide bore, and prism-lit bore can arrive later,
with higher mana cost, slower channeling, stricter interruption, and material or hue
requirements. Bore spells should create unicorn-scale paths and leave lighting, support,
and return-trip mana as player concerns unless a higher-tier spell explicitly pays for
those conveniences.

**Navigation remains diegetic until proven insufficient.** V1 intentionally has no minimap
or territory overlay. Later navigation should add local, world-facing tools first:
prism-sense pings, anchor-sense pulses, shrine bells that answer at distance, horn glows
toward known colour sources, crafted landmarks, and debug-only inspection. A player-facing
map or territory overlay is allowed only if playtesting shows in-world colour and landmarks
are not enough for long-running LAN coordination.

**If the Nether returns, it is the root wound.** A cleansed ruined portal may eventually
open to a reinterpreted Nether where corruption is native, colour is costly, and anchors are
industrial-scale scars. It is not a blaze-rod tax, fast-travel utility, or vanilla fortress
checklist. No core overworld progression may require Nether-only materials until that
dimension has its own unicorn-body rules.

**If the End returns, it is not the dragon finale by default.** The End can become a late
corruption ecology, a place where violet and indigo rules dominate, or the source of the
grey's oldest geometry. The ender dragon should not quietly become the pack's objective.
Returning the End requires a separate PRD because it changes the story's endpoint.

**Public packaging is a product surface.** The Modrinth package should ship as a pinned
`.mrpack` with Fabric API, Kotlin adapter, Sodium, Lithium, the unicorn mod, declared
protocol/content versions, and a compatibility note that shaderpacks and arbitrary content
mods are unsupported. The description must state the intentional constraints plainly:
always a unicorn, horse-sized hitbox, no human form, no ordinary hands, and a world restored
through colour.

**Save migration is explicit from the first public build.** Every persisted world feature
that can outlive a version gets a data version: corruption sources, lattice cache version,
prisms, anchors, shrines, cairns, recipe unlocks, and player attunement state. Public builds
need migration notes and operator repair commands before Modrinth distribution, even if the
LAN-only development builds tolerate manual reset.

**Debug command documentation ships with public builds.** Operator commands are not player
features, but a LAN host needs to know how to inspect sources, repair anchors, rebind
shrines, recover cairns, validate protocol mismatch, and reset broken progression. Document
them as administrative recovery tools, not as survival guidance.

### Still open

The full modpack still has tuning and validation questions to close. Anything that changes
data shape, compatibility, content authoring, or player contract should be promoted into an
implementation decision before that system begins. Only pure numbers and feel questions
should wait for playtesting.

**Tune through playtesting**

- Mana pool size and regeneration rates.
- Hoof kick and hoof breaking windup/cooldown.
- Movement speed and jump height.
- Grazing duration and hunger restored.
- Standing-rest recovery, if any, in corrupted land.
- Bore-spell mana cost.
- Anchor pulse rhythm.
- Whether a third player needs a distinct crowd-control role.
- Whether per-orb hue — orbs carrying the colour of what dropped them, dimmer in the grey,
  brightening as they are drawn into the horn — is worth writing a custom orb entity for.
  Deferred to v2, where it would arrive alongside sockets and the seven bands.
