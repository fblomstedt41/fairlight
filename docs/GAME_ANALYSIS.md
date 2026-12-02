# Game analysis from five roles

**Date:** 2026-11-28
**Version analysed:** the branch `feature/render-try-n-error`, commit `db3164a`, with the level `castle.json` that the game loads today.

This document assesses the Fairlight clone as a *game*, not as a code base. Five roles look at the same material, and each answers its own question. At the end there is a synthesis and a proposed order of work.

## Short conclusion

Today the project is an engine prototype, not a game. You can walk around in three rooms and pick up a chest, but there is no goal, no threat and nothing to use objects for.

Five bugs also break an ordinary play session: at the first jump, when you hold down I, when you stop in a doorway, when you choose Quit, and already in the choice of starting room. The most serious is that a single jump locks the player for good. All five roles arrive at the same advice: fix the five bugs and then build *one* complete game loop in three rooms, before more systems or more rooms are added.

## How the analysis was done

- **Code reading** of the game logic, level data, user interface and rendering.
- **Simulation without graphics:** the game's own classes for world, player and collision were run frame by frame, in the same order as in `FairlightGame.updateGame()`. Results from this are marked *simulated*.
- **Review of the image files** in `src/main/resources/sprites/`.

The game has not been started with a window. Claims about how something *looks* on the screen are therefore based on code and image files, and are marked *read in the code*.

## Material: what happens when you play

### Bugs that stop the game

