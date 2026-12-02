# Djupgående Arkitektur-Analys - Fairlight V2

## 📊 Översikt

Denna analys granskar arkitekturen, modularisering, interface, typer, filstorlekar, funktionsstorlekar, duplicerad kod, och enkelhet att bygga ut. Fokus på rendering-systemets beroenden och zoom-funktionalitet.

---

## 1. Arkitektur-Analys

### 1.1 Separation of Concerns

#### ✅ Styrkor
- **World Layer (Data)**: Ren separation från rendering
  - `Room`, `WorldObject`, `World` - pure data
  - Inga rendering-beroenden
  - JSON-baserad definition

- **Rendering Layer (Visualization)**: Separerad från world-logik
  - `Viewport` - camera och transformationer
  - `IsometricRenderer` - orchestrator
  - Specifika renderers (`FloorRenderer`, `WallRenderer`, `ObjectRenderer`)

#### ✅ Lösning Implementerad
- **Abstraktioner skapade**: 
  - `RenderableRoom`, `RenderableWall`, `RenderableObject`, `RenderableOpening` interfaces
  - Adapters (`RoomAdapter`, `WorldObjectAdapter`) konverterar world layer → rendering layer
  - Alla renderers använder nu abstraktioner istället av direkt world-struktur
  - Rendering layer är nu helt oberoende av World-struktur ✅

---

### 1.2 Modularisering

#### ✅ Styrkor
- **Renderer Interface**: `Renderer` interface för konsistent API
- **Separerade Renderers**: Varje renderer har eget ansvar
- **Value Objects**: `Point3D`, `Bounds3D` - immutable data

#### ✅ Lösning Implementerad
- **Abstraktioner implementerade**: 
  - `RenderableRoom` interface med `getBounds()`, `getWalls()`, `getFloorTexture()`
  - `RenderableWall` interface med `getStart()`, `getEnd()`, `getHeight()`, `getOpenings()`
  - `RenderableObject` interface för objekt-data
  - `RenderableOpening` interface för öppningar
  - Alla renderers använder nu abstraktioner ✅

---

### 1.3 Interface och Typer

#### ✅ Styrkor
- **Renderer Interface**: Konsistent API för alla renderers
- **Value Objects**: `Point3D`, `Bounds3D` - immutable
- **Enums**: `Direction`, `VisibilityLevel`, `WallDirection`

#### ✅ Lösning Implementerad
- **Abstraktioner skapade och implementerade**: 
  - `RenderableRoom` interface med alla nödvändiga metoder
  - `RenderableWall` interface med alla nödvändiga metoder
  - `RenderableObject` och `RenderableOpening` interfaces
  - Adapters (`RoomAdapter`, `WorldObjectAdapter`) för konvertering
  - Alla renderers uppdaterade att använda abstraktioner ✅

---

## 2. Filstorlekar och Funktionsstorlekar

### 2.1 Filstorlekar

| Fil | Rader | Status | Kommentar |
|-----|-------|--------|-----------|
| `FairlightGame.java` | 344 | ⚠️ Stor | Borde delas upp (GameLoop, StateManager finns redan) |
| `GameUI.java` | 404 | ⚠️ Stor | Borde delas upp (MenuRenderer, HUDRenderer, InventoryRenderer) |
| `Player.java` | 281 | ✅ OK | Rimlig storlek |
| `WallRenderer.java` | 249 | ✅ OK | Rimlig storlek |
| `ObjectRenderer.java` | 196 | ✅ OK | Rimlig storlek |
| `Viewport.java` | 139 | ✅ OK | Rimlig storlek |
| `Room.java` | 182 | ✅ OK | Rimlig storlek |

**Rekommendation**: 
- Dela upp `FairlightGame.java` i mindre komponenter
- Dela upp `GameUI.java` i separata renderers

---

### 2.2 Funktionsstorlekar

#### ✅ Styrkor
- De flesta funktioner är < 50 rader
- Tydlig separation av ansvar

#### ⚠️ Problem
- `IsometricRenderer.render()` - 45 rader (OK men kan förbättras)
- `WallRenderer.renderWall()` - Komplex logik (borde delas upp)
- `GameUI.renderStartMenu()` - Lång funktion (borde delas upp)

**Rekommendation**: 
- Max 30-40 rader per funktion
- Extrahera helper-metoder

---

## 3. Duplicerad Kod

### 3.1 Identifierad Duplicering

#### ⚠️ Problem
1. **Coordinate Transformation**: 
   - `Viewport.worldToScreen()` - isometric projection
   - Används i flera renderers
   - ✅ Bra: Centraliserad i Viewport

2. **Sprite Loading**:
   - `SpriteLoader.loadObjectSprite()` - används överallt
   - ✅ Bra: Centraliserad

3. **Legacy Formulas**:
   - Wall rendering formulas - finns i `WallRenderer`
   - ✅ Bra: Centraliserad

