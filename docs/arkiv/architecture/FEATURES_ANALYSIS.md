# Features Analysis & Implementation Status

> **⚠️ Historisk Dokumentation**: Denna fil beskriver features-analysen **före** implementation.  
> För aktuell status, se [`IMPLEMENTATION_SUMMARY.md`](IMPLEMENTATION_SUMMARY.md) och [`ANALYSIS_COMPARISON.md`](ANALYSIS_COMPARISON.md).

## Nuvarande Implementation

### ✅ Levels & Rum
- **Status**: Fungerar bra
- **Implementation**: JSON-baserad level definition
- **Funktioner**:
  - Flera rum per level
  - Room transitions baserat på player position
  - Bounds checking för rum
  - Wall definitions med openings
- **Logik**: `World.java` hanterar level loading, `Room.java` är ren data

### ✅ 3D-objekt (grundläggande)
- **Status**: Fungerar, men begränsat
- **Implementation**: `WorldObject` har x, y, z positioner
- **Begränsningar**:
  - Objekt är bara på golvet (z=0)
  - Inga objekt på väggar
  - Inga flyttbara objekt

### ❌ Olika väggtyper
- **Status**: JSON stödjer det, men rendering använder det inte
- **Problem**: `WallRenderer` använder alltid `wall_brick`, ignorerar `texture` från JSON
- **Lösning behövs**: Mappa texture-namn till TileSet

### ❌ Olika golvtyper
- **Status**: JSON stödjer det, men rendering använder det inte
- **Problem**: `FloorRenderer` använder alltid `floor_wood`, ignorerar `floorTexture` från JSON
- **Lösning behövs**: Mappa floorTexture-namn till TileSet

### ❌ Objekt på väggar (t.ex. fackla)
- **Status**: Inte stödjt
- **Problem**: Objekt kan bara placeras på golvet (z=0)
- **Lösning behövs**: 
  - Lägg till `wallMounted` boolean i WorldObject
  - Lägg till `wallId` eller `wallPosition` för att koppla till vägg
  - Uppdatera ObjectRenderer för att rendera på väggar

### ✅ Plocka upp objekt
- **Status**: Fungerar
- **Implementation**: 
  - `interactive: true` i JSON
  - `canInteract()` metod
  - `collect()` metod
  - Inventory system

### ❌ Flytta/knuffa objekt
- **Status**: Inte stödjt
- **Problem**: Objekt är statiska, kan inte flyttas
- **Lösning behövs**:
  - Lägg till `movable: boolean` och `pushable: boolean` i WorldObject
  - Implementera push-logik i FairlightGame
  - Uppdatera position när objekt knuffas

### ⚠️ Fasta objekt
- **Status**: Delvis stödjt
- **Implementation**: `climbable: false` och `interactive: false` = fast objekt
- **Förbättring behövs**: Explicit `fixed: boolean` flagga

## Förbättringsförslag

### 1. Objekt-typer
```json
{
  "id": "torch1",
  "type": "torch",
  "position": {"x": 5, "y": 5, "z": 2},
  "wallMounted": true,
  "wallId": "west_wall",
  "wallPosition": 0.5,  // 0.0-1.0 along wall
  "interactive": false,
  "climbable": false,
  "fixed": true,
  "sprite": "/sprites/torch.png"
}
```

### 2. Flyttbara objekt
```json
{
  "id": "barrel1",
  "type": "barrel",
  "position": {"x": 5, "y": 5, "z": 0},
  "movable": true,
  "pushable": true,
  "weight": 10,  // För att avgöra om spelaren kan knuffa
  "interactive": false,
  "climbable": true,
  "fixed": false
}
```

### 3. Texture-mappning
- Skapa `TextureManager` som mappar texture-namn till TileSet
- `FloorRenderer` använder `room.getFloorTexture()`
- `WallRenderer` använder `wall.getTexture()`

