# Nivå 5 Arkitektur-Analys - Fairlight V2
**Datum**: 2025-12-28  
**Analysnivå**: Arkitekt/Lead Developer (Nivå 5)  
**Kodbas**: 63 filer, ~7,783 rader kod

---

## Executive Summary

### Mognadsgrad: ⭐⭐⭐⭐ (4/5)
**Bedömning**: Mycket mogen kod med stark arkitektur, men med vissa förbättringsområden.

**Huvudstyrkor**:
- ✅ Tydlig separation av concerns (World Layer, Rendering Layer, Game Logic)
- ✅ Generiska interfaces och abstraktioner
- ✅ Adapter pattern för loose coupling
- ✅ Prestanda-optimeringar implementerade

**Huvudsvagheter**:
- ⚠️ Vissa direkta dependencies mellan konkreta klasser
- ⚠️ Package-struktur kan förbättras (vissa klasser i fel package)
- ⚠️ Begränsad polymorfism i vissa områden
- ⚠️ Vissa stora klasser (Player, WorldObject, FairlightGame)

---

## 1. Mognadsgrad och Kodkvalitet

### 1.1 Kodstorlek och Komplexitet

| Metric | Värde | Bedömning |
|--------|-------|-----------|
| Totalt antal filer | 63 | ✅ Bra (hanterbart) |
| Totalt antal rader | ~7,783 | ✅ Bra (inte för stort) |
| Genomsnittlig filstorlek | ~124 rader | ✅ Utmärkt (läsbart) |
| Största filer | Player (~390), WorldObject (~350), FairlightGame (~400) | ⚠️ Kan delas upp |

**Största filer (top 5)**:
1. `Player.java` - ~390 rader (kan delas: Physics, Animation, State)
2. `FairlightGame.java` - ~400 rader (kan delas: GameState handlers)
3. `WorldObject.java` - ~350 rader (kan delas: Behavior, Properties)
4. `CollisionSystem.java` - ~340 rader (acceptabelt för system-klass)
5. `WallRenderer.java` - ~250 rader (acceptabelt för renderer)

**Rekommendation**: Dela upp stora klasser i mindre, fokuserade komponenter.

### 1.2 Interface och Abstraktion

**Interfaces identifierade (10 st)**:
1. ✅ `Collidable` - Generisk kollision
2. ✅ `GameObject` - Unified game object interface
3. ✅ `Entity` - Entity contract
4. ✅ `Component` - Component-based system
5. ✅ `Renderer` - Rendering abstraction
6. ✅ `RenderableObject` - Object rendering abstraction
7. ✅ `RenderableRoom` - Room rendering abstraction
8. ✅ `RenderableWall` - Wall rendering abstraction
9. ✅ `RenderableOpening` - Opening rendering abstraction
10. ✅ `InputSource` - Input abstraction

**Polymorfism-användning**:
- ✅ **Bra**: `CollisionSystem` använder `Collidable` interface
- ✅ **Bra**: `ObjectRenderer` använder `RenderableObject` interface
- ✅ **Bra**: `PlacementSystem` använder `Collidable` interface
- ⚠️ **Kan förbättras**: `FairlightGame` använder konkreta klasser (`Player`, `WorldObject`) direkt
- ⚠️ **Kan förbättras**: `IsometricRenderer` använder konkreta klasser direkt

**Bedömning**: ⭐⭐⭐⭐ (4/5) - Bra abstraktioner, men kan användas mer konsekvent.

---

## 2. Package-Struktur och Organisation

### 2.1 Nuvarande Struktur

```
org.entos.fairlight/
├── core/              (8 filer) - Core utilities, constants, display
├── entities/          (4 filer) - Player, Entity interface
├── graphics/          (20 filer) - Rendering system
│   ├── renderers/     (5 filer) - Specific renderers
│   └── viewport/      (1 fil)  - Viewport/camera
├── input/             (2 filer) - Input handling
├── inventory/         (1 fil)  - Inventory system
├── tools/             (3 filer) - Development tools
├── ui/                (1 fil)  - UI rendering
└── world/             (17 filer) - World data, systems
```

### 2.2 Analys av Package-Organisation

#### ✅ Styrkor
- **Tydlig separation**: `core`, `graphics`, `world`, `entities` är logiskt separerade
- **Sub-packages**: `graphics/renderers`, `graphics/viewport` är bra organiserade
- **Interface separation**: Interfaces finns i rätt packages

