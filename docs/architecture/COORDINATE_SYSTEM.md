# Koordinatsystem - Fairlight Clone

## 🎯 Grundprinciper

**All logik använder världskoordinater (World Coordinates). Rendering är bara visualisering.**

```
┌─────────────────────────────────────────────────────────┐
│              WORLD COORDINATES (Logik)                  │
│  - Alla positioner: (x, y, z)                          │
│  - Alla beräkningar: avstånd, kollision, etc.          │
│  - Alla data: Room bounds, Object positions            │
│  - Oavsett rendering - logik är ren!                    │
└─────────────────────────────────────────────────────────┘
                          │
                          ▼
┌─────────────────────────────────────────────────────────┐
│         VIEWPORT (Transformation Layer)                 │
│  - Konverterar: world → screen                          │
│  - Hanterar: camera, zoom, isometric projection          │
│  - Ingen logik - bara matematik!                         │
└─────────────────────────────────────────────────────────┘
                          │
                          ▼
┌─────────────────────────────────────────────────────────┐
│          SCREEN COORDINATES (Visualisering)             │
│  - Bara för rendering                                   │
│  - Används ALDRIG i logik                               │
│  - Beräknas dynamiskt från world coordinates            │
└─────────────────────────────────────────────────────────┘
```

---

## 📐 Världskoordinater (World Coordinates)

### Definition

**Världskoordinater är det enda koordinatsystemet som används i logik.**

- **X-axel**: Öst (positiv) / Väst (negativ)
- **Y-axel**: Norr (positiv) / Syd (negativ)  
- **Z-axel**: Upp (positiv) / Ner (negativ)

### Exempel

```java
// Room bounds i världskoordinater
Bounds3D room = new Bounds3D(
    0,    // minX - väst
    0,    // minY - syd
    0,    // minZ - golv
    20,   // maxX - öst
    20,   // maxY - norr
    5     // maxZ - tak
);

// Objekt position i världskoordinater
Point3D barrelPos = new Point3D(10, 10, 0);  // Mitten av rummet, på golvet

// Spelare position i världskoordinater
player.setPosition(10, 10, 0);  // Alltid världskoordinater!
```

### Value Objects

Vi använder **immutable value objects** för tydlighet:

```java
// Point3D - 3D punkt
Point3D pos = new Point3D(10, 10, 0);
Point3D center = pos.add(new Point3D(5, 5, 0));
double distance = pos.distance(otherPos);

// Bounds3D - 3D gränser
Bounds3D bounds = new Bounds3D(0, 0, 0, 20, 20, 5);
boolean inside = bounds.contains(pos);
Point3D center = bounds.getCenter();
```

---

## 🎥 Viewport (Transformation Layer)

### Ansvar

**Viewport är den ENDA klassen som konverterar världskoordinater till skärmkoordinater.**

```java
Viewport viewport = new Viewport(screenWidth, screenHeight);

// Sätt kameran (i världskoordinater!)
viewport.setCamera(10, 10, 0);  // Kameran på spelarens position

// Konvertera världskoordinater → skärmkoordinater
Point screenPos = viewport.worldToScreen(10, 10, 0);  // Mitten av skärmen
Point barrelScreen = viewport.worldToScreen(15, 15, 0);  // Barrel position på skärmen
```

### Isometrisk Projektion

Viewport använder **isometrisk projektion** för att konvertera 3D värld → 2D skärm:

```java
// Intern formel (i Viewport.worldToScreen):
double relX = x - cameraX;  // Relativt till kameran
double relY = y - cameraY;
double relZ = z - cameraZ;

// Isometrisk projektion
double screenX = (relX - relY) * FLOOR_TILE_WIDTH / 2.0 * zoom;
double screenY = (relX + relY) * FLOOR_TILE_HEIGHT / 2.0 * zoom 
                 - relZ * FLOOR_TILE_HEIGHT * zoom;

// Lägg till origin (centrerar kameran)
screenX += origX;  // origX = screenWidth / 2
screenY += origY;  // origY = screenHeight / 2
```

**Viktigt**: Denna formel är **bara för rendering** - används aldrig i logik!

---

## 🖼️ Skärmkoordinater (Screen Coordinates)

### Definition

**Skärmkoordinater används BARA för rendering - aldrig i logik!**

- **X-axel**: Vänster (0) → Höger (screenWidth)
- **Y-axel**: Topp (0) → Botten (screenHeight)
- **Origin**: Övre vänstra hörnet (0, 0)

### Användning

```java
// I renderers - konvertera världskoordinater först!
Point screenPos = viewport.worldToScreen(obj.getX(), obj.getY(), obj.getZ());

// Rendera på skärmposition
g.drawImage(sprite, screenPos.x, screenPos.y, null);
```

**VIKTIGT**: Använd **aldrig** skärmkoordinater i:
- ❌ Kollisionsdetektering
- ❌ Avståndsberäkningar
- ❌ Positionering av objekt
- ❌ Room bounds checking
- ❌ Någon logik överhuvudtaget!

---

## ✅ Riktlinjer för Kod

### ✅ Gör SÅ HÄR (Korrekt)

```java
// ✅ All logik använder världskoordinater
public boolean checkCollision(Point3D pos, Bounds3D bounds) {
    return bounds.contains(pos);  // Världskoordinater!
}

// ✅ Beräkningar i världskoordinater
double distance = player.getPosition().distance(barrel.getPosition());

// ✅ Rendering konverterar världskoordinater
Point screenPos = viewport.worldToScreen(obj.getX(), obj.getY(), obj.getZ());
g.drawImage(sprite, screenPos.x, screenPos.y, null);

// ✅ Kameran sätts i världskoordinater
viewport.setCamera(player.getX(), player.getY(), player.getZ());
```

