# Architecture

The code lives under `src/main/java/org/entos/fairlight/`. Three layers can run without a window: the rules, the scene and the game modes. Window, graphics and sound sit on top. The tests therefore run exactly the same game as the window.

## Layers

Dependencies only go downwards in the table. A test (`LayerRuleTest`) reads the source files and fails the build if `core`, `scene`, `game` or `io` use window, graphics or sound libraries.

| Package | Contents |
|---|---|
| `app` | `Main`, `Game` (the running program), `SelfTest` (a test run in a real window), `GameWindow`, `GameLoop`, `KeyboardInput`, `EditorController`, `Problems` (error log) |
| `editor` | `EditorState` (all changes, without a window), `EditorView`, `EditorPanel` |
| `audio` | `SoundBank` (all sounds, see [SOUND.md](SOUND.md)), `dsp.Dsp` (filters, noise, modal synthesis, formants), `AudioDirector` (event to sound, position and distance), `JavaSoundSink` (stereo mixer), `Reverb`, `Room`, `Sound`, `NullSink` |
| `art` | `PixelArt` (things, walls and floors), `Figures` (people and hounds), `DragonArt` (the dragon), `Rig` (a figure's own frame of reference), `SwordPath` (the path of the sword stroke), `Materials` (colour ramps and surfaces), `Icons` (images in the inventory), `BoxPainter` and `Palette` (simple boxes for the tests' check images) |
| `render` | `FrameComposer` (the frame), `TexelRaster`, `Solid` (round and rotated shapes), `SpriteCache`, `FigureCache`, `LightPass`, `Outline`, `FireFx`, `SwingFx` (the sword's trail), `ShadowPass`, `Particles`, `Bloom`, `Upscaler`, `Bands`, `BitmapFont`, `ui.Ui`. `Renderer` and `IdPainter` draw the tests' check images |
| `game` | `Session` (world, rules, camera, effects), `Motion` (the picture's memory of how the figures move: step phase, height on stairs, turning, hit, landing, pick-up), `GameFlow` (modes and menus) |
| `io` | `LevelIO`, `SaveIO`, `ReplayIO`, `Json` |
| `scene` | `Projection`, `SceneBuilder`, `DepthSorter`, `WallPresentation`, `CameraDirector`, `Atmosphere` (light, shadows and weather are added to the scene), `LightBuilder`, `EnvironmentBuilder`, `FireGeometry` (what stops the dragon's fire), `Noise` |
| `core.sim` | `Simulation`, `MoveResolver`, `Actions`, `Combat`, `Ai`, `DragonReach` (the reach of the claw and the tail), `Mechanisms`, `Membership`, `Los`, `Invariants` |
| `core.level` | `LevelDef`, `LevelBuilder`, `WorldFactory`, `LevelValidator`, `BaseLevel`, `MiniLevel` |
| `core.model`, `core.def`, `core.event`, `core.save`, `core.geom` | The parts of the world, the game's numbers, events, saved state, geometry |

## The world

- **Everything is boxes.** Figures, furniture, items, doors and stair steps are `Body`: a box with a position, a size and a weight in kilos.
- **Spaces lie edge to edge** in the same coordinates. Tower floors are stacked.
- **Walls are owned by the world**, not by a room. `LevelBuilder.autoWalls` runs a wall along every edge, one per neighbour.
- **An opening is described once.** `WallGeometry` gives the wall minus the openings as boxes. Collision, drawing and sight use the same boxes.
- **Floors are slabs with holes**, for the cellar hatch and the stairs.
- **Compass directions follow the picture.** North is lowest Y, up and to the right on the screen.

## One step

`Simulation.step(InputFrame)` runs 60 times per second:

1. the player's keys become intent (walk, grab, jump, strike, use),
2. the enemies choose intent,
3. the player's strike hits,
4. each box moves: X axis, Y axis, then height,
5. the mechanisms read their weight,
6. each box gets its space,
7. timers count down.

The step hands out a list of events. Sound, interface and tests read the same list.

**Movement is tried one axis at a time** in `MoveResolver`. The box is swept along the move, the nearest obstacle is found, and the box stops edge to edge. A figure steps up onto obstacles that are at most 0.25 high, and with the jump key it climbs onto edges that are at most 1.0 high.

**Nothing in the game is random.** The same keys give the same game, which saving, replays and tests rely on.

## The picture

- **Projection:** screenX = (x − y) · 32, screenY = (x + y) · 16 − z · 64. A wall therefore hides floor to twice its height.
- **Depth order:** `DepthSorter` compares boxes in pairs. A box is drawn before another if it lies entirely behind it on some axis. The pairs are sorted topologically. The number of unresolved cycles is counted and must be zero; the tests require this in every space.
- **The wall rule:** the edges with the lowest X and Y are drawn in full. The edges with the highest X and Y are drawn as a plinth with door frames. Walls along X are extended over the corners and walls along Y are shortened, so that two walls never cut into each other.
- **Glimpses:** through doors and windows in back walls the neighbouring space is drawn, clipped to the hole and in darker colours.
- **The camera:** `CameraDirector` chooses the zoom by the space's kind and lowers it until large creatures fit. Position and zoom glide towards the target. The room change has no code of its own: when the figure changes space, only the target moves.
- **The pixel frame:** the world is first drawn into a low-resolution image where one pixel is 2 × 2 screen pixels at base scale, and the grid is fixed to the world (`render/FrameComposer`). Then it is enlarged to the window (`render/Upscaler`): each screen pixel gets the colour of the pixels it covers, weighted by share, so the pixels stay even, also at a zoom that is not a whole number.
- **Rasterisation:** `render/TexelRaster` works out exactly which pixels each face of a box covers, with half-open bounds, without Java's line drawing. The same state therefore gives the same pixels wherever the camera is, and a test requires that moving the camera does not change a single pixel.
- **The helper buffer:** besides its colour, each pixel carries a number with its height, which way the surface faces, which space it belongs to (its own, a glimpse or the sky), whether it gives off light itself, whether it is the figure, its material class, the shadow's strength and whether it lies in cover from the dragon's fire. Light, shadows and particles read only that buffer.
- **Materials:** `art/Materials` gives each surface a colour ramp that pulls towards blue in darkness and towards warm in light, and the colour is worked out from the pixel's position in the world. Cut stone, flagstones, cobbles, planks, grass, earth, burnt ground and ash therefore never repeat. Figures and things are painted in `art/PixelArt` with materials in their own coordinates.
- **Round shapes:** `render/Solid` has an ellipsoid, a rounded cone, a cylinder, a rotated box and a membrane. Each pixel gets the shape's nearest point along the line of sight and its direction, as an index into a table of 64 directions in the helper buffer (bits 26–31). `LightPass` lights such pixels by their direction. Along a pixel's line of sight the height is also the depth, so a small z-buffer per figure is enough for round parts to meet each other correctly, and things standing in the room are drawn with a depth test against the image.
- **Figures:** people and hounds are built in `art/Figures` from round shapes in the figure's own frame of reference (`art/Rig`), facing eight ways, and set in a pose per frame. The state and the frame come from `SceneBuilder`, for example as `walk:3`. Each pose is drawn once with the foot at the origin and stored in `render/FigureCache`, and is then copied in where the figure stands.
- **The dragon:** `art/DragonArt` draws the whole dragon as one image: body, neck up to the head, jaw, tail, legs and wings. The image is redrawn every three steps and stored in between. The aim is rounded to four degrees. In the air the legs are drawn in, the wings beat and the tail stretches straight back. A large shadow on the ground shows where it is, and the camera includes the flying dragon.
- **Fire from the air:** the rules and the picture work out where the fire reaches the ground with the same function (`core.sim.DragonReach.strafeGround`). `render/FireFx` draws the stream from the mouth down to the ground and the burning trail from `Scene.AirFire`. Code that counted the dragon's height as ground level now uses the ground's height (`Brain.groundZ`).
- **Outline and rim light:** `render/Outline` lightens the edges of figures against the sun or moon and darkens them a little by day. Whatever E acts on gets a gold outline.
- **The dragon's fire:** `render/FireFx` draws the sparks of the in-breath, the jet, the flames on the ground, the soot and the smoke from the step number, with no state of its own. Each flame is a soft spot of heat (and smoke when it dies) laid into a buffer over the fire's area. Where flames overlap, the fire gets hotter. A swirling noise field gives tongues and billowing clouds. The heat is coloured from dark red to white and laid over the image as light. A flame further into the picture than the figure is hidden by her. `scene/FireGeometry` decides where the fire is stopped, with the same rule as the game (`core.sim.Los`); a test requires that they agree.
- **Ready images:** still things are drawn once and stored in `render/SpriteCache`, per kind, state and animation frame. A test requires that the picture is the same with and without the caches.
- **The window:** each frame is drawn into an image in memory, and the window shows the latest finished one. So the game loop never waits for the screen. An earlier approach, drawing directly into the window's screen buffer, caused freezes of a whole second on macOS now and then.
- **Effects:** `Session` makes sparks, dust and ash from the step's events and adds them last in the scene. They do not affect play. The camera shakes when the dragon hits a stone.

## Light, time of day and weather

A frame is built in this order:

| Step | Where | Contents |
|---|---|---|
| 1 | `scene/Atmosphere` | The scene gets the time of day, weather, light sources and shadows, as plain data without a window |
| 2 | `TexelRaster`, `PixelArt` | Glimpses, floors, walls, things and figures, in depth order |
| 3 | `FrameComposer.sky` | Sky with a gradient, stars and clouds, or darkness indoors, wherever nothing else has been drawn |
| 4 | `ShadowPass` | Shadows under things, from sun and moon, and the cover behind stone from the dragon's fire |
| 5 | `LightPass` | Light per pixel: base light for the space and the surface's direction, light sources, ground mist and swaying grass |
| 5b | `Outline`, `FireFx`, `SwingFx` | Edges of figures, the dragon's fire and the sword's trail |
| 6 | `Particles` | Rain and splashes, ash, embers, dust, sparks and birds |
| 7 | `Bloom` | Glow around fire, computed at quarter resolution and laid back with a smooth transition (bilinear), so that it does not show as squares. The image is drawn 12 pixels beyond what is shown, so that the glow at the edge never depends on where the image ends |
| 8 | `Upscaler` | Enlarging to the window |

- **The clock** is worked out from the step number and the level's `day` (`core/model/DaySettings`). Saved games and recordings therefore get the right time without fields of their own. The base level starts at 15:00, and a day takes 72 minutes.
- **The base light** comes from `scene/EnvironmentBuilder`: a table over the day gives the sky, the sun or moon, and their direction. Clouds and rain dampen it. Indoors the base light is weaker and warmer.
- **The light sources** come from `scene/LightBuilder`: torches, wall torches, braziers, candles, lanterns, forge, hearth, dragon fire along the fire cone, light through doors and windows from brighter neighbouring rooms, and a faint glow around the figure. Fire flickers with the step number and gives less light in full daylight.
- **Light stays in its space.** A light source lights only pixels from the same space, so fire in a room never lights what is seen through an opening. Each tile of 16 × 16 pixels counts at most four lights per space.
- **Shadows:** an oval under each thing falls only on the surface it stands on. Sun and moon cast shadows outdoors, long ones at dusk. The cover behind stone from the dragon's fire is drawn from the same calculation that the rules use (`core.sim.Los`).
- **Weather per space:** the level gives `weather` (seed, share of rain, share of clouds) and, per space, `ambience`: `mist`, `ash`, `embers`, `dust` or none. Rain falls only outdoors. The particles have no state of their own; each particle's position is worked out from the step number, so everything is the same on replay.
- **The darkness is only for the eye.** The rules and the enemies' sight are not affected by time or weather.
- **Threads:** the light and the enlarging can be split over several threads (`render/Bands`, the property `askvinge.threads`). One thread is the default, since more threads gave more uneven frame times on macOS. The picture is the same whatever the number of threads.

## Levels and saving

- A level is a `LevelDef`, saved as JSON with a version number. Reading and writing a level gives the same text. Version 2 added `day`, `weather` and `ambience`; older levels are upgraded automatically (`io/Migrations`).
- The base level is written in `BaseLevel` and ships as `levels/askvinge.json`. A test requires that the file and the code agree.
- A saved game (`WorldSnapshot`) contains everything that can change. The fixed parts are read from the level.

## Departures from the implementation plan

| The plan said | What it became | Reason |
|---|---|---|
| Image at full magnification, then scaled down | A low-resolution pixel frame that is enlarged to the window | Gives pixel art with even pixels at any zoom, and makes light per pixel possible without a graphics card |
| The dragon's body 5 × 2 squares | The body is 3 × 3 in the collision; tail and wings are drawn outside it | A square body can turn without getting stuck on anything |
| A gap of 1.0 in the stairs to the Bell Chamber | The stairs are whole | A jump up a flight of stairs did not work with the jump height |
| Cycles in the depth order are resolved by splitting boxes | Cycles are counted and must be zero | No cycles arise since the walls stopped cutting into each other at the corners |
| The Wall Walk's parapet 0.5 high | 2.0 high | A low parapet could be climbed over, down into locked rooms |
| The graphics upgrade: the spaces' fixed layers are drawn in advance and copied in | Floors and walls are rasterised every frame; only still things are stored as ready images | The exact rasterisation is fast enough (the whole frame takes 2–5 ms), and without prepared layers the depth order cannot go wrong |
| The graphics upgrade: four threads | One thread is the default | More threads gave occasional frames of 30–40 ms on macOS |
| The dragon is redrawn every frame | The dragon is redrawn every third step and the aim is rounded to four degrees | Redrawing it every step cost 2 ms and broke the 8 ms limit with fire; twenty images per second is common for pixel art |
