# Fairlight Clone V2 - Komplett Guide

## 📚 Innehållsförteckning

1. [Översikt](#översikt)
2. [Arkitektur](#arkitektur)
3. [Spelplan och Rum](#spelplan-och-rum)
4. [Rendering System](#rendering-system)
5. [Objekt och Interaktioner](#objekt-och-interaktioner)
6. [Hur man skapar rum](#hur-man-skapar-rum)
7. [Rörelse mellan rum](#rörelse-mellan-rum)
8. [Exempel: Komplett Slott](#exempel-komplett-slott)

---

## Översikt

Fairlight Clone V2 är en isometrisk 2D-spelmotor med clean architecture. Systemet är designat för att hantera komplexa 3D-miljöer med flera våningar, torn, öppna ytor och närliggande rum som syns samtidigt.

### Huvudfunktioner

- **Isometrisk rendering** med legacy-kompatibla formler
- **Multi-room visibility** - upp till 7 rum synliga samtidigt
- **Höjd-baserad occlusion** - höga väggar döljer saker bakom dem
- **Boundary-based transitions** - automatisk rumväxling vid kanter
- **Wall-mounted objects** - objekt kan fästas på väggar
- **Multi-part objects** - objekt kan ha flera delar (t.ex. träd)
- **Push mechanics** - objekt kan knuffas baserat på vikt
- **Riktningsbaserade animationer** - player animationer för alla riktningar

---

## Arkitektur

### Tredelad Separation

```
┌─────────────────────────────────────┐
│      WORLD LAYER (Data)             │
│  - Room definitions (JSON)          │
│  - Wall definitions                  │
│  - Object positions                  │
│  - Pure data, NO rendering          │
└─────────────────────────────────────┘
              │
              ▼
┌─────────────────────────────────────┐
│   RENDERING LAYER (Visualization)  │
│  - Viewport & Camera                │
│  - Coordinate transformations       │
│  - Renderers (Floor, Wall, Object)  │
│  - NO knowledge of game logic       │
└─────────────────────────────────────┘
              │
              ▼
┌─────────────────────────────────────┐
│      GAME LOGIC (Interactions)      │
│  - Player movement                   │
│  - Inventory                         │
│  - Object interactions               │
│  - Room transitions                  │
└─────────────────────────────────────┘
```

### Viktiga Komponenter

#### World Layer
- **World.java**: Hanterar level loading, room management
- **Room.java**: Rum-definition (bounds, walls, objects)
- **WorldObject.java**: Objekt i världen
- **LevelDefinition.java**: JSON-struktur för level definition

#### Rendering Layer
- **Viewport.java**: Camera, zoom, och koordinattransformationer
- **IsometricRenderer.java**: Orchestrator för all rendering
- **FloorRenderer.java**: Renderar golv
- **WallRenderer.java**: Renderar väggar (med smart strategi)
- **ObjectRenderer.java**: Renderar objekt
- **TextureManager.java**: Mappar texture-namn till TileSets
- **RenderableRoom.java**: Interface för room-data i rendering layer
- **RenderableWall.java**: Interface för wall-data i rendering layer
- **RenderableObject.java**: Interface för object-data i rendering layer
- **RoomAdapter.java**: Adapter som konverterar `Room` → `RenderableRoom`
- **WorldObjectAdapter.java**: Adapter som konverterar `WorldObject` → `RenderableObject`

#### Game Logic
- **Player.java**: Spelar-entitet med animationer och fysik
- **Inventory.java**: Inventory-system
- **InputManager.java**: Tangentbordsinput
- **FairlightGame.java**: Main game loop

---

## Spelplan och Rum

### Zoom-baserad Multi-Room View System

Det isometriska vyn spänner över **dynamiskt antal rum** baserat på zoom-nivå:

**Zoom-nivåer:**
- **Zoom >= 1.5**: Endast primärt rum (1 rum)
- **Zoom >= 1.0**: 7 rum (primärt + 6 grannar) - standard
- **Zoom >= 0.5**: 13 rum (primärt + 12 grannar)
- **Zoom >= 0.25**: 25 rum (primärt + 24 grannar)
- **Zoom >= 0.125**: 49 rum (primärt + 48 grannar)
- **Zoom < 0.125**: Fler rum (fler lager)

**7-Room View (standard, zoom = 1.0):**
```
     [NW]  [N]  [NE]
        \  |  /
         \ | /
[W] ----- [C] ----- [E]
         / | \
        /  |  \
     [SW]  [S]  [SE]
```

- **C**: Primärt rum (Center) - där spelaren befinner sig
- **N, S, E, W**: Direkta grannar
- **NW, NE, SW, SE**: Diagonala grannar

**Implementation**: `Viewport.getVisibleRoomLayers()` beräknar antal synliga lager baserat på zoom.

### Synlighet (Visibility)

#### Wall-based Occlusion
- **Solid vägg** i en riktning → Närliggande rum är **dolt**
- **Ingen vägg** eller **låg vägg** → Närliggande rum är **synligt**

#### Height-based Visibility
- **Höga väggar** (höjd > player Z + threshold) → Döljer allt bakom
- **Låga väggar/staket** (höjd < player Z + threshold) → Kan se över
- **Torn/höga byggnader** → Syns även om de är i närliggande rum

### Boundary-based Transitions

När spelaren når en **virtuell boundary** vid rummets kanter:
- **Väst boundary** (player.x < room.minX) → Transition till W-rum
- **Öst boundary** (player.x > room.maxX) → Transition till E-rum
- **Syd boundary** (player.y < room.minY) → Transition till S-rum
- **Nord boundary** (player.y > room.maxY) → Transition till N-rum

**Spawn position** beräknas baserat på inkommande riktning:
- Från väst → Spawn på östra sidan
- Från nord → Spawn på södra sidan
- Etc. (klassisk spel-logik)

---

## Rendering System

### Wall Rendering Strategy

#### Syd och Öst Väggar (Edge-Only)
- **Problem**: Full rendering skymmer spelaren/objekt
- **Lösning**: 
  - Solid vägg: Endast **streck vid ytterkanten**
  - Öppning/Portal: Renderas som **3D-objekt** (portal frame)

#### Väst och Nord Väggar (Full + Windows)
- **Solid vägg**: Full rendering
- **Öppning/Fönster**: Visar **glimt av närliggande rum** genom öppningen
- **Window frame**: 3D-objekt som ramar in öppningen

### Rendering Order

1. **Floor rendering**: Alla synliga rum (bakifrån framåt)
2. **Object rendering**: Alla objekt (depth sorted)
3. **Player rendering**: Spelaren (alltid på topp)
4. **Wall rendering**: Alla väggar (depth sorted)

---

## Objekt och Interaktioner

### Objekt-typer

#### Fixed Objects
```json
{
  "fixed": true,
  "movable": false,
  "pushable": false
}
```
- Kan inte flyttas
- Exempel: Väggar, fasta möbler

#### Movable Objects
```json
{
  "fixed": false,
  "movable": true,
  "pushable": false
}
```
- Kan flyttas av spelaren
- Exempel: Lådor, kistor

#### Pushable Objects
```json
{
  "fixed": false,
  "movable": false,
  "pushable": true,
  "weight": 10
}
```
- Kan knuffas/knockas
- `weight` avgör om spelaren kan knuffa
- Exempel: Tunnor, stolar

#### Wall-mounted Objects
```json
{
  "wallMounted": true,
  "wallId": "west_wall",
  "wallPosition": 0.5,
  "fixed": true
}
```
- Fäst på vägg
- `wallPosition`: 0.0-1.0 längs väggen
- Exempel: Facklor, tavlor

#### Multi-part Objects
```json
{
  "spriteParts": [
    {"part": "base", "z": 0, "sprite": "/sprites/tree_base.png"},
    {"part": "trunk", "z": 1, "sprite": "/sprites/tree_trunk.png"},
    {"part": "top", "z": 2, "sprite": "/sprites/tree_top.png"}
  ]
}
```
- Objekt med flera delar staplade på varandra
- Varje del har sin Z-position

---

## Hur man skapar rum

### 1. Grundläggande Rum-definition

```json
{
  "id": "room_id",
  "name": "Room Name",
  "floorLevel": 0,
  "floorTexture": "stone",
  "wallTexture": "stone",
  "bounds": {
    "minX": 0, "minY": 0, "maxX": 20, "maxY": 20,
    "minZ": 0, "maxZ": 5
  },
  "walls": [...],
  "objects": [...]
}
```

### 2. Vägg-definition

```json
{
  "start": {"x": 0, "y": 0, "z": 0},
  "end": {"x": 0, "y": 20, "z": 0},
  "height": 3,
  "texture": "stone",
  "solid": true,
  "openings": [
    {
      "start": 0.4,    // 0.0-1.0 längs väggen
      "end": 0.6,
      "minZ": 0,       // Höjd start
      "maxZ": 2        // Höjd slut
    }
  ]
}
```

**Viktigt**:
- `start` och `end` definierar väggens position
- `height` är väggens höjd i world units
- `openings` är normaliserade (0.0-1.0) längs väggen

### 3. Objekt-definition

```json
{
  "id": "object_id",
  "type": "barrel",
  "position": {"x": 5, "y": 5, "z": 0},
  "climbable": true,
  "interactive": false,
  "fixed": false,
  "movable": false,
  "pushable": true,
  "weight": 10,
  "wallMounted": false,
  "sprite": "/sprites/barrel.png",
  "spriteWidth": 32,
  "spriteHeight": 32,
  "width": 1.0,
  "length": 1.0,
  "height": 1.0
}
```

### 4. Rum-positionering

För att rum ska vara närliggande:
- **Väst rum**: `maxX` av väst-rum = `minX` av primärt rum
- **Öst rum**: `minX` av öst-rum = `maxX` av primärt rum
- **Syd rum**: `maxY` av syd-rum = `minY` av primärt rum
- **Nord rum**: `minY` av nord-rum = `maxY` av primärt rum

**Exempel**:
```json
// Primärt rum
{
  "bounds": {"minX": 0, "minY": 0, "maxX": 20, "maxY": 20}
}

// Väst rum (närliggande)
{
  "bounds": {"minX": -20, "minY": 0, "maxX": 0, "maxY": 20}
}
```

---

## Rörelse mellan rum

### Automatisk Transition

Systemet använder **virtuella boundaries** för automatisk rumväxling:

1. **Spelaren rör sig** i primärt rum
2. **När spelaren når en boundary** (t.ex. `player.x < room.minX`)
3. **Systemet hittar närliggande rum** i den riktningen
4. **Spelaren teleporteras** till nytt rum med korrekt spawn position

### Boundary Threshold

```java
BOUNDARY_THRESHOLD = 0.1  // world units
```

När spelaren är inom `BOUNDARY_THRESHOLD` från en boundary → Transition triggas.

### Spawn Position Logic

```java
// Från väst → Spawn på östra sidan
spawnX = newRoom.maxX - BOUNDARY_THRESHOLD - 0.5
spawnY = (newRoom.minY + newRoom.maxY) / 2.0

// Från nord → Spawn på södra sidan
spawnX = (newRoom.minX + newRoom.maxX) / 2.0
spawnY = newRoom.maxY - BOUNDARY_THRESHOLD - 0.5
```

### Synlighet vid Transition

När spelaren byter rum:
- **Nytt rum blir primärt rum**
- **Gamla rummet kan fortfarande vara synligt** om inga väggar blockerar
- **7-room view system** beräknas om baserat på nya primära rummet

---

## Exempel: Komplett Slott

Se [`../../src/main/resources/levels/castle_complete.json`](../../src/main/resources/levels/castle_complete.json) för komplett exempel med:
- **Gård** (courtyard) - öppen yta
- **Flera rum** - olika storlekar och funktioner
- **2-3 våningar** - olika Z-nivåer
- **Torn** - höga byggnader med trappor
- **Övergång mellan tornen** - synlig från gården
- **Små rum i tornen** - kompakta utrymmen
- **Brunn på gården** - interaktivt objekt

### Arkitektur-validering

Alla funktioner i exempel-slottet är validerade mot arkitekturen:
- ✅ Multi-room visibility
- ✅ Height-based occlusion
- ✅ Boundary-based transitions
- ✅ Wall rendering strategy
- ✅ Multi-part objects
- ✅ Wall-mounted objects
- ✅ Push mechanics

---

## Dokumentationsöversikt

### Huvuddokumentation
- **COMPLETE_GUIDE.md** (denna fil): Master-guide
- **[../README.md](../README.md)**: Snabbstart och översikt
- **[../architecture/ARCHITECTURE.md](../architecture/ARCHITECTURE.md)**: Detaljerad arkitektur-dokumentation

### Spesifik Dokumentation
- **[../architecture/PLAYFIELD_ARCHITECTURE.md](../architecture/PLAYFIELD_ARCHITECTURE.md)**: Spelplan och multi-room system
- **[../architecture/WALL_RENDERING_STRATEGY.md](../architecture/WALL_RENDERING_STRATEGY.md)**: Wall rendering detaljer
- **[../sprites/SPRITE_SYSTEM.md](../sprites/SPRITE_SYSTEM.md)**: Sprite system och animationer
- **[../sprites/SPRITE_GUIDE.md](../sprites/SPRITE_GUIDE.md)**: Pixelgrafik guide

### Implementation
- **PLAYFIELD_IMPLEMENTATION.md**: Implementation status
- **IMPLEMENTATION_SUMMARY.md**: Features implementation
- **ANALYSIS_COMPARISON.md**: Före/efter jämförelse

---

## Snabbstart för Utvecklare

### 1. Förstå Arkitekturen
Läs `ARCHITECTURE.md` för grundläggande förståelse.

### 2. Förstå Spelplanen
Läs `PLAYFIELD_ARCHITECTURE.md` för multi-room system.

### 3. Skapa Ett Rum
Använd `castle_complete.json` som mall.

### 4. Testa Rendering
Kör spelet och verifiera att rummet renderas korrekt.

### 5. Lägg Till Objekt
Lägg till objekt med olika typer (fixed, pushable, wall-mounted).

### 6. Skapa Närliggande Rum
Positionera rum så de är närliggande och testa transitions.

---

## Viktiga Designprinciper

1. **Separation of Concerns**: Data, rendering och logik är separerade
2. **Legacy Compatibility**: Använder exakta legacy-formler för väggar
3. **Extensibility**: Lätt att lägga till nya objekt-typer, textures, animationer
4. **Performance**: Frustum culling, occlusion culling, lazy evaluation
5. **Modularity**: Interfaces, value objects, constants

---

## Nästa Steg

1. ✅ Alla core system implementerade
2. ⚠️ Multi-room rendering integration (pågående)
3. ⚠️ Boundary-based transitions integration (pågående)
4. 🎨 Sprite-kartor för player animationer
5. 🧪 Testing med riktiga sprites

