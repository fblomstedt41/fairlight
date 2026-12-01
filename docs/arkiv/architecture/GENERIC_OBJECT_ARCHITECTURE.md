# Generisk Objekt-arkitektur - Analys och Förslag

## Problem med Nuvarande Arkitektur

### 1. Rendering är INTE Generisk
- **Player** renderas separat: `renderPlayer()` i `IsometricRenderer`
- **WorldObject** renderas via `ObjectRenderer.render()`
- **Duplicerad logik**: Båda gör samma sak (konvertera world → screen, rita sprite)

### 2. Placering är INTE Generisk
- **Player**: Egen position-hantering (`setPosition()`, `update()`)
- **WorldObject**: Egen position-hantering (`setPosition()`, `push()`, `place()`)
- **Duplicerad logik**: Båda hanterar position på olika sätt

### 3. Entity vs WorldObject Separation
- **Player** implementerar `Entity`
- **WorldObject** implementerar `Collidable` (men inte `Entity`)
- **Inkonsistent**: Olika interfaces för samma koncept

### 4. Renderable Separation
- `IsometricRenderer.Renderable` hanterar både Player och WorldObject
- Men de renderas olika (`isPlayer()` check)
- Borde vara samma system!

## Vision: Allt är Objekt med Olika Egenskaper

### Koncept
Allt i spelet är **"objekt"** med olika **egenskaper**:
- Player = objekt med egenskaper: `controllable`, `hasHealth`, `hasInventory`
- Barrel = objekt med egenskaper: `pushable`, `solid`, `interactive`
- Torch = objekt med egenskaper: `wallMounted`, `animated`, `lightSource`
- NPC = objekt med egenskaper: `aiControlled`, `hasDialogue`

### Förslag: Unified Object System

## Förslag 1: WorldObject som Bas-klass

### Arkitektur
```java
// Allt är WorldObject med olika properties
public class WorldObject {
    // Core properties (alla objekt har)
    private String id;
    private String type;  // "PLAYER", "BARREL", "TORCH", "NPC", etc.
    private double x, y, z;
    private double width, length, height;
    
    // Behavioral properties (olika för olika objekt)
    private boolean controllable;    // Player
    private boolean pushable;        // Barrel
    private boolean wallMounted;     // Torch
    private boolean aiControlled;    // NPC
    private boolean hasHealth;        // Player, NPC
    private boolean hasInventory;    // Player
    private boolean animated;        // Torch, Player
    // etc.
    
    // Rendering properties (alla objekt har)
    private String spritePath;
    private Integer spriteWidth, spriteHeight;
    private List<SpritePart> spriteParts;
    
    // Collision properties (alla objekt har)
    private boolean solid;
    private boolean climbable;
}
```

### Fördelar
- ✅ Allt är samma typ
- ✅ Generisk rendering (samma system för alla)
- ✅ Generisk placering (samma system för alla)
- ✅ Generisk kollision (redan implementerat)

### Nackdelar
- ⚠️ Player blir en WorldObject (kan kännas konstigt)
- ⚠️ Stora klasser med många properties

## Förslag 2: Renderable Interface (Bättre!)

### Arkitektur
```java
// Allt som kan renderas
public interface Renderable {
    Point3D getPosition();
    CollisionBounds getCollisionBounds();
    String getRenderableId();
    BufferedImage getCurrentSprite();
    RenderableProperties getProperties();
}

// Allt som kan placeras/flyttas
public interface Placeable {
    void setPosition(double x, double y, double z);
    boolean canMove();
    boolean canPush();
}

// Unified object interface
public interface GameObject extends Renderable, Placeable, Collidable {
    String getType();
    String getId();
    GameObjectProperties getProperties();
}
```

### Implementation
```java
// Player är ett GameObject
public class Player implements GameObject {
    // ... implementation
}

// WorldObject är ett GameObject
public class WorldObject implements GameObject {
    // ... implementation
}

// Framtida NPC är ett GameObject
public class NPC implements GameObject {
    // ... implementation
}
```

