# Implementation plan: from unfinished engine to complete, tested game

## Background

The project in `fairlight/` is today an unfinished engine: 67 Java files, 8,333 lines, no tests. It cannot be played. The jump locks the figure, the room change bounces back and forth, walls are drawn in a different place from where they stand, and there are no enemies, no combat, no sound, no saving, no editor and no goal.

The goal is a finished game that can be played from start to victory, with an architecture you can trust: the rules must be testable without a window, the whole adventure must be playable through automatically, and the picture must be checkable against saved reference images.

The work is large. It amounts to rewriting almost all of the code and adding as much again. That is why it is split into nine phases, each of which ends with something you can run.

## Decisions the plan builds on

Made by you on 2026-11-28:

| Area | Decision |
|---|---|
| Code base | A new rule core in a new, tested package with no graphics dependencies. What works is reused. Old code is removed step by step. |
| View | The picture is locked to the space the figure stands in. At the edge the camera glides to the next space. The figure keeps its place in the world. |
| Front walls | The two walls nearest the viewer are only hinted at, with a low plinth and door frames. The two back walls are drawn in full. |
| Weight | Pick up at most 10 kg per thing, carry at most 25 kg, push at most 100 kg. Anything heavier is immovable. |
| Items | Keys, parchment scrolls, bread and drink. |
| Combat | Melee with a sword. Guards, enemies and a dragon. |
| Perspective | The camera chooses the zoom per space and zooms out when something large must be seen in full. |
| Graphics and sound | Made by code, replaceable with handmade work later. |
| Scope | About 20 spaces, 30–45 minutes of play. |
| Editor | An editing mode in the game, with direct switching to play mode. |

Gaps I filled in myself, which you can change:

- **The game is a work of its own, with the working title Askvinge.** Its own map, its own story, its own characters and images. The package name in the code is left untouched, but the name in the window and the menu is changed.
- **The game's texts are in Swedish.**
- **The volume limit in the inventory is removed.** Weight and five slots are enough.
- **The game gets a goal, defeat, pause and saving**, since none of these exist today.
- **Compass directions follow the picture.** North is up and to the right on the screen, that is, lowest Y. The back walls are then north and west, the front walls south and east.

### Correction: how much a wall hides

I said earlier that a wall hides the floor behind it to twice its height. That is not true for today's code. There, a height unit is 20 pixels and a floor square is 40 × 20, and then the wall hides floor to a depth equal to its height. The examples in `docs/ORIGINAL_CLONE_AND_ISOMETRY.md` are therefore wrong: over a wall of 3, 17 of 20 units are visible, not 14, and a door of 2 shows 2 units of floor, not 4. The document is corrected in phase 0.

The new game gets a scale where the rule of twice the height really holds:

| Measure | Value |
|---|---|
| Logical image | 640 × 360 pixels, shown at double size in a window of 1280 × 720 |
| One floor square | 64 × 32 pixels at zoom 1 |
| One height unit | 64 pixels |
| Projection | screenX = (x − y) · 32, screenY = (x + y) · 16 − z · 64 |
| The figure | half a square wide, one height unit high |

## Architecture

### Layers

Three layers can run without a window: the rules (`core`), what is to be drawn and in which order (`scene`), and the game's modes (`game`). Window, graphics and sound sit outside. The tests therefore run exactly the same game as the window does.

Everything lives under `src/main/java/org/entos/fairlight/`. Dependencies only go downwards in the table.

