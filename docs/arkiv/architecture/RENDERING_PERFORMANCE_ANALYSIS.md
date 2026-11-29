# Rendering, Dubbelbuffring och Prestanda - Analys 2025

## Nuvarande Implementation

### ✅ Dubbelbuffring (Triple Buffering)

**Status**: ✅ **Implementerat korrekt**

```java
// Display.java
canvas.createBufferStrategy(3);  // Triple buffering
bufferStrategy = canvas.getBufferStrategy();
```

**Fördelar**:
- ✅ Eliminerar flickering
- ✅ Triple buffering ger smidigare rendering
- ✅ `canvas.setIgnoreRepaint(true)` förhindrar Swing auto-paint

**Best Practice 2025**: ✅ **Följer best practice**
- Triple buffering är standard för Java 2D spel
- BufferStrategy är rätt approach (inte VolatileImage)

### Rendering Loop

**Nuvarande implementation**:
```java
// FairlightGame.java - render()
Graphics2D g = display.getGraphics();  // Hämta från buffer
// ... render allt ...
g.dispose();
display.showBuffer();  // Visa buffer
```

**Problem**: ⚠️ **Renderar HELA scenen varje frame**

### Frustum Culling

**Status**: ⚠️ **Delvis implementerat**

#### ✅ FloorRenderer - Frustum Culling
```java
// FloorRenderer.java
Viewport.ViewBounds visible = viewport.getVisibleBounds();
int minTileX = (int)Math.floor(Math.max(bounds.minX, visible.minX));
int maxTileX = (int)Math.ceil(Math.min(bounds.maxX, visible.maxX));
// ... renderar endast tiles inom visible bounds ...

// Screen-space culling
if (screenPos.x + tileWidth > -tileWidth && 
    screenPos.x - tileWidth < viewport.getScreenWidth() + tileWidth) {
    g.drawImage(tile, ...);  // Renderar endast om på skärmen
}
```

**Fördelar**:
- ✅ Renderar endast tiles inom viewport
- ✅ Screen-space culling (hoppar över tiles utanför skärmen)

#### ❌ ObjectRenderer - INGEN Frustum Culling
```java
// ObjectRenderer.java
for (RenderableObject obj : objects) {
    renderSingle(obj, viewport, g, animatedFrame);  // Renderar ALLA objekt!
}
```

**Problem**: 
- ❌ Renderar ALLA objekt, även de utanför skärmen
- ❌ Ingen screen-space culling för objekt

#### ⚠️ WallRenderer - Delvis Culling
- Har någon form av culling, men inte fullständig

### Prestanda-problem

#### 1. **Full Scene Rendering Varje Frame**

**Nuvarande beteende**:
```java
// IsometricRenderer.render()
// 1. Render ALLA floors för ALLA visible rooms
for (var visibleRoom : visibleRooms) {
    floorRenderer.render(...);  // Renderar hela golvet
}

// 2. Render ALLA objects för ALLA visible rooms
for (var visibleRoom : visibleRooms) {
    for (WorldObject obj : roomObjects) {
        renderables.add(...);  // Lägger till ALLA objekt
    }
}

// 3. Render ALLA walls för ALLA visible rooms
for (var visibleRoom : visibleRooms) {
    wallRenderer.render(...);  // Renderar alla väggar
}
```

**Problem**: 
- ❌ Om spelaren flyttar sig 1 pixel, renderas HELA scenen om
- ❌ Alla tiles, objekt, väggar renderas varje frame
- ❌ Ingen dirty rectangle tracking
- ❌ Ingen partial update

**Vad som BORDE hända**:
- ✅ Om bara spelaren flyttar sig → renderar endast spelaren (på ny position)
- ✅ Om objekt flyttar sig → renderar endast det objektet
- ✅ Om inget ändras → ingen rendering (eller minimal)

#### 2. **Ingen Dirty Rectangle System**

**Problem**: 
- ❌ Ingen tracking av vad som ändrats
- ❌ Ingen partial screen update
- ❌ Alltid full screen clear + render

**Best Practice 2025**: 
- ✅ Dirty rectangle system för partial updates
- ✅ Track vad som ändrats (player moved, object moved, etc.)
- ✅ Render endast ändrade områden

#### 3. **Ingen Sprite Batching**

**Problem**:
- ❌ Varje sprite renderas individuellt (`g.drawImage()`)
- ❌ Ingen sprite batching för bättre prestanda

**Best Practice 2025**:
- ✅ Batch sprites i samma texture atlas
- ✅ Använd sprite batching för bättre GPU-utnyttjande

#### 4. **Ingen Object Pooling**

**Problem**:
- ❌ Skapar nya `Renderable` objekt varje frame
- ❌ Skapar nya `Point` objekt varje frame
- ❌ Garbage collection overhead

**Best Practice 2025**:
- ✅ Object pooling för temporära objekt
- ✅ Reuse `Point`, `Renderable`, etc.

## Best Practices för Java 2D Rendering 2025