#### ⚠️ Förbättringsområden

**Problem 1: `world` package är för stort (17 filer)**
- Innehåller både data (`Room`, `WorldObject`) och system (`CollisionSystem`, `PlacementSystem`)
- **Rekommendation**: Dela upp i:
  ```
  world/
  ├── data/           - Room, WorldObject, LevelDefinition
  ├── systems/        - CollisionSystem, PlacementSystem, ComponentSystem
  └── visibility/     - RoomVisibilitySystem, OcclusionSystem, BoundarySystem
  ```

**Problem 2: `core` package är för generiskt**
- Innehåller både utilities (`GameConfig`, `GameConstants`) och display (`Display`)
- **Rekommendation**: Dela upp i:
  ```
  core/
  ├── config/         - GameConfig, GameConstants, RenderingConstants
  ├── display/        - Display, GameLoop
  └── state/          - StateManager, GameState
  ```

**Problem 3: Adapters i fel package**
- `RoomAdapter`, `WorldObjectAdapter` är i `world` package
- `PlayerAdapter` är i `entities` package
- **Rekommendation**: Flytta alla adapters till `graphics/adapters/` (de är rendering-abstraktioner)

**Problem 4: `tools` package i main source**
- Development tools borde inte vara i main source tree
- **Rekommendation**: Flytta till `src/test/java` eller separat modul

**Bedömning**: ⭐⭐⭐ (3/5) - Bra grund, men kan struktureras bättre.

---

## 3. Abstraktion och Polymorfism

### 3.1 Interface-användning

#### ✅ Bra Exempel

**1. CollisionSystem - Generisk kollision**
```java
// ✅ Bra: Använder Collidable interface
public CollisionResult checkCollision(
    Room room,
    Collidable entity,  // Interface, inte konkret klass
    double newX, double newY, double newZ,
    List<Collidable> otherEntities
)
```
**Polymorfism**: Fungerar med `Player`, `WorldObject`, eller framtida NPCs.

**2. ObjectRenderer - Generisk rendering**
```java
// ✅ Bra: Använder RenderableObject interface
public void render(List<RenderableObject> objects, ...)
```
**Polymorfism**: Fungerar med `PlayerAdapter`, `WorldObjectAdapter`, eller framtida adapters.

**3. PlacementSystem - Generisk placering**
```java
// ✅ Bra: Använder Collidable interface
public boolean place(Collidable obj, ...)
```
**Polymorfism**: Fungerar med alla `Collidable` entiteter.

#### ⚠️ Förbättringsområden

**1. FairlightGame - Direkta dependencies**
```java
// ⚠️ Problem: Använder konkreta klasser direkt
private Player player;
private World world;
private IsometricRenderer renderer;
private CollisionSystem collisionSystem;

// Borde använda interfaces:
private GameObject player;  // eller Entity
private World world;        // OK (World är en manager)
private Renderer renderer;  // Interface
private CollisionSystem collisionSystem;  // OK (system-klass)
```

**2. IsometricRenderer - Direkta dependencies**
```java
// ⚠️ Problem: Använder konkreta klasser
public void render(Graphics2D g, Room currentRoom, Player player, List<WorldObject> objects)

// Borde använda interfaces:
public void render(Graphics2D g, RenderableRoom currentRoom, GameObject player, List<GameObject> objects)
```

**3. Vissa system-klasser saknar interfaces**
- `CollisionSystem` - Borde ha `ICollisionSystem` interface
- `PlacementSystem` - Borde ha `IPlacementSystem` interface
- `World` - Borde ha `IWorld` interface (för testbarhet)

**Bedömning**: ⭐⭐⭐ (3/5) - Bra abstraktioner finns, men används inte konsekvent överallt.

---

## 4. Coupling och Cohesion

### 4.1 Coupling Analysis

#### ✅ Låg Coupling (Bra)

**1. Rendering Layer → World Layer**
- ✅ Använder `RenderableRoom`, `RenderableObject` interfaces (adapters)
- ✅ Ingen direkt dependency på `Room`, `WorldObject` i renderers
- ✅ Adapter pattern ger loose coupling

**2. Systems → Entities**
- ✅ `CollisionSystem` använder `Collidable` interface
- ✅ `PlacementSystem` använder `Collidable` interface
- ✅ Fungerar med alla entiteter som implementerar interface

