# Sprite Registry Guide - Floor Tiles och 3D Objects

## 📋 Översikt

Detta dokument beskriver hur sprite sheets för **golvtexturer** och **3D-objekt** är organiserade och hur man använder dem i koden.

---

## 🎨 Floor Tiles (Golvtexturer)

### Sprite Sheet
- **Fil**: `tiles_floor.png`
- **Storlek**: 320x80 pixels
- **Grid**: 8 kolumner × 4 rader
- **Tile-storlek**: 40x20 pixels per tile
- **Totalt**: 32 olika golvtexturer

### Tillgängliga Texturer

#### Row 0: Gräs och Sten
- **0**: `GREEN_GRASS` - Grönt gräs
- **1**: `DARK_GRASS` - Mörkt gräs
- **2**: `BROWN_GRASS` - Brunt gräs
- **3**: `LIGHT_GRASS` - Ljust gräs
- **4**: `STONE` - Sten
- **5**: `COBBLESTONE` - Kullersten
- **6**: `GRAVEL` - Grus
- **7**: `DIRT` - Jord

#### Row 1: Trä och Special
- **8**: `PLANK_WOOD` - Träplankor
- **9**: `DARK_WOOD` - Mörkt trä
- **10**: `MOSS` - Mossa
- **11**: `SAND` - Sand
- **12**: `WATER` - Vatten
- **13**: `LAVA` - Lava
- **14**: `ICE` - Is
- **15**: `SNOW` - Snö

#### Row 2: Tegel och Mattor
- **16**: `BRICK_RED` - Rött tegel
- **17**: `BRICK_GRAY` - Grått tegel
- **18**: `MARBLE` - Marmor
- **19**: `TILES` - Kakel
- **20**: `CARPET_RED` - Röd matta
- **21**: `CARPET_BLUE` - Blå matta
- **22**: `CARPET_GREEN` - Grön matta
- **23**: `CARPET_GOLD` - Guld matta

#### Row 3: Metall och Övrigt
- **24**: `METAL` - Metall
- **25**: `RUSTY_METAL` - Rostigt metall
- **26**: `GRID` - Grid/rutnät
- **27**: `VOID` - Tomhet/svart
- **28**: `MUD` - Lera
- **29**: `CLAY` - Ler
- **30**: `ROCK` - Berg
- **31**: `CRYSTAL` - Kristall

### Användning i Kod

```java
import org.entos.fairlight.graphics.FloorTextureRegistry;

// Hämta sprite index för en texture
int index = FloorTextureRegistry.getTextureIndex("GREEN_GRASS");
// index = 0

// Använd i JSON
{
  "floorTexture": "GREEN_GRASS"  // eller "stone", "wood", etc.
}

// I kod
String textureName = "stone";
int spriteIndex = FloorTextureRegistry.getTextureIndex(textureName);
```

### Aliases (Kortnamn)
- `"grass"` → `GREEN_GRASS` (index 0)
- `"stone"` → `STONE` (index 4)
- `"wood"` → `PLANK_WOOD` (index 8)
- `"default"` → `STONE` (index 4)

---

## 🎮 3D Objects (3D-objekt)

### Sprite Sheet
- **Fil**: `tiles_objects.png`
- **Storlek**: 512x768 pixels
- **Grid**: 8 kolumner × 12 rader
- **Sprite-storlek**: 64x64 pixels per sprite
- **Totalt**: 96 olika objekt

### Tillgängliga Objekt

#### Row 0: Ljuskällor (0-7)
- **0**: `TORCH` - Fackla
- **1**: `CANDLE` - Ljus
- **2**: `LANTERN` - Lykta
- **3**: `BRAZIER` - Eldstad
- **4**: `FIRE_PIT` - Eldgrop
- **5**: `GLOWING_ORB` - Glödande klot
- **6**: `CRYSTAL_LIGHT` - Kristallljus
- **7**: `MAGIC_LAMP` - Magisk lampa

#### Row 1: Stenar och Kristaller (8-15)
- **8**: `SMALL_ROCK` - Liten sten
- **9**: `MEDIUM_ROCK` - Medelsten
- **10**: `LARGE_BOULDER` - Stor stenbumling
- **11**: `STONE_PILE` - Stenhop
- **12**: `GRAVEL_PILE` - Grushög
- **13**: `CRYSTAL_SHARD` - Kristallskärva
- **14**: `GEM_STONE` - Ädelsten
- **15**: `PRECIOUS_STONE` - Dyrbar sten

