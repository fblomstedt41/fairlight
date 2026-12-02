# Omfattande Analys - Mognad, Spelmotor, Kollisioner och Rendering

## 📊 Översikt

Denna analys granskar:
- **Mognad och spelmotor**: Arkitektur, separation, logik
- **Kollisionshantering**: Kan spelaren gå in i väggar/objekt?
- **Rendering-ordning**: Är depth sorting korrekt?
- **Objekt-relationer**: Stackable, carryable, weight system
- **Resursfiler**: JSON-struktur, rum, objekt
- **Fallgropar**: Identifierade problem och risker

---

## 1. Mognad och Spelmotor

### 1.1 Arkitektur och Separation

#### ✅ Styrkor
- **Clean Architecture**: Tydlig separation mellan World Layer och Rendering Layer
- **Abstraktioner**: RenderableRoom, RenderableWall, RenderableObject interfaces
- **Adapters**: RoomAdapter, WorldObjectAdapter för konvertering
- **Value Objects**: Point3D, Bounds3D - immutable data
- **Separation of Concerns**: 
  - World Layer: Pure data (Room, WorldObject, World)
  - Rendering Layer: Pure visualization (Viewport, Renderers)
  - Game Logic: Interactions (Player, Inventory, FairlightGame)

#### ⚠️ Problem
- **FairlightGame är stor**: 344 rader, hanterar många ansvar
- **GameUI är stor**: 404 rader, borde delas upp (MenuRenderer, HUDRenderer, InventoryRenderer)
- **World-beroende i WallRenderer**: Använder `setWorld()` för window visibility (kan förbättras)

### 1.2 Exekveringsordning

#### Nuvarande Flow
```
FairlightGame.update()
  ├── InputManager.update()
  ├── Player.move() - Uppdaterar velocity
  ├── Player.update() - Uppdaterar position (ingen kollision!)
  ├── World.checkTransition() - Kollar rum-växling
  ├── checkObjectInteraction() - Kollar interaktion (endast när INTERACT trycks)
  ├── checkPushMechanics() - Kollar push (endast när player rör sig)
  └── renderer.setCamera() - Följer player
```

#### Problem
- ⚠️ **Ingen kollisionshantering**: Player kan gå genom väggar och objekt
- ⚠️ **Position uppdateras före kollision-check**: Player kan hamna inuti objekt
- ⚠️ **Ingen boundary checking**: Player kan gå utanför rummets bounds (förutom transition)

---

## 2. Kollisionshantering

### 2.1 Nuvarande Status

#### ❌ Ingen Kollisionshantering
```java
// Player.java:77-81
private void updatePhysics(double deltaTime) {
    // Update position
    x += velocityX * deltaTime;  // Ingen kollision-check!
    y += velocityY * deltaTime;   // Ingen kollision-check!
    z += velocityZ * deltaTime;   // Ingen kollision-check!
}
```

**Problem**:
- Spelaren kan gå genom väggar
- Spelaren kan gå genom objekt
- Spelaren kan gå utanför rummets bounds (förutom vid transition)
- Inga kollisions-checkar i `Player.update()` eller `FairlightGame.updateGame()`

#### ✅ Delvis Kollision (Room Bounds)
```java
// Room.java:51-55
public boolean contains(double x, double y, double z) {
    return x >= minX && x <= maxX && 
           y >= minY && y <= maxY && 
           z >= minZ && z <= maxZ;
}
```

**Används för**:
- ✅ Att hitta vilket rum ett objekt tillhör
- ✅ Room transitions (World.checkTransition())
- ❌ **INTE för player kollision!**

### 2.2 Förslag på Kollisionssystem

#### A. Wall Collision
```java
public class CollisionSystem {
    public boolean canMoveTo(Room room, double newX, double newY, double newZ) {
        // 1. Check room bounds
        if (!room.contains(newX, newY, newZ)) {
            return false;
        }
        
        // 2. Check wall collisions
        for (Room.Wall wall : room.getWalls()) {
            if (wall.isSolid() && intersectsWall(newX, newY, newZ, wall)) {
                return false;
            }
        }
        
        return true;
    }
    
    private boolean intersectsWall(double x, double y, double z, Room.Wall wall) {
        // Check if point is on the "wrong" side of wall
        // For solid walls, player cannot be on the outside
        // Implementation depends on wall direction
    }
}
```

