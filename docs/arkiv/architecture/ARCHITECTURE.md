# Arkitektur och Design - Fairlight Clone

## 📚 Relaterad Dokumentation

- **[COORDINATE_SYSTEM.md](COORDINATE_SYSTEM.md)** ⭐ - **Koordinatsystem och transformationer**
  - Världskoordinater vs skärmkoordinater
  - Hur Viewport fungerar
  - Riktlinjer för kod

## Problemanalys

### Nuvarande Problem (Löst)
1. ~~**Blandad koordinathantering**~~ ✅ **LÖST**: All logik använder världskoordinater, rendering är bara visualisering
2. ~~**Inkonsekvent kamerahantering**~~ ✅ **LÖST**: Viewport hanterar all kamerahantering centralt
3. **Komplex rendering-logik**: Öppningar och vägg-segment kan förbättras
4. ~~**Tight coupling**~~ ✅ **LÖST**: Rendering är separerad från world data

### Legacy-insikter
- Legacy renderar väggar som en **"view" från origo**, inte baserat på världskoordinater
- Formler är enkla och deterministiska: `screenX = -SPRITE_WIDTH*viewY`
- Origo är fixerat: `origX = screenWidth/2 - 40/2`
- Ingen kamerahantering - allt renderas från samma origo

---

## Föreslagen Arkitektur (Level 4-5)

### 1. Separation of Concerns

```
┌─────────────────────────────────────────────────────────┐
│                    WORLD LAYER (Data)                    │
│  - Room definitions (from JSON)                        │
│  - Wall definitions with openings                       │
│  - Object positions                                      │
│  - Room transitions                                      │
│  - Pure data, no rendering logic                         │
└─────────────────────────────────────────────────────────┘
                          │
                          ▼
┌─────────────────────────────────────────────────────────┐
│              RENDERING LAYER (Visualization)            │
│  - Camera system                                         │
│  - Coordinate transformation                            │
│  - View frustum culling                                 │
│  - Legacy-style rendering formulas                      │
│  - No knowledge of room structure                       │
└─────────────────────────────────────────────────────────┘
```

### 2. Core Principles

#### A. Room Management (World Layer)
- **Room**: Pure data container från JSON
- **Wall**: Geometrisk definition (start, end, height, openings)
- **Opening**: Normaliserad position (0.0-1.0) längs vägg
- **Ingen rendering-logik här!**

#### B. Rendering System (Visualization Layer)
- **Viewport**: Vad som är synligt på skärmen
- **Camera**: Position och zoom
- **Renderer**: Konverterar rum-data till visuell representation
- **Legacy-compatible**: Använder samma formler som legacy

---

## Designförslag

### Förslag 1: View-Based Rendering (Rekommenderad)

**Koncept**: Rendera baserat på vad som är synligt i "view", inte världskoordinater.

#### Struktur:

```java
// WORLD LAYER - Pure data
class Room {
    Bounds bounds;
    List<Wall> walls;  // Geometrisk definition
    List<WorldObject> objects;
}

class Wall {
    Point3D start, end;
    double height;
    List<Opening> openings;  // Normaliserad 0.0-1.0
}

// RENDERING LAYER - Pure visualization
class IsometricViewport {
    double cameraX, cameraY, cameraZ;
    double zoom;
    int viewWidth, viewHeight;
    
    // Konverterar världskoordinater till view-koordinater
    ViewPoint worldToView(double x, double y, double z);
}

class LegacyWallRenderer {
    // Renderar väggar med legacy-formler
    // Tar emot view-koordinater, inte världskoordinater
    void renderWallSegment(ViewPoint position, WallSegment segment);
}
```

#### Rendering-flöde:

1. **World → View Transformation**
   - Konvertera rummets bounds till view-koordinater
   - Beräkna vilka väggar som är synliga
   - Beräkna vilka segment som ska renderas

2. **View → Screen Transformation**
   - Använd legacy-formler för att rendera
   - `screenX = origX + legacyFormula(viewY, viewZ)`
   - Samma origo för alla element

#### Fördelar:
- ✅ Tydlig separation
- ✅ Legacy-kompatibel
- ✅ Enkel att förstå
- ✅ Lätt att testa

---

### Förslag 2: Tile-Based Rendering

**Koncept**: Konvertera rum till tile-grid, rendera tiles.

#### Struktur:

```java
class RoomTileGrid {
    // Konverterar Room till 2D/3D tile-grid
    Tile[][][] floorTiles;
    WallTile[][][] wallTiles;  // Per position och höjd
    
    void buildFromRoom(Room room);
}

class TileRenderer {
    // Renderar tiles med legacy-formler
    void renderTile(int tileX, int tileY, int tileZ, Tile tile);
}
```