### Rendering
```java
// Generisk rendering för ALLA GameObject
public class IsometricRenderer {
    public void render(Graphics2D g, Room currentRoom, List<GameObject> gameObjects) {
        // 1. Render floors
        // 2. Collect ALL gameObjects (Player, WorldObject, NPC, etc.)
        // 3. Sort by depth
        // 4. Render ALL using same renderer
        for (GameObject obj : sortedObjects) {
            renderGameObject(g, obj);  // SAME method for ALL!
        }
        // 5. Render walls
    }
    
    private void renderGameObject(Graphics2D g, GameObject obj) {
        // Generic rendering - works for Player, WorldObject, NPC, etc.
        Point screenPos = viewport.worldToScreen(
            obj.getPosition().x, 
            obj.getPosition().y, 
            obj.getPosition().z
        );
        BufferedImage sprite = obj.getCurrentSprite();
        // ... render sprite
    }
}
```

### Placering
```java
// Generisk placering för ALLA GameObject
public class PlacementSystem {
    public boolean place(GameObject obj, double x, double y, double z, 
                        Room room, List<GameObject> otherObjects) {
        // Generic placement - works for Player, WorldObject, NPC, etc.
        CollisionResult result = collisionSystem.checkCollision(
            room, obj, x, y, z, otherObjects
        );
        if (result.canMove) {
            obj.setPosition(x, y, z);
            return true;
        }
        return false;
    }
}
```

## Förslag 3: Component-Based (Mest Generisk!)

### Arkitektur
```java
// Allt är GameObject med Components
public class GameObject {
    private String id;
    private String type;
    private double x, y, z;
    private double width, length, height;
    
    // Components (olika för olika objekt)
    private PositionComponent position;
    private RenderComponent render;
    private CollisionComponent collision;
    private BehaviorComponent behavior;  // PlayerBehavior, PushableBehavior, etc.
    private AnimationComponent animation;
    private HealthComponent health;     // Player, NPC
    private InventoryComponent inventory; // Player
}

// Components
public interface Component {
    void update(GameObject obj, double deltaTime);
}

public class RenderComponent implements Component {
    private String spritePath;
    private SpriteSheet spriteSheet;
    // ...
}

public class PlayerBehaviorComponent implements Component {
    private double walkSpeed, runSpeed;
    private InputManager inputManager;
    // ...
}

public class PushableBehaviorComponent implements Component {
    private double weight;
    private boolean pushable;
    // ...
}
```

### Fördelar
- ✅ Mycket flexibel
- ✅ Lätt att lägga till nya behaviors
- ✅ Komposition över arv

### Nackdelar
- ⚠️ Mer komplex
- ⚠️ Kräver refactoring

## Rekommendation: Förslag 2 (Renderable Interface)

### Varför?
1. **Balans**: Inte för enkelt, inte för komplext
2. **Generisk**: Fungerar för alla objekt
3. **Extensibel**: Lätt att lägga till nya objekttyper
4. **Konsistent**: Samma system för alla

### Implementation Plan

#### Steg 1: Skapa GameObject Interface
```java
public interface GameObject extends Renderable, Placeable, Collidable {
    String getType();
    String getId();
}
```

#### Steg 2: Uppdatera Player
```java
public class Player implements GameObject {
    // Implementerar alla interfaces
}
```

#### Steg 3: Uppdatera WorldObject
```java
public class WorldObject implements GameObject {
    // Implementerar alla interfaces
}
```

#### Steg 4: Generisk Rendering
```java
// IsometricRenderer.render() tar List<GameObject>
public void render(Graphics2D g, Room currentRoom, List<GameObject> gameObjects) {
    // Samma rendering för ALLA objekt
}
```

#### Steg 5: Generisk Placering
```java
// PlacementSystem för alla objekt
public class PlacementSystem {
    public boolean place(GameObject obj, ...) {
        // Generisk placement
    }
}
```

## Nuvarande vs Förslag

### Nuvarande (Icke-Generisk)
```java
// Rendering
renderPlayer(g, player);           // Specifik för Player
objectRenderer.render(objects);     // Specifik för WorldObject

// Placering
player.setPosition(x, y, z);        // Specifik för Player
obj.place(x, y, z, ...);           // Specifik för WorldObject

// Kollision
checkMovement(..., playerWidth, ...);  // Specifik för Player
checkObjectMovement(..., obj, ...);   // Specifik för WorldObject
```

### Förslag (Generisk)
```java
// Rendering
renderGameObject(g, obj);  // SAME för Player, WorldObject, NPC, etc.

// Placering
placementSystem.place(obj, x, y, z, ...);  // SAME för alla

// Kollision
collisionSystem.checkCollision(room, obj, ...);  // SAME för alla (redan implementerat!)
```

## Implementation Status

### ✅ Implementerat (2025-12-28)