#### B. Object Collision
```java
public boolean canMoveTo(double newX, double newY, double newZ, List<WorldObject> objects) {
    // Check collision with objects
    for (WorldObject obj : objects) {
        if (obj.isFixed() && !obj.isClimbable()) {
            if (intersectsObject(newX, newY, newZ, obj)) {
                return false;
            }
        }
    }
    return true;
}

private boolean intersectsObject(double x, double y, double z, WorldObject obj) {
    // AABB (Axis-Aligned Bounding Box) collision
    double objMinX = obj.getX() - obj.getWidth() / 2;
    double objMaxX = obj.getX() + obj.getWidth() / 2;
    double objMinY = obj.getY() - obj.getLength() / 2;
    double objMaxY = obj.getY() + obj.getLength() / 2;
    double objMinZ = obj.getZ();
    double objMaxZ = obj.getZ() + obj.getHeight();
    
    return x >= objMinX && x <= objMaxX &&
           y >= objMinY && y <= objMaxY &&
           z >= objMinZ && z <= objMaxZ;
}
```

#### C. Integration i Player
```java
// Player.java
public void update(double deltaTime) {
    // Calculate new position
    double newX = x + velocityX * deltaTime;
    double newY = y + velocityY * deltaTime;
    double newZ = z + velocityZ * deltaTime;
    
    // Check collisions BEFORE updating position
    if (collisionSystem.canMoveTo(currentRoom, newX, newY, newZ)) {
        x = newX;
        y = newY;
        z = newZ;
    } else {
        // Stop movement on collision
        velocityX = 0;
        velocityY = 0;
    }
    
    // Apply gravity
    // ...
}
```

---

## 3. Rendering-ordning och Depth Sorting

### 3.1 Nuvarande Implementation

#### Rendering-ordning
```java
// IsometricRenderer.java:60-132
1. Clear background
2. Render floors (alla synliga rum)
3. Collect objects + player
4. Sort by depth (Y + Z)
5. Render objects + player (i sorted order)
6. Render walls (på topp)
```

#### Depth Sorting
```java
// IsometricRenderer.java:214-219
public double getDepth() {
    if (player != null) {
        return player.getY() + player.getZ();
    }
    return object.getY() + object.getZ();
}
```

### 3.2 Identifierade Problem

#### ⚠️ Problem 1: Multi-part Objects
```java
// ObjectRenderer.renderMultiPart() renderar flera delar
// Men varje del har samma Y+Z för depth sorting
// Resultat: Delar kan renderas i fel ordning
```

**Exempel**:
- Träd med base (z=0), trunk (z=1), top (z=2)
- Alla delar har samma Y-koordinat
- Depth = Y + Z → Alla delar får samma depth!
- **Lösning**: Använd `spritePart.z` för depth, inte objektets Z

#### ⚠️ Problem 2: Stora Objekt (width/length > 1)
```java
// Depth använder bara center point (object.getY())
// Men objektet kan sträcka sig över flera Y-koordinater
// Resultat: Objekt kan renderas framför/före saker de borde vara bakom/framför
```

**Exempel**:
- Bord som är 3x2 world units
- Center på Y=10
- Men sträcker sig från Y=9 till Y=11
- Objekt på Y=9.5 renderas bakom bordet (fel!)
- **Lösning**: Använd `object.getY() - object.getLength()/2` för depth (front edge)

#### ⚠️ Problem 3: Wall-mounted Objects
```java
// Wall-mounted objects renderas på väggar
// Men depth sorting använder objektets Y+Z
// Väggar renderas EFTER objekt
// Resultat: Wall-mounted objects kan renderas bakom väggar
```

**Lösning**: Wall-mounted objects ska ha special depth (väggens depth + offset)

