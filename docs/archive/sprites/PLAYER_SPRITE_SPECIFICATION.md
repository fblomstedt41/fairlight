# Spelarens Sprite Sheet - Komplett Specifikation

## 🎨 Översikt

Detta dokument innehåller en **komplett specifikation** för att skapa ett sprite sheet för spelaren med alla animationer och riktningar.

---

## 📐 Sprite Sheet Dimensioner

### Rekommenderad Storlek
- **Sprite-storlek**: **64x64 pixels** (eller 52x113 för nuvarande format)
- **Grid**: **8 sprites per rad**
- **Totalt antal sprites**: **88 sprites** (11 rader × 8 sprites)
- **Filstorlek**: **512x704 pixels** (8×11 grid @ 64x64)

### Alternativ: Kompakt Version
- **Sprite-storlek**: **64x64 pixels**
- **Grid**: **8 sprites per rad**
- **Totalt antal sprites**: **64 sprites** (8 rader × 8 sprites)
- **Filstorlek**: **512x512 pixels** (8×8 grid @ 64x64)

---

## 📋 Sprite Sheet Layout (Kompakt - 3 frames per action)

### Visual Layout (ASCII)

```
Row 0:  Idle          [N] [S] [E] [W] [ ] [ ] [ ] [ ]   (Index 0-3)
Row 1:  Walk North    [0] [1] [2] [ ] [ ] [ ] [ ] [ ]   (Index 8-10)
Row 2:  Walk South    [0] [1] [2] [ ] [ ] [ ] [ ] [ ]   (Index 16-18)
Row 3:  Walk East     [0] [1] [2] [ ] [ ] [ ] [ ] [ ]   (Index 24-26)
Row 4:  Walk West     [0] [1] [2] [ ] [ ] [ ] [ ] [ ]   (Index 32-34)
Row 5:  Run North     [0] [1] [2] [ ] [ ] [ ] [ ] [ ]   (Index 40-42)
Row 6:  Run South     [0] [1] [2] [ ] [ ] [ ] [ ] [ ]   (Index 48-50)
Row 7:  Run East      [0] [1] [2] [ ] [ ] [ ] [ ] [ ]   (Index 56-58)
Row 8:  Run West      [0] [1] [2] [ ] [ ] [ ] [ ] [ ]   (Index 64-66)
Row 9:  Jump          [N] [S] [E] [W] [ ] [ ] [ ] [ ]   (Index 72-75)
Row 10: Crouch        [N] [S] [E] [W] [ ] [ ] [ ] [ ]   (Index 80-83)
Row 11: Fall          [N] [S] [E] [W] [ ] [ ] [ ] [ ]   (Index 88-91)
```

### Detaljerad Frame Index

#### Row 0: Idle (4 frames)
- **Index 0**: Idle North
- **Index 1**: Idle South
- **Index 2**: Idle East
- **Index 3**: Idle West

#### Row 1: Walk North (3 frames)
- **Index 8**: Walk North frame 0 (left foot forward)
- **Index 9**: Walk North frame 1 (both feet down)
- **Index 10**: Walk North frame 2 (right foot forward)

#### Row 2: Walk South (3 frames)
- **Index 16**: Walk South frame 0
- **Index 17**: Walk South frame 1
- **Index 18**: Walk South frame 2

#### Row 3: Walk East (3 frames)
- **Index 24**: Walk East frame 0
- **Index 25**: Walk East frame 1
- **Index 26**: Walk East frame 2

#### Row 4: Walk West (3 frames)
- **Index 32**: Walk West frame 0
- **Index 33**: Walk West frame 1
- **Index 34**: Walk West frame 2

#### Row 5: Run North (3 frames)
- **Index 40**: Run North frame 0 (sprint pose)
- **Index 41**: Run North frame 1
- **Index 42**: Run North frame 2

