# Wall Rendering Strategy - Implementation

## Översikt

Implementerat smart wall rendering baserat på vägg-riktning för att förbättra spelbarhet och visuell presentation.

---

## Syd och Öst Väggar (Edge-Only Rendering)

### Problem
Full rendering av syd/öst väggar skymmer objekt och spelaren när de är nära kanterna.

### Lösning
- **Solid vägg**: Endast ett **streck vid ytterkanten** (edge outline)
- **Öppning/Portal**: Renderas som **3D-objekt** (portal frame) så man ser att man kan gå igenom
- **Ingen full vägg-rendering** för syd/öst väggar i primärt rum

### Implementation

#### WallDirection.java
- Identifierar vägg-riktning relativt rum
- `isSouthWall()`, `isEastWall()`, `isWestWall()`, `isNorthWall()`
- `getWallDirection()` - Returnerar Direction enum

#### PortalRenderer.java
- Renderar portal frames som 3D-objekt
- Visuell indikation att man kan gå igenom
- Portal "glow" för att markera passability

#### WallRenderer.java
- `renderWallEdgeOnly()` - Edge-only rendering för syd/öst
- Integrerar `PortalRenderer` för öppningar

---

## Väst och Nord Väggar (Window Visibility)

### Problem
Öppningar/fönster i väst/nord väggar ska visa närliggande rum.

### Lösning
- **Solid vägg**: Full rendering (som vanligt)
- **Öppning/Fönster**: Renderar **glimt av närliggande rum** genom öppningen
- **Window frame**: 3D-objekt som ramar in öppningen

### Implementation

#### WindowRenderer.java
- `renderWindow()` - Renderar fönster med visibility
- `renderWindowFrame()` - Window frame som 3D-objekt
- `renderRoomGlimpse()` - Glimt av närliggande rum genom fönstret

#### WallRenderer.java
- `renderWallWithWindows()` - Full rendering med window support
- Integrerar `WindowRenderer` för öppningar
- Använder `RoomNeighborSystem` för att hitta närliggande rum

---

## Rendering Flow

```
WallRenderer.render()
  ├── Identify wall direction (WallDirection)
  │
  ├── South/East walls
  │   ├── renderWallEdgeOnly()
  │   │   ├── Draw edge outline
  │   │   └── PortalRenderer.renderPortal() for openings
  │
  ├── West/North walls
  │   ├── renderWallWithWindows()
  │   │   ├── renderWall() (full rendering)
  │   │   └── WindowRenderer.renderWindow() for openings
  │
  └── Other walls
      └── renderWall() (full rendering)
```

---

## Integration

### IsometricRenderer
- `setWorld()` - Sätter world för window visibility
- `wallRenderer.setWorld()` - För att hitta närliggande rum

### FairlightGame
- `renderer.setWorld(world)` - Sätter world när level laddas

---

## Visual Result

### Syd/Öst Väggar
```
Solid vägg:     Portal:
━━━━━━━━━━━     ━━━━┃━━━━
                    ┃
                    ┃ (glow)
```

### Väst/Nord Väggar
```
Solid vägg:     Window:
███████████     ████┃█████
                ┃  glimpse
                ┃  of room
                ┃
```

---

## Fördelar

1. **Bättre spelbarhet**: Spelaren och objekt skyms inte av syd/öst väggar
2. **Visuell feedback**: Portals visar tydligt att man kan gå igenom
3. **Atmosfär**: Windows ger djup och visar närliggande rum
4. **Klassisk känsla**: Liknar klassiska isometriska spel

---

## Nästa Steg

1. ✅ Edge-only rendering för syd/öst - **Implementerat**
2. ✅ Portal rendering - **Implementerat**
3. ✅ Window rendering - **Implementerat**
4. ⚠️ Förbättra window glimpse rendering (rendera faktiska floor tiles)
5. ⚠️ Portal sprites (ersätt placeholder med riktiga sprites)

---

## Status

- ✅ Alla core system implementerade
- ✅ Kompilerar utan fel
- ✅ Integrerat med IsometricRenderer
- ⚠️ Window glimpse kan förbättras (nuvarande: placeholder)
- ⚠️ Portal sprites behövs (nuvarande: geometrisk rendering)