#### Fördelar:
- ✅ Mycket enkel rendering
- ✅ Lätt att optimera (culling)
- ✅ Legacy-kompatibel

#### Nackdelar:
- ❌ Kräver konvertering Room → Tiles
- ❌ Kan förlora precision

---

### Förslag 3: Hybrid Approach (Bästa balansen)

**Koncept**: Kombinera View-Based för väggar, Tile-Based för golv.

#### Struktur:

```java
// WORLD LAYER
class Room { /* som tidigare */ }

// RENDERING LAYER
class IsometricRenderer {
    private Viewport viewport;
    private FloorRenderer floorRenderer;
    private WallRenderer wallRenderer;
    
    void render(Room room, Player player, List<WorldObject> objects) {
        // 1. Setup viewport
        viewport.setCamera(player.getX(), player.getY(), player.getZ());
        
        // 2. Render floor (tile-based, enkelt)
        floorRenderer.render(room, viewport);
        
        // 3. Render walls (view-based, legacy-formler)
        wallRenderer.render(room, viewport);
        
        // 4. Render objects
        objectRenderer.render(objects, viewport);
    }
}

class Viewport {
    // Hanterar camera och koordinattransformationer
    Point worldToScreen(double x, double y, double z);
    ViewBounds getVisibleBounds();
}

class WallRenderer {
    // Legacy-formler för väggar
    void renderWall(Wall wall, Viewport viewport) {
        // Konvertera wall till view-koordinater
        // Använd legacy-formler
        // Hantera öppningar
    }
}
```

---

## Rekommenderad Implementation

### Steg 1: Refaktorera Room (World Layer)
- Behåll nuvarande struktur
- Ta bort all rendering-logik
- Lägg till helper-metoder för geometri

### Steg 2: Skapa Viewport System
```java
class Viewport {
    // Camera
    private double cameraX, cameraY, cameraZ;
    private double zoom = 1.0;
    
    // Screen
    private int screenWidth, screenHeight;
    private int origX, origY;  // Legacy origo
    
    // Transformationer
    Point worldToScreen(double x, double y, double z);
    ViewBounds calculateVisibleBounds();
    
    // Legacy-compatible
    void updateOrigin();  // Beräknar origX/origY baserat på camera
}
```

### Steg 3: Separera Renderers
```java
interface Renderer {
    void render(RenderableRoom room, Viewport viewport, Graphics2D g);
}

class FloorRenderer implements Renderer {
    void render(RenderableRoom room, Viewport viewport, Graphics2D g);
    // Enkel tile-baserad rendering
}

class WallRenderer implements Renderer {
    void render(RenderableRoom room, Viewport viewport, Graphics2D g);
    // Legacy-formler, hanterar öppningar
    // Använder RenderableWall abstraktion
}

class ObjectRenderer {
    void render(List<RenderableObject> objects, RenderableRoom room, 
                Viewport viewport, Graphics2D g);
    // Använder RenderableObject abstraktion
}
```

### Steg 4: Zoom-baserad Room Visibility
```java
class Viewport {
    int getVisibleRoomLayers() {
        // Beräknar antal synliga rum-lager baserat på zoom
        if (zoom >= 1.5) return 0;      // Endast primärt rum
        if (zoom >= 1.0) return 1;      // 7 rum (primärt + 6 grannar)
        if (zoom >= 0.5) return 2;      // 13 rum
        if (zoom >= 0.25) return 3;     // 25 rum
        if (zoom >= 0.125) return 4;   // 49 rum
        return 5;                       // Fler rum
    }
}

class RoomVisibilitySystem {
    List<VisibleRoom> calculateVisibleRooms(
        Room primaryRoom, double playerZ, int layers
    ) {
        // Rekursiv expansion av rum-lager
        // Returnerar alla synliga rum baserat på layers
    }
}
```

### Steg 4: Wall Rendering Strategy

**För väggar med öppningar:**

