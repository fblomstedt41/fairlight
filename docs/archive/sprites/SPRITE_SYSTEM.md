# Sprite System Documentation

## Översikt

Systemet stödjer flexibla sprite-kartor för:
- **Spelare**: Animationer för olika rörelser och riktningar
- **Väggar**: Olika texture-typer (brick, rock, stone)
- **Golv**: Olika texture-typer (wood, grass, stone)
- **3D-objekt**: Objekt med varierande storlekar och höjder

## 1. Byta Sprite-karta

### Spelare
Ja! Du kan byta spelarens sprite-karta genom att ändra `spriteSheet` i `player.json`:

```json
{
  "spriteSheet": "/sprites/tiles_player.png",  // Ändra denna path
  "spriteWidth": 52,
  "spriteHeight": 113,
  "animations": { ... }
}
```

### Väggar
Ja! Varje vägg kan ha sin egen texture via `TextureManager`:

```json
{
  "walls": [{
    "texture": "brick",  // eller "rock", "stone"
    ...
  }]
}
```

### Golv
Ja! Varje rum kan ha sin egen floor texture:

```json
{
  "floorTexture": "wood",  // eller "grass", "stone"
  ...
}
```

## 2. Spelarens Sprite-karta - Specifikation

### Layout (2025 Modern Approach)

**Sprite Sheet Layout:**
- **Grid**: 8 sprites per rad
- **Sprite Size**: 64x64 pixels (eller 52x113 för nuvarande)
- **Total Layout**: 8x8 grid = 64 sprites totalt

### Animationer och Riktningar

#### Rader (Y-axel):
- **Row 0**: Idle (4 riktningar: N, S, E, W)
- **Row 1**: Walk North (4 frames)
- **Row 2**: Walk South (4 frames)
- **Row 3**: Walk East (4 frames)
- **Row 4**: Walk West (4 frames)
- **Row 5**: Run North (4 frames)
- **Row 6**: Run South (4 frames)
- **Row 7**: Run East (4 frames)
- **Row 8**: Run West (4 frames)
- **Row 9**: Jump (4 riktningar: N, S, E, W)
- **Row 10**: Crouch (4 riktningar: N, S, E, W)
- **Row 11**: Attack/Interact (4 riktningar: N, S, E, W)
- **Row 12**: Hurt/Damage (4 riktningar: N, S, E, W)
- **Row 13**: Death (4 frames)
- **Row 14**: Special actions (4 frames)
- **Row 15**: Reserved

### Sprite Index Calculation

```
spriteIndex = (row * 8) + column
```

**Exempel:**
- Walk North, frame 0: (1 * 8) + 0 = 8
- Walk North, frame 1: (1 * 8) + 1 = 9
- Run East, frame 2: (7 * 8) + 2 = 58

### Uppdaterad player.json

```json
{
  "name": "Hero",
  "spriteSheet": "/sprites/tiles_player.png",
  "spriteWidth": 64,
  "spriteHeight": 64,
  "animations": {
    "idle_north": {
      "startFrame": 0,
      "frameCount": 1,
      "frameDuration": 200,
      "looping": true
    },
    "idle_south": {
      "startFrame": 1,
      "frameCount": 1,
      "frameDuration": 200,
      "looping": true
    },
    "idle_east": {
      "startFrame": 2,
      "frameCount": 1,
      "frameDuration": 200,
      "looping": true
    },
    "idle_west": {
      "startFrame": 3,
      "frameCount": 1,
      "frameDuration": 200,
      "looping": true
    },
    "walk_north": {
      "startFrame": 8,
      "frameCount": 4,
      "frameDuration": 150,
      "looping": true
    },
    "walk_south": {
      "startFrame": 16,
      "frameCount": 4,
      "frameDuration": 150,
      "looping": true
    },
    "walk_east": {
      "startFrame": 24,
      "frameCount": 4,
      "frameDuration": 150,
      "looping": true
    },
    "walk_west": {
      "startFrame": 32,
      "frameCount": 4,
      "frameDuration": 150,
      "looping": true
    },
    "run_north": {
      "startFrame": 40,
      "frameCount": 4,
      "frameDuration": 100,
      "looping": true
    },
    "run_south": {
      "startFrame": 48,
      "frameCount": 4,
      "frameDuration": 100,
      "looping": true
    },
    "run_east": {
      "startFrame": 56,
      "frameCount": 4,
      "frameDuration": 100,
      "looping": true
    },
    "run_west": {
      "startFrame": 64,
      "frameCount": 4,
      "frameDuration": 100,
      "looping": true
    },
    "jump_north": {
      "startFrame": 72,
      "frameCount": 1,
      "frameDuration": 200,
      "looping": false
    },
    "jump_south": {
      "startFrame": 73,
      "frameCount": 1,
      "frameDuration": 200,
      "looping": false
    },
    "jump_east": {
      "startFrame": 74,
      "frameCount": 1,
      "frameDuration": 200,
      "looping": false
    },
    "jump_west": {
      "startFrame": 75,
      "frameCount": 1,
      "frameDuration": 200,
      "looping": false
    },
    "crouch_north": {
      "startFrame": 80,
      "frameCount": 1,
      "frameDuration": 100,
      "looping": true
    },
    "crouch_south": {
      "startFrame": 81,
      "frameCount": 1,
      "frameDuration": 100,
      "looping": true
    },
    "crouch_east": {
      "startFrame": 82,
      "frameCount": 1,
      "frameDuration": 100,
      "looping": true
    },
    "crouch_west": {
      "startFrame": 83,
      "frameCount": 1,
      "frameDuration": 100,
      "looping": true
    }
  }
}
```

## 3. 3D-objekt och Sprite-kartor

### Olika Tillvägagångssätt

