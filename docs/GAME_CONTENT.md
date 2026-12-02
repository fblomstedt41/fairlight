# Game content: Askvinge

Distances and heights are in world units. North (N) and west (W) are back walls, south (S) and east (E) front walls. Doors are 1.0 wide and 1.5 high. A storey is 2.25 of room height plus 0.25 of floor structure.

## Map

```
  +-------------------------------------------+   Y=0
  |   FD  Ash Field   (dragon sleeps at 15,6) |
  |   4 standing stones, 2 blocks near entry  |
  +-----------+-                 -+-----------+   Y=14
              | F4  Burnt Forest  |
  +---------+---------+ ^ +---------+---------+   Y=20
  |    W0   |    CH   | P |    AR   |    E0   |
  +---=T=---+---=K=---+=F=+---=R=---+---=f==r=+   Y=25
  |         |                       |    K    |
  |    H    |     C  Courtyard      = CL under|
  |         =         well          +---------+   Y=30
  |         |                       =    SM   |
  +---------+-------+--=#=--+-------+---------+   Y=35
                    |   G   |
+---------------+---+--= =--+---+   Y=39
|F3 Spring Grove: F2 Spruce Path|
+---------------+---         ---+   Y=47
                | F1  The Glade |
                +---------------+   Y=53
X=3 4         9 11   14 16   19 21         26
```

T, K, F, R = doors for the tower, chapel, field gate and armoury keys. f = barred window. r = bolted door. # = portcullis.

```
Section along the north wing             Heights
Z 9.0  +---------+
       |   W2    |
Z 5.0  +---------+                     +---------+
       |   W1    ========= WW =========    E1    |
Z 2.5  +---------+---------+---+-------+---------+
       |   W0    |   CH    | P |  AR   |   E0    |
Z 0.0  +---------+---------+---+-------+---------+
       X=4       9         14  16      21        26     Cellar CL: Z −1.5 under K
```

| Id | Name | Kind | Area (minX, minY, maxX, maxY) | Floor / height | Openings | Contents |
|---|---|---|---|---|---|---|
| F1 | The Glade | forest | 11, 47, 19, 53 | 0 / open | N open X13–17 to F2 | Start (15, 51.5). Sword in a stump, scroll S1, bread |
| F2 | Spruce Path | forest | 11, 39, 19, 47 | 0 / open | S to F1. N door X14.5–15.5 to G (broken, always open). W gap Y42–44 to F3 | Fallen log at Y45, 0.5 high. 1 hound |
| F3 | Spring Grove | forest | 3, 39, 11, 47 | 0 / open | E gap Y42–44 to F2 | Spring, flask, 2 hounds. Optional |
| G | Gatehouse | small room | 13, 35, 17, 39 | 0 / 2.25 | S door to F2. N portcullis X14.5–15.5 to C | Pressure plate (15, 36.5), ale barrel, S2 |
| C | Courtyard | courtyard | 9, 25, 21, 35 | 0 / open, walls 2.5 | S to G. W door Y29.5–30.5 to H. E doors Y28.5–29.5 to K and Y32–33 to SM. N doors X11–12 to CH (chapel key), X14.5–15.5 to P (field gate key, grille), X18–19 to AR (armoury key) | Well (15, 30), cart, 2 soldiers on patrol, S3 by the field gate |
| H | Long Hall | hall | 4, 25, 9, 35 | 0 / 2.25 | E door to C. N door X6–7 to W0 (tower key). N barred window X4.75–5.75 | Long table, 6 stools, captain, 1 soldier, S10, bread, flask |
| K | Kitchen | room | 21, 25, 26, 30 | 0 / 2.25 | W door to C. N window X23–24, height 0.75–1.75. N door X24.5–25.5, bolted from E0 | Hatch 1 × 3 at X21–22, Y25.25–28.25 with the flour crate on top. Table, 2 bread, S4 |
| CL | Cellar | low space | 21, 25, 26, 33 | −1.5 / 1.25 | Stairs up to K along the W wall | A row of 5 casks at Y31 closes off the alcove Y31.5–33. Chapel key on a hook (21.5, 32.5). 2 hounds, flask |
| SM | Smithy | room | 21, 30, 26, 35 | 0 / 2.25 | W door to C | Anvil, forge, iron weight, bread, S7 |
| CH | Chapel | room | 9, 20, 14, 25 | 0 / 2.25 | S door to C. N window to F4 | Altar, 2 pews, tower key in a niche in the W wall at height 1.6. S5 |
| P | Gate Passage | corridor | 14, 20, 16, 25 | 0 / 2.25 | S field gate to C. N arch X14.5–15.5 to F4 | Torch |
| AR | Armoury | room | 16, 20, 21, 25 | 0 / 2.25 | S door to C | 2 soldiers, iron ingot, weapon rack. Optional |
| W0 | Bell Tower, ground floor | tower floor | 4, 20, 9, 25 | 0 / 2.25 | S door to H. Stairs up along the W wall | 1 soldier |
| W1 | Bell Tower, middle floor | tower floor | 4, 20, 9, 25 | 2.5 / 2.25 | E door Y22.5–23.5 to WW (grille with counterweight). Stairs up along the N wall with a gap of 1.0 | Basket (8.3, 21.8), S6, bread |
| W2 | Bell Chamber | tall tower floor | 4, 20, 9, 25 | 5.0 / 4.0 | Windows N and W | Bell, 1 soldier, iron weight, flask, S8 |
| WW | Wall Walk | wall walk | 9, 22, 21, 24 | 2.5 / open | W to W1. E door Y22.5–23.5 to E1. Parapet 0.5 | 1 soldier on patrol |
| E1 | Watchtower, upper floor | tower floor | 21, 20, 26, 25 | 2.5 / 2.25 | W door to WW. Stair stub down along the N wall, ends 1.25 above E0 | Empty |
| E0 | Watchtower, ground floor | tower floor | 21, 20, 26, 25 | 0 / 2.25 | S door and window to K | Table (22, 23.5) with the field gate key, 1 soldier, crate, flask |
| F4 | Burnt Forest | forest | 10, 14, 20, 20 | 0 / open | S arch to P. N open X11–19 to FD | Burnt trunks, 2 hounds, bread, S9 |
| FD | Ash Field | field | 4, 0, 26, 14 | 0 / open | S open to F4 | The dragon. 4 standing stones at (9, 9), (21, 9), (8, 3), (22, 3). 2 stone blocks at (12, 12), (18, 12) |