#### Row 2: Natur (16-23)
- **16**: `TREE_SMALL` - Litet träd
- **17**: `TREE_LARGE` - Stort träd
- **18**: `BUSH` - Buske
- **19**: `FERN` - Ormbunke
- **20**: `FLOWERS` - Blommor
- **21**: `MUSHROOM` - Svamp
- **22**: `LOG` - Stock
- **23**: `STUMP` - Stubbe

#### Row 3: Containers (24-31)
- **24**: `BARREL` - Tunna
- **25**: `CRATE` - Låda
- **26**: `CHEST_WOOD` - Träkista
- **27**: `CHEST_METAL` - Metalkista
- **28**: `SACK` - Säck
- **29**: `BAG` - Väska
- **30**: `BASKET` - Korg
- **31**: `POT` - Kruka

#### Row 4: Möbler (32-39)
- **32**: `TABLE_SMALL` - Litet bord
- **33**: `TABLE_LARGE` - Stort bord
- **34**: `CHAIR` - Stol
- **35**: `STOOL` - Pall
- **36**: `BED` - Säng
- **37**: `BENCH` - Bänk
- **38**: `CABINET` - Skåp
- **39**: `WARDROBE` - Garderob

#### Row 5: Köksföremål (40-47)
- **40**: `PITCHER` - Kanna
- **41**: `JUG` - Kruka
- **42**: `BOWL` - Skål
- **43**: `PLATE` - Tallrik
- **44**: `CUP` - Kopp
- **45**: `MUG` - Mugg
- **46**: `BREAD_LOAF` - Brödlimpa
- **47**: `APPLE` - Äpple

#### Row 6: Verktyg och Vapen (48-55)
- **48**: `KEY` - Nyckel
- **49**: `LOCKPICK` - Dyrk
- **50**: `KNIFE` - Kniv
- **51**: `SWORD` - Svärd
- **52**: `SHIELD` - Sköld
- **53**: `HELMET` - Hjälm
- **54**: `AXE` - Yxa
- **55**: `HAMMER` - Hammare

#### Row 7: Dekorativa Föremål (56-63)
- **56**: `FLAG` - Flagga
- **57**: `BANNER` - Vimpel
- **58**: `TAPESTRY` - Tyg
- **59**: `PAINTING` - Tavla
- **60**: `SCROLL` - Pergamentrulle
- **61**: `BOOK` - Bok
- **62**: `CANDELABRA` - Ljusstake
- **63**: `VASE` - Vas

#### Row 8: Specialföremål (64-71)
- **64**: `DIAMOND` - Diamant
- **65**: `CROSS` - Kors
- **66**: `AMULET` - Amulett
- **67**: `RING` - Ring
- **68**: `COIN` - Mynt
- **69**: `TREASURE_CHEST` - Skattkista
- **70**: `SKULL` - Skalle
- **71**: `BONE` - Ben

#### Row 9: Strukturer (72-79)
- **72**: `WELL` - Brunn
- **73**: `FOUNTAIN` - Fontän
- **74**: `STATUE` - Staty
- **75**: `PILLAR` - Pelare
- **76**: `ARCH` - Båge
- **77**: `GATE` - Port
- **78**: `DOOR_WOOD` - Trädörr
- **79**: `DOOR_METAL` - Metaldörr

#### Row 10: Väggmonterade (80-87)
- **80**: `SHELF_WALL` - Hylla (vägg)
- **81**: `TORCH_WALL` - Fackla (vägg)
- **82**: `SIGN` - Skylt
- **83**: `SHIELD_WALL` - Sköld (vägg)
- **84**: `SWORD_WALL` - Svärd (vägg)
- **85**: `TROPHY` - Trofé
- **86**: `MIRROR` - Spegel
- **87**: `CLOCK` - Klocka

#### Row 11: Diverse (88-95)
- **88**: `LADDER` - Stege
- **89**: `ROPE` - Rep
- **90**: `CHAIN` - Kedja
- **91**: `ANVIL` - Städ
- **92**: `FORGE` - Smedja
- **93**: `BELL` - Klocka
- **94**: `GONG` - Gonggong
- **95**: `DRUM` - Trumma