#### ⚠️ Problem 4: Player Depth
```java
// Player depth = player.getY() + player.getZ()
// Men player kan stå på objekt (climbable)
// Om player står på objekt på Y=10, Z=1
// Och objekt är på Y=10, Z=0
// Player depth = 11, Object depth = 10
// Player renderas framför objektet (korrekt)
// MEN: Om player är på objektets "baksida" (Y=9.5) kan det bli fel
```

#### ⚠️ Problem 5: Z-ordning vid Samma Y
```java
// När två objekt har samma Y+Z depth
// Sort-ordningen är odefinierad (kan variera)
// Resultat: Objekt kan "flimra" (växla fram/bak)
```

**Lösning**: Lägg till sekundär sortering (X-koordinat eller ID)

### 3.3 Förbättrad Depth Sorting

```java
public double getDepth() {
    if (player != null) {
        // Player: Use Y + Z (front edge)
        return player.getY() + player.getZ();
    }
    
    if (object.isWallMounted()) {
        // Wall-mounted: Use wall depth + offset
        return calculateWallDepth(object) + 0.001; // Slightly in front of wall
    }
    
    if (object.hasSpriteParts()) {
        // Multi-part: Use front edge (Y - length/2) + base Z
        return (object.getY() - object.getLength()/2) + object.getZ();
    }
    
    // Regular object: Use front edge
    return (object.getY() - object.getLength()/2) + object.getZ();
}

// Secondary sort for stability
public int getSecondarySort() {
    if (player != null) return Integer.MAX_VALUE; // Player always last
    return (int)(object.getX() * 1000); // Use X for secondary sort
}
```

---

## 4. Objekt-relationer och Typer

### 4.1 Nuvarande Objekt-typer

#### WorldObject Properties
```java
- fixed: boolean        // Kan inte flyttas
- movable: boolean      // Kan flyttas av player
- pushable: boolean     // Kan knuffas
- wallMounted: boolean // Fäst på vägg
- climbable: boolean    // Kan klättras på
- interactive: boolean  // Kan interageras med
- weight: double        // Vikt (för push mechanics)
- width, length, height: double  // Dimensioner
```

### 4.2 Saknade Objekt-typer

#### ❌ Stackable
**Problem**: Inget system för att stapla objekt (t.ex. 3 pallar, 1 tunna)

**Förslag**:
```java
public class WorldObject {
    private boolean stackable;      // Kan staplas
    private int maxStackSize;       // Max antal i stack (default: 1)
    private WorldObject stackedOn; // Objekt detta är staplat på
    private List<WorldObject> stackedObjects; // Objekt staplade på detta
}
```

#### ❌ Carryable
**Problem**: Inget system för att bära objekt (utöver inventory)

**Förslag**:
```java
public class WorldObject {
    private boolean carryable;     // Kan bäras (utöver inventory)
    private double carryWeight;    // Vikt när buren
    private int maxCarryCount;     // Max antal av denna typ som kan bäras
}
```

#### ❌ Inventory Stacking
**Problem**: Inventory kan bara hålla 10 objekt, inget stacking

**Förslag**:
```java
public class Inventory {
    private Map<String, Integer> itemStacks; // type -> count
    
    public boolean addItem(WorldObject item) {
        if (item.isStackable()) {
            int currentCount = itemStacks.getOrDefault(item.getType(), 0);
            if (currentCount < item.getMaxStackSize()) {
                itemStacks.put(item.getType(), currentCount + 1);
                return true;
            }
        } else {
            // Non-stackable: use slot system
            if (items.size() >= maxSize) return false;
            items.add(new InventoryItem(item));
        }
        return true;
    }
}
```

### 4.3 Objekt-relationer

#### Nuvarande
- ✅ Objekt kan vara i rum (Room.objects)
- ✅ Objekt kan vara collected (Inventory)
- ❌ Inga relationer mellan objekt (staplade, bärbara, etc.)

#### Förslag
```java
public class ObjectRelation {
    public enum RelationType {
        STACKED_ON,      // Objekt A är staplat på objekt B
        CARRIED_BY,      // Objekt A bärs av player/objekt B
        ATTACHED_TO,     // Objekt A är fäst på objekt B
        CONTAINS         // Objekt A innehåller objekt B (t.ex. kista)
    }
    
    private String objectId;
    private RelationType type;
    private String relatedObjectId;
}
```