| Package | Contents |
|---|---|
| `app` | `Main`, `GameWindow`, `GameLoop`, `KeyboardInput`, `MouseInput`, `ReplayPlayer` |
| `editor` | `EditorState`, tools, `Picking`, `EditorOverlay`, side panel |
| `audio` | `Synth`, `SoundBank`, `AudioDirector` (event to sound), `AudioSink` with `JavaSoundSink` and `NullSink` |
| `render` | `Renderer` (scene to `Graphics2D`), `IdBufferRenderer`, `SpriteCache`, `BitmapFont`, `ui.Hud`, `ui.Menus` |
| `art` | `BoxPainter`, `TilePainter`, `FigurePainter`, `Palette`: the image generators |
| `game` | `Session` (simulation, camera, events), `GameFlow` (menu, play, pause, inventory, reading, defeat, victory, editing) |
| `io` | `Json`, `LevelIO` with `Migrations`, `SaveIO`, `ReplayIO` |
| `scene` | `Projection`, `Camera`, `CameraDirector`, `SceneBuilder`, `DepthSorter`, `WallPresentation`, `GlimpseBuilder` |
| `core.sim` | `Simulation`, `InputFrame`, `MoveResolver`, `WallGeometry`, `Handling`, `Interaction`, `Mechanisms`, `Membership`, `Combat`, `Ai`, `Rng`, `Invariants` |
| `core.level`, `core.save` | `WorldFactory`, `LevelValidator`, `ReachabilityGraph`, `WorldSnapshot`, `StateHash` |
| `core.model`, `core.def`, `core.event`, `core.geom` | `World`, `Space`, `Wall`, `Opening`, `Body`, `Door`, `Trigger`, `Inventory`; `Catalog`, `Archetype`, `Rules`; `GameEvent`; `Point3D`, `Bounds3D` |

`core`, `scene` and `game` must not use `java.awt` or `javax.swing`. A test reads the source files and fails the build if they do.

### What happens to today's code

| Today's code | Fate |
|---|---|
| `core/Point3D`, `core/Bounds3D` | Moved to `core.geom` and get an overlap test |
| `graphics/viewport/Viewport.java` | Becomes `scene.Projection` with the new scale and an inverse function for the editor's mouse pointer |
| `core/config/GameConfig.java` | Becomes `io.Json` |
| `core/display/Display.java`, `GameLoop.java` | Become `app.GameWindow` and `app.GameLoop`, with a sleep between frames |
| `input/InputManager.java` | Replaced by `KeyboardInput`, which hands over a finished `InputFrame` per step |
| `FairlightGame.java`, `entities/`, `world/`, `inventory/`, `ui/`, the rest of `graphics/`, `tools/` | Removed when phase 1 is done |
| `resources/sprites`, `data`, `levels` | Removed when generated images and a new map exist |
| `docs/` (41 files) | Moved to `docs/archive/`. New ones are written: architecture, testing, editor, game content |

### The core model

- **Everything is boxes.** Figures, furniture, items and walls are boxes with a position, a size and a weight in kilos.
- **Spaces are rectangles that lie edge to edge** in the same world coordinates, with a floor height and a ceiling height. Tower floors are stacked.
- **The wall is owned by the world, not by a room.** It stands on the shared edge and has a list of openings: doorway, door or window.
- **The floor is also a slab with openings.** This is needed for the cellar hatch and for the stairwells in the towers.
- **An opening is described once.** `WallGeometry.solidPieces` gives the wall or floor minus the openings as a list of boxes. Collision, drawing and sight use the same list, so they cannot disagree.
- **A closed door is a box** that fills the opening. It is opened by a key, by a bolt on one side or by a mechanism.
- **Mechanisms are a trigger linked to a door.** The trigger is weight on a surface (pressure plate, basket) or something done by hand (bolt, hatch). The effect is to open, close or unlock for good.
- **Coordinates lie on a grid of 1/16 square**, and the calculations use only ordered collections. The same input then gives the same game every time.

### One step of the simulation

`Simulation.step(InputFrame)` runs 60 times per second, in this order:

1. The player's keys become an intent.
2. The enemies choose an intent, in id order.
3. Actions: strike, pick up, drop, use, doors, mechanisms.
4. Movement for each box: gravity, then the X axis, the Y axis and the Z axis one at a time.
5. Which space each box belongs to.
6. Rules: death and victory.
7. A check of what must always hold (see Testing).
8. The step's events are handed out.

