# Askvinge

![The dragon Askvinge flies over the Ash Field and burns a line of fire; Tyra stands beside it](docs/images/dragon-strafe.png)

An isometric adventure game in Java. Tyra, a charcoal burner's daughter, makes her way through the castle of Korpnäs to face the dragon Askvinge on the field north of it. The map has 20 spaces: forest, gatehouse, courtyard, hall, kitchen, cellar, smithy, chapel, two towers with a wall walk between them, and the Ash Field.

The game is an original work. The map, story, figures, pictures and sounds were made for this project, and every picture and sound is computed by the code. Nothing is loaded from image or audio files.

The picture is pixel art with per-pixel light. Torches, braziers and dragon fire glow and flicker, things cast shadows, and time passes from afternoon through dusk to a night with moon and stars. Outdoors it sometimes rains, mist lies in the forest and ash drifts over the field. The figures and the dragon are built from rounded shapes and move in their own motions in eight directions, and the dragon's fire visibly breaks against stones. Everything is drawn in memory on the CPU, without a graphics card.

## Screenshots

<table>
<tr>
<td width="50%"><img src="docs/images/glade.png" alt="Tyra in the rain in the forest glade where the game starts, next to the sword in a stump"><br><b>The Glade.</b> The game starts here, in the rain, with the sword in a stump.</td>
<td width="50%"><img src="docs/images/courtyard-fight.png" alt="Tyra strikes an ash soldier in the courtyard; the soldier turns red and sparks fly"><br><b>The Courtyard.</b> A sword stroke leaves a trail, and a struck ash soldier reddens and flinches.</td>
</tr>
<tr>
<td><img src="docs/images/courtyard-dusk.png" alt="The courtyard at dusk, lit by four braziers"><br><b>Dusk.</b> The braziers take over as the sky goes from blue to orange.</td>
<td><img src="docs/images/cellar-night.png" alt="Tyra in the dark cellar between wine tuns, lit by two candles, with ash hounds nearby"><br><b>The Cellar at night.</b> Two candles and the hounds' eyes.</td>
</tr>
<tr>
<td><img src="docs/images/forest-rain.png" alt="A forest clearing at dawn in the rain, with an ash hound beside Tyra"><br><b>Dawn in the forest.</b> Rain, low cloud and an ash hound.</td>
<td><img src="docs/images/inventory.png" alt="The inventory: five slots holding bread, a tower key and an iron weight, 9.7 of 25 kg, and the journal of scrolls"><br><b>Inventory and journal.</b> Weight decides what you can carry: five slots, 25 kg.</td>
</tr>
<tr>
<td><img src="docs/images/dragon-breath.png" alt="The dragon breathes fire across the Ash Field; the flames roll around a stone block"><br><b>Dragon fire.</b> The flames billow and break against the stones that give cover.</td>
<td><img src="docs/images/dragon-head.png" alt="Tyra strikes the dragon's lowered head while flames from its last breath still burn on the ground"><br><b>The opening.</b> The dragon can only be hurt while its head is down.</td>
</tr>
<tr>
<td><img src="docs/images/editor.png" alt="The level editor showing the courtyard with doors, openings and the grid"><br><b>Level editor.</b> Build spaces, doors, things and enemies, and play-test with F5.</td>
<td><img src="docs/images/victory.png" alt="The victory screen: Askvinge has fallen, time 3 min 50 s, health 15 of 20, scrolls 10 of 10"><br><b>Victory.</b> The test player's run: 3 min 50 s, all ten scrolls.</td>
</tr>
</table>

The screenshots are drawn by the game's own renderer from the shipped playthrough, interface included. Regenerate them with `mvn test -Dtest=ReadmeShotsTest -Dshots.update=true`.

## Running

Requires Java 17 or later and Maven.

```
mvn package
java -jar target/askvinge.jar
```

| Flag | Effect |
|---|---|
| `--demo` | Plays the bundled playthrough, in which a test player wins the whole game in a little under four minutes. Esc stops it and hands you the controls. |
| `--level file` | Starts with your own map instead of the base map. |
| `--replay file` | Plays back a recording. |
| `--mute` | Starts without sound. |
| `--selftest` | Exercises the real window: keys, mouse, the editor, play-testing and the whole playthrough. Writes a report and screenshots to `askvinge-selftest/` and exits with code 0 if everything passed. A window is shown for about a minute. |

Saved games and your own maps go in `~/.askvinge/`.

## Controls

