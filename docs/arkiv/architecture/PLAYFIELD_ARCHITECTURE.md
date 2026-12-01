# Isometrisk Spelplan - Arkitektur & Design

## Översikt

Detta dokument beskriver arkitekturen för isometrisk spelplan med:
- **Primärt rum i centrum**: Det rum spelaren befinner sig i
- **Multi-room visibility**: Synlighet av närliggande rum (upp till 7 rum)
- **Height-based occlusion**: Höjd-baserad synlighet (väggar döljer saker bakom dem)
- **Boundary-based transitions**: Virtuella boundaries för rumväxling

---

## Designprinciper

### 1. Primärt Rum (Center Room)
- Spelaren befinner sig alltid i ett **primärt rum**
- Detta rum är det **primära visuella rummet** i centrum av skärmen
- Spelarens position är alltid relativt primärt rum

### 2. Zoom-baserad Multi-Room View System

**Dynamisk synlighet baserat på zoom-nivå:**

```
Zoom >= 1.5:  Endast primärt rum (1 rum)
Zoom >= 1.0:  7 rum (primärt + 6 grannar)
Zoom >= 0.5:  13 rum (primärt + 12 grannar)
Zoom >= 0.25: 25 rum (primärt + 24 grannar)
Zoom >= 0.125: 49 rum (primärt + 48 grannar)
Zoom < 0.125:  Fler rum (fler lager)
```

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

- **C**: Primärt rum (Center) - alltid synligt
- **N, S, E, W**: Direkta grannar (North, South, East, West)
- **NW, NE, SW, SE**: Diagonala grannar (NorthWest, NorthEast, SouthWest, SouthEast)

**Implementation**: `Viewport.getVisibleRoomLayers()` beräknar antal synliga lager baserat på zoom.

### 3. Synlighet (Visibility)

#### A. Wall-based Occlusion
- Om primärt rum har **solid vägg** i en riktning → Närliggande rum är **dolt**
- Om primärt rum har **ingen vägg** eller **låg vägg** → Närliggande rum är **synligt**

#### B. Height-based Visibility
- **Höga väggar** (höjd > player Z + threshold) → Döljer allt bakom
- **Låga väggar/staket** (höjd < player Z + threshold) → Kan se över
- **Torn/höga byggnader** → Syns även om de är i närliggande rum

#### C. View Frustum
- Endast rum inom **isometrisk view frustum** renderas
- Frustum baseras på skärmstorlek och zoom

### 4. Boundary-based Transitions

#### A. Virtuella Boundaries
- Varje rum har **virtuella boundaries** vid kanterna
- När spelaren når en boundary → Växla till närliggande rum

#### B. Transition Logic
```
Om player.position.x < room.minX → Transition till W-rum
Om player.position.x > room.maxX → Transition till E-rum
Om player.position.y < room.minY → Transition till S-rum
Om player.position.y > room.maxY → Transition till N-rum
```

#### C. Spawn Position
- När man kommer in i nytt rum från **väst** → Spawn på **östra** sidan
- När man kommer in från **nord** → Spawn på **södra** sidan
- Etc. (klassisk spel-logik)

---

## Arkitektur

### 1. Room Visibility System

```java
class RoomVisibilitySystem {
    // Huvudansvar: Bestäm vilka rum som är synliga
    
    /**
     * Beräknar synliga rum baserat på:
     * - Primärt rum (alltid synligt)
     * - Närliggande rum (beroende på väggar)
     * - Höjd-baserad occlusion
     */
    List<VisibleRoom> calculateVisibleRooms(
        Room primaryRoom,
        World world,
        double playerZ
    );
}
```

### 2. Room Neighbor System

```java
class RoomNeighborSystem {
    // Huvudansvar: Hitta närliggande rum
    
    /**
     * Hittar närliggande rum i en specifik riktning
     */
    Room findNeighborRoom(Room room, Direction direction, World world);
    
    /**
     * Hittar alla närliggande rum (8 riktningar)
     */
    Map<Direction, Room> findAllNeighbors(Room room, World world);
}
```

### 3. Boundary System

```java
class BoundarySystem {
    // Huvudansvar: Hantera virtuella boundaries och transitions
    
    /**
     * Kontrollerar om spelaren når en boundary
     */
    BoundaryCheckResult checkBoundaries(
        Room room,
        double playerX,
        double playerY,
        double playerZ
    );
    
    /**
     * Beräknar spawn position i nytt rum baserat på inkommande riktning
     */
    Point3D calculateSpawnPosition(
        Room newRoom,
        Direction incomingDirection,
        double playerZ
    );
}
```

### 4. Height-based Occlusion

```java
class OcclusionSystem {
    // Huvudansvar: Höjd-baserad synlighet
    
    /**
     * Kontrollerar om en punkt är synlig från player position
     */
    boolean isVisible(
        double fromX, double fromY, double fromZ,
        double toX, double toY, double toZ,
        Room room,
        List<Room.Wall> walls
    );
    
    /**
     * Beräknar max synlig höjd från en position
     */
    double getMaxVisibleHeight(
        double fromX, double fromY, double fromZ,
        Room room,
        List<Room.Wall> walls
    );
}
```

