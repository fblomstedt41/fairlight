# Sprite Guide - Pixelgrafik Specifikation

## Spelarens Sprite-karta

### Layout Specifikation

**Filstorlek**: 512x1024 pixels (8x16 sprites @ 64x64)
**Sprite-storlek**: 64x64 pixels
**Grid**: 8 sprites per rad, 16 rader totalt

### Sprite Index Layout

```
Row 0:  Idle          [N] [S] [E] [W] [ ] [ ] [ ] [ ]
Row 1:  Walk North    [0] [1] [2] [3] [ ] [ ] [ ] [ ]
Row 2:  Walk South    [0] [1] [2] [3] [ ] [ ] [ ] [ ]
Row 3:  Walk East     [0] [1] [2] [3] [ ] [ ] [ ] [ ]
Row 4:  Walk West     [0] [1] [2] [3] [ ] [ ] [ ] [ ]
Row 5:  Run North     [0] [1] [2] [3] [ ] [ ] [ ] [ ]
Row 6:  Run South     [0] [1] [2] [3] [ ] [ ] [ ] [ ]
Row 7:  Run East      [0] [1] [2] [3] [ ] [ ] [ ] [ ]
Row 8:  Run West      [0] [1] [2] [3] [ ] [ ] [ ] [ ]
Row 9:  Jump          [N] [S] [E] [W] [ ] [ ] [ ] [ ]
Row 10: Crouch        [N] [S] [E] [W] [ ] [ ] [ ] [ ]
Row 11: Attack        [N] [S] [E] [W] [ ] [ ] [ ] [ ]
Row 12: Hurt          [N] [S] [E] [W] [ ] [ ] [ ] [ ]
Row 13: Death         [0] [1] [2] [3] [ ] [ ] [ ] [ ]
Row 14: Special       [0] [1] [2] [3] [ ] [ ] [ ] [ ]
Row 15: Reserved      [ ] [ ] [ ] [ ] [ ] [ ] [ ] [ ]
```

### Riktningar

- **North (N)**: Spelaren går uppåt på skärmen (mot kameran i isometrisk vy)
- **South (S)**: Spelaren går nedåt på skärmen (bort från kameran)
- **East (E)**: Spelaren går åt höger
- **West (W)**: Spelaren går åt vänster

### Animation Tips

1. **Walk**: 4 frames för smidig gång-animation
2. **Run**: 4 frames, snabbare än walk
3. **Jump**: 1 frame per riktning (kan utökas till 2-3 frames för hopp-cykel)
4. **Crouch**: 1 frame per riktning (kan utökas till 2 frames för crouch-down/crouch-up)

### Pixel Art Style Guide

- **Palett**: 16-32 färger för retro-känsla
- **Outline**: 1-2 pixel outline för definition
- **Shading**: 2-3 nyanser per färg
- **Dithering**: Används för gradient-effekter
- **Antialiasing**: Minimal, hård pixel-art stil

## 3D-objekt Sprite-kartor

### Standard Objekt (1x1x1)

**Storlek**: 32x32 eller 64x64 pixels
**Exempel**: Barrel, chair, small chest

### Höga Objekt (1x1xH)

**Alternativ 1: En hög sprite**
- **Storlek**: 64x192 pixels (för 3 enheter högt)
- **Exempel**: Tree, pole, tall torch

**Alternativ 2: Multi-part**
- **Base**: 64x64 @ z=0
- **Middle**: 64x64 @ z=1
- **Top**: 64x64 @ z=2
- **Exempel**: Tree med base/trunk/top

### Breda Objekt (WxLx1)

**Storlek**: 128x64 pixels (för 2x1)
**Exempel**: Table, bed, long bench

### Multi-Tile Objekt (WxLxH)

**Storlek**: Varierande
**Exempel**: Large table (2x3x1), tall bookshelf (1x1x3)

### Animationer för Objekt

**Fackla/Torch**:
- 4 frames för fladdrande låga
- Loop animation
- Frame duration: 100-150ms

**Chest**:
- 2 frames: closed, open
- Triggered animation

**Door**:
- 2-4 frames: closed → opening → open
- Triggered animation

## Implementation Tips

1. **Sprite Caching**: Cache laddade sprites för prestanda
2. **Atlas Texture**: Överväg texture atlas för många små objekt
3. **LOD (Level of Detail)**: Använd enklare sprites på avstånd
4. **Z-ordning**: Sortera objekt efter Y+Z för korrekt rendering-ordning

