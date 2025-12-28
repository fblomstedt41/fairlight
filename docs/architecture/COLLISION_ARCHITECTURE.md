# Generisk Kollisionshantering - Arkitektur

## Översikt

Kollisionshanteringen är nu **helt generisk** och fungerar för alla entiteter (Player, WorldObject, framtida NPCs, projektiler, etc.) på samma sätt.

## Arkitektur

### 1. Collidable Interface

**Fil**: `org.entos.fairlight.world.Collidable`

Alla entiteter som kan kollidera implementerar detta interface:

```java
public interface Collidable {
    Point3D getPosition();
    CollisionBounds getCollisionBounds();  // width, length, height
    String getCollisionId();                // Unique ID for excluding self
    boolean isSolid();                      // Blocks other entities?
    boolean canClimb();                     // Can be climbed on?
    boolean isActive();                     // Active/valid for collision?
    
    class CollisionBounds {
        double width, length, height;
    }
}
```

### 2. CollisionSystem - En Generisk Metod

**Fil**: `org.entos.fairlight.world.CollisionSystem`

**En enda metod för alla entiteter**:

```java
public CollisionResult checkCollision(
    Room room,
    Collidable entity,           // ANY entity (Player, WorldObject, NPC, etc.)
    double newX, double newY, double newZ,
    List<Collidable> otherEntities  // All other collidables
)
```

### 3. Implementation

#### Player
```java
public class Player implements Entity, Collidable {
    @Override
    public CollisionBounds getCollisionBounds() {
        return new CollisionBounds(PLAYER_WIDTH, PLAYER_LENGTH, PLAYER_HEIGHT);
    }
    
    @Override
    public String getCollisionId() { return "player"; }
    
    @Override
    public boolean isSolid() { return true; }
    
    @Override
    public boolean canClimb() { return false; }
    
    @Override
    public boolean isActive() { return isAlive(); }
}
```

#### WorldObject
```java
public class WorldObject implements Collidable {
    @Override
    public CollisionBounds getCollisionBounds() {
        return new CollisionBounds(width, length, height);
    }
    
    @Override
    public String getCollisionId() { return id; }
    
    @Override
    public boolean isSolid() { return solid; }
    
    @Override
    public boolean canClimb() { return climbable && !collected; }
    
    @Override
    public boolean isActive() { return !collected; }
}
```

## Användning

### Player Movement
```java
// Player.update() - Generic collision check
List<Collidable> otherCollidables = ...; // Convert WorldObjects to Collidables
CollisionResult result = collisionSystem.checkCollision(
    currentRoom,
    this,  // Player implements Collidable
    newX, newY, newZ,
    otherCollidables
);
```

### Object Pushing
```java
// WorldObject.push() - Generic collision check
List<Collidable> otherCollidables = ...; // Convert other objects to Collidables
CollisionResult result = collisionSystem.checkCollision(
    room,
    this,  // WorldObject implements Collidable
    newX, newY, newZ,
    otherCollidables
);
```

### Object Placement
```java
// WorldObject.place() - Generic collision check
List<Collidable> otherCollidables = ...;
CollisionResult result = collisionSystem.checkCollision(
    room,
    this,
    newX, newY, newZ,
    otherCollidables
);
```

## Fördelar

### 1. Generisk Kod
- **En enda metod** (`checkCollision()`) för alla entiteter
- Samma logik för Player, WorldObject, NPCs, projektiler, etc.
- Ingen duplicerad kod

### 2. Extensibilitet
- Lägg till nya entitettyper: implementera `Collidable`
- Ingen ändring i `CollisionSystem` behövs
- Fungerar automatiskt för alla nya entiteter

### 3. Konsistens
- Alla entiteter använder samma kollisionslogik
- Samma beteende för alla (väggar, objekt, bounds)
- Lättare att förstå och underhålla

### 4. Testbarhet
- Enhetstester kan använda mock `Collidable` objects
- Lätt att testa olika scenarion
- Separation of concerns