#### A. Enkel Sprite (för små objekt)
```json
{
  "id": "barrel1",
  "type": "barrel",
  "sprite": "/sprites/barrel.png",
  "spriteWidth": 32,
  "spriteHeight": 32
}
```

#### B. Sprite Sheet (för objekt med animationer)
```json
{
  "id": "torch1",
  "type": "torch",
  "sprite": "/sprites/torch_sheet.png",
  "spriteWidth": 32,
  "spriteHeight": 32,
  "animationFrames": 4  // Fackla fladdrar
}
```

#### C. Multi-Sprite Composition (för höga objekt)

**För träd, stolpe, etc. som är högre än en enhet:**

**Alternativ 1: Stapla sprites**
```json
{
  "id": "tree1",
  "type": "tree",
  "position": {"x": 10, "y": 10, "z": 0},
  "height": 3,  // 3 enheter högt
  "sprite": "/sprites/tree.png",
  "spriteParts": [
    {"part": "base", "z": 0, "sprite": "/sprites/tree_base.png"},
    {"part": "middle", "z": 1, "sprite": "/sprites/tree_middle.png"},
    {"part": "top", "z": 2, "sprite": "/sprites/tree_top.png"}
  ]
}
```

**Alternativ 2: En hög sprite**
```json
{
  "id": "tree1",
  "type": "tree",
  "position": {"x": 10, "y": 10, "z": 0},
  "sprite": "/sprites/tree_tall.png",
  "spriteWidth": 64,
  "spriteHeight": 192,  // 3x högre än standard
  "height": 3
}
```

#### D. Multi-Tile Objects (för breda/långa objekt)

**För bord, säng, etc. som är bredare/längre:**

**Alternativ 1: Sprite Sheet med delar**
```json
{
  "id": "table1",
  "type": "table",
  "position": {"x": 5, "y": 5, "z": 0},
  "width": 2,   // 2 enheter bred
  "length": 3,  // 3 enheter lång
  "sprite": "/sprites/table_sheet.png",
  "spriteLayout": {
    "width": 2,
    "height": 3,
    "tileWidth": 64,
    "tileHeight": 64
  }
}
```

**Alternativ 2: En stor sprite**
```json
{
  "id": "bed1",
  "type": "bed",
  "position": {"x": 8, "y": 8, "z": 0},
  "sprite": "/sprites/bed_large.png",
  "spriteWidth": 128,  // 2x bredare
  "spriteHeight": 192, // 3x längre
  "width": 2,
  "length": 3
}
```

### Förslag: ObjectDefinition utökning

```json
{
  "id": "tree1",
  "type": "tree",
  "position": {"x": 10, "y": 10, "z": 0},
  
  // Sprite information
  "sprite": "/sprites/tree.png",
  "spriteWidth": 64,
  "spriteHeight": 192,  // Högre än standard
  
  // Dimensions (i world units)
  "width": 1,    // Bredd i world units
  "length": 1,   // Längd i world units
  "height": 3,   // Höjd i world units (för collision, rendering)
  
  // Multi-part rendering (optional)
  "spriteParts": [
    {
      "part": "base",
      "z": 0,
      "sprite": "/sprites/tree_base.png",
      "offsetX": 0,
      "offsetY": 0
    },
    {
      "part": "trunk",
      "z": 1,
      "sprite": "/sprites/tree_trunk.png",
      "offsetX": 0,
      "offsetY": -32
    },
    {
      "part": "top",
      "z": 2,
      "sprite": "/sprites/tree_top.png",
      "offsetX": 0,
      "offsetY": -64
    }
  ],
  
  // Animation (optional)
  "animation": {
    "enabled": false,
    "frameCount": 1,
    "frameDuration": 100
  }
}
```

## Implementation Förslag

### 1. Utöka WorldObject med dimensions
```java
public class WorldObject {
    private double width = 1.0;   // Bredd i world units
    private double length = 1.0;  // Längd i world units
    private double height = 1.0;  // Höjd i world units
    private List<SpritePart> spriteParts; // För multi-part rendering
}
```

### 2. Multi-Part Renderer
```java
public class ObjectRenderer {
    public void render(WorldObject obj, Viewport viewport, Graphics2D g) {
        if (obj.hasSpriteParts()) {
            // Rendera varje del på rätt Z-nivå
            for (SpritePart part : obj.getSpriteParts()) {
                renderPart(part, obj, viewport, g);
            }
        } else {
            // Rendera som vanligt
            renderSingle(obj, viewport, g);
        }
    }
}
```

### 3. Sprite Part Definition
```java
public class SpritePart {
    private String partName;
    private double z;  // Z-offset i world units
    private String spritePath;
    private double offsetX, offsetY; // Pixel offset
}
```

## Exempel: Olika Objekt-typer

### Liten objekt (barrel)
```json
{
  "sprite": "/sprites/barrel.png",
  "spriteWidth": 32,
  "spriteHeight": 32,
  "width": 1,
  "length": 1,
  "height": 1
}
```

### Högt objekt (träd)
```json
{
  "sprite": "/sprites/tree.png",
  "spriteWidth": 64,
  "spriteHeight": 192,
  "width": 1,
  "length": 1,
  "height": 3
}
```

### Bredt objekt (bord)
```json
{
  "sprite": "/sprites/table.png",
  "spriteWidth": 128,
  "spriteHeight": 64,
  "width": 2,
  "length": 1,
  "height": 1
}
```

### Multi-part objekt (stolpe med flagga)
```json
{
  "spriteParts": [
    {"part": "pole", "z": 0, "sprite": "/sprites/pole.png"},
    {"part": "flag", "z": 2, "sprite": "/sprites/flag.png", "offsetX": 16}
  ],
  "width": 1,
  "length": 1,
  "height": 3
}
```