**Glimpses that help the player:** the field gate key and the soldier through the Kitchen's north window, the Gate Passage through the field gate's grille, the captain through the Courtyard's west door, the flask by the spring through the gap in F2, the tip of the dragon's tail from F4. The exact places for these are adjusted in phase 8 against the test "seen through the opening".

## Route and locks

**Expected order:** F1, F2 (F3 optional), G, C, K, CL, C, CH, SM, H, W0, W1, W2, W1, WW, E1, E0, K, C (AR optional), P, F4, FD.

| Lock | Opened by | Where it is found |
|---|---|---|
| The portcullis G–C | At least 40 kg on the plate | The ale barrel in G |
| The hatch K–CL | Push the flour crate away, then open | In K |
| The alcove in CL | Push or pull out the ale barrel (cask 3 of 5) | In CL |
| The chapel door | The chapel key | The alcove in CL |
| The niche in CH (height 1.6) | Stand on a pew or a stool | Pews in CH, stools in H |
| The tower door H–W0 | The tower key | The niche in CH |
| The grille W1–WW | At least 15 kg in the basket. Latches for good | Iron weights in SM and W2, stools in H, ingot in AR |
| The bolted door E0–K | The bolt, from the E0 side | Reached by a drop from the stair stub in E1 |
| The field gate C–P | The field gate key | The table in E0 |
| The armoury door (optional) | The armoury key | The captain in H drops it |

**No dead ends:**

- A key is only used up in its own door, which then stays open.
- Scrolls go into a journal when they are picked up.
- The sword cannot be dropped.
- Dropped things stay at your feet. Nothing is destroyed.
- Pushable things do not leave their space, cannot be put in doorways or on stairs, and can be pulled.
- The only one-way step (E1 down to E0) leads to a door that opens from the inside.
- The well in the Courtyard always fills health up to 10.
- The dragon does not heal and does not leave the field.

## Items and furniture