#### Row 6: Run South (3 frames)
- **Index 48**: Run South frame 0
- **Index 49**: Run South frame 1
- **Index 50**: Run South frame 2

#### Row 7: Run East (3 frames)
- **Index 56**: Run East frame 0
- **Index 57**: Run East frame 1
- **Index 58**: Run East frame 2

#### Row 8: Run West (3 frames)
- **Index 64**: Run West frame 0
- **Index 65**: Run West frame 1
- **Index 66**: Run West frame 2

#### Row 9: Jump (4 frames - en per riktning)
- **Index 72**: Jump North
- **Index 73**: Jump South
- **Index 74**: Jump East
- **Index 75**: Jump West

#### Row 10: Crouch (4 frames - en per riktning)
- **Index 80**: Crouch North (böjd, redo att plocka)
- **Index 81**: Crouch South
- **Index 82**: Crouch East
- **Index 83**: Crouch West

#### Row 11: Fall (4 frames - en per riktning)
- **Index 88**: Fall North (fallande, armar ut)
- **Index 89**: Fall South
- **Index 90**: Fall East
- **Index 91**: Fall West

---

## 🎨 Pixel Art Guide

### Sprite-storlek: 64x64 pixels

**Rekommendation**: Använd **64x64 pixels** per sprite för:
- Tydlig detaljnivå
- Lätt att se i isometrisk vy
- Kompatibel med nuvarande system

### Karaktärsdesign: Mystisk Figur

#### Färgpalett (16-32 färger)
- **Huvudfärger**: Mörkblå, lila, svart, grå
- **Accenter**: Guld, silver, vit (för mystisk känsla)
- **Skuggor**: Mörkblå, svart
- **Höjdpunkter**: Ljusblå, vit

#### Designelement
- **Siluett**: Tunn, elegant, mystisk
- **Kläder**: Lång kappa/mantel, huva
- **Ansikte**: Dold eller skuggad
- **Pose**: Lätt böjda knän, armar nära kroppen

### Animation-principer

#### Walk (3 frames)
1. **Frame 0**: Vänster fot framåt, höger arm bakåt
2. **Frame 1**: Båda fötter på marken, armar i mitten
3. **Frame 2**: Höger fot framåt, vänster arm bakåt

**Tips**: 
- Armar svänger motsatt till ben
- Kappa/mantel fladdrar lätt
- Liten vertikal rörelse (bounce)

#### Run (3 frames)
1. **Frame 0**: Språng-pose, armar högt
2. **Frame 1**: Landning, böjda knän
3. **Frame 2**: Upp-språng, armar bakåt

**Tips**:
- Snabbare än walk
- Mer vertikal rörelse
- Kappa fladdrar mer

#### Jump (1 frame per riktning)
- **Pose**: Språng-pose, armar uppåt
- **Ben**: Böjda, redo att landa
- **Kappa**: Fladdrar uppåt

#### Crouch (1 frame per riktning)
- **Pose**: Nedböjd, en hand nära marken
- **Ben**: Böjda, låg profil
- **Kappa**: Hänger neråt
- **Användning**: Plocka upp/släppa objekt

#### Fall (1 frame per riktning)
- **Pose**: Armar ut, ben spridda
- **Kropp**: Horisontell eller diagonal
- **Kappa**: Fladdrar kraftigt
- **Ansikte**: Kan vara synligt (chockad)

---

## 📐 Frame Index Beräkning

### Formel
```
spriteIndex = (row * 8) + column
```

### Exempel
- **Walk North, frame 0**: (1 * 8) + 0 = **8**
- **Walk North, frame 1**: (1 * 8) + 1 = **9**
- **Walk North, frame 2**: (1 * 8) + 2 = **10**
- **Run East, frame 1**: (7 * 8) + 1 = **57**
- **Jump West**: (9 * 8) + 3 = **75**

---

## 📝 JSON Definition

Se `src/main/resources/data/player_complete_3frames.json` för komplett JSON-definition som matchar denna layout.