| What happens | Cause | Evidence |
|---|---|---|
| **A jump locks the player.** After the jump the figure hangs just above the floor (height 0.02 tiles) and can neither land nor walk. The only way out is Esc and a restart. | The position is updated all-or-nothing. The last falling step would end up below the floor and is rejected by the room boundary, so the condition `z <= 0` is never reached. See [Player.java:114-177](../src/main/java/org/entos/fairlight/entities/Player.java#L114-L177). | Simulated |
| **The game starts in the wrong room.** You start in the empty West Chamber, not in the courtyard. | The rooms are kept in a `HashMap` and "the first room" is taken from it, so the order in the JSON file does not matter. See [World.java:99](../src/main/java/org/entos/fairlight/world/World.java#L99). | Simulated |
| **Room changes flicker.** If you let go of the key at the same moment as you change room, the game switches rooms 60 times per second until you move again. | The arrival point in each room lies inside the room's own exit zone. See `transitions` in [castle.json](https://github.com/fblomstedt41/fairlight/blob/db3164a/src/main/resources/levels/castle.json). | Simulated |
| **The inventory flickers.** If you hold down I, the box opens and closes every other frame, and the final state is random. | Both opening and closing read "key down" instead of "key just pressed". See [FairlightGame.java:137](../src/main/java/org/entos/fairlight/FairlightGame.java#L137) and [line 399](../src/main/java/org/entos/fairlight/FairlightGame.java#L399). | Read in the code |
| **Quit in the menu does not work.** The menu shows two choices, but the logic counts on three. The "Quit" choice does nothing; quitting sits on a third, invisible choice. | See [FairlightGame.java:114-126](../src/main/java/org/entos/fairlight/FairlightGame.java#L114-L126) and [GameUI.java:279](../src/main/java/org/entos/fairlight/ui/GameUI.java#L279). | Read in the code |

### Things that are missing or do not do what is promised

| Area | State | Evidence |
|---|---|---|
| Goal and ending | No goal, no win, no saving. | Read in the code |
| Health | The health bar always shows 100/100. Nothing in the game calls damage or healing, and there are no enemies or hazards. So Game Over cannot happen. | Read in the code |
| Picking up | E near the chest puts *the whole chest* in the inventory, as "CHEST_WOOD". The chest cannot be opened. | Simulated |
| Dropping and using | Do not exist. The code for putting an object down is never called. | Read in the code |
| Climbing | The barrel and the chair are marked as climbable, which in practice means you walk straight through them at floor level. | Simulated |
| Pushing | The code exists, but no object in the loaded level can be pushed. | Simulated |
| Doors | The collision ignores wall openings. The west door works only because the exit zone sticks one tile into the room. | Read in the code, simulated |
| The east wall | The courtyard and the hall have no door between them. If you walk close to the east wall *anywhere*, you are moved through the solid wall to the middle of the hall. | Simulated |
| The tower | Cannot be reached. No transition leads there. | Read in the code |
| Sound | Does not exist. | Read in the code |
| Pause | Esc goes to the main menu, and Start Game reloads everything from the start. | Read in the code |
| Error messages | If loading the level fails, you silently end up back in the menu. | Read in the code |

### Measurements from the simulation

| Measure | Value |
|---|---|
| Walking speed | 2 tiles per second |
| Running speed | 4 tiles per second |
| Running diagonally | 5.7 tiles per second (the direction is not normalised) |
| Time to cross a room of 20 tiles | 10 s walking, 5 s running |
| Jump height | 1.3 tiles |
| Rooms in the level | 4, of which 3 can be reached |
| Objects in the level | 4 (barrel, chest, chair, table) |

## The five roles

| Role | The question the role asks |
|---|---|
| The player | What are the first fifteen minutes like? |
| The game designer | Is there a game loop, and do the rules hold together? |
| The level designer | Is the world worth exploring? |
| The artist and UI designer | Can the game be read at a glance, and does it have a style of its own? |
| The producer | What should be done next, and what should wait? |

---

## 1. The player

*I start the game without having read any documentation.*

The account below is based on the simulation, the code and the image files, not on a run with a window.

**The first fifteen minutes.** The menu looks inviting, with a title in gold and a list of keys. The lower part of the list falls outside the window, so the lines about the inventory and Esc cannot be seen. I choose Start Game.

I am standing in an empty room called West Chamber. My figure is a box with the text "IDLE S". The arrow keys move diagonally: up takes me up and to the right at an angle. It takes a while to get used to, and the menu calls the directions north, south, east and west without showing where north is.

I find the opening in the east wall and end up in the courtyard. There is a barrel and a chest there. I walk straight through the barrel. At the chest I press E, because the menu promised "Open chests". The chest disappears. The inventory says "CHEST_WOOD".

I press space to jump. The figure goes up, comes down and gets stuck. Nothing responds any more except Esc. I restart and am back in the empty room.

**What works**
- The movement is smooth and the speed feels reasonable.
- Walls stop me, and I cannot walk through the chest or the table.
- The health bar, room name and inventory counter are visible all the time.

**What falls short**
- I do not know what to do. There is no quest, no clue and nothing to be afraid of.
- The menu promises things that are not true: S does not pick up or drop, E opens no chests and Esc does not pause.
- One jump ruins the session, and there is no save to go back to.

**The player's wishes**
1. The jump must not lock the game.
2. Give me a goal within the first ten seconds.
3. Let the help text say what actually happens.

---

## 2. The game designer

*I am looking for the game loop: what does the player do again and again, and why?*

**The loop is missing.** The genre rests on four steps: explore, find objects, use the objects to get further, and survive along the way. Today only the first step exists, and half of the second. Nothing can be used, and nothing threatens you.

**The systems are broader than the game.** The rules for objects are well thought out on paper:

- weight, volume and strength decide what can be lifted, carried and pushed
- the inventory has three limits: 10 slots, 100 in weight and 50 in volume
- objects can be fixed, movable, pushable, climbable or wall-mounted

None of this gives the player a single decision yet. All objects in the level weigh 0, so the limits never come into play. A rule that never limits anything is not a rule.

**Two words mean the wrong thing.**
- *Interactive* in practice means "can be picked up". That is why the chest ends up in your pocket. Opening, reading, pulling a lever and picking up need to be different actions.
- *Climbable* in practice means "not solid". That is the opposite of what the word promises.

**The jump is already well tuned.** The jump height is 1.3 tiles and a standard object is 1.0 high. The day objects can be stood on, the jump is just enough to get up onto a barrel, but not onto two stacked ones. That is a good basis for puzzles with stacked objects.

**Health without danger.** The health bar takes up space on the screen but cannot change. Either something should hurt the player, or the bar should go until something does.

**The game designer's wishes**
1. Write the goal in one sentence and build the end screen first. Example: "Find the key, open the tower, take out the treasure."
2. Build a whole chain with three links: pick up a key, use the key on a locked door, reach the goal.
3. Introduce a single hazard that makes the health bar meaningful, for example a trap or a guard who walks back and forth.

---

## 3. The level designer

*I assess the rooms, the routes between them and what there is to discover.*

**The world today**

| Room | Size | Contents | Reachable |
|---|---|---|---|
| West Chamber | 20 × 20 | Empty | Yes (starting room) |
| Courtyard | 20 × 20 | Barrel, chest | Yes |
| Great Hall | 20 × 20 | Chair, table | Yes |
| Tower | 10 × 10, one floor up | Empty | No |

**The rooms are too big for their contents.** Four objects are spread over 1,300 floor tiles. Walking across a room takes ten seconds, and nothing happens on the way. Rooms in this genre work best when each room has a point: an object, an obstacle or a clue.

**Doors and transitions do not fit together.** A wall can have an opening, and a transition has an exit zone, but the two are described separately and do not have to match. The effects show at once:

- Between the courtyard and the hall there is a transition but no door.
- The transition zone there covers the whole east side, so you are moved to the middle of the hall no matter where you walk into the wall.
- The hall has only three walls in the data. The fourth side is open to the eye but closed to the player.
- The arrival points lie in the exit zones, which causes the flicker between rooms.

**The level has no starting point.** The file cannot say where the game starts. Today that is decided by chance, by how the rooms are stored, and it turned out to be the empty room.

**The large castle is not playable.** `castle_complete.json` describes nine rooms with towers, a bridge, ladders, wall torches and pushable barrels. It has zero transitions and is not loaded. It is a sketch, not a level.

**The level designer's wishes**
1. Let a door be *one* thing: an opening that two rooms share. The transition should follow from the door, and the arrival point should lie a little way into the next room.
2. Add `startRoom` and a starting position to the level file.
3. Shrink the rooms or fill them. Aim for three small rooms where each room has a task, rather than nine large ones with no content.

---

## 4. The artist and UI designer

*I assess whether the picture can be read and whether the game has a tone of its own.*

**The artwork is placeholders.**

| Image file | Contents |
|---|---|
| Player figure | Template with 40 numbered cells ("IDLE S", "WALK N-F0"). The file is identical to the template file. |
| Objects | Template with 96 named cells, from "TORCH" to "DRUM". The file is identical to the template file. |
| Floor, new sheet | 32 cells, of which one is drawn. |
| Floor and wall, older sheets (two reviewed) | One drawn grass tile and one drawn brick tile. The other cells in the sheets are empty outlines. |

The object catalogue is a good production list, but it is almost a hundred images long. The level uses four of them.

**Two errors in what is drawn** *(read in the code)*
- The table in the hall has the type `table`, which is missing from the catalogue. So it is drawn with the "TORCH" cell.
- The floor type "stone" points to the grass sheet. The courtyard's stone floor is drawn with the grass tile.

**The draw order gives the wrong overlap** *(read in the code)*
- All walls are drawn last, on top of the figure and objects. A wall nearest the viewer will cover the player.
- Depth is sorted only by y and height. In this projection depth depends on x + y, so two objects with the same y but different x can end up in the wrong order.
- The latest commit is called "first rendering, offset wrong". The floor appears to be drawn half a tile too high compared with walls and objects, see [FloorRenderer.java:39-55](../src/main/java/org/entos/fairlight/graphics/renderers/FloorRenderer.java#L39-L55). This has not been confirmed in a run.

**The tone is all over the place.** The menu says "ZX Spectrum 48k Clone", but the interface is built like a modern role-playing game: gold text with a glow, gradients, Arial and anti-aliasing. The anti-aliasing also makes pixel art blurry when it is scaled. Choose one direction and stick to it.

**The interface**
- Good: the health bar, room name and inventory counter are clear and sit where you expect them.
- The inventory shows internal type names such as "CHEST_WOOD" instead of real names.
- The help text in the menu does not fit in the window and is partly untrue.
- The Game Over screen says "Press ESC", but no key works there.
- There is no sound at all: no footsteps, no pick-up sound and no music.

**The artist's wishes**
1. Draw only what a small level needs: the figure in four directions, five or six objects, one floor and one wall.
2. Fix the draw order before real graphics go in. Otherwise the errors just become more visible.
3. Decide on the style: either sharp pixels and a limited palette, or a modern role-playing style. Not both.

---

## 5. The producer

*I weigh the state of things against the effort and decide what is done first.*

**The state of things.** This is the third version of the same game: the original code, a first rewrite and the current one. Each version has had a better structure. None of them has yet become playable from start to finish.

| Measure | Value |
|---|---|
| Code | 8,333 lines in 67 files |
| Documentation | 11,298 lines in 41 files |
| Automated tests | 0 |
| Commits | 2 |
| Blocking bugs in an ordinary play session | 5 |

**The risk is breadth before depth.** Work has gone into systems meant to carry a large game: visibility between rooms, zoom levels, object pools, 96 object types. At the same time the simplest thing is missing: being able to jump and land.

**The documentation says more than the game does.** The README has eight green ticks, among them for picking up and pushing objects. There is a document called `IMPLEMENTATION_COMPLETE.md`. A new reader gets a false picture of the state of things, and that makes planning hard.

**The logic can be tested without a window.** The simulation in this analysis ran the world, player and collision entirely without graphics. That is a strength of the architecture. The same setup can become automated tests that catch bugs such as "the jump never lands" in a second.

**Name and source.** The title and subtitle point to an existing game. As a private practice project that is not a problem. If the game is ever to be shared, it needs its own name, its own levels and its own graphics.

**The producer's decisions**
1. Freeze all new systems until a small level can be played to the end.
2. Define "done" as: start, solve a task, see an end screen, without anything breaking.
3. Fix the README so that the ticks mean "works in the game", not "exists in the code".

---

## Synthesis

### Where the roles agree

| Question | Player | Game designer | Level designer | Artist | Producer |
|---|---|---|---|---|---|
| The five blocking bugs should be fixed first | Yes | Yes | Yes | Yes | Yes |
| The game needs a goal | Yes | Yes | Yes | – | Yes |
| A smaller world with more content | Yes | Yes | Yes | Yes | Yes |
| Door and transition should be the same thing | Yes | – | Yes | – | – |
| Real graphics can wait | – | Yes | Yes | Partly | Yes |

### Where the roles pull in different directions

- **Graphics now or later.** The artist wants to fix the draw order early, because it is hard to judge rooms with the wrong overlap. The producer wants the game loop first. A reasonable compromise: fix the draw order and the offset, but draw no new images until the loop works.
- **Keep or clear out systems.** The game designer wants to keep weight and volume for future puzzles. The producer wants to clear out what is not used. A reasonable compromise: keep the rules, but give the objects in the level real weights so that the rules are tested.

### Proposed order of work

**Step 1 – Make what exists stable**
1. Let the jump land: handle the vertical axis on its own and clamp the figure to the floor.
2. Introduce `startRoom` in the level file and stop picking rooms from a `HashMap`.
3. Move the arrival points out of the exit zones.
4. Let I and Esc react to a key press, not to a key being held down.
5. Fix the menu: two choices, two indices, and a help text that fits and is correct.

**Step 2 – Build a whole game loop in three rooms**
1. Separate picking up from using. The chest is opened, the key is picked up.
2. Add dropping objects.
3. Introduce a locked door that needs the key.
4. Add a goal and an end screen.
5. Make doors shared openings that the collision respects.

**Step 3 – Give the game stakes**
1. Introduce a hazard that does damage.
2. Let Game Over lead back to the menu.
3. Make it possible to stand on objects, so that the jump and stacking have a purpose.

**Step 4 – Make it look good**
1. Fix the draw order and the offset.
2. Draw the images that the small level needs.
3. Add three sounds: footsteps, pick-up and door.

**Ongoing:** turn the simulation into automated tests, one for each bug that is fixed.

### Verdict per role

| Role | Verdict today | Most important action |
|---|---|---|
| The player | The session locks up at the first jump | Fix the jump |
| The game designer | Rules exist, a game is missing | Build a key – door – goal chain |
| The level designer | Large empty rooms with broken connections | Door and transition as one thing, three dense rooms |
| The artist | Placeholders and the wrong draw order | Fix the draw order, draw a small selection |
| The producer | Good architecture, no playable delivery | Freeze new systems until a level can be completed |
