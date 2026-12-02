# The level editor

Choose **Level editor** in the game's menu. The texts in the game and the editor are in English; their names are given here as they appear. The editor opens the level that the game uses, shows one space at a time and has a panel on the right. Esc goes back to the menu.

The editor draws with the game's own drawing code, with light and shadows. All walls are shown as plinths, so that nothing blocks the view.

## Tools

| Tool | Does |
|---|---|
| Select and move | A click selects a thing, an opening or a mechanism. Dragging moves a thing. A click on empty floor selects the space |
| New space | Drag out a rectangle on the floor. The kind is chosen in the panel. Walls are drawn automatically |
| Stairs up | Press where the stairs should start and drag in the direction they should rise. The stairs reach the floor above, and that floor gets a hole where the head would otherwise hit the ceiling |
| Opening | A click near a wall places a Doorway, a Door, a Locked door, a Barred window or an Open side |
| Place thing | A click puts the chosen thing on the floor, or on top of whatever stands there |
| Mechanism | A click places a pressure plate or a basket, linked to the door placed most recently |

The things in the list are all of the game's archetypes: the start position (`player`), the dragon, enemies, furniture, items and light sources (`walltorch`, `brazier`, `candle`, `lantern`, `torch`).

## Properties

The selection is shown under **Selected**. Change it and press **Apply**.

- **Thing:** name, label, text (for scrolls), which door a key opens (*Opens door*), who carries the thing (*Carried by*), and whether it is turned a quarter turn.
- **Door:** name, locked, mechanical (opened only by a mechanism), grille (can be seen through), and a bolt on one side.
- **Mechanism:** which door it controls and what weight it needs.
- **Space:** name, type, floor, floor height, height and atmosphere (*Atmosphere*: `mist`, `ash`, `embers`, `dust` or `none`).

A key opens the door whose name is in the *Opens door* field. An enemy drops what it carries when it dies.

**Make goal** makes the selected creature the game's goal: when it dies, the game is won.

## Towers and floors

1. Select a room and press **New floor above**. A floor with the same floor area is placed on top, and the editor shows it.
2. Go down to the room with PgDn, choose **Stairs up** and drag from the foot of the stairs in the direction they should rise.
3. The stairs have one step per quarter unit of height, each 0.4 squares long. If they do not fit, the status line says how long they need to be.

Undo removes the whole flight of stairs with its hole. **Remove floor hole** removes the most recently made hole in the space shown. A space without a roof, such as a courtyard, cannot have a floor above.

## Time and weather

- **Time of day shown** is a slider for the hour the editor shows, so that you can see a room at dusk or at night while you build. It does not change the level.
- **Clock and weather...** sets the level's clock and weather: start hour, how many real minutes a day takes, a fixed hour (empty means the clock runs), share of rain and share of clouds.
- The atmosphere is chosen per space under **Selected**: ground mist (`mist`), ash (`ash`), ash and embers (`embers`), dust (`dust`).
- At a zoom below 0.5 the editor shows only the base light, without light sources and particles, so that large spaces stay fast.

## Keys

| Key | Does |
|---|---|
| Delete | Removes the selection |
| Ctrl+Z, Ctrl+Y | Undo, redo |
| PgUp, PgDn | Change space |
| F5 | Play-tests. F5 again goes back to the editor |
| Ctrl+S | Saves |
| Esc | To the menu |

## Checks

The level is checked after every change. The errors are shown at the top of the picture:

- **Errors in the structure**, such as a thing inside a wall or a key to a door that does not exist. The level then cannot be play-tested or saved.
- **Reachability errors**, such as a space that no one can get to. They do not stop the work, since a half-finished level often looks like that.

If it says *The level is valid and can be won*, every space, every key and the goal can be reached in the right order.

## Files

**Save** writes the level to `~/.askvinge/levels/<level name>.json`, or to the file given with `--level`. The saved level also becomes the one that **New game** uses until the program is closed.

Start the game with a saved level:

```
java -jar target/askvinge.jar --level ~/.askvinge/levels/my-level.json
```

## Things to keep in mind

- A space must be at least 2 × 2 squares and must not overlap another space.
- When a space is added or removed, the walls are redrawn. Openings that still fit in a wall come along; the rest are dropped. The status line says how many.
- Hatches in the floor, like the cellar hatch in the Kitchen, cannot yet be made in the editor. They are written in the level file.
- Stairs only go upwards from the space shown. For stairs going down: go to the floor below and build them from there.