---

## 5. Resursfiler och JSON-struktur

### 5.1 Nuvarande JSON-struktur

#### Level Definition
```json
{
  "name": "The Castle",
  "description": "...",
  "rooms": [...],
  "transitions": [...]  // Används inte?
}
```

#### Room Definition
```json
{
  "id": "courtyard",
  "name": "Courtyard",
  "floorLevel": 0,
  "bounds": {...},
  "floorTexture": "stone",
  "wallTexture": "stone",
  "walls": [...],
  "objects": [...]
}
```

#### Object Definition
```json
{
  "id": "barrel1",
  "type": "BARREL",
  "position": {"x": 5, "y": 5, "z": 0},
  "climbable": true,
  "interactive": false,
  "fixed": false,
  "movable": false,
  "pushable": true,
  "weight": 10.0,
  "width": 1.0,
  "length": 1.0,
  "height": 1.0,
  "sprite": "/sprites/tiles_objects.png"
}
```

### 5.2 Saknade Properties

#### Level Definition
- ❌ `startRoom`: Vilket rum spelaren startar i
- ❌ `spawnPosition`: Startposition (eller i startRoom)
- ❌ `lighting`: Lighting configuration
- ❌ `weather`: Weather configuration

#### Object Definition
- ❌ `stackable`: Kan staplas
- ❌ `maxStackSize`: Max antal i stack
- ❌ `carryable`: Kan bäras
- ❌ `maxCarryCount`: Max antal som kan bäras
- ❌ `collision`: Collision shape (AABB, circle, etc.)
- ❌ `solid`: Blockar movement (default: !climbable && fixed)

---

## 6. Fallgropar och Risker

### 6.1 Kritiska Fallgropar

#### 🚨 Fallgrop 1: Ingen Kollisionshantering
**Risk**: Spelaren kan gå genom väggar och objekt
**Impact**: Hög - Förstör spelbarhet
**Lösning**: Implementera CollisionSystem

#### 🚨 Fallgrop 2: Felaktig Depth Sorting
**Risk**: Objekt renderas i fel ordning (framför/bakom fel saker)
**Impact**: Hög - Förstör visuell presentation
**Lösning**: Förbättra depth sorting (front edge, multi-part, wall-mounted)

#### 🚨 Fallgrop 3: Position Uppdateras Före Kollision
**Risk**: Player kan hamna inuti objekt/väggar
**Impact**: Hög - Förstör spelbarhet
**Lösning**: Check collisions BEFORE updating position

#### 🚨 Fallgrop 4: Inga Objekt-relationer
**Risk**: Kan inte stapla, bära, eller relatera objekt
**Impact**: Medium - Begränsar gameplay
**Lösning**: Implementera ObjectRelation system

### 6.2 Mindre Kritiska Fallgropar

#### ⚠️ Fallgrop 5: Odefinierad Sort-ordning
**Risk**: Objekt med samma depth kan "flimra"
**Impact**: Medium - Visuell störning
**Lösning**: Sekundär sortering (X-koordinat eller ID)

#### ⚠️ Fallgrop 6: Stora Objekt Depth
**Risk**: Objekt med width/length > 1 har fel depth
**Impact**: Medium - Visuell störning
**Lösning**: Använd front edge (Y - length/2) för depth

#### ⚠️ Fallgrop 7: Multi-part Objects Depth
**Risk**: Alla delar har samma depth
**Impact**: Medium - Visuell störning
**Lösning**: Använd spritePart.z för varje del

#### ⚠️ Fallgrop 8: Wall-mounted Objects Depth
**Risk**: Kan renderas bakom väggar
**Impact**: Low - Visuell störning
**Lösning**: Special depth för wall-mounted (vägg depth + offset)

### 6.3 Arkitektur-fallgropar