```java
class WallRenderer {
    void renderWall(Wall wall, Viewport viewport, Graphics2D g) {
        // 1. Konvertera wall till view-koordinater
        ViewWall viewWall = convertToView(wall, viewport);
        
        // 2. Beräkna antal segment
        int segments = calculateSegments(viewWall);
        
        // 3. För varje segment
        for (int seg = 0; seg < segments; seg++) {
            // 4. Kolla om segment är i öppning
            if (isInOpening(seg, wall.getOpenings())) {
                continue;  // Hoppa över
            }
            
            // 5. Rendera med legacy-formel
            renderWallSegment(seg, viewWall, viewport, g);
        }
    }
    
    private void renderWallSegment(int segment, ViewWall viewWall, 
                                   Viewport viewport, Graphics2D g) {
        // Legacy WEST wall: screenX = -SPRITE_WIDTH * viewY
        // Legacy NORTH wall: screenX = SPRITE_WIDTH * (viewY + 1)
        // Använd viewport.origX och viewport.origY
    }
}
```

---

## Implementation Plan

### Phase 1: Foundation (1-2 timmar)
1. Skapa `Viewport`-klass
2. Flytta kamerahantering dit
3. Implementera `worldToScreen` korrekt

### Phase 2: Separation (2-3 timmar)
1. Skapa `FloorRenderer`
2. Skapa `WallRenderer`
3. Refaktorera `IsometricRenderer` till orchestrator

### Phase 3: Wall Rendering Fix (2-3 timmar)
1. Implementera korrekt wall-to-view konvertering
2. Fixa öppningar med enkel logik
3. Testa med olika rum

### Phase 4: Optimization (1-2 timmar)
1. Frustum culling
2. Performance-optimering
3. Cleanup

---

## Key Design Decisions

### 1. Viewport vs Direct World Coordinates
**Beslut**: Använd Viewport som mellanlager
**Anledning**: Separerar world-logik från rendering-logik

### 2. Legacy Formulas
**Beslut**: Behåll exakta legacy-formler
**Anledning**: Visuell konsistens och beprövad funktionalitet

### 3. Opening Handling
**Beslut**: Normaliserad position (0.0-1.0) i Wall-definition
**Anledning**: Enkel, flexibel, oberoende av vägglängd

### 4. Camera System
**Beslut**: Camera följer player, viewport justerar origo
**Anledning**: Spelaren i mitten, världen rör sig runt

---

## Code Structure

```
org.entos.fairlight
├── world/                    # WORLD LAYER (Pure Data)
│   ├── Room.java            # Pure data - room definition
│   ├── WorldObject.java     # Pure data - object definition
│   ├── World.java           # Room management
│   ├── RoomAdapter.java     # Adapter: Room → RenderableRoom
│   └── WorldObjectAdapter.java  # Adapter: WorldObject → RenderableObject
│
├── graphics/                 # RENDERING LAYER (Visualization)
│   ├── viewport/
│   │   └── Viewport.java    # Camera, zoom, transformations
│   ├── RenderableRoom.java  # Interface for room data
│   ├── RenderableWall.java # Interface for wall data
│   ├── RenderableObject.java # Interface for object data
│   ├── RenderableOpening.java # Interface for opening data
│   ├── Renderer.java        # Base interface for renderers
│   ├── IsometricRenderer.java  # Orchestrator
│   ├── renderers/
│   │   ├── FloorRenderer.java   # Floor rendering
│   │   ├── WallRenderer.java    # Wall rendering (legacy)
│   │   ├── ObjectRenderer.java  # Object rendering
│   │   ├── PortalRenderer.java  # Portal rendering
│   │   └── WindowRenderer.java  # Window rendering
│   └── WallDirectionHelper.java # Helper for wall directions
│
└── entities/
    └── Player.java
```

## Abstraktioner och Adapters

### Renderable Interfaces
För att separera rendering layer från world layer används interfaces:
- **RenderableRoom**: Interface för room-data i rendering layer
- **RenderableWall**: Interface för wall-data i rendering layer
- **RenderableObject**: Interface för object-data i rendering layer
- **RenderableOpening**: Interface för opening-data i rendering layer

### Adapters
Adapters konverterar world layer-objekt till rendering layer-interfaces:
- **RoomAdapter**: Konverterar `Room` → `RenderableRoom`
- **WorldObjectAdapter**: Konverterar `WorldObject` → `RenderableObject`
- **WallAdapter** (inner class): Konverterar `Room.Wall` → `RenderableWall`
- **OpeningAdapter** (inner class): Konverterar `Room.Wall.Opening` → `RenderableOpening`

Detta säkerställer att rendering layer är helt oberoende av world layer-struktur.

---

## Testing Strategy

1. **Unit Tests**: Viewport transformations
2. **Integration Tests**: Room → Viewport → Rendering
3. **Visual Tests**: Jämför med legacy output

---

## Nästa Steg

1. ✅ Godkänn arkitektur
2. Implementera Viewport
3. Separera renderers
4. Fixa wall rendering
5. Testa och iterera

