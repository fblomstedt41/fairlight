# Resource-filer Analys - Komplett Översikt

## 📊 Översikt

Denna analys visar vilka resource-filer som finns, vilka som används, och vad som saknas eller behöver fixas.

---

## 🎨 Sprite-filer Status

### ✅ Använda Sprite-filer (Legacy System - Aktuellt)

| Fil | Används i | Mappning |
|-----|-----------|----------|
| `tiles_01.png` | `TileSet.floor_grass` | ✅ Används via TextureManager |
| `tiles_02.png` | `TileSet.floor_wood` | ✅ Används via TextureManager |
| `tiles_wall01.png` | `TileSet.wall_brick` | ✅ Används via TextureManager |
| `tiles_wall02.png` | `TileSet.wall_rock` | ✅ Används via TextureManager |
| `tiles_shelf01.png` | `TileSet.shelf` | ✅ Används i JSON + SpriteLoader |
| `tiles_table01.png` | `TileSet.table` | ✅ Används i JSON + SpriteLoader |
| `tiles_player.png` | `TileSet.player` + `player_complete_3frames.json` | ✅ Används |

### ⚠️ Nya Sprite-filer (Nytt System - SKAPADE MEN INTE INTEGRERADE)

| Fil | Registry | Status | Problem |
|-----|----------|--------|---------|
| `tiles_floor.png` | `FloorTextureRegistry` | ⚠️ Skapad | INTE använd i kod |
| `tiles_objects.png` | `ObjectSpriteRegistry` | ⚠️ Skapad | INTE använd i kod |

### 📝 Template-filer

| Fil | Syfte | Status |
|-----|-------|--------|
| `tiles_player_template.png` | Template för player | ✅ OK |
| `tiles_floor_template.png` | Template för floor | ✅ OK |
| `tiles_objects_template.png` | Template för objects | ✅ OK |

### ❌ Oanvända/Överflödiga Filer

| Fil | Status | Rekommendation |
|-----|--------|----------------|
| `tiles_player_complete.png` | ❌ Oanvänd | Ta bort eller dokumentera |

---

## 📝 JSON-filer Status

### Player Definitions

| Fil | Används i | Status |
|-----|-----------|--------|
| `player.json` | ❌ Inte använd | ⚠️ Gammal, kan tas bort |
| `player_complete.json` | ❌ Inte använd | ⚠️ Oanvänd, kan tas bort |
| `player_complete_3frames.json` | `FairlightGame.java:320` | ✅ Används |

### Level Definitions

| Fil | Används i | Status |
|-----|-----------|--------|
| `castle.json` | `FairlightGame.java:312` | ✅ Används (hardcoded) |
| `castle_complete.json` | ❌ Inte använd | ⚠️ Komplett exempel, används inte |

---

## 🔍 Identifierade Problem

### Problem 1: Nya Sprite Sheets Används Inte ⚠️ KRITISKT

**Situation**:
- ✅ `tiles_floor.png` är skapad (32 texturer)
- ✅ `tiles_objects.png` är skapad (96 objekt)
- ✅ `FloorTextureRegistry` är skapad
- ✅ `ObjectSpriteRegistry` är skapad
- ❌ Men koden använder fortfarande gamla `TileSet` systemet

**Var det används fel**:
- `FloorRenderer.java:23` → `TextureManager.getFloorTexture()` → använder gamla `TileSet`
- `SpriteLoader.java` → använder gamla `TileSet.shelf`, `TileSet.table`
- `TextureManager.java` → mappar "stone" till `floor_wood` (fel!)

**Lösning behövs**:
1. Uppdatera `TextureManager` att använda `FloorTextureRegistry`
2. Uppdatera `SpriteLoader` att använda `ObjectSpriteRegistry`
3. Uppdatera `FloorRenderer` att använda nya sprite sheet

---

### Problem 2: JSON-filer Använder Gamla Sprite Paths ⚠️ VIKTIGT

**Situation**:
- Alla objekt i `castle.json` och `castle_complete.json` använder:
  - `"sprite": "/sprites/tiles_shelf01.png"` (för barrels)
  - `"sprite": "/sprites/tiles_table01.png"` (för chests, wells, etc.)

**Problem**:
- Borde använda `"type": "BARREL"` och låta `ObjectSpriteRegistry` hitta rätt sprite
- Nuvarande system kräver manuell sprite path för varje objekt

**Exempel från castle.json**:
```json
{
  "type": "barrel",
  "sprite": "/sprites/tiles_shelf01.png"  // ❌ Borde vara: "type": "BARREL"
}
```

**Borde vara**:
```json
{
  "type": "BARREL",  // ✅ ObjectSpriteRegistry hittar sprite automatiskt
  "sprite": "/sprites/tiles_objects.png"  // Optional, default
}
```

