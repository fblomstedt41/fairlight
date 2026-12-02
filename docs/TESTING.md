# Testing

```
mvn test              # 166 fast tests
mvn verify -Pfull     # 169 tests: also long random runs and speed measurement
```

The tests live under `src/test/java/org/entos/fairlight/`. They run the game without a window.

## What is tested

| Kind | Where | What it tests |
|---|---|---|
| Rules | `core/MoveTest`, `HandlingTest`, `CombatTest` | Walking, jumping, landing, stepping up, climbing, fall damage. The weight limits 10, 25 and 100 kg, pushing, pulling, doors, keys, bolt, pressure plate, basket. Strikes, guards, hound, captain and both of the dragon's phases. The dragon's claw and tail: the length of the warning, that someone who runs away escapes, no blows while the head is down, and that the turn is decided halfway. The dragon's flight: it rises to the right height and cannot be hit in the air, the fire burns along the line but not a little to the side, a stone only protects someone standing close behind it, a landing on Tyra hurts her and throws her out, the dragon flies in both phases, and saving in the middle of a pass gives the same fight |
| Always true | `testkit/Harness` with `core.sim.Invariants` | Checked after every step in every test: nothing stands inside anything solid, no invalid numbers, health within bounds, at most 25 kg carried, every thing in one place |
| Random runs | `core/FuzzTest` | Random key presses with a fixed seed. The long run is 900,000 steps |
| Levels | `io/LevelIOTest`, `game/PlaythroughTest` | The level file reads back unchanged. The level check approves the base level and finds broken levels |
| The whole game | `game/PlaythroughTest` | A test player wins the base level with key presses. The bundled recording still wins |
| Saving | `io/LevelIOTest` | Save in the middle of the game, load and continue: the end state is the same as without a break |
| Modes | `game/FlowTest`, `CrossingTest` | Menu, pause, inventory, reading, defeat, saving. Change of space and the camera's glide |
| Picture structure | `render/StructureTest`, `scene/SceneTest` | Each thing is drawn in its own colour. The figure is never covered by a front wall, glimpses stay within their holes, the depth order has no cycles |
| Reference images | `render/ShotsTest`, `ScreensTest`, `editor/EditorViewTest` | Fixed scenes and every screen are compared pixel by pixel with saved images. The Courtyard at 12:00 and in rain, the Kitchen at 19:00 and the Ash Field at 01:00 |
| The pixel frame | `render/TexelFrameTest`, `UpscalerTest` | Moving the camera or gliding in zoom does not change a single pixel in the world. The picture is the same with and without the store of ready images. The enlarging gives even pixels |
| Shapes | `render/SolidsTest` | Each round shape finds the same surface as a slow search along the line of sight. The table of directions, the base light for each direction, and that the parts of a figure meet the same way whatever the order |
| The fire | `render/FireTest` | What stops the fire in the picture is exactly what gives cover in the rules, on a grid of points. The fire from the air is drawn where the rules burn, during the whole pass |
| Light and shadow | `render/LightingTest` | The figure can be seen in every space in the middle of the night under clouds: there is enough light, and at least half of the pixels at her edge differ clearly from the surroundings. A torch makes the floor one square away at least twice as bright, and the light falls off. Light does not leak into glimpses. A shadow on a table stays on the table. The cover from the dragon's fire covers at least 95 % of the zone that the rules count as covered. Saving at dusk and the number of threads do not change the picture. The ground in the Burnt Forest and on the Ash Field is light and varied enough to read in the middle of the night under clouds |
| Sound | `audio/AudioTest`, `SoundAnalysisTest`, `DspTest` | Every event has a sound or an explicit none. The sword sounds according to what it hits: wood, stone or metal. Sounds end up on the right side and get fainter with distance. Every variant of every sound is measured and checked against its category: brightness, how long it rings, length, bass and loudness. Metal rings longer than wood and stone. The filters, the reverb and the limiter. See [SOUND.md](SOUND.md) |
| Editor | `editor/EditorStateTest`, `EditorPanelTest` | A level built step by step in the editor is valid and can be won. A tower with stairs can be climbed. Undo and redo. Every button, list and field in the panel |
| Effects | `game/EffectsTest` | Sparks, ash, splinters and dust follow the events and vanish by themselves. The picture shakes when the dragon hits a stone |
| Motion | `game/MotionTest` | The legs follow the distance covered, and someone walking into a wall stands still. On a stair step the figure glides up over a few steps, and the foot never sinks into it. A turn goes one eighth at a time. A hit gives a red tint that fades without blinking, and the figure recoils from the blow. A long fall gives a deep landing and a ring of dust. Picking up bends the figure and the thing flies to the hand. The strike has nine frames and a trail. Footprints stay in the ash |
| Layers | `arch/LayerRuleTest` | Rules, scene and modes use no window libraries |
| Speed | `game/PerfTest`, `render/LightCostProbeTest` | A simulation step under 0.5 ms, a frame under 8 ms (median in the slowest space). Also measures the dragon awake, the dragon breathing fire, the dragon flying over and burning, and guards walking, at night. Last measured: 0.12 ms, and 6.1 ms with the dragon breathing fire, 5.9 ms when it flies over. The light in the worst case: 4.4 ms on one thread |

