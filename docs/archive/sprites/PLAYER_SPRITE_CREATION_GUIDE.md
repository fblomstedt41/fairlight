# Hur man skapar Spelarens Sprite Sheet - Steg-för-steg

## 🎨 Översikt

Detta är en **praktisk guide** för att skapa ett komplett sprite sheet för spelaren med alla animationer och riktningar.

---

## 📐 Specifikation

### Sprite Sheet Dimensioner
- **Filstorlek**: **512x704 pixels** (11 rader × 8 kolumner @ 64x64)
- **Sprite-storlek**: **64x64 pixels** per sprite
- **Totalt antal sprites**: **40 sprites** (med 3 frames per walk/run)

### Alternativ: Kompakt Version
- **Filstorlek**: **512x512 pixels** (8 rader × 8 kolumner)
- **Sprite-storlek**: **64x64 pixels**
- **Totalt antal sprites**: **32 sprites** (med 2 frames per walk/run)

---

## 🎯 Layout (3 frames per action)

### Komplett Frame Index

```
Row 0:  Idle          [0] [1] [2] [3] [ ] [ ] [ ] [ ]
Row 1:  Walk North    [8] [9] [10][ ] [ ] [ ] [ ] [ ]
Row 2:  Walk South    [16][17][18][ ] [ ] [ ] [ ] [ ]
Row 3:  Walk East     [24][25][26][ ] [ ] [ ] [ ] [ ]
Row 4:  Walk West     [32][33][34][ ] [ ] [ ] [ ] [ ]
Row 5:  Run North     [40][41][42][ ] [ ] [ ] [ ] [ ]
Row 6:  Run South     [48][49][50][ ] [ ] [ ] [ ] [ ]
Row 7:  Run East      [56][57][58][ ] [ ] [ ] [ ] [ ]
Row 8:  Run West      [64][65][66][ ] [ ] [ ] [ ] [ ]
Row 9:  Jump          [72][73][74][75][ ] [ ] [ ] [ ]
Row 10: Crouch        [80][81][82][83][ ] [ ] [ ] [ ]
Row 11: Fall          [88][89][90][91][ ] [ ] [ ] [ ]
```

**Totalt**: 4 + 12 + 12 + 4 + 4 + 4 = **40 sprites**

---

## 🎨 Design: Mystisk Figur

### Karaktärsbeskrivning

#### Siluett
- **Form**: Tunn, elegant, mystisk
- **Höjd**: ~50-55 pixels (inom 64x64 sprite)
- **Bredd**: ~25-30 pixels (centrerad)
- **Proportioner**: Långa ben, smal midja, breda axlar

#### Kläder
- **Kappa/Mantel**: 
  - Lång (når till marken)
  - Fladdrar lätt i rörelse
  - Mörkblå/lila färg
  - Textur: Grov, mörk
- **Huva**: 
  - Döljer ansikte
  - Skuggor över ögon
  - Mörk färg
- **Kläder**: 
  - Mörka färger
  - Minimal detalj
  - Fokus på siluett

#### Färgpalett (16-32 färger)