| Thing | kg | Number and place | Effect |
|---|---|---|---|
| Sword | 2, not counted | 1, F1 | Always carried, takes no slot |
| Key | 0.2 | Chapel (CL), tower (CH), field gate (E0), armoury (the captain) | Opens a door. Its colour matches the lock plate |
| Scroll | 0.1 | 10 | Shows its text and goes into the journal |
| Bread | 0.5 | 8: F1, K × 2, H, SM, W1, F4, a soldier in C | +5 health |
| Flask | 1 | 7: F3, CL, H, W2, E0, AR × 2 | +8 health |
| Iron weight | 8 | 2: SM, W2 | Weight for the basket |
| Iron ingot | 9 | 1: AR | Weight |
| Stool | 8 | 6: H | Weight, can be stood on |
| Kitchen table | 40 | 1: K | Can be pushed and climbed on |
| Crate | 40 | 1: E0 | Pushed under the stair stub to get back up |
| Pew | 45 | 2: CH | Pushed under the niche |
| Flour crate | 50 | 1: K | Pushed away from the hatch |
| Ale barrel | 60 | 2: G, CL | Holds the plate down, opens the alcove |
| Stone block | 90 | 2: FD | Movable cover from fire, stops the dragon's charge |
| Smouldering pit | – | 3: F4, 3: FD | Glows and gives light in the dark. Does not affect play |
| Immovable | 150–2000 | Long table, wine tun × 4, anvil, altar, cart, bell, standing stones, well | Obstacles and cover |

- **Slots:** 5. The inventory shows the total weight against 25 kg, with a mark at 12.5.
- **Push speed:** 1.5 squares per second up to 50 kg, 0.8 above that.
- **The pressure plate** counts figures and pushable things. Tyra weighs 70 kg.

## Scroll texts

| Id | Place | Text |
|---|---|---|
| S1 | F1 | "To whoever finds this: Askvinge has burned the fields north of Korpnäs. The castle folk are gone, only their armour still walks. Take the sword. The way to the field goes through the castle." |
| S2 | G | "The portcullis stays open as long as the floor plate bears a man's weight. If you walk alone, leave something heavy standing in your place." |
| S3 | C | "The field gate is locked by the warden's order. The key lies in the bottom room of the watchtower. That door is bolted from the inside. The only way is over the wall walk." |
| S4 | K | "The chapel key hangs at the far end of the cellar, behind the casks. No one shifts the wine tuns, but the ale barrel gives way. The hatch lies under the flour crate." |
| S5 | CH | "The tower key lies in the niche, higher than anyone can reach from the floor. The priest used to stand on the pew." |
| S6 | W1 | "The basket lifts the grille to the wall walk. It must carry fifteen kilos: weights, ingots, stools, anything with weight." |
| S7 | SM | "I cast three heavy things. One weight stands here, the bell-ringer carried one up the tower, and the captain locked the ingot in the armoury. He carries that key himself." |
| S8 | W2 | "No steel bites on the scales of Askvinge. But when its fire runs out it lowers its head to the ground to catch its breath. Strike then, and only then. Whoever stands behind stone is not burned." |
| S9 | F4 | "Do not wake it until you are ready. Push a stone block close to its snout while it sleeps. When it rages and charges: stand in front of a standing stone and step aside at the last moment." |
| S10 | H | "Orders: no one leaves the castle to the north. Whoever the ash takes shall stay at his post. The well in the courtyard restores strength, but only by half. Warden Halvard." |

## Enemies

Enemies never leave their space, do not climb and do not push. They do not heal.

| Kind | Size | Health | Damage | Speed | Behaviour | Where | Drops |
|---|---|---|---|---|---|---|---|
| Ash hound | 0.6 × 0.4 × 0.5 | 4 | 1 per bite, every 0.9 s | 3.4 | Notices the figure within 6 squares, chases straight at it, goes home when the figure leaves | F2 × 1, F3 × 2, CL × 2, F4 × 2 | Nothing |
| Ash soldier | 0.5 × 0.5 × 1.1 | 8 | 2. Wind-up 0.5 s, rest 1.2 s, reach 0.9 | 2.0 | Sees 5 squares in a cone of 120 degrees, or 1.5 all around. Chases, gives up at the door or after 6 s | C × 2 on patrol, H, W0, W2, E0, AR × 2, WW on patrol | One in C: bread. AR: a flask each |
| Ash captain | 0.6 × 0.6 × 1.25 | 16 | 3. Wind-up 0.6 s, rest 1.0 s | 2.2 | Like a soldier. Stands in front of the tower door | H | The armoury key |
| Askvinge | Body 5 × 2 × 2, neck 2 | 60 | Fire 3 per 0.5 s, charge 5, tail 3, landing 5 | Charge 7, flight 5 | See below | FD (15, 6) | Victory |

**The dragon fight**