**Movement is tried one axis at a time.** The box is swept along the move, the nearest obstacle is found and the box stops edge to edge. This fixes the jump bug in today's `Player.java`, where the whole move is accepted or refused at once.

- **Step up:** the figure steps up onto an obstacle that is at most 0.25 above its feet.
- **Climb:** with the jump key, the figure gets up onto an edge up to 1.0 above its feet.
- **Push:** if the obstacle weighs at most 100 kg it moves, more slowly the heavier it is. Whatever stands on top comes along.
- **Pull:** if the player holds the grab key and backs away, the thing comes along. This means nothing can be pushed stuck for good.
- **Pushable things stay in their space** and cannot be put in a doorway or on stairs.
- **Land:** contact downwards gives the event `Landed` with the fall height, which controls fall damage.

**Membership with a margin.** A box stays in its space until its centre is 0.25 outside the edge. This gives half a square of slack, so the picture does not switch back and forth on the threshold. Arrival points and trigger zones go away entirely.

**Events.** The core knows nothing about sound. It hands out a list of events per step (`Landed`, `PickedUp`, `DoorOpened`, `Hit`, `SpaceChanged` and so on). `Session` passes them on to sound, effects and the interface, and the tests read the same list.

### The picture

**Depth order.** `DepthSorter` compares boxes in pairs: a box is drawn before another if it lies entirely behind it on one of the three axes. The pairs are then sorted topologically. This holds regardless of size, so a dragon is just a big box. In rare cases three boxes can form a cycle; then the largest is split into slices and the sorting is redone. A counter of unresolved cycles must always be zero in the tests.

**The wall rule.** `WallPresentation` decides for each wall, based on the space the figure stands in:

- the edges with the lowest X and the lowest Y are drawn in full,
- the edges with the highest X and the highest Y are drawn as a plinth 0.2 high, with door frames at full height.

The plinth hides 0.4 squares of floor. So nothing that can be picked up is placed closer than 0.5 to a front edge.

**Glimpses.** For every door and window in a back wall, the neighbouring space's floor and contents are drawn, clipped to the shape of the hole and in darker colours. Only one space deep. An open side towards a neighbouring space at the back, as between two parts of the forest, counts as an opening of full width.

**The camera.** Each step, `CameraDirector` works out what must be seen:

1. The zoom is chosen so that the space fits, within limits for the space's kind.
2. The zoom is lowered further until everything marked "must be seen" fits, for example the dragon.
3. The camera is centred on the figure but stops at the space's edges. If the whole space fits, the picture stands still.
4. Position and zoom glide smoothly towards the target.

The room change needs no code of its own: when the figure changes space, only the target moves, and the camera glides there, also up and down in the towers. The zoom at the dragon works the same way.

**Sharpness.** The pixel art is drawn at full magnification and scaled down once to the current zoom. If that is too slow, the resting zoom is locked to whole numbers.

### Enemies and combat

- **States:** idle, noticing, chasing, striking (wind-up, hit, recovery), returning. Hurt and dead interrupt these.
- **Perception:** an enemy sees the figure when they are in the same space and within range. The enemy does not leave its space, so a door is an escape route.
- **Hit:** at the moment of the hit, the hit area is the attacker's box extended forwards. Each strike hits a target once.
- **Knockback:** a burst of speed that the normal movement handles. The dragon is too heavy to be knocked back.
- **The dragon is made of parts:** body (solid, invulnerable), head (vulnerable when lowered), tail and fire cone. It follows a schedule with fixed times.
- **Cover:** fire does not harm someone who has a stone between themselves and the dragon's head.
- **Nothing in the enemies' behaviour is random.** All times are fixed, so every fight can be replayed exactly.

### The editor