#### ⚠️ Hög Coupling (Kan förbättras)

**1. FairlightGame → Allt**
```java
// ⚠️ Problem: FairlightGame känner till alla konkreta klasser
private Player player;
private World world;
private IsometricRenderer renderer;
private CollisionSystem collisionSystem;
private GameUI ui;
private Inventory inventory;
```
**Problem**: `FairlightGame` är för tightly coupled till konkreta implementationer.

**Rekommendation**: 
- Använd interfaces där möjligt
- Överväg Service Locator eller Dependency Injection

**2. IsometricRenderer → World**
```java
// ⚠️ Problem: IsometricRenderer har direkt dependency på World
private World world;

public void setWorld(World world) {
    this.world = world;
    this.wallRenderer.setWorld(world);
}
```
**Problem**: Renderer borde inte känna till `World` direkt.

**Rekommendation**: 
- Skapa `RoomProvider` interface
- `World` implementerar `RoomProvider`
- `IsometricRenderer` använder `RoomProvider`

**3. WallRenderer → World**
```java
// ⚠️ Problem: WallRenderer har direkt dependency på World
private World world;  // For window visibility to neighboring rooms
```
**Problem**: Renderer borde inte känna till `World`.

**Rekommendation**: 
- Skapa `NeighborRoomProvider` interface
- Passa in via constructor eller setter

**Bedömning**: ⭐⭐⭐ (3/5) - Bra separation i rendering layer, men vissa tight couplings kvarstår.

### 4.2 Cohesion Analysis

#### ✅ Hög Cohesion (Bra)

**1. Renderers**
- ✅ `FloorRenderer` - Endast floor rendering
- ✅ `WallRenderer` - Endast wall rendering
- ✅ `ObjectRenderer` - Endast object rendering
- ✅ Varje renderer har ett tydligt ansvar

**2. Systems**
- ✅ `CollisionSystem` - Endast kollision
- ✅ `PlacementSystem` - Endast placering
- ✅ `ComponentSystem` - Endast komponenthantering
- ✅ Varje system har ett tydligt ansvar

#### ⚠️ Låg Cohesion (Kan förbättras)

**1. Player-klassen**
- ⚠️ Hanterar: Physics, Animation, State, Health, Capabilities
- **Rekommendation**: Dela upp i komponenter:
  - `PlayerPhysicsComponent`
  - `PlayerAnimationComponent`
  - `PlayerStateComponent`
  - `PlayerHealthComponent`

**2. WorldObject-klassen**
- ⚠️ Hanterar: Data, Behavior, Collision, Placement
- **Rekommendation**: Använd Component-based approach:
  - `PositionComponent`
  - `CollisionComponent`
  - `BehaviorComponent` (pushable, movable, etc.)

**3. FairlightGame-klassen**
- ⚠️ Hanterar: Initialization, Update, Rendering, State management
- **Rekommendation**: Dela upp i:
  - `GameInitializer`
  - `GameUpdater`
  - `GameRenderer`
  - `GameStateManager` (redan finns, men kan användas mer)

**Bedömning**: ⭐⭐⭐ (3/5) - Bra cohesion i systems/renderers, men stora klasser har låg cohesion.

---

## 5. Extensibility och Underhållbarhet

### 5.1 Extensibility

#### ✅ Bra Extensibility

**1. Lägga till nya objekttyper**
- ✅ Skapa ny klass som implementerar `GameObject`
- ✅ Skapa adapter som implementerar `RenderableObject`
- ✅ Fungerar automatiskt med alla system (collision, placement, rendering)

**2. Lägga till nya renderers**
- ✅ Implementera `Renderer` interface
- ✅ Lägg till i `IsometricRenderer`
- ✅ Fungerar automatiskt

**3. Lägga till nya komponenter**
- ✅ Implementera `Component` interface
- ✅ Registrera i `ComponentSystem`
- ✅ Fungerar automatiskt

#### ⚠️ Begränsad Extensibility

**1. Lägga till nya input-källor**
- ⚠️ `InputManager` är konkret klass, inte interface
- **Rekommendation**: Skapa `IInputManager` interface

**2. Lägga till nya UI-system**
- ⚠️ `GameUI` är konkret klass, inte interface
- **Rekommendation**: Skapa `IGameUI` interface