---

## 🎨 Steg-för-steg Guide för Pixel Artist

### Steg 1: Förberedelser
1. Öppna pixel-art program (Aseprite, Piskel, Photoshop, etc.)
2. Skapa ny fil: **512x704 pixels** (eller 512x512 för kompakt)
3. Sätt upp grid: **64x64 pixels** per cell
4. Aktivera grid-visning

### Steg 2: Designa Bas-karaktär
1. Skapa **Idle North** sprite (Index 0)
2. Designa mystisk figur:
   - Tunn siluett
   - Lång kappa/mantel
   - Huva eller skuggat ansikte
   - Mörkblå/lila färger
3. Kopiera till andra Idle-riktningar (Index 1-3)
4. Rotera/mirrora för East/West (East = spegelvänd West)

### Steg 3: Walk Animationer
1. **Walk North** (Index 8-10):
   - Frame 0: Vänster fot fram, höger arm bak
   - Frame 1: Båda fötter på marken
   - Frame 2: Höger fot fram, vänster arm bak
2. Kopiera principen till South, East, West
3. **Tips**: Använd "onion skin" för att se föregående frame

### Steg 4: Run Animationer
1. **Run North** (Index 40-42):
   - Frame 0: Språng-pose, armar högt
   - Frame 1: Landning, böjda knän
   - Frame 2: Upp-språng
2. Kopiera till andra riktningar

### Steg 5: Jump, Crouch, Fall
1. **Jump** (Index 72-75): Språng-pose per riktning
2. **Crouch** (Index 80-83): Nedböjd pose per riktning
3. **Fall** (Index 88-91): Fallande pose per riktning

### Steg 6: Detaljer
1. Lägg till kappa-fladder
2. Lägg till skuggor och highlights
3. Testa animationer (spela igenom frames)

---

## 🎯 Visual Reference Guide

### Isometrisk Perspektiv

I isometrisk vy:
- **North**: Spelaren går "uppåt" på skärmen (mot kameran)
- **South**: Spelaren går "nedåt" på skärmen (bort från kameran)
- **East**: Spelaren går åt höger
- **West**: Spelaren går åt vänster

### Sprite Orientering

```
    North (↑)
      |
West ← → East
      |
    South (↓)
```

### Frame Sequence för Walk

```
Frame 0:  Frame 1:  Frame 2:
  |         |         |
 / \       | |       \ /
 | |       | |       | |
```

---

## 📊 Sprite Sheet Template

### Komplett Layout (88 sprites)

```
Row 0:  [0] [1] [2] [3] [ ] [ ] [ ] [ ]   Idle
Row 1:  [8] [9] [10][ ] [ ] [ ] [ ] [ ]   Walk North
Row 2:  [16][17][18][ ] [ ] [ ] [ ] [ ]   Walk South
Row 3:  [24][25][26][ ] [ ] [ ] [ ] [ ]   Walk East
Row 4:  [32][33][34][ ] [ ] [ ] [ ] [ ]   Walk West
Row 5:  [40][41][42][ ] [ ] [ ] [ ] [ ]   Run North
Row 6:  [48][49][50][ ] [ ] [ ] [ ] [ ]   Run South
Row 7:  [56][57][58][ ] [ ] [ ] [ ] [ ]   Run East
Row 8:  [64][65][66][ ] [ ] [ ] [ ] [ ]   Run West
Row 9:  [72][73][74][75][ ] [ ] [ ] [ ]   Jump
Row 10: [80][81][82][83][ ] [ ] [ ] [ ]   Crouch
Row 11: [88][89][90][91][ ] [ ] [ ] [ ]   Fall
```

---

## 🔧 Teknisk Implementation

### Sprite Sheet Loading

Systemet använder `SpriteSheet` klassen:
```java
SpriteSheet spriteSheet = new SpriteSheet("/sprites/tiles_player.png", 64, 64);
BufferedImage sprite = spriteSheet.getSprite(index);
```