- **Asleep.** The head lies at (15, 8.2). The dragon wakes when Tyra comes within 3.0 of the head or strikes it.
- **The body is solid and invulnerable.** Only the lowered head takes damage.
- **Phase 1, fire (health 60–31).** The dragon stands still and repeats: aim 1.5 s, breathe in 0.5 s with its direction locked, breathe fire 1.5 s (cone 7 long, 15 degree half-angle), rest 2.5 s with its head on the ground. The rest gives time for 3–4 strikes. After every second rest it flies instead (see below).
- **Flight (both phases).**
  - **Take off, 1.0 s:** the dragon rises to a height of 2.6.
  - **Hover, 1.0 s:** the dragon picks a line through the place where Tyra stands, which runs on 4 squares past her. Near the edge of the field the line follows the edge. The dragon hovers facing along the line, and the line glows faintly on the ground.
  - **Pass:** the dragon flies along the line at 5 squares per second and breathes fire down at an angle. The fire reaches the ground 2.2 squares in front of the head. After 0.2 s it burns a circle with a radius of 1.1 in front of the mouth, for 3 damage every half second. A burning trail is left behind.
  - **Land, 0.75 s:** the dragon lands at the end of the line, where the body fits. Anyone standing there takes 5 damage and is thrown out.
  - **Rest, 2.0 s:** the dragon rests with its head down.
  - In the air the head cannot be reached, and claw and tail are not used. The fire comes from above, so a stone only protects someone who stands close behind it.
- **Claw and tail (both phases).** While the head is up (aiming, breathing in, breathing fire, turning):
  - Anyone standing within 2.0 in front of the body, at most 1.4 to the side, gets the claw. The paw is raised for 0.7 s, then the claw rakes: 3 damage and a push of 1.5.
  - Anyone standing behind the body within 4.5 of its centre gets the tail. The tail tenses for 0.8 s, then it sweeps: 3 damage and a push of 2.0.
  - The blow only hits someone who is still standing there when the warning ends.
  - After the claw there is 1.0 s before the next blow, after the tail 1.5 s.
  - No blows come while the dragon rests, is stunned or sleeps.
- **Phase 2, rage (health 30–0).** The dragon rises and repeats: turn 1.0 s (the direction is decided halfway through the turn and can be seen while it turns), crouch 0.7 s with its direction locked, charge straight ahead up to 10 squares. If it hits a standing stone or a block, it is stunned for 4 s and takes double damage. Otherwise it rests 1.5 s. Then it flies. The rage begins with it taking off. After being stunned it breathes fire from the ground.
- **Death.** The dragon collapses into ash, and the victory screen is shown after 3 s.
- **How to win.** Put a block about 3 squares from the head before you wake the dragon. Take cover from the fire and strike during the rest, and get out of the claw's way when the rest ends. When the dragon hovers: step at least two squares to the side, out of the line, and keep away from the end of the line. In phase 2: stand in front of a stone and step aside.

## The player's numbers

| Property | Value |
|---|---|
| Health | 20 |
| Walk / run | 2.5 / 4.5 squares per second |
| Step up without jumping | 0.25 |
| Jump | 0.6 high. 1.2 long when walking, 1.8 when running |
| Climb | Edges up to 1.0 above the feet, 0.5 s |
| Over 12.5 kg carried | Cannot run. Jump 0.4 high and 0.9 long. Climbs 0.75 |
| Low ceiling (CL) | Cannot jump |
| Strike | Reach 0.9 in an arc of 90 degrees, damage 2, every 0.5 s |
| After a hit | 0.8 s without new damage, knockback 0.5 |
| Fall damage | None up to 1.0. Above that (height − 1.0) × 4, rounded up. 6.0 or more is deadly |
| Healing | Bread +5, flask +8, the well up to 10 |

**Balance on paper:** the expected damage for a beginner along the main route is about 58. The starting health of 20 plus 72 of healing along the way gives a margin of about 1.6 times, plus the well.

## Camera

| Space | Zoom | Picture |
|---|---|---|
| Small room, corridor, tower floor | 1.0 | Still, the whole space |
| Tall tower floor (W2) | 0.85 | Still |
| Hall (H) | 0.9 | Still |
| Low space (CL) | 1.2 | Still, should feel cramped |
| Wall walk (WW) | 1.0 | Still |
| Courtyard (C) | 0.75 | Follows the figure, stops at the edges |
| Forest (F1–F4) | 0.8 | Still |
| Field (FD) | 0.75 | Follows. 0.5 and still while the dragon is awake |

**Large creatures.** A creature is large if it is at least 2 squares in some direction. When it is awake or within 10 squares, the largest zoom is chosen that fits both the figure and the whole creature with a margin of 1.5 squares, but no lower than 0.5. The change takes 1.0 s. The zoom only goes back after 2 s.