**3. Lägga till nya inventory-typer**
- ⚠️ `Inventory` är konkret klass, inte interface
- **Rekommendation**: Skapa `IInventory` interface

**Bedömning**: ⭐⭐⭐⭐ (4/5) - Mycket bra extensibility för core-funktionalitet, men vissa områden kan förbättras.

### 5.2 Underhållbarhet

#### ✅ Bra Underhållbarhet

**1. Tydlig separation**
- ✅ World Layer, Rendering Layer, Game Logic är separerade
- ✅ Ändringar i en layer påverkar inte andra layers

**2. Interface-baserad design**
- ✅ Ändringar i implementationer påverkar inte konsumenter
- ✅ Lätt att byta implementation

**3. Dokumentation**
- ✅ Bra JavaDoc-kommentarer
- ✅ Tydliga package-beskrivningar

#### ⚠️ Förbättringsområden

**1. Stora klasser är svåra att underhålla**
- ⚠️ `Player` (~390 rader) - Svårt att hitta specifik funktionalitet
- ⚠️ `FairlightGame` (~400 rader) - Svårt att hitta specifik logik
- ⚠️ `WorldObject` (~350 rader) - Många ansvar i en klass

**2. Vissa magic numbers och hårdkodade värden**
- ⚠️ Kan förbättras med konstanter eller konfiguration

**3. Begränsad testbarhet**
- ⚠️ Vissa klasser är svåra att testa (direkta dependencies)
- **Rekommendation**: Dependency Injection för bättre testbarhet

**Bedömning**: ⭐⭐⭐ (3/5) - Bra grund, men stora klasser gör underhåll svårare.

---

## 6. Läsbarhet och Kodstil

### 6.1 Läsbarhet

#### ✅ Bra Läsbarhet

**1. Tydliga klassnamn**
- ✅ `CollisionSystem`, `PlacementSystem`, `RoomVisibilitySystem` - Tydliga ansvar
- ✅ `FloorRenderer`, `WallRenderer`, `ObjectRenderer` - Tydliga ansvar

**2. Tydliga metodnamn**
- ✅ `checkCollision()`, `place()`, `move()`, `push()` - Tydliga operationer
- ✅ `calculateVisibleRooms()`, `findNeighborRoom()` - Tydliga operationer

**3. Bra JavaDoc**
- ✅ Interfaces har bra dokumentation
- ✅ Komplexa metoder har dokumentation

#### ⚠️ Förbättringsområden

**1. Vissa långa metoder**
- ⚠️ `FairlightGame.updateGame()` - Lång metod med många ansvar
- ⚠️ `WallRenderer.render()` - Komplex logik

**2. Vissa komplexa if-statements**
- ⚠️ Kan förenklas med Strategy pattern eller State pattern

**Bedömning**: ⭐⭐⭐⭐ (4/5) - Mycket bra läsbarhet, men vissa metoder kan förbättras.

---

## 7. Detaljerade Förbättringsförslag

### 7.1 Package-Struktur Förbättringar

#### Förslag 1: Reorganisera `world` package

**Nuvarande**:
```
world/
├── Room.java
├── WorldObject.java
├── World.java
├── CollisionSystem.java
├── PlacementSystem.java
├── ComponentSystem.java
├── RoomVisibilitySystem.java
├── OcclusionSystem.java
├── BoundarySystem.java
└── ...
```

**Föreslagen struktur**:
```
world/
├── data/
│   ├── Room.java
│   ├── WorldObject.java
│   └── LevelDefinition.java
├── systems/
│   ├── CollisionSystem.java
│   ├── PlacementSystem.java
│   └── ComponentSystem.java
├── visibility/
│   ├── RoomVisibilitySystem.java
│   ├── OcclusionSystem.java
│   └── BoundarySystem.java
└── interfaces/
    ├── Collidable.java
    ├── GameObject.java
    └── Component.java
```

#### Förslag 2: Reorganisera `core` package

**Nuvarande**:
```
core/
├── Display.java
├── GameLoop.java
├── GameConfig.java
├── GameConstants.java
├── RenderingConstants.java
├── StateManager.java
└── ...
```

**Föreslagen struktur**:
```
core/
├── display/
│   ├── Display.java
│   └── GameLoop.java
├── config/
│   ├── GameConfig.java
│   ├── GameConstants.java
│   └── RenderingConstants.java
└── state/
    ├── StateManager.java
    └── GameState.java
```