**Status**: ✅ Minimal duplicering, bra centralisering

---

## 4. Enkelhet att Bygga Ut

### 4.1 Nuvarande Arkitektur

#### ✅ Styrkor
- **Renderer Interface**: Enkelt att lägga till nya renderers
- **Separerade Renderers**: Varje renderer är oberoende
- **Value Objects**: Enkelt att utöka

#### ✅ Lösning Implementerad
- **Abstraktioner**: Renderers använder nu Renderable interfaces
- **Adapters**: World layer konverteras till rendering layer via adapters
- **Zoom-funktionalitet**: Dynamisk room visibility baserat på zoom-nivå ✅

---

## 5. Rendering-System: Beroenden och Struktur

### 5.1 Nuvarande Beroenden

```
IsometricRenderer
├── Viewport (✅ Bra - abstraktion)
├── FloorRenderer
│   └── Room (❌ Beroende på World Layer)
├── WallRenderer
│   ├── World (❌ Beroende på World Layer)
│   ├── Room (❌ Beroende på World Layer)
│   ├── Direction (❌ Beroende på World Layer)
│   └── WallDirection (❌ Beroende på World Layer)
└── ObjectRenderer
    ├── Room (❌ Beroende på World Layer)
    └── WorldObject (❌ Beroende på World Layer)
```

**Problem**: Rendering Layer är direkt kopplad till World Layer.

**Rekommendation**: 
```java
// Rendering Layer ska bara känna till:
- Viewport (camera, transformations)
- RenderableRoom (abstraktion)
- RenderableWall (abstraktion)
- RenderableObject (abstraktion)
```

---

### 5.2 Förbättrad Struktur

```
Rendering Layer (Oberoende)
├── Viewport
│   ├── Camera management
│   ├── Coordinate transformations
│   └── Zoom management
├── Renderer Interface
│   └── render(RenderableRoom, Viewport, Graphics2D)
├── FloorRenderer
│   └── render(RenderableRoom, Viewport, Graphics2D)
├── WallRenderer
│   └── render(RenderableRoom, Viewport, Graphics2D)
└── ObjectRenderer
    └── render(List<RenderableObject>, Viewport, Graphics2D)

World Layer (Data)
├── Room → RenderableRoom (adapter)
├── Wall → RenderableWall (adapter)
└── WorldObject → RenderableObject (adapter)
```

---

## 6. Zoom-Funktionalitet: Nuvarande vs Önskat

### 6.1 Nuvarande Implementation

#### ✅ Vad Fungerar
- `Viewport.setZoom()` - zoom management
- `Viewport.getVisibleBounds()` - beräknar synlig area baserat på zoom
- Zoom påverkar rendering-storlek

#### ✅ Lösning Implementerad
- **Zoom-baserad room visibility**: `RoomVisibilitySystem` stödjer nu dynamiskt antal rum baserat på zoom
- **Viewport.getVisibleRoomLayers()**: Beräknar antal synliga rum-lager baserat på zoom-nivå
- **Multi-level room visibility**: Vid zoom ut blir fler rum synliga (13, 25, 49+ rum)

---

### 6.2 Önskad Funktionalitet

#### Zoom Ut (zoom < 1.0)
- **Primärt rum**: Blir mindre, tar mindre plats på skärmen
- **Fler rum synliga**: 
  - Zoom 0.5 → 13 rum (primärt + 12 grannar i 2 lager)
  - Zoom 0.25 → 25 rum (primärt + 24 grannar i 3 lager)
- **Skalning**: Allt skalar proportionellt

#### Zoom In (zoom > 1.0)
- **Primärt rum**: Blir större, tar mer plats
- **Färre rum synliga**: 
  - Zoom 2.0 → Endast primärt rum (eller 3-4 rum)
- **Skalning**: Allt skalar proportionellt

---

### 6.3 Förbättrad Arkitektur för Zoom