### ❌ Gör INTE SÅ HÄR (Fel)

```java
// ❌ Använd aldrig skärmkoordinater i logik
public boolean checkCollision(int screenX, int screenY) {  // FEL!
    // ...
}

// ❌ Blanda inte världs- och skärmkoordinater
double distance = Math.abs(screenX - playerScreenX);  // FEL!

// ❌ Använd inte skärmpositioner för objekt
obj.setPosition(screenX, screenY);  // FEL! Använd världskoordinater!

// ❌ Rendera inte direkt från världskoordinater utan viewport
g.drawImage(sprite, (int)obj.getX(), (int)obj.getY(), null);  // FEL!
```

---

## 🏗️ Arkitektur - Koordinatflöde

### 1. World Layer (Data)

```java
// Allt är världskoordinater
class Room {
    Bounds3D bounds;  // Världskoordinater
    List<WorldObject> objects;  // Positioner i världskoordinater
}

class WorldObject {
    private double x, y, z;  // Världskoordinater
    
    public Point3D getPosition() {
        return new Point3D(x, y, z);  // Världskoordinater
    }
}
```

### 2. Game Logic

```java
// All logik använder världskoordinater
class CollisionSystem {
    public boolean checkCollision(Point3D pos, Room room) {
        return room.getBounds().contains(pos);  // Världskoordinater!
    }
}

class Player {
    private double x, y, z;  // Världskoordinater
    
    public void move(double dx, double dy) {
        x += dx;  // Världskoordinater!
        y += dy;
    }
}
```

### 3. Rendering Layer

```java
// Rendering konverterar världskoordinater → skärmkoordinater
class FloorRenderer {
    public void render(Room room, Viewport viewport, Graphics2D g) {
        // Iterera över världskoordinater
        for (int tileX = room.getMinX(); tileX <= room.getMaxX(); tileX++) {
            for (int tileY = room.getMinY(); tileY <= room.getMaxY(); tileY++) {
                // Konvertera till skärmkoordinater
                Point screenPos = viewport.worldToScreen(tileX, tileY, 0);
                // Rendera
                g.drawImage(tile, screenPos.x, screenPos.y, null);
            }
        }
    }
}
```

---

## 🔄 Transformation Pipeline

```
World Coordinates (x, y, z)
    │
    │  [Viewport.worldToScreen()]
    ▼
Relative to Camera (relX, relY, relZ)
    │
    │  [Isometric Projection]
    ▼
Screen Space (screenX, screenY)
    │
    │  [Add Origin]
    ▼
Screen Coordinates (finalX, finalY)
    │
    │  [Graphics2D.drawImage()]
    ▼
Rendered on Screen
```

---

## 📝 Praktiska Exempel

### Exempel 1: Kollisionsdetektering

```java
// ✅ Korrekt - använder världskoordinater
public boolean isPlayerNearObject(Player player, WorldObject obj) {
    double distance = player.getPosition().distance2D(obj.getPosition());
    return distance < 2.0;  // 2 world units
}

// ❌ Fel - använder skärmkoordinater
public boolean isPlayerNearObject(Player player, WorldObject obj, Viewport viewport) {
    Point playerScreen = viewport.worldToScreen(player.getX(), player.getY(), player.getZ());
    Point objScreen = viewport.worldToScreen(obj.getX(), obj.getY(), obj.getZ());
    double distance = Math.sqrt(
        Math.pow(playerScreen.x - objScreen.x, 2) + 
        Math.pow(playerScreen.y - objScreen.y, 2)
    );
    return distance < 50;  // FEL! Skärmpixlar, inte världsenheter!
}
```

### Exempel 2: Objektpositionering

```java
// ✅ Korrekt - sätt position i världskoordinater
barrel.setPosition(10, 10, 0);  // Mitten av rummet

// ❌ Fel - försök inte sätta skärmposition
// Det finns ingen setScreenPosition() - använd världskoordinater!
```

### Exempel 3: Room Transitions

```java
// ✅ Korrekt - kontrollera i världskoordinater
if (player.getX() < room.getMinX()) {
    // Transition till väst-rum
    transitionToRoom(westRoom);
}

// ❌ Fel - kontrollera inte i skärmkoordinater
Point screenPos = viewport.worldToScreen(player.getX(), player.getY(), player.getZ());
if (screenPos.x < 0) {  // FEL! Skärmgräns, inte världsgräns!
    // ...
}
```

---

## 🎯 Sammanfattning

### Gyllene Regler

1. **All logik använder världskoordinater**
   - Positioner, avstånd, kollision, bounds checking
   - Använd `Point3D` och `Bounds3D` value objects

2. **Viewport är den enda transformationen**
   - `viewport.worldToScreen(x, y, z)` → skärmkoordinater
   - Används BARA i renderers

3. **Rendering är bara visualisering**
   - Konvertera världskoordinater → skärmkoordinater
   - Rendera på skärmposition
   - Inga beräkningar i renderers!

4. **Kameran är i världskoordinater**
   - `viewport.setCamera(x, y, z)` - världskoordinater!
   - Kameran följer spelaren (i världskoordinater)

### Checklista

När du skriver kod, fråga dig:

- ✅ Använder jag världskoordinater för logik?
- ✅ Konverterar jag världskoordinater → skärmkoordinater bara för rendering?
- ✅ Använder jag `Point3D` och `Bounds3D` för tydlighet?
- ✅ Använder jag `viewport.worldToScreen()` för rendering?
- ❌ Blandar jag världs- och skärmkoordinater?
- ❌ Gör jag beräkningar i renderers?

---

**Koordinatsystemet är designat för att vara logiskt starkt och lätt att förstå. Följ dessa principer så blir koden ren och underhållbar!** 🎯