#### Förslag 3: Skapa `graphics/adapters` package

**Föreslagen struktur**:
```
graphics/
├── adapters/
│   ├── PlayerAdapter.java
│   ├── WorldObjectAdapter.java
│   └── RoomAdapter.java
├── renderers/
└── ...
```

### 7.2 Interface-förbättringar

#### Förslag 1: Skapa system-interfaces

```java
// world/systems/interfaces/ICollisionSystem.java
public interface ICollisionSystem {
    CollisionResult checkCollision(...);
}

// world/systems/interfaces/IPlacementSystem.java
public interface IPlacementSystem {
    boolean place(...);
    boolean move(...);
    boolean push(...);
}

// world/interfaces/IWorld.java
public interface IWorld {
    Room getCurrentRoom();
    List<WorldObject> getObjectsInCurrentRoom();
    TransitionResult checkTransition(...);
}
```

#### Förslag 2: Använd interfaces i FairlightGame

```java
// Före
private Player player;
private IsometricRenderer renderer;
private CollisionSystem collisionSystem;

// Efter
private GameObject player;  // Interface
private Renderer renderer;  // Interface
private ICollisionSystem collisionSystem;  // Interface
```

#### Förslag 3: Skapa provider-interfaces

```java
// world/interfaces/IRoomProvider.java
public interface IRoomProvider {
    Room getRoom(String roomId);
    List<Room> getAllRooms();
    Room findNeighborRoom(Room room, Direction direction);
}

// World implementerar IRoomProvider
// IsometricRenderer använder IRoomProvider istället för World direkt
```

### 7.3 Klass-förbättringar

#### Förslag 1: Dela upp Player-klassen

```java
// entities/components/PlayerPhysicsComponent.java
public class PlayerPhysicsComponent implements Component {
    // Physics logic
}

// entities/components/PlayerAnimationComponent.java
public class PlayerAnimationComponent implements Component {
    // Animation logic
}

// entities/Player.java
public class Player implements GameObject {
    private PlayerPhysicsComponent physics;
    private PlayerAnimationComponent animation;
    // Delegates to components
}
```

#### Förslag 2: Dela upp FairlightGame

```java
// game/GameInitializer.java
public class GameInitializer {
    public void initialize(FairlightGame game) { ... }
}

// game/GameUpdater.java
public class GameUpdater {
    public void update(FairlightGame game, double deltaTime) { ... }
}

// game/GameRenderer.java
public class GameRenderer {
    public void render(FairlightGame game, Graphics2D g) { ... }
}
```

### 7.4 Dependency Injection

#### Förslag: Använd Dependency Injection

```java
// Före
public FairlightGame() {
    renderer = new IsometricRenderer(...);
    collisionSystem = new CollisionSystem();
    // ...
}

// Efter
public FairlightGame(
    Renderer renderer,
    ICollisionSystem collisionSystem,
    IPlacementSystem placementSystem,
    IGameUI ui
) {
    this.renderer = renderer;
    this.collisionSystem = collisionSystem;
    // ...
}
```

---

## 8. Prioriterade Förbättringar

### Prioritet 1: Hög (Arkitektoniska förbättringar)

1. **Skapa system-interfaces**
   - `ICollisionSystem`, `IPlacementSystem`, `IWorld`
   - Förbättrar testbarhet och extensibility

2. **Reorganisera package-struktur**
   - Dela upp `world` package
   - Dela upp `core` package
   - Skapa `graphics/adapters` package

3. **Flytta adapters**
   - Flytta alla adapters till `graphics/adapters/`
   - Tydligare struktur

### Prioritet 2: Medel (Kodkvalitet)

4. **Dela upp stora klasser**
   - Dela `Player` i komponenter
   - Dela `FairlightGame` i handlers
   - Dela `WorldObject` i komponenter (använd Component-system)

5. **Skapa provider-interfaces**
   - `IRoomProvider` för room access
   - `INeighborRoomProvider` för neighbor access
   - Minska coupling i renderers

6. **Använd interfaces konsekvent**
   - `FairlightGame` använder interfaces istället för konkreta klasser
   - `IsometricRenderer` använder interfaces

### Prioritet 3: Låg (Förbättringar)

