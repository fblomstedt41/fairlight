# Fairlight Clone V2 - Clean Architecture

## Översikt

En ren implementation av Fairlight Clone med tydlig separation mellan:
- **World Layer**: Ren data från JSON (Room, Wall, Opening, Objects)
- **Rendering Layer**: Visuell representation (Viewport, Renderers, TextureManager)
- **Game Logic**: Spel-logik (Player, Inventory, Interactions)

## Arkitektur

Se `ARCHITECTURE.md` för detaljerad dokumentation.

### Huvudkomponenter

#### World Layer (Data)
- **World**: Hanterar level loading, room transitions, object management
- **Room**: Rum-definition med bounds, walls, objects
- **WorldObject**: Objekt i världen (barrel, chair, torch, etc.)
- **LevelDefinition**: JSON-struktur för level definition

#### Rendering Layer
- **Viewport**: Camera och koordinattransformationer (world ↔ screen)
- **FloorRenderer**: Renderar golv med tile-baserad approach
- **WallRenderer**: Renderar väggar med legacy-formler, hanterar öppningar
- **ObjectRenderer**: Renderar objekt i världen
- **IsometricRenderer**: Orchestrator som samordnar all rendering
- **TextureManager**: Mappar texture-namn till TileSets

#### Game Logic
- **Player**: Spelar-entitet med animationer, fysik, health
- **Inventory**: Inventory-system för att plocka upp objekt
- **InputManager**: Hanterar tangentbordsinput
- **GameLoop**: Game loop management
- **StateManager**: Game state transitions

## Features

### ✅ Levels & Rum
- JSON-baserad level definition
- Flera rum per level
- Room transitions baserat på player position
- Bounds checking för rum
- Wall definitions med openings (dörrar, fönster)

### ✅ 3D-objekt
- Objekt med x, y, z positioner
- Olika objekt-typer: barrel, chair, table, chest, torch, etc.
- Objekt kan placeras på golvet (z=0) eller i luften (z>0)
- **Wall-mounted objects**: Objekt kan fästas på väggar (t.ex. fackla)
  - `wallMounted: true`
  - `wallId`: Vilken vägg objektet är fäst på
  - `wallPosition`: Position längs väggen (0.0-1.0)

### ✅ Olika väggtyper
- Varje vägg kan ha sin egen texture
- Texture-mappning via `TextureManager`
- Stödjer: "brick", "rock", "stone", "default"
- Utökningsbart med `TextureManager.registerWallTexture()`

### ✅ Olika golvtyper
- Varje rum kan ha sin egen floor texture
- Texture-mappning via `TextureManager`
- Stödjer: "wood", "grass", "stone", "default"
- Utökningsbart med `TextureManager.registerFloorTexture()`

### ✅ Objekt på väggar
- Objekt kan fästas på väggar med `wallMounted: true`
- Exempel: Fackla på väggen
```json
{
  "id": "torch1",
  "type": "torch",
  "wallMounted": true,
  "wallId": "west_wall",
  "wallPosition": 0.5,
  "position": {"x": 0, "y": 10, "z": 2},
  "fixed": true,
  "sprite": "/sprites/torch.png"
}
```

### ✅ Plocka upp objekt
- Objekt med `interactive: true` kan plockas upp
- Lagras i inventory
- `collect()` metod markerar objekt som collected

### ✅ Flytta/knuffa objekt
- Objekt med `pushable: true` kan knuffas
- Objekt med `movable: true` kan flyttas
- `push(dx, dy)` metod för att knuffa objekt
- `setPosition()` respekterar `fixed` flagga

### ✅ Fasta objekt
- Objekt med `fixed: true` kan inte flyttas
- Används för väggar, fasta möbler, etc.
- `setPosition()` och `push()` ignoreras om `fixed: true`

## Objekt-typer

### Fixed Objects
```json
{
  "fixed": true,
  "movable": false,
  "pushable": false
}
```
- Kan inte flyttas
- Exempel: Väggar, fasta möbler

### Movable Objects
```json
{
  "fixed": false,
  "movable": true,
  "pushable": false
}
```
- Kan flyttas av spelaren
- Exempel: Lådor, kistor

### Pushable Objects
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

### Wall-mounted Objects
```json
{
  "wallMounted": true,
  "wallId": "west_wall",
  "wallPosition": 0.5,
  "fixed": true
}
```
- Fäst på vägg
- Exempel: Facklor, tavlor, skyltar

## JSON Level Definition

Se `src/main/resources/levels/castle.json` för exempel.

### Room Definition
```json
{
  "id": "courtyard",
  "name": "Courtyard",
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

### Object Definition
```json
{
  "id": "barrel1",
  "type": "barrel",
  "position": {"x": 5, "y": 5, "z": 0},
  "climbable": true,
  "interactive": false,
  "fixed": false,
  "movable": false,
  "pushable": true,
  "weight": 10,
  "wallMounted": false,
  "sprite": "/sprites/tiles_shelf01.png"
}
```

## Bygga och köra

```bash
# Bygga
mvn clean compile

# Bygga med dependencies (fat JAR)
mvn clean package

# Köra
java -jar target/fairlight-v2-1.0-SNAPSHOT-jar-with-dependencies.jar
```

## Arkitektur-fördelar

1. **Tydlig separation**: Data och rendering är helt separerade
2. **Legacy-kompatibel**: Använder exakta legacy-formler för väggar
3. **Enkel att förstå**: Varje renderer har ett tydligt ansvar
4. **Lätt att testa**: Komponenter kan testas isolerat
5. **Lätt att utöka**: Nya renderers, objekt-typer, textures kan läggas till enkelt
6. **Modulär design**: Interfaces för Renderer, Entity, InputSource
7. **Value objects**: Point3D, Bounds3D för tydligare kod
8. **Constants**: GameConstants, RenderingConstants för konfiguration

## Dokumentation

All dokumentation finns i [`docs/`](docs/) katalogen:

- [`docs/README.md`](docs/README.md) - Dokumentationsöversikt
- [`docs/DOCUMENTATION_INDEX.md`](docs/DOCUMENTATION_INDEX.md) - Navigeringsguide
- [`docs/guides/COMPLETE_GUIDE.md`](docs/guides/COMPLETE_GUIDE.md) - ⭐ Master Guide
- [`docs/architecture/ARCHITECTURE.md`](docs/architecture/ARCHITECTURE.md) - Arkitektur
- [`docs/sprites/SPRITE_SHEETS_SUMMARY.md`](docs/sprites/SPRITE_SHEETS_SUMMARY.md) - Sprite sheets

## Nästa steg

- [ ] Implementera wall-mounted object rendering
- [ ] Implementera push mechanics i game loop
- [ ] Lägg till fler texture-typer
- [ ] Optimera prestanda
- [ ] Lägg till fler objekt-typer