- **The same model and the same drawing as the game.** The editor changes the level's description, and the game's own drawing code shows it, with a grid and markers on top. All walls are shown as plinths.
- **Tools:** space, wall, opening, thing, enemy, mechanism link, start position and goal. Properties such as weight and key are set in a side panel.
- **The mouse:** the screen point is converted to a floor square. For things, the front-most one under the pointer is chosen.
- **Undo:** every change saves a copy of the level. The level is a few kilobytes, so this is cheap.
- **Play-test:** a button checks the level, starts the game from it and goes back to the editor with Esc.
- **Check before saving:** errors in the structure stop the save. Something that cannot be reached becomes a warning while you work.
- **File format:** JSON with a version number and a fixed field order, so that loading and saving give the same file.

### Saving

A saved game contains the level's name, the step number and the state of everything that moves: positions, health, doors, mechanisms, the enemies' states, the inventory and the scrolls read. Three slots, and automatic saving at every change of space. On defeat the game continues from the latest save.

## The game in brief

The full content is in the appendix at the end. It is to be saved as `docs/GAME_CONTENT.md` in phase 0.

- **Story:** Tyra, a charcoal burner's daughter, finds a letter in the forest south of the castle of Korpnäs. The dragon Askvinge has burned the fields in the north, and the castle's guards are now empty suits of armour filled with ash. The only way to the field goes through the castle.
- **Goal:** defeat Askvinge on the field. **Defeat:** health runs out.
- **Map:** 20 spaces. Four parts of the forest, the Gatehouse, Courtyard, Long Hall, Kitchen, Cellar, Smithy, Chapel, Gate Passage, Armoury, the Bell Tower on three floors, the Wall Walk, the Watchtower on two floors and the Ash Field.
- **Locks:** four keys and five mechanisms (pressure plate, hatch, basket with counterweight, bolt, portcullis).
- **Six places where weight solves something:** ale barrel on the pressure plate, flour crate away from the hatch, cask out of a row, pew under a niche, 15 kg in a basket, stone block as cover from fire.
- **Enemies:** 7 ash hounds, 9 ash soldiers, an ash captain and the dragon.
- **The dragon fight:** the camera zooms out to 0.5 so that the whole field and the whole dragon can be seen. Tyra is then about 16 × 32 pixels.

The times, the damage and the length of 30–45 minutes are worked out on paper, not played. They are adjusted in phase 8.

## Testing

Everything runs with `mvn test` (fast) and `mvn verify -Pfull` (everything). `pom.xml` gets `maven.compiler.release` 17, a pinned surefire and running without a window.

| Kind | What it tests |
|---|---|
| Rule tests | Landing, stepping up, climbing, corners, the weight limits 10, 25 and 100 kg, wall pieces, membership, mechanisms, combat timing, depth order for pairs, projection there and back |
| Mode table | Each mode in `GameFlow` against each key: menu, play, pause, inventory, reading, defeat, victory, editing |
| Scenarios | A small world is built in code, key presses are fed in step by step, and state and events are checked. Example: 120 steps on a threshold give at most one change of space |
| Always true, every step of every test | Nothing stands inside anything solid. No invalid numbers. Health within bounds. At most 25 kg carried. Every item is in exactly one place. Two runs give the same result |
| Random runs | Random key presses with a fixed seed, 100,000 steps per space |
| Level check | Walls on edges, openings within walls, nothing overlaps at the start. Every space, every key and the goal can be reached in the right order, taking mechanisms and weights into account |
| The whole game | A test player wins the game without a window. It follows a script with commands such as "go to", "push to" and "strike until dead", sees the game's state but affects it only through key presses. The recording is rerun as a guard against regressions and can be shown with `--replay` |
| Alternative routes | Stool instead of pew, stools instead of iron weights, back up into the Watchtower with the crate |
| Saving | Save at step T, load and continue: the end state is the same as without a break |
| Reference images | Fixed scenes are drawn to an image in memory and compared with saved images |
| Picture structure | Each thing is drawn in its own colour in a hidden image. On a grid over every space, it is checked that the figure is never covered by a front wall, that glimpses stay within their holes, and that what should be seen through a window really is seen (the field gate key from the Kitchen) |
| Sound | Every event has a sound or an explicit "none". The sounds are not silent, do not clip and are the same every time |
| Speed | Simulation step at most 0.5 ms with 200 boxes, drawing at most 8 ms, no file read after start |