## Controls and screens

| Action | Key |
|---|---|
| Walk | Arrow keys or WASD along the world's axes. Two keys at once give straight up, down or sideways on the screen |
| Run | Hold Shift |
| Jump, climb | Space |
| Strike | J or X |
| Pick up, use, open, read | E |
| Grab and pull | Hold E and walk. To push, just walk into it |
| Choose slot | 1–5 |
| Eat, drink, use the chosen thing | R |
| Drop the chosen thing | Q |
| Inventory and journal | I or Tab |
| Pause | Esc or P |

| Screen | Contents |
|---|---|
| Menu | New game, Continue, Sound, Level editor, Quit |
| Pause | Resume, Save to slot, Sound, Main menu |
| Inventory | 5 slots with name and weight, total against 25 kg, keys with their lock colour, journal |
| During play | Health bar, chosen slot, the message "Too heavy" |
| Defeat | "The ash took you": Try again, Main menu |
| Victory | "Askvinge has fallen": time, health left, scrolls found out of 10 |

## What the generators must cover

- **Floors:** forest grass, dirt path, burnt ground, ash field, cobblestones, flagstones, chapel tiles, planks, cellar earth.
- **Walls and openings:** cut stone at the heights 1.25, 2.25, 2.5 and 4.0, plinth, parapet, row of spruces, burnt trunks, wooden door, locked door in four lock colours, bolted door, grille gate, portcullis, arch, barred window, hatch, stairs.
- **Things:** everything in the item table, plus pressure plate, basket, niche, hook, stump, log, spring, hearth, forge, torch, weapon rack, ash heap.
- **Figures in four directions** (two drawn, two mirrored): Tyra (stand, walk, run, jump, climb, strike, push, eat, hit, die), soldier, captain (a soldier in a different colour and size), hound, dragon in parts (body, head in eight directions, tail, fire cone).
- **Effects:** spark on a hit, ash cloud, dust on landing and pushing, glint on a key, firelight, shake at the dragon's impact.
- **Sounds** (see [SOUND.md](SOUND.md)): steps on seven surfaces and the enemies' steps, jump and landing, sword against wood, stone and metal, sword against armour, hound, scales and dragon head, doors, locks, bolt, chain, plate, basket, hatch, scraping against wood and stone, pick up, drop, "too heavy", eat, drink, well, scroll, bell, the dragon's ten sounds, background per kind of space, short music loops for title, combat, dragon, defeat and victory.

## Playthrough (script for the test player)

1. Start in F1. Take the sword, S1 and the bread.
2. Go north into F2. Jump over the log and kill the hound.
3. Go into G, read S2. Push the ale barrel onto the plate (15, 36.5). The portcullis goes up.
4. Go into C and kill both soldiers. Take the bread. Read S3.
5. Go into K. See the field gate key through the north window. Read S4, take 2 bread.
6. Push the flour crate off the hatch, open it and go down.
7. In CL: kill 2 hounds, take the flask. Push the ale barrel south and take the chapel key.
8. Back to C. Open the chapel door.
9. In CH: read S5. Push a pew under the niche, climb up and take the tower key.
10. Go into SM. Take the iron weight and the bread, read S7.
11. Go into H. Kill the soldier and the captain. Take the armoury key, the bread, the flask and S10.
12. Open the tower door. In W0: kill the soldier, go up the stairs.
13. In W1: read S6, put the iron weight in the basket (8 kg, the grille stays down).
14. Jump over the gap in the stairs up to W2. Kill the soldier, take the iron weight, the flask and S8.
15. Go down to W1 and put the second iron weight in the basket (16 kg). The grille goes up.
16. Cross WW and kill the soldier.
17. In E1: walk out onto the stair stub and drop down to E0 (1 damage).
18. Kill the soldier. Take the field gate key and the flask. Draw the bolt on the south door.
19. Optional: open AR, kill 2 soldiers, take 2 flasks.
20. Drink from the well if health is under 10.
21. Open the field gate and go through P to F4.
22. Kill 2 hounds. Take the bread and S9.
23. Go into FD without getting close to the head. Push the block at (12, 12) to about (13, 10.5).
24. Strike the head to wake the dragon and stand behind the block.
25. Phase 1: wait out each burst of fire behind the block and strike the lowered head during the rest, until its health is 30.
26. Phase 2: stand in front of a standing stone, run aside when the dragon crouches, strike the stunned head. Take cover during the burst of fire.
27. At health 0 the dragon falls. The victory screen is shown after 3 s.