## Framtida Utökningar

### NPCs
```java
public class NPC implements Entity, Collidable {
    // Implementerar Collidable - fungerar automatiskt!
}
```

### Projektiler
```java
public class Projectile implements Collidable {
    // Implementerar Collidable - fungerar automatiskt!
}
```

### Flytande Objekt
```java
public class FloatingObject implements Collidable {
    // Implementerar Collidable - fungerar automatiskt!
}
```

## Kollisionslogik

### 1. Room Bounds Check
```java
if (!room.contains(newX, newY, newZ)) {
    return CollisionResult(false, ROOM_BOUNDS);
}
```

### 2. Wall Collision Check
```java
for (Room.Wall wall : room.getWalls()) {
    if (wall.isSolid() && intersectsWall(...)) {
        return CollisionResult(false, WALL);
    }
}
```

### 3. Entity Collision Check
```java
for (Collidable other : otherEntities) {
    if (other.isSolid() && intersectsCollidable(...)) {
        return CollisionResult(false, OBJECT);
    }
}
```

## Exempel: Objekt Knuffas

### Scenario: Spelaren knuffar ett bord

1. **Player knuffar bord**:
   ```java
   obj.push(dx, dy, collisionSystem, room, otherObjects);
   ```

2. **WorldObject.push()**:
   - Beräknar ny position: `newX = x + dx`
   - Konverterar andra objekt till `Collidable`
   - Anropar `collisionSystem.checkCollision()`

3. **CollisionSystem.checkCollision()**:
   - Kontrollerar room bounds ✅
   - Kontrollerar vägg-kollisioner ✅
   - Kontrollerar objekt-objekt kollisioner ✅
   - Returnerar resultat

4. **Om kollision**:
   - Bordet stoppas (position uppdateras inte)
   - Returnerar `false`

5. **Om ingen kollision**:
   - Bordets position uppdateras
   - Returnerar `true`

### Scenario: Objekt knuffas mot vägg

- `checkCollision()` hittar vägg-kollision
- Returnerar `CollisionResult(false, WALL)`
- Objektet stoppas vid väggen

### Scenario: Objekt knuffas mot annat objekt

- `checkCollision()` hittar objekt-objekt kollision
- Returnerar `CollisionResult(false, OBJECT)`
- Objektet stoppas vid det andra objektet

### Scenario: Objekt släpps ovanpå annat objekt

- `WorldObject.place()` anropar `checkCollision()`
- Hittar objekt-objekt kollision
- Returnerar `false` - objektet kan inte placeras
- **För stacking**: Se separat logik nedan

## Stacking (Framtida Implementation)

För att tillåta stacking (t.ex. stapla pallar):

```java
// I checkCollision(), modifiera objekt-objekt kollision check:
for (Collidable other : otherEntities) {
    if (other.isSolid() && intersectsCollidable(...)) {
        // Check if stacking is allowed
        if (entity.isStackable() && other.isStackable()) {
            // Allow placement on top (adjust Z)
            double stackZ = other.getPosition().z + other.getCollisionBounds().height;
            if (newZ >= stackZ - 0.1) { // Close to top
                // Allow stacking
                continue;
            }
        }
        return CollisionResult(false, OBJECT);
    }
}
```

## Sammanfattning

### Före (Icke-Generisk)
- `checkMovement()` - specifik för Player
- `checkObjectMovement()` - specifik för WorldObject
- Duplicerad kod
- Svårt att lägga till nya entitettyper

### Efter (Generisk)
- `checkCollision()` - fungerar för ALLA entiteter
- En enda implementation
- Lätt att lägga till nya entitettyper
- Konsistent beteende

### Resultat
✅ **Generisk kod** - samma logik för alla  
✅ **Extensibel** - lägg till nya entiteter enkelt  
✅ **Konsistent** - samma beteende överallt  
✅ **Testbar** - lätt att testa  
✅ **Underhållbar** - en enda plats att ändra