```java
class Viewport {
    private double zoom;
    
    /**
     * Calculate visible room radius based on zoom
     * @return Number of room layers visible (0 = only primary, 1 = primary + neighbors, etc.)
     */
    public int getVisibleRoomLayers() {
        if (zoom >= 1.5) return 0;      // Only primary room
        if (zoom >= 1.0) return 1;      // Primary + 6 neighbors (7 rooms)
        if (zoom >= 0.5) return 2;      // Primary + 12 neighbors (13 rooms)
        if (zoom >= 0.25) return 3;     // Primary + 24 neighbors (25 rooms)
        return 4;                       // Even more rooms
    }
    
    /**
     * Calculate visible bounds in world coordinates
     * Scales with zoom
     */
    public ViewBounds getVisibleBounds() {
        double visibleWidth = screenWidth / (FLOOR_TILE_WIDTH * zoom);
        double visibleHeight = screenHeight / (FLOOR_TILE_HEIGHT * zoom);
        // ... existing code
    }
}

class RoomVisibilitySystem {
    /**
     * Calculate visible rooms based on zoom level
     * @param layers Number of room layers to include (0 = only primary, 1 = primary + neighbors, etc.)
     */
    public List<VisibleRoom> calculateVisibleRooms(
        Room primaryRoom, 
        double playerZ,
        int layers  // NEW: Zoom-based layer count
    ) {
        List<VisibleRoom> visibleRooms = new ArrayList<>();
        
        // Primary room is always visible
        visibleRooms.add(new VisibleRoom(primaryRoom, ...));
        
        if (layers == 0) return visibleRooms;
        
        // Layer 1: Direct neighbors (6 rooms)
        Map<Direction, Room> neighbors = neighborSystem.findAllNeighbors(primaryRoom);
        for (Map.Entry<Direction, Room> entry : neighbors.entrySet()) {
            if (isVisible(entry.getValue(), ...)) {
                visibleRooms.add(new VisibleRoom(entry.getValue(), ...));
            }
        }
        
        if (layers == 1) return visibleRooms;
        
        // Layer 2: Neighbors of neighbors (12 rooms)
        for (Map.Entry<Direction, Room> entry : neighbors.entrySet()) {
            Room neighbor = entry.getValue();
            if (neighbor != null) {
                Map<Direction, Room> neighborNeighbors = neighborSystem.findAllNeighbors(neighbor);
                for (Map.Entry<Direction, Room> nnEntry : neighborNeighbors.entrySet()) {
                    Room nn = nnEntry.getValue();
                    if (nn != null && !visibleRooms.contains(nn)) {
                        if (isVisible(nn, ...)) {
                            visibleRooms.add(new VisibleRoom(nn, ...));
                        }
                    }
                }
            }
        }
        
        // Layer 3, 4, etc. - recursive expansion
        
        return visibleRooms;
    }
}
```

---

## 7. Rekommendationer

### 7.1 Kort Sikt (Hög Prioritet) ✅

1. ✅ **Zoom-baserad Room Visibility** - Implementerad
   - ✅ `RoomVisibilitySystem` tar nu `layers` parameter
   - ✅ `Viewport.getVisibleRoomLayers()` beräknar baserat på zoom
   - ✅ Integrerad i `IsometricRenderer`

2. ✅ **Reducera Beroenden** - Implementerad
   - ✅ `RenderableRoom`, `RenderableWall`, `RenderableObject`, `RenderableOpening` interfaces skapade
   - ✅ Adapters (`RoomAdapter`, `WorldObjectAdapter`) implementerade
   - ✅ Alla renderers uppdaterade att använda abstraktioner

3. **Dela Upp Stora Filer**
   - `FairlightGame.java` → `GameLoop`, `StateManager` (redan delvis)
   - `GameUI.java` → `MenuRenderer`, `HUDRenderer`, `InventoryRenderer`

---

### 7.2 Medel Sikt (Medium Prioritet)

1. **Förbättra Abstraktioner**
   - Skapa `RoomData`, `WallData`, `ObjectData` interfaces
   - Implementera adapters
   - Uppdatera alla renderers

2. **Förbättra Modularisering**
   - Separera rendering-logik från world-logik
   - Använd dependency injection
   - Skapa factory-klasser för renderers

---

### 7.3 Lång Sikt (Låg Prioritet)

1. **Performance-optimering**
   - Caching av synliga rum
   - Lazy evaluation
   - Frustum culling per rum

2. **Testbarhet**
   - Unit tests för Viewport
   - Integration tests för rendering
   - Mock objects för abstraktioner

---

## 8. Sammanfattning

### ✅ Styrkor
- Tydlig separation World Layer / Rendering Layer (konceptuellt)
- Bra modularisering med Renderer interface
- Value objects (Point3D, Bounds3D)
- Rimliga filstorlekar (förutom FairlightGame, GameUI)
- Minimal duplicering

### ✅ Lösningar Implementerade
- **Abstraktioner**: RenderableRoom, RenderableWall, RenderableObject, RenderableOpening interfaces skapade
- **Adapters**: RoomAdapter, WorldObjectAdapter implementerade
- **Zoom-baserad Room Visibility**: Viewport.getVisibleRoomLayers() och RoomVisibilitySystem uppdaterade
- **Alla renderers uppdaterade**: Använder nu abstraktioner istället av direkt world-struktur

### ⚠️ Återstående Förbättringar (Låg prioritet)
- **Stora Filer**: FairlightGame (344 rader), GameUI (404 rader) - kan delas upp i framtiden

### 🎯 Status
1. ✅ **Zoom-baserad Room Visibility** - Implementerad
2. ✅ **Reducera Beroenden** - Implementerad (abstraktioner och adapters)
3. ⚠️ **Dela Upp Stora Filer** - Valfritt för framtiden

---

**Status**: Arkitekturen är nu **helt oberoende** och **zoom-dynamisk**! ✅