#### ⚠️ Fallgrop 9: FairlightGame är för stor
**Risk**: Svårt att underhålla och testa
**Impact**: Medium - Kodkvalitet
**Lösning**: Dela upp i GameLoop, StateManager, GameLogic

#### ⚠️ Fallgrop 10: GameUI är för stor
**Risk**: Svårt att underhålla
**Impact**: Low - Kodkvalitet
**Lösning**: Dela upp i MenuRenderer, HUDRenderer, InventoryRenderer

#### ⚠️ Fallgrop 11: World-beroende i WallRenderer
**Risk**: Tight coupling
**Impact**: Low - Arkitektur
**Lösning**: Använd callback/interface för window visibility

---

## 7. Rendering-analys

### 7.1 Rendering-ordning (Nuvarande)

```
1. Background (Color(20, 20, 30))
2. Floors (alla synliga rum)
3. Objects + Player (depth sorted: Y + Z)
4. Walls (på topp)
```

### 7.2 Problem med Rendering-ordning

#### ⚠️ Problem 1: Walls Renderas Alltid På Topp
**Problem**: Väggar renderas EFTER objekt och player
**Resultat**: 
- ✅ Korrekt för syd/öst väggar (skymmer inte)
- ⚠️ Kan vara fel för väst/nord väggar (väggar kan skymma objekt bakom dem)

**Lösning**: Depth-sort väggar också, eller rendera väggar per segment med depth

#### ⚠️ Problem 2: Multi-room Rendering
**Problem**: Alla rum renderas i samma ordning
**Resultat**: Objekt i närliggande rum kan renderas framför objekt i primärt rum (fel!)

**Lösning**: Depth-sort över ALLA objekt i ALLA synliga rum (redan implementerat ✅)

#### ⚠️ Problem 3: Wall Segments
**Problem**: Väggar renderas som hela segment
**Resultat**: Vägg-segment kan skymma objekt som borde vara framför

**Lösning**: Depth-sort vägg-segment också, eller rendera väggar per segment

### 7.3 Förbättrad Rendering-ordning

```
1. Background (sky color, day/night)
2. Floors (alla synliga rum, depth sorted)
3. Objects + Player + Wall Segments (ALLT depth sorted tillsammans)
   - Använd front edge för depth (Y - length/2 + Z)
   - Multi-part: Varje del har egen depth
   - Wall-mounted: Vägg depth + offset
   - Walls: Segment depth baserat på position
4. Weather effects (regn, snö)
5. Particles (rök, gnistor)
6. UI overlay (HUD, menus)
```

---

## 8. Separation och Logik

### 8.1 Separation of Concerns

#### ✅ Bra Separation
- **World Layer**: Pure data, ingen rendering-logik
- **Rendering Layer**: Pure visualization, ingen game-logik
- **Game Logic**: Interactions, ingen rendering-logik

#### ⚠️ Problem med Separation
- **WallRenderer.setWorld()**: Rendering layer känner till World
- **FairlightGame**: Hanterar för många ansvar
- **GameUI**: Hanterar för många ansvar

### 8.2 Exekveringslogik

#### Update Loop
```
1. InputManager.update() - Uppdatera input state
2. Player.move() - Beräkna velocity baserat på input
3. Player.update() - Uppdatera position (INGEN KOLLISION!)
4. World.checkTransition() - Kolla rum-växling
5. checkObjectInteraction() - Kolla interaktion (endast vid INTERACT)
6. checkPushMechanics() - Kolla push (endast vid movement)
7. renderer.setCamera() - Följ player
```

#### Problem
- ⚠️ **Kollision checkas inte**: Position uppdateras utan kollision-check
- ⚠️ **Interaktion checkas endast vid INTERACT**: Borde kanske checkas kontinuerligt?
- ⚠️ **Push checkas endast vid movement**: Borde kanske checkas kontinuerligt?

### 8.3 Förbättrad Exekveringslogik

```
1. InputManager.update()
2. Player.move() - Beräkna desired velocity
3. CollisionSystem.checkMovement() - Kolla om movement är tillåten
4. Player.update() - Uppdatera position (endast om tillåten)
5. World.checkTransition()
6. checkObjectInteraction() - Kontinuerlig check (när i range)
7. checkPushMechanics() - Kontinuerlig check (när i contact)
8. renderer.setCamera()
```