| Action | Key |
|---|---|
| Walk | Arrow keys or WASD |
| Run | Hold Shift |
| Jump, climb onto a ledge | Space |
| Strike | J or X |
| Pick up, open, read, drink from the well | E |
| Grab and pull something heavy | Hold E and walk backwards |
| Push | Walk into the thing |
| Choose a slot | 1–5 |
| Eat or drink the chosen item | R |
| Drop the chosen item | Q |
| Inventory and journal | I or Tab |
| Pause | Esc or P |

The arrow keys follow the world's axes: up goes up and to the right on the screen, right goes down and to the right. Two keys at once give straight up, down or sideways.

## Rules in brief

- **Weight decides everything.** Anything up to 10 kg can be picked up. You carry at most 25 kg in five slots. Anything up to 100 kg can be pushed and pulled. Heavier things stay where they are.
- **A heavy load shows.** Above 12.5 kg you cannot run, and your jumps are shorter.
- **The room is the picture.** You see the space you stand in. Cross an edge and the picture glides to the next one.
- **Enemies stay in their own space.** A door is a way out.
- **Bread gives 5 health, a drink 8.** The well in the courtyard always fills you up to 10.
- **The dragon only takes damage while its head is on the ground.** While its head is up, it strikes with its claw at anyone in front and with its tail at anyone behind. Every blow is warned: the paw lifts or the tail tenses.
- **The dragon flies.** It takes off and hovers for a second, turned along a line through where you stand; the line glows faintly on the ground. Then it flies over and burns the line from above. Step aside. A stone only shelters someone standing close behind it. After landing it rests with its head down.

The full content, with map, locks, items and numbers, is in [docs/GAME_CONTENT.md](docs/GAME_CONTENT.md).

## Level editor

Choose Level editor in the menu. There you build spaces, openings, things, enemies and mechanisms with the mouse, and play-test with F5. A slider shows the room at any time of day. See [docs/EDITOR.md](docs/EDITOR.md).

## Testing

```
mvn test              # fast tests, a few seconds
mvn verify -Pfull     # everything, including long random runs and performance
```

The tests run the same game as the window, without a window. Among them is a test player that wins the whole game by pressing keys, and reference images of every screen. See [docs/TESTING.md](docs/TESTING.md).

After a test run, `target/gallery/` holds pictures of every space at 12:00, 19:00 and 01:00, of rain and mist, of every thing, of the figures' poses, of the dragon and of the screens. `target/sounds/index.html` lets you listen to every sound, next to the sound it replaced.

## What has been tested, and what has not

Tested by automated tests (166 fast, 169 with the long ones; all green at the last run):

- the rules for movement, weight, doors, mechanisms, combat and the dragon, including its flight;
- that the whole game can be won from start to finish;
- that saving and replaying give exactly the same game;
- that every space is drawn without errors in the depth order, and that the figure is never hidden by a front wall;
- that the figure is visible in every space in the middle of the night, that light does not leak between spaces, that cover from the dragon fire shows where the rules say it is, and that the camera never makes pixels swim;
- that every event has a sound, that the sword sounds like what it hits, and that every sound meets the measure for what it represents: brightness, ring, length and loudness (see [docs/SOUND.md](docs/SOUND.md));
- that the legs follow the distance walked, a step up is climbed smoothly, a turn goes through the directions in between, and a blow reddens and fades instead of blinking;
- every button, list and field in the editor's panel, and that a tower built in the editor can be climbed.

Tested in the real window with `--selftest`:

- that the window opens at the right size and draws at about 60 frames per second;
- that keys and mouse reach the game and the editor;
- that the sound device opens;
- that the whole playthrough passes through all 18 spaces on its way and ends on the victory screen.

Not tested by a person:

- **The feel.** How the controls, camera and sound come across.
- **Difficulty and play time.** The test player knows the way and dodges perfectly. The numbers for damage, health and timings were set on paper and tuned against the test player.

## Further reading

- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md): how the code is built
- [docs/TESTING.md](docs/TESTING.md): which tests exist and how reference images are updated
- [docs/EDITOR.md](docs/EDITOR.md): the level editor
- [docs/GAME_CONTENT.md](docs/GAME_CONTENT.md): map, items, enemies and numbers
- [docs/SOUND.md](docs/SOUND.md): an analysis of every sound, and how each is made
- [docs/IMPLEMENTATION_PLAN.md](docs/IMPLEMENTATION_PLAN.md): the plan the build followed
- [docs/GAME_ANALYSIS.md](docs/GAME_ANALYSIS.md) and [docs/ORIGINAL_CLONE_AND_ISOMETRY.md](docs/ORIGINAL_CLONE_AND_ISOMETRY.md): the analyses made before the build
- [docs/archive/](docs/archive/): notes about the earlier engine, kept as they were