---

### Problem 3: Floor Texture Mappning Fel ⚠️ BUGG

**Situation**:
- `TextureManager.java:17` mappar `"stone"` → `TileSet.floor_wood` (fel!)
- Borde mappa till `TileSet.floor_grass` eller ny `tiles_floor.png`

**Kod**:
```java
floorTextures.put("stone", TileSet.floor_wood); // ❌ FEL!
```

---

### Problem 4: Oanvända Filer ⚠️ RENSA

**Filer som kan tas bort**:
- `player.json` - gammal, används inte
- `player_complete.json` - oanvänd
- `tiles_player_complete.png` - oanvänd

---

## ✅ Lösningar

### Lösning 1: Integrera Nya Sprite Sheets

**Prioritet: HÖG**

1. Uppdatera `TextureManager` att använda `FloorTextureRegistry`
2. Uppdatera `SpriteLoader` att använda `ObjectSpriteRegistry`
3. Uppdatera `FloorRenderer` att ladda från `tiles_floor.png`

### Lösning 2: Uppdatera JSON-filer

**Prioritet: MEDIUM**

1. Uppdatera `castle.json` att använda `type` istället för `sprite` paths
2. Uppdatera `castle_complete.json` att använda `type` istället för `sprite` paths
3. Lägg till fallback för gamla format

### Lösning 3: Fixa Texture Mappning

**Prioritet: HÖG**

1. Fixa `TextureManager` att mappa "stone" korrekt
2. Eller bättre: Använd `FloorTextureRegistry` direkt

### Lösning 4: Rensa Oanvända Filer

**Prioritet: LÅG**

1. Ta bort `player.json`
2. Ta bort `player_complete.json`
3. Ta bort `tiles_player_complete.png` (eller dokumentera varför den finns)

---

## 📋 Detaljerad Mappning

### Nuvarande Mappning (Legacy)

#### Floor Textures
```
"grass" → TileSet.floor_grass → tiles_01.png
"wood" → TileSet.floor_wood → tiles_02.png
"stone" → TileSet.floor_wood → tiles_02.png ❌ FEL!
```

#### Wall Textures
```
"brick" → TileSet.wall_brick → tiles_wall01.png
"rock" → TileSet.wall_rock → tiles_wall02.png
"stone" → TileSet.wall_brick → tiles_wall01.png
```

#### Objects
```
"sprite": "/sprites/tiles_shelf01.png" → TileSet.shelf
"sprite": "/sprites/tiles_table01.png" → TileSet.table
```

### Önskad Mappning (Nytt System)

#### Floor Textures
```
"GREEN_GRASS" → FloorTextureRegistry → tiles_floor.png (index 0)
"STONE" → FloorTextureRegistry → tiles_floor.png (index 4)
"PLANK_WOOD" → FloorTextureRegistry → tiles_floor.png (index 8)
```

#### Objects
```
"type": "BARREL" → ObjectSpriteRegistry → tiles_objects.png (index 24)
"type": "TORCH" → ObjectSpriteRegistry → tiles_objects.png (index 0)
"type": "WELL" → ObjectSpriteRegistry → tiles_objects.png (index 72)
```

---

## 🎯 Rekommendationer

### Omedelbart (Kritiskt)
1. ✅ Integrera `FloorTextureRegistry` i `TextureManager`
2. ✅ Integrera `ObjectSpriteRegistry` i `SpriteLoader`
3. ✅ Fixa "stone" mappning

### Kort sikt (Viktigt)
4. ✅ Uppdatera JSON-filer att använda `type` istället för `sprite` paths
5. ✅ Lägg till fallback för gamla format

### Lång sikt (Rensning)
6. ⚠️ Ta bort oanvända filer
7. ⚠️ Dokumentera varför legacy-filer finns kvar

---

## 📊 Sammanfattning

### Använda Filer
- ✅ 7 legacy sprite-filer (tiles_01, tiles_02, tiles_wall*, tiles_shelf*, tiles_table*, tiles_player)
- ✅ 1 player JSON (player_complete_3frames.json)
- ✅ 1 level JSON (castle.json)

### Skapade Men Oanvända
- ⚠️ 2 nya sprite-filer (tiles_floor.png, tiles_objects.png)
- ⚠️ 1 level JSON (castle_complete.json)

### Oanvända Filer
- ❌ 2 player JSON (player.json, player_complete.json)
- ❌ 1 sprite (tiles_player_complete.png)

### Templates
- ✅ 3 template-filer (alla används för att rita sprites)

---

**Status**: Systemet är **delvis komplett** men behöver **integration** av nya sprite sheets och **uppdatering** av JSON-filer.