#### 1. PlayerAdapter skapad
- `PlayerAdapter` implementerar `RenderableObject`
- Konverterar `Player` till `RenderableObject` för generisk rendering
- Hanterar Player-specifika egenskaper (dimensioner, sprite, etc.)

#### 2. ObjectRenderer uppdaterad
- `renderSingle()` hanterar nu både `PlayerAdapter` och `WorldObjectAdapter`
- Specialhantering för Player: använder `getCurrentSprite()` direkt
- Specialhantering för Player: använder `TITLE_HEIGHT` offset (legacy behavior)

#### 3. IsometricRenderer uppdaterad
- `render()` använder nu generisk `ObjectRenderer` för ALLA objekt
- Player renderas via `PlayerAdapter` → `ObjectRenderer` (samma som WorldObject)
- `renderPlayer()` metod borttagen (ersatt med generisk rendering)

### Resultat

#### Före (Icke-Generisk)
```java
// Rendering
if (r.isPlayer()) {
    renderPlayer(g, player);  // Specifik för Player
} else {
    objectRenderer.render(...);  // Specifik för WorldObject
}
```

#### Efter (Generisk)
```java
// Rendering
if (r.isPlayer()) {
    renderableObject = new PlayerAdapter(player);
} else {
    renderableObject = new WorldObjectAdapter(obj);
}
objectRenderer.render(List.of(renderableObject), ...);  // SAME för alla!
```

## Sammanfattning

### Problem (Löst!)
- ❌ Rendering var inte generisk (Player vs WorldObject) → ✅ **LÖST**
- ⚠️ Placering är inte generisk (olika metoder) → **TODO: Framtida förbättring**
- ⚠️ Entity vs WorldObject separation → **TODO: Framtida förbättring**
- ❌ Duplicerad rendering-kod → ✅ **LÖST**

### Lösning (Delvis Implementerad)
- ✅ **RenderableObject interface** - Allt kan renderas via detta
- ✅ **PlayerAdapter** - Player → RenderableObject
- ✅ **WorldObjectAdapter** - WorldObject → RenderableObject
- ✅ **Generisk rendering** - Samma `ObjectRenderer` för alla
- ✅ **Generisk kollision** - Redan implementerat (Collidable)

### Resultat
- ✅ Allt är "objekt" med olika egenskaper (via adapters)
- ✅ Samma kod för rendering (Player och WorldObject)
- ✅ Lätt att lägga till nya objekttyper (skapa adapter)
- ✅ Konsistent och underhållbar

### Nästa Steg (Framtida Förbättringar)
1. **Generisk Placering**: Skapa `PlacementSystem` som hanterar alla objekt → ✅ **IMPLEMENTERAT**
2. **GameObject Interface**: Unified interface för Player, WorldObject, NPC, etc. → ✅ **IMPLEMENTERAT**
3. **Component-Based**: Överväg component-system för maximal flexibilitet → ✅ **IMPLEMENTERAT (grundläggande)**

## Implementation Status (2025-12-28)

### ✅ PlacementSystem
- **Fil**: `PlacementSystem.java`
- **Funktioner**:
  - `place()` - Placera objekt med kollisionskontroll
  - `move()` - Flytta objekt med delta X, Y, Z
  - `push()` - Knuffa objekt i en riktning
  - `canPlace()` - Kontrollera om placering är möjlig
- **Användning**: Fungerar med alla `Collidable` entiteter (Player, WorldObject, framtida NPCs)

### ✅ GameObject Interface
- **Fil**: `GameObject.java`
- **Funktioner**:
  - Extends `Collidable` för generisk kollision
  - `getId()`, `getType()` - Identifiering
  - `getPosition()`, `setPosition()` - Position
  - `isActive()`, `update()` - Status och uppdatering
- **Implementation**: 
  - ✅ `Player` implementerar `GameObject`
  - ✅ `WorldObject` implementerar `GameObject`

### ✅ Component-Based System
- **Filer**: `Component.java`, `ComponentSystem.java`
- **Funktioner**:
  - `Component` interface - Bas för alla komponenter
  - `ComponentSystem` - Hanterar komponenter för objekt
  - `addComponent()`, `removeComponent()`, `getComponent()` - Komponenthantering
  - `updateAll()`, `updateObject()` - Uppdatering
- **Status**: Grundläggande system implementerat, kan utökas med specifika komponenter (PositionComponent, RenderComponent, etc.)