---

## 9. Sammanfattning och Rekommendationer

### 9.1 Kritiska Problem (Hög Prioritet)

1. **🚨 Ingen Kollisionshantering**
   - Spelaren kan gå genom väggar och objekt
   - **Lösning**: Implementera CollisionSystem

2. **🚨 Felaktig Depth Sorting**
   - Multi-part objects, stora objekt, wall-mounted har fel depth
   - **Lösning**: Förbättra depth calculation (front edge, multi-part, wall-mounted)

3. **🚨 Position Uppdateras Före Kollision**
   - Player kan hamna inuti objekt
   - **Lösning**: Check collisions BEFORE updating position

### 9.2 Viktiga Förbättringar (Medium Prioritet)

4. **⚠️ Saknade Objekt-typer**
   - Stackable, carryable, maxStack system
   - **Lösning**: Lägg till properties och logik

5. **⚠️ Rendering-ordning**
   - Walls renderas alltid på topp (kan vara fel)
   - **Lösning**: Depth-sort vägg-segment också

6. **⚠️ Odefinierad Sort-ordning**
   - Objekt med samma depth kan flimra
   - **Lösning**: Sekundär sortering

### 9.3 Arkitektur-förbättringar (Låg Prioritet)

7. **⚠️ Stora Filer**
   - FairlightGame (344 rader), GameUI (404 rader)
   - **Lösning**: Dela upp i mindre komponenter

8. **⚠️ World-beroende**
   - WallRenderer.setWorld()
   - **Lösning**: Använd callback/interface

---

## 10. Implementation Plan

### Prioritet 1: Kritiska Fixar
1. ✅ Implementera CollisionSystem
2. ✅ Förbättra depth sorting (front edge, multi-part, wall-mounted)
3. ✅ Check collisions BEFORE updating position

### Prioritet 2: Viktiga Förbättringar
4. ✅ Lägg till stackable/carryable system
5. ✅ Förbättra rendering-ordning (depth-sort walls)
6. ✅ Sekundär sortering för stabilitet

### Prioritet 3: Arkitektur
7. ⚠️ Dela upp FairlightGame
8. ⚠️ Dela upp GameUI
9. ⚠️ Ta bort World-beroende från WallRenderer

---

## 11. Exempel: Förbättrad Implementation

### CollisionSystem.java
```java
public class CollisionSystem {
    public CollisionResult checkMovement(
        Room room, 
        double currentX, double currentY, double currentZ,
        double newX, double newY, double newZ,
        List<WorldObject> objects
    ) {
        // 1. Check room bounds
        if (!room.contains(newX, newY, newZ)) {
            return new CollisionResult(false, CollisionType.ROOM_BOUNDS);
        }
        
        // 2. Check wall collisions
        for (Room.Wall wall : room.getWalls()) {
            if (wall.isSolid() && intersectsWall(newX, newY, newZ, wall)) {
                return new CollisionResult(false, CollisionType.WALL);
            }
        }
        
        // 3. Check object collisions
        for (WorldObject obj : objects) {
            if (obj.isFixed() && !obj.isClimbable() && intersectsObject(newX, newY, newZ, obj)) {
                return new CollisionResult(false, CollisionType.OBJECT);
            }
        }
        
        return new CollisionResult(true, null);
    }
}
```

### Förbättrad Depth Sorting
```java
public double getDepth() {
    if (player != null) {
        return player.getY() + player.getZ();
    }
    
    if (object.isWallMounted()) {
        return calculateWallDepth(object) + 0.001;
    }
    
    // Use front edge for depth
    double frontY = object.getY() - object.getLength() / 2.0;
    return frontY + object.getZ();
}

public int getSecondarySort() {
    if (player != null) return Integer.MAX_VALUE;
    return (int)(object.getX() * 1000) + object.getId().hashCode();
}
```

---

**Status**: Analys komplett. Identifierade 11 fallgropar, varav 3 kritiska som måste fixas för spelbarhet.

