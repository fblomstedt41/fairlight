# Fairlight, the clone and the isometric room – an analysis from five roles

**Date:** 2026-11-28

This document examines three things:

1. **The original** – *Fairlight* for the ZX Spectrum (The Edge, 1985).
2. **The clone** – the PC port [j-pastor/fairlight](https://github.com/j-pastor/fairlight) on GitHub, built in Godot.
3. **The wish list** – an isometric game with rooms, courtyards, large and small areas, tall tower rooms, low spaces, and where you can see several rooms at once through windows and open doors.

Five roles assess all three. At the end there is a synthesis and what it means for our own project.

## Short conclusion

- **The original** is a small number of rules that apply to everything. Every thing in the world is a box with a size and a weight, and the same rules govern the player, enemies and furniture. That is why a castle of fewer than a hundred rooms feels like a place and not like a level.
- **The clone** is strong as preservation: both games, 208 rooms, colour, sound and saving, released with the rights holder's permission. As a code base to build on, it is weaker.
- **Neither the original nor the clone shows more than one room at a time.** Windows are decoration, and every door is a screen change. So the wish list goes further than both.
- **Seeing several rooms is basically easy in isometry, and the hard part is choosing what to hide.** The camera already sees over the walls. A wall hides only the floor closest behind it. How deep depends on the image scale: in our own project's old code and in the clone, the depth equals the wall height.

## Sources and how reliable they are

| Source | Used for | Reliability |
|---|---|---|
| The clone's source code, read in full (26 scripts, a selection of 212 room scenes) | Everything about the clone | High. The code has not been run, so nothing about how it behaves at run time has been tested. |
| The clone's screenshots and the bundled map of the original (Pavero, 2015) | Room types and appearance | High for what can be seen in the pictures. |
| Annotated disassembly of the original, [VilleKrumlinde/FairlightZ80](https://github.com/VilleKrumlinde/FairlightZ80) | How the original works inside | Mixed. The project's own notes contain several misreadings. Figures marked *(asm)* below come from our own reading of the assembly code and have not been double-checked. |
| Documentation of Fairlight II, [mjwilson/Fairlight2-ZXSpectrum](https://github.com/mjwilson/Fairlight2-ZXSpectrum) | What the sequel added | Good. |
| Wikipedia and Spectrum Computing | History and reception | Good for years and ratings. The sales figure has no source. |

---

## Part 1. The original and the clone in numbers

### The original (1985)

| Area | Facts |
|---|---|
| Creator | Bo Jangeborg, published by The Edge on 20 August 1985. Developed in seven months. |
| Goal | The adventurer Isvar must find the Book of Light and escape from the castle of Avars. |
| Reception | Crash 95%, Sinclair User 5/5, Your Sinclair 9/10. Average 93% across five reviews. |
| Number of rooms | 78 playable *(asm)*. |
| Connections | 174 exits, one to four per room, of which 12 lead up or down and 21 are locked *(asm)*. |
| Room size | 19 different sizes. The standard room is about 128 × 124 units and 130 high. Four different ceiling heights occur *(asm)*. |
| Colour | A single colour per screen. The room's colour is the first value in the room description. |
| Room change | The screen goes blank and the next room is drawn from scratch *(asm)*. |
| The player | Life force 0–99. Five pockets. Total weight under 8, where a barrel weighs 6 and a stool 3 *(asm)*. |
| Movement | 2 units per step. Jump 16 units. Constant falling with no acceleration. Fall damage after 20 steps in the air *(asm)*. |
| Pushing | A thing can be pushed if the one pushing weighs no more than 5 less than the thing *(asm)*. |
| Draw order | Sorting of up to 30 things by the corners of their boxes *(asm)*. |
| Speed | No frame rate. The game runs as fast as the processor can manage, and is therefore likely to slow down when a lot is moving. |
| Saving | Does not exist. Death means starting over from the beginning. Saving first arrived in the sequel. |

The map of the original shows that the castle fits together geometrically: a large courtyard, halls, long corridors, small chambers, three towers with three floors each, secret rooms and a cave system underground.

### The clone (2026)

| Area | Facts |
|---|---|
| Creator | j-pastor. Godot 4.5. Last change 2026-01-16. |
| Scope | Fairlight and all of Fairlight II, arranged in three chapters. |
| Permission | Released with explicit permission from EDGE Games. Bo Jangeborg is thanked for reviewing the port. |
| Number of rooms | 208 room scenes: 82 in chapter 1, 72 in chapter 2 and 54 in chapter 3. |
| Room size | From 30 × 30 to 150 × 210 units. The most common is 150 × 150 (59 rooms). Corridors are 35 × 180. |
| Height | Up to 13 wall layers, that is 260 units. 21 rooms have several floor levels and 15 have levels below ground. |
| Stairs and doors | 385 stair steps as boxes of their own. 49 doors sit above ground level, at most 120 units up. |
| Outdoors | Courtyards, forest, ravine, beach, ship and bridge. 20 rooms have sea, 5 have lava, 2 have rain. |
| Room change | Black screen, the next room loads, fade-in over 0.3 seconds. Only one room is in memory. |
| Camera | Fixed, set by hand in each room. Never follows the player. |
| The player | Life force 99. Five pockets. Weight limit 16. Jump 18 units. |
| Combat | Each blow has an 85% chance to hit and does 25 damage to an enemy with 99 health. |
| Saving | Three save slots, F10 in the game. |
| Graphics and sound | Full-colour pixel art, 136 light sources with shadows, heat haze in lava rooms. 22 pieces of music and 37 sound effects. |
| Language | English. |
| Code base | 26 scripts, about 4,500 lines. No tests. |

---

## Part 2. The isometric room

This section stands apart from Fairlight. It is about the wish list: varied spaces and the view between them.

### Three rules that govern everything

In the usual isometric projection (2:1, the same as in the clone and in our own project) these rules apply:

1. **Depth and height share the same screen direction.** A thing moved one unit further away ends up half a unit higher on the screen. A thing lifted one unit ends up a whole unit higher. The eye cannot tell the two apart without help.
2. **Only the two far walls can be drawn.** The two nearest walls would cover the room and must be left out, lowered or made see-through.
3. **A wall hides the floor behind it to a depth that is in fixed proportion to its height.** The ratio k is the number of pixels per height unit divided by the floor tile's height in pixels. In our own project's old code (20 divided by 20) and in the clone, k = 1. Everything further away can be seen over the top of the wall, if it is drawn.

> **Correction 2026-11-29.** An earlier version said that a wall always hides floor to twice its height. That is true only when a height unit is drawn twice as tall as the floor tile (k = 2), which is the scale in the new game according to `IMPLEMENTATION_PLAN.md`. For the old code and for the clone k = 1, and the examples below have been recalculated.

The third rule decides the whole question of seeing several rooms.

### What you see of the neighbouring room

| Opening or obstacle | What can be seen of the neighbouring room's floor |
|---|---|
| Wall of height H | Nothing closer than k × H. Everything beyond that can be seen over the wall. |
| Door of height h | The floor from the wall to k × h into the room. |
| Window between heights a and b | A strip of the floor between k × a and k × b into the room. Not the floor closest to the wall. |
| Wall whose height times k is at least the neighbouring room's depth | The neighbouring room is fully hidden, except through openings. |

Two worked examples:

- **Our own project:** the walls are 3 high, the doorway 2 high and the rooms 20 deep. Through the door you see 2 units of floor. Over the wall you see the furthest 17 of the 20 units.
- **The clone:** a door is 40 high and a standard room 150 deep. An open door would show 40 units, that is a little over a quarter of the neighbouring room. A wall of four layers (80 high) would hide a little over half the neighbouring room.

The conclusion is that wall height is the control. Low walls give a view on their own. High walls shut you in, and then doors and windows become the only lines of sight.

### The room types in the wish list

| Space | The difficulty | How the original and the clone solve it | Advice |
|---|---|---|---|
| Small room | Looks empty in the middle of a large screen. | The room is drawn small against black. | Let small rooms be small on the screen. The contrast with the halls is part of the experience. |
| Large hall | Must fit on the screen without the figure becoming too small. | The clone's largest room is only 1.4 times the standard room in length. The camera stays still. | Set an upper limit that fits on the screen, or introduce a following camera for just those rooms. |
| Courtyard and outdoors | Has no roof and often no walls. The edge must be explained. | Painted backdrop: sky, sea and mountains. The clone's courtyard also holds a raised wall walk and a tower body in the same room. | Build the courtyard as a composite room with low walls. Then the surroundings can be seen according to rule 3. |
| Tall tower room | The walls take up the full height of the screen. Height and depth get mixed up. | The towers are split into one floor per room, connected by stairs, high doors and ceiling hatches. | Split into floors when each floor has its own content. Use a single tall room when the point is to climb and be able to fall. |
| Low space | The ceiling cannot be shown from above. | The ceiling is an invisible box that stops jumps and stacks. The original has four ceiling heights. | Show low height with low walls and dimmer light. Let the ceiling affect the rules: no jumping, no tall objects. |
| Corridor | Long and narrow, easy to lose the figure behind the wall. | Narrow sizes of their own, 35 × 180 in the clone. | Lay out corridors so that the long side is a far wall. |
| Several levels in one room | The figure on a ledge can look as if it stands further away on the floor. | Stair steps and ledges are boxes. The clone has 21 rooms with several floor levels. | Always draw a shadow directly under the figure and objects. It is the only thing that reliably tells height from depth. |

### Five ways to show more than one room

| Method | What it gives | Cost | Pitfall |
|---|---|---|---|
| 1. Composite room | Several spaces in the same room, for example a courtyard with a wall walk. | No new technology. | The room gets large, and everything in it must be simulated. |
| 2. Painted view | Windows and backdrop as a picture. | Very low. | The view does not match the world and can never change. |
| 3. Neighbouring rooms over low walls | You see into the rooms behind, dimmed. | Requires all rooms to share the same coordinates. | Secret rooms are revealed unless they are excluded. |
| 4. View through openings | The neighbouring room can be seen only in the shape of the door or window. | The neighbouring room is drawn and clipped to the opening's quadrilateral. | The strip is narrow. Requires doors to have open and closed states. |
| 5. Continuous world | No room changes at all. The nearest walls are lowered or faded out where the figure stands. | Largest. Scrolling camera and draw order across room boundaries. | The rooms' character as bounded scenes disappears. |

The original uses none of them. The clone uses methods 1 and 2.

Methods 3 and 4 complement each other: low walls and courtyards get a view with method 3, and closed rooms with high walls get one with method 4.

### Questions that follow from seeing the neighbouring rooms

- **Are the neighbouring rooms alive?** In the original, the world outside the current room does not exist. Guards come back to life and counters reset at every room change. If the neighbouring room can be seen, its inhabitants must at least move.
- **May enemies walk through doors?** In the original, only the player can trigger an exit.
- **What may be seen?** Secret rooms, traps and treasures need a rule for when they are hidden.
- **What happens to the draw order?** Boxes from several rooms must be sorted together. That works only if all rooms are measured in the same coordinate system.

---

## Part 3. The five roles

| Role | The question the role asks |
|---|---|
| The player | What does it feel like to be in the castle? |
| The game designer | Which rules carry the game, and can they handle more kinds of space? |
| The world builder | How is the castle built up, and how do you build varied spaces? |
| The graphics engineer | How is the world drawn, and what does it take to see several rooms? |
| The architect | How are the programs built, and what can be built on further? |

### 1. The player

**The original**
- The strength is the feeling of a real place. Things have weight, can be moved, stacked and carried along, and stay where you left them.
- Each room has its own colour, which helps you remember. On the map the halls are yellow, the courtyard turquoise and the caves red.
- The price is a lack of clarity. The game does not explain what anything does. The only messages are BLOCKED, LOCKED and TOO HEAVY.
- There is no saving, and the game runs slowly when a lot is moving.
- Every door is a step into the unknown. If an enemy stands just inside, all you get is the message BLOCKED.

**The clone**
- It removes the worst obstacles: three save slots, colour, music, smooth transitions and a meter for how much of the world you have explored.
- The controls follow the original's logic with number keys: 1–5 choose a pocket, 6 picks up, 7 drops, 8 uses. It is faithful but unfamiliar.
- The menu is controlled only with the mouse, while the game is controlled only with the keyboard. A gamepad does not appear to work, according to the code.
- Combat is partly decided by dice. That can feel unfair.
- There are no difficulty levels and no language other than English.

**The wish list**
- Seeing into the next room removes the blind step through the door. You can plan: there is a guard, there is the key.
- It also helps you find your way. In a tower you understand where you are if the courtyard can be seen through the window.
- Large areas require that you can run, otherwise they just become distance to cover.
- Height must be readable at a glance. Without a shadow under the figure, every jump becomes a guess.

**The player's conclusion:** the clone is the best way to experience the game today. The wish list would make the castle even more of a place, as long as the surprises do not disappear.

### 2. The game designer

**The original**
- Everything rests on one idea: the world is boxes with size and mass, and the same rules apply to all of them. From this follow stacking, pushing and carrying, without special rules for each object.
- Five pockets and a tight weight limit force choices. A barrel takes almost the whole carrying capacity.
- The jump is 16 units and doors sit at different heights. Some doors can be reached only by stacking things.
- Objects interact in unexpected ways. A defeated guard becomes a helmet, and the guard rises again from the helmet when you come back. A whirlwind destroys what it touches, the helmet too.
- A key is simply the object you are holding when you walk towards the door.
- The ending tests what you carry. If you go out without the right object, you are told that the mission failed *(asm)*.
- The weakness is that the game never teaches its rules.

**The clone**
- The rules are the same in substance, but the numbers have changed: weight limit 16 instead of under 8, jump 18 instead of 16.
- From the sequel come a flying carpet, a crystal that destroys enemies, an amulet that changes shape and an hourglass that freezes enemies.
- Fall damage is coarser: two fixed steps of 10 and 30, instead of the original's gradual deduction *(asm)*.
- Chapter 3 ends with the sign "THE END?". A finished ending scene, with text for a successful and a failed mission, exists in the project but is not used.

**The wish list**

| Space or view | What it can mean for the rules |
|---|---|
| Tall rooms | Stacking, climbing and fall damage get more room to play. |
| Low spaces | Jumping and tall objects do not work. It becomes its own kind of puzzle. |
| Large areas | Chasing and fleeing become possible. Enemies need to be able to pursue further than 30 units. |
| View through door and window | Knowledge becomes a resource. You see the key before you know the way there. |
| Open and closed doors | Opening a door becomes an action with consequences, because it also reveals the player. |

**The game designer's conclusion:** let each new room type change at least one rule. A tall room that works the same as a low one is just decoration.

### 3. The world builder

**The original**
- The castle is built like a real building. Rooms lie next to each other, the towers stand on top of their ground floors and the caves lie below.
- The variety is greater than you would expect from 48 kB: 19 different room sizes and four ceiling heights.
- The rooms are built from shared building blocks. 56 common drawing templates are reused between rooms *(asm)*.
- The connections are dense, with on average just over two exits per room.
- The towers are split into floors. You sense the height by walking up stairs, not by seeing it.

**The clone**
- It keeps to the same model, but at a larger scale and with more settings.
- Rooms are pure data: floors and walls in layers, fixed objects, loose objects and creatures. No room has its own program code except sea, lava and weather.
- The clone mixes three ways of changing room: walking over the edge (77 rooms), a door with a given target point, and hatches in the floor and ceiling.
- Each room has its own origin. Where you end up in the next room is stated in the door, not in the geometry.
- The rooms are built by hand without a common template. Four of the room files are duplicates left over from a file sync.

**The wish list**
- If neighbouring rooms are to be seen, the world must be geometrically true. All rooms need shared coordinates, and a door must be the same hole seen from both sides.
- The clone's model, where the door itself says where you end up, is not enough for that.
- Decide the wall height of each room on purpose. It decides whether the room is closed or has a view.
- Vary three things at once: area, height and openness. A small tall room and a large low room feel quite different, despite the same volume.
- Mark rooms that must never be seen from outside.

**The world builder's conclusion:** the original's castle is already almost geometrically true, and that is why it holds up as one connected map. It is the right foundation for views between rooms.

### 4. The graphics engineer

**The original**
- A room is lines, patterned fills and placed images. There are 26 patterns of 16 × 16 pixels and 42 decoration images.
- The background is drawn once and saved. Fixed objects and door frames are baked into it.
- Moving things are drawn in a side buffer and pasted in cell by cell, only where something has moved.
- One colour per screen means colour clashes never happen. The limitation became a style.
- The draw order is decided by a simple rule: one box is drawn before another if it lies fully behind it on all three axes.

**The clone**
- Pure 2D with ordinary images, no 3D and no built-in depth sorting.
- The screen point is calculated as x minus y horizontally, and half the sum of x and y, minus the height, vertically. The whole image is scaled up three times.
- The draw order is the clone's best solution. All boxes are sorted at room start with the same rule as in the original, but as a proper topological sort. Things that move are recalculated every frame.
- The walls always lie under all objects. That works because only the far walls are drawn.
- A weakness in the sorting: if boxes overlap so that the order goes round in a circle, the code only gives a warning and draws whatever got sorted.
- The lighting is an addition that fits: 69 rooms have dim light and torches give point lights.

**The wish list**
- **Sorting across room boundaries** works with the same box rule, given shared coordinates. Walls must then also be boxes, split at every opening.
- **Nearest walls** need a rule. The simplest is never to draw them for the room the figure is in, but to draw them for rooms further away.
- **A view through an opening** is drawn by clipping the neighbouring room to the opening's quadrilateral on the screen. Use the rule of k times the height to know how much needs to be drawn.
- **Dimming** neighbouring rooms makes it clear which room is the active one.
- **Tall rooms** are drawn layer by layer. Upper layers can be dimmed when they hide something important.
- **The cost** grows with the square of the number of boxes if everything is compared with everything, as in the clone. Limit it to the active room and its nearest neighbours.

**The graphics engineer's conclusion:** the box rule from 1985 still holds. What needs to be added is shared coordinates, walls as boxes and clipping to openings.

### 5. The architect

**The original**
- A single format for everything in the world: a 20-byte record with position, size, image, type and mass.
- The room's floor, ceiling and walls are six invisible boxes in the same table *(asm)*. So collision needs no special cases.
- Exits are also records in the same list, with target, lock and arrival point.
- The state of the world is persistent. The positions of objects are written back to the global list at every room change.
- The sequel turned the room format into a scripting language with variables and conditions.

**The clone**

| Strength | Weakness |
|---|---|
| Rooms are data, not code. | One global file of 1,403 lines handles loading, collision, sorting, gravity, music and pockets. |
| Its own box collision, independent of the engine's physics. | Room names and object names are written into the logic. |
| The same box model for player, enemies and objects. | The enemy scripts share copied blocks of code. |
| Export settings for Windows, Linux, macOS, Android and web. | No tests and no automatic build check. |
| | Movement is calculated per frame, not per unit of time. |
| | Left behind in the project: duplicate files, two unrelated PDF files and a developer mode that gives immortality. |
| | 559 MB to download, of which the music is 174 MB. |

**The licence** is a custom one. It allows the code to be studied and reused, also commercially, but only in projects that do not use Fairlight's name or content. All content from the games belongs to EDGE Games and may not be used commercially.

**The wish list**
- Separate three sets of rooms: the active one, those that are drawn and those that are simulated. In the original and the clone all three are the same single room.
- Describe an opening once, as shared between two rooms. Collision, room change and view should all read the same data.
- Work out which rooms are visible by following openings from the active room, one or two steps.
- Keep the logic free of graphics, so that it can be tested without a window.

**The architect's conclusion:** borrow the original's data model and the clone's sorting idea, but not the clone's code.

---

## Part 4. Synthesis

### The three side by side

| Question | The original | The clone | The wish list |
|---|---|---|---|
| Rooms shown at once | 1 | 1 | Active room and its neighbours |
| Room change | The screen goes blank and is redrawn | Black screen and fade-in | Preferably no change at all |
| Window | Decoration | Decoration | Line of sight |
| Door | Exit | Exit, open or closed image | Opening you can see through |
| Camera | Fixed | Fixed | Fixed in small rooms, following in large ones |
| Coordinates | Separate per room, but the castle is geometrically consistent | Separate per room | Shared across the whole world |
| Height | Four ceiling heights, high doors, floors as rooms of their own | Up to 13 wall layers, several floor levels | Tall and low rooms that affect the rules |
| The world outside the room | Still | Still | Moves where it can be seen |

### Where the roles agree

- **The box model is the core.** All five roles point to the same thing: a single kind of object with size and mass, and the same rules for everything.
- **Shared coordinates are the prerequisite** for views between rooms. The world builder, the graphics engineer and the architect all reach this, each from their own direction.
- **Wall height is the most important control** for how open a space feels.
- **The clone is worth playing and studying, but not building on.**

### Where the roles pull in different directions

- **View versus surprise.** The player wants to see into the next room. The game designer wants to keep the uncertainty. A reasonable solution: show only through open doors and windows, and keep secret rooms excluded.
- **Faithfulness versus convenience.** The clone keeps the number keys to stay faithful. The player would rather have had a gamepad.
- **A living world versus cost.** The game designer wants visible neighbouring rooms to be alive. The architect wants to keep the number of simulated boxes down. A reasonable solution: movement and animation in visible rooms, but full enemy logic only in the active one.

### Proposed path towards the wish list

1. **Start with composite rooms.** A courtyard with a wall walk and a tower base in the same room gives variety in height and area without new technology.
2. **Introduce shared coordinates and shared openings.** That is the foundation for everything that follows.
3. **Draw neighbouring rooms behind low walls, dimmed.** That gives courtyards and walls a view.
4. **Add views through doors and windows** for closed rooms, clipped to the opening.
5. **Let visible neighbouring rooms move**, and decide whether enemies may walk through doors.
6. **Introduce a following camera** only when a room is too large for the screen.

### What it means for our own project

The state of our own game is described in [GAME_ANALYSIS.md](GAME_ANALYSIS.md). Compared with the original and the clone:

- **Shared coordinates already exist.** In `castle.json` the west room lies at x −20 to 0 and the courtyard at 0 to 20. That is more than the clone has, and the right foundation for views between rooms.
- **A start on views between rooms already exists** in `RoomVisibilitySystem`, `WindowRenderer` and `PortalRenderer`, but the window drawing is not finished.
- **The draw order needs to be replaced.** Today it sorts by y and height. The box rule that the original and the clone use solves the cases that now go wrong.
- **Walls and room boundaries should become boxes** in the same collision as everything else, as in the original. Then there is no longer any need for special wall code.
- **Movement should be tested one axis at a time**, as in the original. Then the figure slides along obstacles and lands on the floor, instead of getting stuck just above it.
- **Openings should be described once.** Today the wall opening and the transition zone are two separate pieces of data that do not match.
- **Weight, pockets and the push rule** can be taken straight from the original's numbers as a starting point.
- **The order stands:** the five blocking bugs and a complete game loop first. Views between rooms are step two.

One thing to be aware of: the clone's licence does not allow its code to be used in a project that carries Fairlight's name or content. The ideas and methods are free to learn from.

---

## Sources

- The clone: [github.com/j-pastor/fairlight](https://github.com/j-pastor/fairlight), read in the version from 2026-01-16.
- Disassembly of the original: [github.com/VilleKrumlinde/FairlightZ80](https://github.com/VilleKrumlinde/FairlightZ80).
- Documentation of Fairlight II: [github.com/mjwilson/Fairlight2-ZXSpectrum](https://github.com/mjwilson/Fairlight2-ZXSpectrum).
- Wikipedia: [Fairlight (video game)](https://en.wikipedia.org/wiki/Fairlight_(video_game)) and [Fairlight II](https://en.wikipedia.org/wiki/Fairlight_II_(video_game)).
- Spectrum Computing: [Fairlight](https://spectrumcomputing.co.uk/entry/1712/ZX-Spectrum/Fairlight).
- Map of the original by Pavero (2015), which comes with the clone's source code in the `reference-maps` folder.