**Huvudfärger**:
- Mörkblå (#1a1a3e)
- Lila (#4a2c4a)
- Svart (#000000)
- Mörkgrå (#2a2a2a)

**Accenter**:
- Guld (#d4af37) - för mystiska detaljer
- Silver (#c0c0c0) - för highlights
- Vit (#ffffff) - för ögon (om synliga)

**Skuggor**:
- Mörkblå (#0a0a1e)
- Svart (#000000)

**Höjdpunkter**:
- Ljusblå (#5a7a9a)
- Vit (#ffffff)

---

## 📝 Steg-för-steg Skapande

### Steg 1: Förberedelser

1. **Öppna pixel-art program**:
   - Aseprite (rekommenderat)
   - Piskel (gratis, online)
   - Photoshop med pixel-art inställningar
   - GIMP med pixel-art inställningar

2. **Skapa ny fil**:
   - Storlek: **512x704 pixels**
   - Färgdjup: **32-bit** (RGBA)
   - Bakgrund: **Transparent**

3. **Sätt upp grid**:
   - Grid-storlek: **64x64 pixels**
   - Aktivera grid-visning
   - Aktivera snap-to-grid

4. **Palett**:
   - Skapa palett med 16-32 färger
   - Spara palett för konsistens

### Steg 2: Designa Bas-karaktär (Idle)

1. **Skapa Idle North** (Index 0):
   - Centrera i 64x64 sprite
   - Designa mystisk figur:
     - Tunn siluett
     - Lång kappa
     - Huva
     - Armar vid sidorna
   - Använd färgpalett
   - Lägg till outline (1-2 pixels)
   - Lägg till shading

2. **Skapa Idle South** (Index 1):
   - Kopiera Idle North
   - Vänd figuren (rygg mot kameran)
   - Kappa synlig bakifrån
   - Behåll samma stil

3. **Skapa Idle East** (Index 2):
   - Profil höger
   - Kappa fladdrar lätt åt höger
   - Ansikte synligt (skuggat)

4. **Skapa Idle West** (Index 3):
   - Spegelvänd Idle East
   - Kappa fladdrar åt vänster

### Steg 3: Walk Animationer

#### Walk North (Index 8-10)

**Frame 0** (Index 8):
- Vänster fot framåt
- Höger arm bakåt
- Kappa fladdrar lätt
- Liten vertikal rörelse (bounce)

**Frame 1** (Index 9):
- Båda fötter på marken
- Armar i mitten
- Kappa stilla
- Normal höjd

**Frame 2** (Index 10):
- Höger fot framåt
- Vänster arm bakåt
- Kappa fladdrar lätt
- Liten vertikal rörelse

**Tips**: Använd "onion skin" för att se föregående frame

#### Walk South/East/West

Kopiera principen från Walk North:
- **Walk South** (Index 16-18): Samma som North, men riktad söderut
- **Walk East** (Index 24-26): Profil höger, samma princip
- **Walk West** (Index 32-34): Profil vänster, spegelvänd East

### Steg 4: Run Animationer

#### Run North (Index 40-42)

**Frame 0** (Index 40):
- Språng-pose
- Armar högt
- Kappa fladdrar kraftigt uppåt
- Högre vertikal position

**Frame 1** (Index 41):
- Landning
- Böjda knän
- Kappa nedåt
- Lägre vertikal position

**Frame 2** (Index 42):
- Upp-språng
- Armar bakåt
- Kappa uppåt
- Högre vertikal position

**Animation**: Snabbare än walk, mer vertikal rörelse

#### Run South/East/West

Kopiera principen till andra riktningar.

### Steg 5: Jump (Index 72-75)

**Pose**: Språng-pose, armar uppåt, ben böjda, kappa fladdrar uppåt
- **North (72)**: Hoppar mot kameran
- **South (73)**: Hoppar bort från kameran
- **East (74)**: Hoppar åt höger
- **West (75)**: Hoppar åt vänster

### Steg 6: Crouch (Index 80-83)

**Pose**: Nedböjd, en hand nära marken, låg profil, kappa hänger
- **North (80)**: Böjd, redo att plocka upp
- **South (81)**: Böjd, redo att släppa
- **East (82)**: Böjd åt höger
- **West (83)**: Böjd åt vänster

### Steg 7: Fall (Index 88-91)

**Pose**: Armar ut, ben spridda, kropp horisontell, kappa fladdrar kraftigt
- **North (88)**: Faller mot kameran
- **South (89)**: Faller bort från kameran
- **East (90)**: Faller åt höger
- **West (91)**: Faller åt vänster

---

## 🎨 Pixel Art Tekniker

### 1. Outline
```
Teknik: 1-2 pixel outline
Färg: Mörkare än huvudfärg
Exempel: Svart outline på mörkblå kappa
```

### 2. Shading
```
Ljus: Överst, vänster (från ljuskälla)
Mörk: Underst, höger (skugga)
Midtone: I mitten
```

### 3. Dithering
```
Användning: Gradient-effekter
Mönster: Checkerboard
Exempel: Kappa-färger, skuggor
```

### 4. Animation-principer
```
Squash & Stretch: Liten vertikal rörelse
Timing: Walk = 150ms, Run = 100ms
Easing: Smidiga övergångar mellan frames
```

---

## 🔧 Teknisk Implementation

### Spara Sprite Sheet
1. **Filnamn**: `tiles_player_complete.png`
2. **Format**: PNG med transparens
3. **Placering**: `src/main/resources/sprites/`

### Uppdatera JSON
1. **Fil**: `player_complete_3frames.json`
2. **Sprite dimensions**: 64x64
3. **Frame indices**: Enligt layout

### Testa
1. Ladda spelet
2. Verifiera att alla animationer fungerar
3. Justera frame duration om nödvändigt

---

## ✅ Checklista

### Design
- [ ] Mystisk figur designad
- [ ] Kappa/mantel designad
- [ ] Färgpalett vald
- [ ] Pixel-art stil konsekvent

### Animationer
- [ ] Idle: 4 riktningar (Index 0-3)
- [ ] Walk: 3 frames × 4 riktningar (Index 8-34)
- [ ] Run: 3 frames × 4 riktningar (Index 40-66)
- [ ] Jump: 4 riktningar (Index 72-75)
- [ ] Crouch: 4 riktningar (Index 80-83)
- [ ] Fall: 4 riktningar (Index 88-91)

### Teknisk
- [ ] Sprite sheet: 512x704 pixels
- [ ] Grid: 64x64 pixels
- [ ] Frame indices korrekta
- [ ] JSON uppdaterad
- [ ] Testat i spelet

---

## 🎯 Tips

1. **Börja enkelt**: Skapa Idle först, sedan walk, sedan run
2. **Använd referenser**: Titta på klassiska isometriska spel
3. **Testa ofta**: Spela igenom animationer medan du arbetar
4. **Var konsekvent**: Håll samma stil genom alla frames
5. **Optimera**: Använd spegling för East/West där möjligt

---

**Obs**: Jag kan inte faktiskt generera pixelgrafik, men denna guide ger all information som behövs för att skapa sprite sheet:et!