---

## Implementation Plan

### Steg 1: Room Neighbor System
- Lägg till `neighbors` i `Room` eller `World`
- Implementera logik för att hitta närliggande rum
- Baserat på rum-positioner och transitions

### Steg 2: Boundary System
- Implementera `BoundarySystem` för virtuella boundaries
- Uppdatera `World.checkTransition()` för boundary-baserad logik
- Implementera spawn position calculation

### Steg 3: Visibility System
- Implementera `RoomVisibilitySystem`
- Beräkna synliga rum baserat på väggar och höjd
- Integrera med rendering

### Steg 4: Occlusion System
- Implementera `OcclusionSystem` för höjd-baserad synlighet
- Uppdatera renderers för att respektera occlusion

### Steg 5: Multi-Room Rendering
- Uppdatera `IsometricRenderer` för att rendera flera rum
- Depth sorting över alla synliga rum
- Frustum culling per rum

---

## Data Structures

### VisibleRoom
```java
class VisibleRoom {
    Room room;
    VisibilityLevel visibility; // FULL, PARTIAL, HIDDEN
    double occlusionHeight;     // Max höjd som är synlig
    Rectangle visibleBounds;     // Synlig del av rummet
}
```

### BoundaryCheckResult
```java
class BoundaryCheckResult {
    boolean crossed;
    Direction direction;        // N, S, E, W
    String targetRoomId;
    Point3D spawnPosition;
}
```

### Direction
```java
enum Direction {
    NORTH, SOUTH, EAST, WEST,
    NORTHWEST, NORTHEAST,
    SOUTHWEST, SOUTHEAST
}
```

---

## Rendering Order

1. **Floor rendering**: Alla synliga rum (bakifrån framåt)
2. **Object rendering**: Alla objekt i synliga rum (depth sorted)
3. **Player rendering**: Spelaren (alltid på topp)
4. **Wall rendering**: Alla väggar i synliga rum (depth sorted)

---

## Wall Rendering Strategy

### Syd och Öst Väggar (Edge-Only Rendering)

**Problem**: Full rendering av syd/öst väggar skymmer objekt och spelaren när de är nära kanterna.

**Lösning**: 
- **Solid vägg**: Endast ett **streck vid ytterkanten** (edge outline)
- **Öppning/Portal**: Renderas som **3D-objekt** (portal frame) så man ser att man kan gå igenom
- **Ingen full vägg-rendering** för syd/öst väggar i primärt rum

**Implementation**:
- `WallRenderer` ska identifiera syd/öst väggar
- Rendera endast edge outline för solid väggar
- Rendera portal frame som 3D-objekt för öppningar

### Väst och Nord Väggar (Window/Opening Visibility)

**Problem**: Öppningar/fönster i väst/nord väggar ska visa närliggande rum.

**Lösning**:
- **Solid vägg**: Full rendering (som vanligt)
- **Öppning/Fönster**: Renderar **glimt av närliggande rum** genom öppningen
- **Window frame**: 3D-objekt som ramar in öppningen

**Implementation**:
- Identifiera öppningar i väst/nord väggar
- Renderar del av närliggande rum synlig genom öppningen
- Window frame som 3D-objekt

---

## Portal/Opening Visualization

### Portal Objects
- **Type**: 3D-objekt som representerar öppningar
- **Rendering**: Portal frame med visuell indikation att man kan gå igenom
- **Position**: Vid öppningar i syd/öst väggar (och väst/nord om önskat)

### Window Objects
- **Type**: 3D-objekt som representerar fönster
- **Rendering**: Window frame med synlighet till närliggande rum
- **Position**: Vid öppningar i väst/nord väggar

---

## Performance Considerations

1. **Frustum culling**: Endast rum inom view frustum renderas
2. **Occlusion culling**: Rum dolda av höga väggar renderas inte
3. **Lazy evaluation**: Synlighet beräknas endast när nödvändigt
4. **Caching**: Synliga rum cachas tills player position ändras signifikant

---

## Exempel: Öppen Gårdsplan

```
Primärt rum: "courtyard" (ingen vägg i väst/nord)
Synliga rum:
- courtyard (primärt)
- westRoom (ingen vägg i väst)
- northRoom (ingen vägg i nord)
- northwestRoom (diagonal, synlig om inga väggar blockerar)
```

## Exempel: Slutet Rum

```
Primärt rum: "chamber" (solid vägg i alla riktningar)
Synliga rum:
- chamber (primärt, endast detta rum synligt)
```

## Exempel: Torn i Närliggande Rum

```
Primärt rum: "courtyard" (ingen vägg i väst)
westRoom: "tower" (högt torn, z=10)
Synlighet: Torn syns även om det är i närliggande rum
```