### Animation Definition

Se `player_complete_3frames.json` för komplett definition.

---

## ✅ Checklista för Pixel Artist

- [ ] Sprite sheet: 512x704 pixels (eller 512x512)
- [ ] Grid: 64x64 pixels per sprite
- [ ] Idle: 4 riktningar (N, S, E, W)
- [ ] Walk: 3 frames × 4 riktningar = 12 sprites
- [ ] Run: 3 frames × 4 riktningar = 12 sprites
- [ ] Jump: 4 riktningar = 4 sprites
- [ ] Crouch: 4 riktningar = 4 sprites
- [ ] Fall: 4 riktningar = 4 sprites
- [ ] Totalt: 4 + 12 + 12 + 4 + 4 + 4 = **40 sprites** (med 3 frames)
- [ ] Färgpalett: 16-32 färger
- [ ] Pixel-art stil: Hård, ingen anti-aliasing
- [ ] Animationer: Smidiga, testade

---

## 🎨 Design-inspiration

### Mystisk Figur - Karaktärsbeskrivning

- **Siluett**: Tunn, elegant, mystisk
- **Kläder**: 
  - Lång kappa/mantel (når till marken)
  - Huva (döljer ansikte)
  - Mörka färger (mörkblå, lila, svart)
- **Pose**: 
  - Lätt böjda knän
  - Armar nära kroppen
  - Kappa fladdrar lätt
- **Stil**: 
  - Retro pixel-art
  - 16-bit känsla
  - Mörk, mystisk atmosfär

---

## 📐 Alternativ Layout (Om 2 frames räcker)

Om du vill ha **2 frames** per walk/run animation:

```
Row 0:  Idle          [N] [S] [E] [W] [ ] [ ] [ ] [ ]
Row 1:  Walk North    [0] [1] [ ] [ ] [ ] [ ] [ ] [ ]
Row 2:  Walk South    [0] [1] [ ] [ ] [ ] [ ] [ ] [ ]
Row 3:  Walk East     [0] [1] [ ] [ ] [ ] [ ] [ ] [ ]
Row 4:  Walk West     [0] [1] [ ] [ ] [ ] [ ] [ ] [ ]
Row 5:  Run North     [0] [1] [ ] [ ] [ ] [ ] [ ] [ ]
Row 6:  Run South     [0] [1] [ ] [ ] [ ] [ ] [ ] [ ]
Row 7:  Run East      [0] [1] [ ] [ ] [ ] [ ] [ ] [ ]
Row 8:  Run West      [0] [1] [ ] [ ] [ ] [ ] [ ] [ ]
Row 9:  Jump          [N] [S] [E] [W] [ ] [ ] [ ] [ ]
Row 10: Crouch        [N] [S] [E] [W] [ ] [ ] [ ] [ ]
Row 11: Fall          [N] [S] [E] [W] [ ] [ ] [ ] [ ]
```

**Totalt**: 4 + 8 + 8 + 4 + 4 + 4 = **32 sprites**

---

## 🎯 Rekommendation

**Använd 3 frames** för walk/run:
- ✅ Smidigare animation
- ✅ Bättre visuell kvalitet
- ✅ Fortfarande hanterbart antal sprites (40 totalt)

**Sprite-storlek**: **64x64 pixels**
- ✅ Tydlig detaljnivå
- ✅ Kompatibel med systemet
- ✅ Lätt att arbeta med

---

## 📝 Nästa Steg

1. **Skapa sprite sheet** enligt specifikationen ovan
2. **Spara som**: `tiles_player_complete.png`
3. **Uppdatera**: `player_complete_3frames.json` med korrekta frame-index
4. **Testa**: Ladda spelet och verifiera animationer

---

**Obs**: Jag kan inte faktiskt generera pixelgrafik, men denna specifikation ger en pixel-artist all information som behövs för att skapa sprite sheet:et!