### 1. **BufferStrategy (✅ Vi gör detta)**
```java
canvas.createBufferStrategy(3);  // Triple buffering
Graphics2D g = bufferStrategy.getDrawGraphics();
// ... render ...
g.dispose();
bufferStrategy.show();
```

### 2. **Frustum Culling (⚠️ Delvis)**
```java
// ✅ Vi gör detta för floors
ViewBounds visible = viewport.getVisibleBounds();
// Render endast inom visible bounds

// ❌ Vi gör INTE detta för objects
// Borde: Check if object is within visible bounds before rendering
```

### 3. **Dirty Rectangle System (❌ Saknas)**
```java
// Borde implementera:
class DirtyRectangle {
    int minX, minY, maxX, maxY;
    void add(int x, int y, int width, int height);
    void clear();
}

// I rendering:
if (dirtyRect.isEmpty()) {
    return;  // Inget att rendera
}
// Render endast dirty areas
```

### 4. **Partial Updates (❌ Saknas)**
```java
// Borde:
if (playerMoved) {
    // Erase old player position
    renderBackground(oldPlayerX, oldPlayerY, playerWidth, playerHeight);
    // Render new player position
    renderPlayer(newPlayerX, newPlayerY);
}
```

### 5. **Sprite Batching (❌ Saknas)**
```java
// Borde: Batch sprites i texture atlas
// Använd Graphics2D för att rita flera sprites i en batch
```

### 6. **Object Pooling (❌ Saknas)**
```java
// Borde: Pool temporära objekt
class PointPool {
    private Queue<Point> pool = new ArrayDeque<>();
    Point acquire() { return pool.poll() ?? new Point(); }
    void release(Point p) { pool.offer(p); }
}
```

## Förslag på Förbättringar

### Prioritet 1: Frustum Culling för Objekt

**Problem**: Renderar ALLA objekt, även de utanför skärmen

**Lösning**:
```java
// ObjectRenderer.java
private void renderSingle(RenderableObject obj, Viewport viewport, Graphics2D g, BufferedImage animatedFrame) {
    // Frustum culling: Check if object is visible
    Point screenPos = viewport.worldToScreen(obj.getX(), obj.getY(), obj.getZ());
    
    // Get object dimensions
    int width = (int)(sprite.getWidth() * viewport.getZoom());
    int height = (int)(sprite.getHeight() * viewport.getZoom());
    
    // Screen-space culling: Skip if outside screen (with margin)
    int margin = 100;  // Render margin
    if (screenPos.x + width < -margin || 
        screenPos.x - width > viewport.getScreenWidth() + margin ||
        screenPos.y + height < -margin || 
        screenPos.y - height > viewport.getScreenHeight() + margin) {
        return;  // Object is outside viewport, skip rendering
    }
    
    // Render object
    g.drawImage(sprite, ...);
}
```

### Prioritet 2: Dirty Rectangle System

**Problem**: Renderar hela scenen varje frame

**Lösning**:
```java
class DirtyRectangleSystem {
    private Rectangle dirtyRect = new Rectangle();
    
    void markDirty(int x, int y, int width, int height) {
        if (dirtyRect.isEmpty()) {
            dirtyRect.setBounds(x, y, width, height);
        } else {
            dirtyRect.add(new Rectangle(x, y, width, height));
        }
    }
    
    void clear() {
        dirtyRect.setBounds(0, 0, 0, 0);
    }
    
    boolean isEmpty() {
        return dirtyRect.isEmpty();
    }
    
    Rectangle getDirtyRect() {
        return dirtyRect;
    }
}

// I rendering:
if (playerMoved) {
    dirtyRect.markDirty(oldPlayerX, oldPlayerY, playerWidth, playerHeight);
    dirtyRect.markDirty(newPlayerX, newPlayerY, playerWidth, playerHeight);
}

// Render endast dirty areas
if (!dirtyRect.isEmpty()) {
    Rectangle rect = dirtyRect.getDirtyRect();
    // Render background för dirty area
    renderBackground(rect);
    // Render objects i dirty area
    renderObjectsInRect(rect);
    // Render player om i dirty area
    if (rect.contains(playerX, playerY)) {
        renderPlayer();
    }
}
```

### Prioritet 3: Object Pooling

**Problem**: Skapar nya objekt varje frame

**Lösning**:
```java
class RenderablePool {
    private Queue<Renderable> pool = new ArrayDeque<>();
    
    Renderable acquire(WorldObject obj) {
        Renderable r = pool.poll();
        if (r == null) {
            r = new Renderable(obj);
        } else {
            r.setObject(obj);
        }
        return r;
    }
    
    Renderable acquire(Player player) {
        Renderable r = pool.poll();
        if (r == null) {
            r = new Renderable(player);
        } else {
            r.setPlayer(player);
        }
        return r;
    }
    
    void release(Renderable r) {
        r.clear();
        pool.offer(r);
    }
}
```

### Prioritet 4: Sprite Batching (Framtida)

