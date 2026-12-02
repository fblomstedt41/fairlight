# Sprite Sheets - Komplett Översikt

## 📋 Alla Sprite Sheets

Detta projekt använder **3 huvud-sprite sheets**:

1. **Player Sprites** - Spelarens animationer
2. **Floor Tiles** - Golvtexturer
3. **3D Objects** - Alla 3D-objekt i världen

---

## 🎮 1. Player Sprites

### Fil
- **Template**: `tiles_player_template.png`
- **Final**: `tiles_player.png`
- **Storlek**: 512x768 pixels
- **Grid**: 8×12 sprites
- **Sprite-storlek**: 64x64 pixels
- **Totalt**: 40 sprites

### Innehåll
- Idle (4 riktningar)
- Walk (3 frames × 4 riktningar)
- Run (3 frames × 4 riktningar)
- Jump (4 riktningar)
- Crouch (4 riktningar)
- Fall (4 riktningar)

### Dokumentation
- `PLAYER_SPRITE_SPECIFICATION.md`
- `PLAYER_SPRITE_VISUAL_GUIDE.md`
- `PLAYER_SPRITE_CREATION_GUIDE.md`

---

## 🎨 2. Floor Tiles (Golvtexturer)

### Fil
- **Template**: `tiles_floor_template.png`
- **Final**: `tiles_floor.png`
- **Storlek**: 320x80 pixels
- **Grid**: 8×4 tiles
- **Tile-storlek**: 40x20 pixels
- **Totalt**: 32 texturer

### Kategorier

#### Gräs-typer (0-3)
- `GREEN_GRASS` - Grönt gräs
- `DARK_GRASS` - Mörkt gräs
- `BROWN_GRASS` - Brunt gräs
- `LIGHT_GRASS` - Ljust gräs

#### Sten-typer (4-7)
- `STONE` - Sten
- `COBBLESTONE` - Kullersten
- `GRAVEL` - Grus
- `DIRT` - Jord

#### Trä och Special (8-15)
- `PLANK_WOOD` - Träplankor
- `DARK_WOOD` - Mörkt trä
- `MOSS` - Mossa
- `SAND` - Sand
- `WATER` - Vatten
- `LAVA` - Lava
- `ICE` - Is
- `SNOW` - Snö

#### Tegel och Mattor (16-23)
- `BRICK_RED` - Rött tegel
- `BRICK_GRAY` - Grått tegel
- `MARBLE` - Marmor
- `TILES` - Kakel
- `CARPET_RED` - Röd matta
- `CARPET_BLUE` - Blå matta
- `CARPET_GREEN` - Grön matta
- `CARPET_GOLD` - Guld matta

#### Metall och Övrigt (24-31)
- `METAL` - Metall
- `RUSTY_METAL` - Rostigt metall
- `GRID` - Grid/rutnät
- `VOID` - Tomhet
- `MUD` - Lera
- `CLAY` - Ler
- `ROCK` - Berg
- `CRYSTAL` - Kristall

### Användning
```java
import org.entos.fairlight.graphics.FloorTextureRegistry;

int index = FloorTextureRegistry.getTextureIndex("GREEN_GRASS");
```

### Dokumentation
- `SPRITE_REGISTRY_GUIDE.md` (Floor Tiles sektion)

---

## 🎮 3. 3D Objects

### Fil
- **Template**: `tiles_objects_template.png`
- **Final**: `tiles_objects.png`
- **Storlek**: 512x768 pixels
- **Grid**: 8×12 sprites
- **Sprite-storlek**: 64x64 pixels
- **Totalt**: 96 objekt

### Kategorier

#### Ljuskällor (0-7)
- `TORCH`, `CANDLE`, `LANTERN`, `BRAZIER`, `FIRE_PIT`, `GLOWING_ORB`, `CRYSTAL_LIGHT`, `MAGIC_LAMP`

#### Stenar och Kristaller (8-15)
- `SMALL_ROCK`, `MEDIUM_ROCK`, `LARGE_BOULDER`, `STONE_PILE`, `GRAVEL_PILE`, `CRYSTAL_SHARD`, `GEM_STONE`, `PRECIOUS_STONE`

#### Natur (16-23)
- `TREE_SMALL`, `TREE_LARGE`, `BUSH`, `FERN`, `FLOWERS`, `MUSHROOM`, `LOG`, `STUMP`