7. **Dependency Injection**
   - Överväg DI-framework eller manual DI
   - Förbättrar testbarhet

8. **Refaktorisera långa metoder**
   - Dela upp `updateGame()` i mindre metoder
   - Dela upp `render()` i mindre metoder

---

## 9. Sammanfattning och Bedömning

### 9.1 Totalt Betyg

| Aspekt | Betyg | Kommentar |
|--------|-------|-----------|
| **Mognadsgrad** | ⭐⭐⭐⭐ (4/5) | Mycket mogen kod med stark arkitektur |
| **Abstraktion** | ⭐⭐⭐ (3/5) | Bra abstraktioner, men används inte konsekvent |
| **Polymorfism** | ⭐⭐⭐ (3/5) | Bra användning i systems, kan förbättras i game loop |
| **Package-struktur** | ⭐⭐⭐ (3/5) | Bra grund, men kan struktureras bättre |
| **Coupling** | ⭐⭐⭐ (3/5) | Bra separation i rendering, men vissa tight couplings |
| **Cohesion** | ⭐⭐⭐ (3/5) | Bra i systems/renderers, låg i stora klasser |
| **Extensibility** | ⭐⭐⭐⭐ (4/5) | Mycket bra för core-funktionalitet |
| **Underhållbarhet** | ⭐⭐⭐ (3/5) | Bra grund, men stora klasser gör det svårare |
| **Läsbarhet** | ⭐⭐⭐⭐ (4/5) | Mycket bra läsbarhet |

**Totalt**: ⭐⭐⭐⭐ (3.4/5) - **Mycket mogen kod med stark arkitektur**

### 9.2 Huvudstyrkor

1. ✅ **Tydlig separation of concerns** - World Layer, Rendering Layer, Game Logic
2. ✅ **Generiska interfaces** - `Collidable`, `GameObject`, `RenderableObject`
3. ✅ **Adapter pattern** - Loose coupling mellan layers
4. ✅ **Prestanda-optimeringar** - Frustum culling, dirty rectangles, object pooling
5. ✅ **Component-based system** - Grundläggande system implementerat
6. ✅ **Bra dokumentation** - JavaDoc och arkitektur-dokumentation

### 9.3 Huvudsvagheter

1. ⚠️ **Vissa direkta dependencies** - `FairlightGame`, `IsometricRenderer` använder konkreta klasser
2. ⚠️ **Package-struktur kan förbättras** - Vissa packages är för stora eller innehåller fel saker
3. ⚠️ **Stora klasser** - `Player`, `FairlightGame`, `WorldObject` är för stora
4. ⚠️ **Begränsad polymorfism** - Vissa områden använder inte interfaces konsekvent
5. ⚠️ **Vissa system saknar interfaces** - `CollisionSystem`, `PlacementSystem` borde ha interfaces

### 9.4 Rekommendationer

**Kort sikt (1-2 veckor)**:
1. Skapa system-interfaces (`ICollisionSystem`, `IPlacementSystem`)
2. Reorganisera package-struktur (dela upp `world` och `core`)
3. Flytta adapters till `graphics/adapters/`

**Medellång sikt (1 månad)**:
4. Dela upp stora klasser (`Player`, `FairlightGame`)
5. Skapa provider-interfaces (`IRoomProvider`)
6. Använd interfaces konsekvent i `FairlightGame`

**Lång sikt (2-3 månader)**:
7. Implementera Dependency Injection
8. Refaktorisera långa metoder
9. Överväg Strategy/State patterns för komplex logik

---

## 10. Slutsats

**Fairlight V2 är en mycket mogen kodbas med stark arkitektur**. Koden visar tydlig förståelse för clean architecture, separation of concerns, och generisk design. 

**Huvudsakliga styrkor**:
- Tydlig separation mellan layers
- Generiska interfaces och abstraktioner
- Bra prestanda-optimeringar
- Extensibel design

**Huvudsakliga förbättringsområden**:
- Konsekvent användning av interfaces
- Bättre package-organisation
- Dela upp stora klasser
- Minska coupling i vissa områden

**Rekommendation**: Projektet är redo för produktion, men skulle dra nytta av de föreslagna förbättringarna för ännu bättre underhållbarhet och extensibility.

**Mognadsgrad**: ⭐⭐⭐⭐ (4/5) - **Mycket mogen, nära nivå 5**