**Problem**: Varje sprite renderas individuellt

**Lösning**: 
- Skapa texture atlas för alla sprites
- Batch render sprites i samma draw call
- Använd Graphics2D för optimal rendering

## Sammanfattning

### ✅ Vad vi gör RÄTT
1. **Triple Buffering** - ✅ Best practice
2. **BufferStrategy** - ✅ Rätt approach
3. **Frustum Culling för Floors** - ✅ Implementerat
4. **Screen-space Culling för Floors** - ✅ Implementerat

### ⚠️ Vad som kan förbättras
1. **Frustum Culling för Objekt** - ⚠️ Delvis (saknas)
2. **Dirty Rectangle System** - ❌ Saknas helt
3. **Partial Updates** - ❌ Saknas helt
4. **Object Pooling** - ❌ Saknas helt

### ❌ Vad som är problem
1. **Full Scene Rendering** - Renderar allt varje frame
2. **Ingen Tracking** - Vet inte vad som ändrats
3. **Ingen Optimization** - Ingen smart rendering

## Rekommendationer

### Kort sikt (Hög prioritet)
1. ✅ **Lägg till frustum culling för objekt** (enkel fix, stor prestanda-vinst)
2. ✅ **Lägg till screen-space culling för objekt** (enkel fix)

### Medellång sikt (Medel prioritet)
3. ✅ **Implementera dirty rectangle system** (mer komplex, men stor prestanda-vinst)
4. ✅ **Implementera object pooling** (enkel fix, minskar GC overhead)

### Lång sikt (Låg prioritet)
5. ✅ **Sprite batching** (kräver refactoring)
6. ✅ **Partial updates** (kräver dirty rectangle system först)

## Svar på Användarens Frågor

### "Om jag 'går' med 'spelaren' i 'primary room', visst är det endast spelaren som flyttar sig då?"

**Svar**: ❌ **NEJ, tyvärr inte**

**Nuvarande beteende**:
- Om spelaren flyttar sig 1 pixel → **HELA scenen renderas om**
- Alla floors, objekt, väggar renderas varje frame
- Ingen smart tracking av vad som ändrats

**Vad som BORDE hända**:
- Om bara spelaren flyttar sig → renderar endast spelaren (på ny position)
- Erase gamla spelaren position
- Render nya spelaren position
- Resten av scenen är oförändrad

### "Hur sker rendering då?"

**Nuvarande rendering-sekvens**:
1. `FairlightGame.render()` anropas varje frame
2. `display.getGraphics()` hämtar Graphics2D från buffer
3. `g.fillRect(0, 0, width, height)` - **Clear hela skärmen**
4. `renderer.render()` - **Renderar HELA scenen**:
   - Alla floors för alla visible rooms
   - Alla objekt för alla visible rooms
   - Alla väggar för alla visible rooms
5. `g.dispose()` - Frigör Graphics2D
6. `display.showBuffer()` - Visa buffer

**Problem**: 
- Steg 3: Clear hela skärmen (onödigt om inget ändrats)
- Steg 4: Renderar allt (onödigt om bara spelaren flyttat sig)

### "Det ska vara hög prestanda och smart utritning/omritning, har vi maskning?"

**Svar**: ⚠️ **Delvis**

**Vad vi HAR**:
- ✅ Frustum culling för floors (renderar endast tiles inom viewport)
- ✅ Screen-space culling för floors (hoppar över tiles utanför skärmen)
- ✅ Triple buffering (eliminerar flickering)

**Vad vi SAKNAR**:
- ❌ Frustum culling för objekt (renderar ALLA objekt)
- ❌ Dirty rectangle system (renderar allt varje frame)
- ❌ Partial updates (ingen smart omritning)
- ❌ Object pooling (GC overhead)

### "Vad är det som prioriteras nu 2025 i form av rendering via java?"

**Best Practices 2025 för Java 2D**:

1. **BufferStrategy** (✅ Vi gör detta)
   - Triple buffering
   - `canvas.setIgnoreRepaint(true)`

2. **Frustum Culling** (⚠️ Delvis)
   - ✅ För floors
   - ❌ För objekt

3. **Dirty Rectangle System** (❌ Saknas)
   - Track vad som ändrats
   - Render endast ändrade områden

4. **Object Pooling** (❌ Saknas)
   - Reuse temporära objekt
   - Minska GC overhead

5. **Sprite Batching** (❌ Saknas)
   - Batch sprites i texture atlas
   - Färre draw calls

### "Hur är best-practice? Gör vi så?"

**Svar**: ⚠️ **Delvis**

**Vi följer best practice för**:
- ✅ Triple buffering
- ✅ BufferStrategy
- ✅ Frustum culling för floors

**Vi följer INTE best practice för**:
- ❌ Dirty rectangle system
- ❌ Partial updates
- ❌ Object pooling
- ❌ Frustum culling för objekt

**Rekommendation**: Implementera frustum culling för objekt först (enkel fix, stor prestanda-vinst).