#### Containers (24-31)
- `BARREL`, `CRATE`, `CHEST_WOOD`, `CHEST_METAL`, `SACK`, `BAG`, `BASKET`, `POT`

#### Möbler (32-39)
- `TABLE_SMALL`, `TABLE_LARGE`, `CHAIR`, `STOOL`, `BED`, `BENCH`, `CABINET`, `WARDROBE`

#### Köksföremål (40-47)
- `PITCHER`, `JUG`, `BOWL`, `PLATE`, `CUP`, `MUG`, `BREAD_LOAF`, `APPLE`

#### Verktyg och Vapen (48-55)
- `KEY`, `LOCKPICK`, `KNIFE`, `SWORD`, `SHIELD`, `HELMET`, `AXE`, `HAMMER`

#### Dekorativa (56-63)
- `FLAG`, `BANNER`, `TAPESTRY`, `PAINTING`, `SCROLL`, `BOOK`, `CANDELABRA`, `VASE`

#### Specialföremål (64-71)
- `DIAMOND`, `CROSS`, `AMULET`, `RING`, `COIN`, `TREASURE_CHEST`, `SKULL`, `BONE`

#### Strukturer (72-79)
- `WELL`, `FOUNTAIN`, `STATUE`, `PILLAR`, `ARCH`, `GATE`, `DOOR_WOOD`, `DOOR_METAL`

#### Väggmonterade (80-87)
- `SHELF_WALL`, `TORCH_WALL`, `SIGN`, `SHIELD_WALL`, `SWORD_WALL`, `TROPHY`, `MIRROR`, `CLOCK`

#### Diverse (88-95)
- `LADDER`, `ROPE`, `CHAIN`, `ANVIL`, `FORGE`, `BELL`, `GONG`, `DRUM`

### Användning
```java
import org.entos.fairlight.graphics.ObjectSpriteRegistry;

int index = ObjectSpriteRegistry.getObjectIndex("TORCH");
```

### Dokumentation
- `SPRITE_REGISTRY_GUIDE.md` (3D Objects sektion)

---

## 🔧 Template Generatorer

### Player Template
```bash
java -cp target/classes org.entos.fairlight.tools.SpriteSheetTemplateGenerator
```

### Floor Tiles Template
```bash
java -cp target/classes org.entos.fairlight.tools.FloorTileTemplateGenerator
```

### 3D Objects Template
```bash
java -cp target/classes org.entos.fairlight.tools.ObjectSpriteTemplateGenerator
```

---

## 📐 Sprite Index System

### Hur det fungerar
1. **Registry-klasser** mappar namn till sprite-index
2. **Template-filer** visar var varje sprite ska placeras
3. **Koden** använder namn (t.ex. `"GREEN_GRASS"`) istället för index

### Fördelar
- ✅ Lätt att använda: `"GREEN_GRASS"` istället för `0`
- ✅ Tydlig dokumentation: Alla namn listade
- ✅ Flexibel: Lätt att ändra layout utan att ändra kod
- ✅ Type-safe: Felaktiga namn ger default-värden

---

## 📝 JSON Exempel

### Floor Texture
```json
{
  "id": "courtyard",
  "floorTexture": "GREEN_GRASS",
  "bounds": { ... }
}
```

### 3D Object
```json
{
  "id": "torch1",
  "type": "TORCH",
  "position": {"x": 5, "y": 5, "z": 0},
  "sprite": "/sprites/tiles_objects.png"
}
```

---

## ✅ Status

### Player Sprites
- ✅ Template skapad
- ✅ Registry system
- ✅ Dokumentation
- ⚠️ Sprites behöver ritas

### Floor Tiles
- ✅ Template skapad
- ✅ Registry system (`FloorTextureRegistry`)
- ✅ Dokumentation
- ✅ Placeholder-fil skapad
- ⚠️ Sprites behöver ritas

### 3D Objects
- ✅ Template skapad
- ✅ Registry system (`ObjectSpriteRegistry`)
- ✅ Dokumentation
- ✅ Placeholder-fil skapad
- ⚠️ Sprites behöver ritas

---

## 🎯 Nästa Steg

1. **Öppna templates** i pixel-art program
2. **Rita sprites** enligt text-guiden
3. **Spara** som final-filer (ersätt placeholders)
4. **Testa** i spelet

---

**Alla templates och registry-system är klara och redo att användas!** 🎨