### Användning i Kod

```java
import org.entos.fairlight.graphics.ObjectSpriteRegistry;

// Hämta sprite index för ett objekt
int index = ObjectSpriteRegistry.getObjectIndex("TORCH");
// index = 0

// Använd i JSON
{
  "type": "TORCH",  // eller "barrel", "chest", etc.
  "sprite": "/sprites/tiles_objects.png"
}

// I kod
String objectType = "barrel";
int spriteIndex = ObjectSpriteRegistry.getObjectIndex(objectType);
```

### Aliases (Kortnamn)
- `"torch"` → `TORCH` (index 0)
- `"barrel"` → `BARREL` (index 24)
- `"chest"` → `CHEST_WOOD` (index 26)
- `"table"` → `TABLE_SMALL` (index 32)
- `"chair"` → `CHAIR` (index 34)
- `"well"` → `WELL` (index 72)
- `"key"` → `KEY` (index 48)
- `"sword"` → `SWORD` (index 51)
- `"shield"` → `SHIELD` (index 52)
- `"diamond"` → `DIAMOND` (index 64)

---

## 📐 Sprite Index Beräkning

### Floor Tiles
```
spriteIndex = (row * 8) + column
```

**Exempel**:
- `GREEN_GRASS` (row 0, col 0): (0 * 8) + 0 = **0**
- `STONE` (row 0, col 4): (0 * 8) + 4 = **4**
- `PLANK_WOOD` (row 1, col 0): (1 * 8) + 0 = **8**

### 3D Objects
```
spriteIndex = (row * 8) + column
```

**Exempel**:
- `TORCH` (row 0, col 0): (0 * 8) + 0 = **0**
- `BARREL` (row 3, col 0): (3 * 8) + 0 = **24**
- `WELL` (row 9, col 0): (9 * 8) + 0 = **72**

---

## 🎨 Template-filer

### Floor Tiles Template
- **Fil**: `tiles_floor_template.png`
- **Skapas med**: `FloorTileTemplateGenerator.java`
- **Innehåll**: Rutnät med text-labels för alla 32 golvtexturer

### 3D Objects Template
- **Fil**: `tiles_objects_template.png`
- **Skapas med**: `ObjectSpriteTemplateGenerator.java`
- **Innehåll**: Rutnät med text-labels för alla 96 objekt

---

## 🔧 Generera Templates

### Floor Tiles Template
```bash
cd fairlight-v2
mvn compile
java -cp target/classes org.entos.fairlight.tools.FloorTileTemplateGenerator
```

### 3D Objects Template
```bash
cd fairlight-v2
mvn compile
java -cp target/classes org.entos.fairlight.tools.ObjectSpriteTemplateGenerator
```

---

## 📝 JSON Exempel

### Floor Texture i Room
```json
{
  "id": "courtyard",
  "floorTexture": "GREEN_GRASS",
  "bounds": { ... }
}
```

### Object i Room
```json
{
  "id": "torch1",
  "type": "TORCH",
  "position": {"x": 5, "y": 5, "z": 0},
  "sprite": "/sprites/tiles_objects.png"
}
```

---

## ✅ Checklista

### För Floor Tiles:
- [ ] Template genererad (`tiles_floor_template.png`)
- [ ] Alla 32 texturer ritade
- [ ] Sparat som `tiles_floor.png`
- [ ] Testat i spelet

### För 3D Objects:
- [ ] Template genererad (`tiles_objects_template.png`)
- [ ] Alla 96 objekt ritade
- [ ] Sparat som `tiles_objects.png`
- [ ] Testat i spelet

---

## 🎯 Tips

1. **Använd templates**: Öppna template-filerna och rita direkt i dem
2. **Följ index**: Varje ruta har ett index-nummer - använd det som referens
3. **Konsistens**: Håll samma stil genom alla sprites
4. **Testa ofta**: Verifiera att sprites fungerar i spelet

---

**Obs**: Registry-klasserna (`FloorTextureRegistry` och `ObjectSpriteRegistry`) hanterar mappningen mellan namn och sprite-index automatiskt!