**The reference images come out the same on all machines** because of a bitmap font of our own instead of a system font, animation that follows the step number instead of the clock, and fixed seeds in the image generators. When an image differs, the actual image, the expected image and the difference are written to `target/golden-diff/`. A reference is replaced with a flag and reviewed as an image in git.

**A gallery** is written to `target/gallery/` with every space, every image and every screen, so that you can browse everything without playing.

## Phases

Each phase ends with something you can run and a named set of tests that pass. The technically hardest work comes early.

| Phase | Goal | Main work | Done when |
|---|---|---|---|
| 0 | Test foundation | `pom.xml`, package skeleton, `InputFrame`, test framework, image comparer, bitmap font, the import rule. The appendix is saved in `docs/`, the analysis document is corrected, old documents are archived | `mvn test` is green with one test of each kind |
| 1 | Walk and jump | Model, `MoveResolver`, simple box images, `Projection`, new window. Old code is removed | The figure walks, jumps, climbs and lands on boxes in one space |
| 2 | Spaces and picture | Walls, floors and openings, membership, `DepthSorter`, the wall rule, glimpses, camera, sharpness | Three spaces, from a small room to a courtyard and one floor up: the picture glides and zooms, and the figure is never hidden |
| 3 | Things | Weight, push, pull, pick up, drop, doors, keys, mechanisms, scrolls, food, fall damage, interface, modes | A small level with a key, a pressure plate, a door and a goal can be won |
| 4 | Proof | Level file, level check, saving, test player, recording | The test player wins the small level without a window |
| 5 | Combat | Enemies, states, strikes, knockback, the dragon's parts and schedule, framing of large creatures | The test player defeats an ash soldier and a test dragon |
| 6 | Editor | Tools, mouse, undo, play-test | The small level is rebuilt in the editor and won |
| 7 | Graphics and sound | Generators, sound synthesis, linking events to sounds | The gallery has no placeholders |
| 8 | Content | The whole level is written once as code and saved as a level file, which can then be changed in the editor. Balancing, packaging | The whole game is won by the test player and by you |

Phase 7 can run in parallel from phase 2, since graphics and sound sit behind their own interfaces.

## Risks

| Risk | How the plan limits it |
|---|---|
| Collision in corners and at edges | One axis at a time, a check every step, random runs, and failing states are saved so that they can be loaded |
| Cycles in the depth order | Exact pair rule, splitting the largest box, the counter must be zero; tested in phase 2 with a box the size of the dragon |
| Reference images differ between machines | Our own font, few reference images; the picture structure check carries most of the weight |
| Scaling at zoom becomes slow | Measured in phase 2, with whole-number zoom as a fallback |
| The scope (editor, generators, map) | Simple box images are good enough until phase 7, the editor shares drawing code with the game, the map is made last |
| The test player's script breaks when the map changes | The level check proves that the game can be won independently of the script, and the script names its targets by name, not by coordinates |
| The game is unbalanced or the wrong length | The numbers live in a rules file, not in the code; the test player measures time and remaining health |
| Generated images turn out too simple | Graphics and sound sit behind interfaces, so handmade material can be added without code changes |

## Way of working

- **Branch:** the work is done on a new branch from `feature/render-try-n-error`.
- **Commit:** I suggest one commit per phase when the phase's tests pass, without push. This applies only if you approve it.
- **Check-in:** after phase 2 you should look at the picture and the camera, since that is where the feel is decided.

## How to try it

- `mvn test` runs the fast tests, `mvn verify -Pfull` runs everything, including the full playthrough.
- `java -jar target/<game>.jar` starts the game. `--replay <file>` shows the test player's playthrough in the window.
- `target/gallery/` contains images of all spaces, figures and screens.
- `target/golden-diff/index.html` shows differing reference images side by side.

---