## Self-test in the real window

The tests above run without a window. The real window is tested with

```
java -jar target/askvinge.jar --selftest
```

The self-test opens the window and sends keys and mouse clicks through the same listeners that a person uses. It starts a game, walks, picks up the sword, jumps, strikes, opens the inventory and the pause menu, goes into the editor, clicks the panel's buttons, places a thing with the mouse, play-tests with F5, undoes, and then plays the whole playthrough in the window at eight steps per frame.

The report (`report.txt`) and the screenshots end up in `askvinge-selftest/`. The program exits with code 0 if everything passed and 1 otherwise. Games saved during the test are written to a temporary folder that is removed afterwards.

The screenshots need the terminal to have permission to record the screen (System Settings, Privacy & Security, Screen Recording). Without it, the report says so, and the rest of the test runs anyway.

Errors that occur while the game runs are written to `~/.askvinge/errors.log`, and the game carries on.

## The test player

`testkit/Bot` sees the game's state but affects it only through key presses, like a person. It can walk to a point (with pathfinding around obstacles), pick things up, fight and eat. `testkit/BaseRun` is its route through the whole base level and `testkit/DragonTactics` its way of facing the dragon.

If the level changes so that the route no longer works, the test says where the test player got stuck, with coordinates.

## Reference images

The images live in `src/test/resources/golden/`. When an image differs, the actual image, the expected image and the difference are written to `target/golden-diff/`, with an `index.html` page that shows them side by side.

After an intended change to the picture:

```
mvn test -Dgolden.update=true                       # rewrite all
mvn test -Dgolden.update=true -Dgolden.only=font    # only one
```

Look at the changed images in git before you check them in. The same flag rewrites the level file and the bundled recording when `BaseLevel` has changed. Run the tests once more afterwards, without the flag.

The images come out the same on all machines because text is drawn with the game's own bitmap font, and animation, flicker, clouds and particles follow the step number, not the clock. Everything that decides a pixel's colour is computed with integers, fixed tables or `StrictMath`.

The README screenshots in `docs/images/` are drawn by `ReadmeShotsTest` and rewritten with `mvn test -Dtest=ReadmeShotsTest -Dshots.update=true`.

## Gallery

Each test run writes images to `target/gallery/`:

- `space_<space>_12.png`, `_19.png`, `_01.png`: every space in the base level at midday, at dusk and at night
- `weather_C.png`, `weather_F2.png`: rain in the Courtyard and morning mist on the Spruce Path
- `things.png`: all things and figures with name and weight
- `figures.png`: Tyra, the guards, the captain and the hounds in all poses and facing every way: the strike in nine frames, hit, landing, jump, fall, pick-up, eating, drinking, the well, the door, climbing, stairs, pushing and pulling
- `dragon_poses.png`: all of the dragon's states, with the warning and blow of the claw and the tail, and the flight's take-off, hover, pass and landing
- `dragon_fire_day.png`, `dragon_fire_night.png`: the fire breaking against a stone
- `dragon_fire_air_day.png`, `dragon_fire_air_night.png`: the fire from the air and the burning trail
- `screen_*.png`: title, play and inventory

## Listening page

Each test run writes `target/sounds/index.html`. It lists every sound in the game with what it represents, its category and its measurements. You can play every variant of the sound and, next to it, the sound that played before the remake. The sounds are stored as WAV files in `target/sounds/new/` and `target/sounds/old/`. The analysis of each sound is in [SOUND.md](SOUND.md).

## Watch the game being played

```
java -jar target/askvinge.jar --demo
```

shows the test player's playthrough in the window.
