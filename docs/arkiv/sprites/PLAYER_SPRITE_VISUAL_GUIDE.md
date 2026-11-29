# Spelarens Sprite Sheet - Visuell Guide

## 🎨 Sprite Sheet Blueprint

### Komplett Layout (88 sprites, 11 rader × 8 kolumner)

```
═══════════════════════════════════════════════════════════════
ROW 0: IDLE (4 riktningar)
═══════════════════════════════════════════════════════════════
[ 0] [ 1] [ 2] [ 3] [  ] [  ] [  ] [  ]
 N    S    E    W
═══════════════════════════════════════════════════════════════
ROW 1: WALK NORTH (3 frames)
═══════════════════════════════════════════════════════════════
[ 8] [ 9] [10] [  ] [  ] [  ] [  ] [  ]
 F0   F1   F2
═══════════════════════════════════════════════════════════════
ROW 2: WALK SOUTH (3 frames)
═══════════════════════════════════════════════════════════════
[16] [17] [18] [  ] [  ] [  ] [  ] [  ]
 F0   F1   F2
═══════════════════════════════════════════════════════════════
ROW 3: WALK EAST (3 frames)
═══════════════════════════════════════════════════════════════
[24] [25] [26] [  ] [  ] [  ] [  ] [  ]
 F0   F1   F2
═══════════════════════════════════════════════════════════════
ROW 4: WALK WEST (3 frames)
═══════════════════════════════════════════════════════════════
[32] [33] [34] [  ] [  ] [  ] [  ] [  ]
 F0   F1   F2
═══════════════════════════════════════════════════════════════
ROW 5: RUN NORTH (3 frames)
═══════════════════════════════════════════════════════════════
[40] [41] [42] [  ] [  ] [  ] [  ] [  ]
 F0   F1   F2
═══════════════════════════════════════════════════════════════
ROW 6: RUN SOUTH (3 frames)
═══════════════════════════════════════════════════════════════
[48] [49] [50] [  ] [  ] [  ] [  ] [  ]
 F0   F1   F2
═══════════════════════════════════════════════════════════════
ROW 7: RUN EAST (3 frames)
═══════════════════════════════════════════════════════════════
[56] [57] [58] [  ] [  ] [  ] [  ] [  ]
 F0   F1   F2
═══════════════════════════════════════════════════════════════
ROW 8: RUN WEST (3 frames)
═══════════════════════════════════════════════════════════════
[64] [65] [66] [  ] [  ] [  ] [  ] [  ]
 F0   F1   F2
═══════════════════════════════════════════════════════════════
ROW 9: JUMP (4 riktningar)
═══════════════════════════════════════════════════════════════
[72] [73] [74] [75] [  ] [  ] [  ] [  ]
 N    S    E    W
═══════════════════════════════════════════════════════════════
ROW 10: CROUCH (4 riktningar)
═══════════════════════════════════════════════════════════════
[80] [81] [82] [83] [  ] [  ] [  ] [  ]
 N    S    E    W
═══════════════════════════════════════════════════════════════
ROW 11: FALL (4 riktningar)
═══════════════════════════════════════════════════════════════
[88] [89] [90] [91] [  ] [  ] [  ] [  ]
 N    S    E    W
═══════════════════════════════════════════════════════════════
```

---

## 🎨 Frame Beskrivningar

### Idle (Index 0-3)

**Pose**: Stående, armar vid sidorna, kappa hänger stilla
- **North (0)**: Ansikte mot kameran, kappa synlig
- **South (1)**: Rygg mot kameran, kappa synlig
- **East (2)**: Profil höger, kappa fladdrar lätt
- **West (3)**: Profil vänster, kappa fladdrar lätt

### Walk North (Index 8-10)

**Frame 0**: Vänster fot framåt, höger arm bakåt, kappa fladdrar
**Frame 1**: Båda fötter på marken, armar i mitten, kappa stilla
**Frame 2**: Höger fot framåt, vänster arm bakåt, kappa fladdrar

**Animation**: Loop F0 → F1 → F2 → F1 → F0 → ...

### Walk South (Index 16-18)

Samma princip som Walk North, men riktad söderut.

### Walk East (Index 24-26)

Samma princip, men riktad österut (höger).

### Walk West (Index 32-34)

Samma princip, men riktad västerut (vänster).

### Run North (Index 40-42)

**Frame 0**: Språng-pose, armar högt, kappa fladdrar kraftigt
**Frame 1**: Landning, böjda knän, kappa nedåt
**Frame 2**: Upp-språng, armar bakåt, kappa uppåt

**Animation**: Snabbare än walk, mer vertikal rörelse.

### Run South/East/West (Index 48-66)

Samma princip som Run North, men för respektive riktning.

### Jump (Index 72-75)

**Pose**: Språng-pose, armar uppåt, ben böjda, kappa fladdrar uppåt
- **North (72)**: Hoppar mot kameran
- **South (73)**: Hoppar bort från kameran
- **East (74)**: Hoppar åt höger
- **West (75)**: Hoppar åt vänster

### Crouch (Index 80-83)

**Pose**: Nedböjd, en hand nära marken, låg profil, kappa hänger
- **North (80)**: Böjd, redo att plocka upp objekt
- **South (81)**: Böjd, redo att släppa objekt
- **East (82)**: Böjd åt höger
- **West (83)**: Böjd åt vänster

**Användning**: Plocka upp/släppa objekt, gömma sig

### Fall (Index 88-91)

**Pose**: Armar ut, ben spridda, kropp horisontell, kappa fladdrar kraftigt
- **North (88)**: Faller mot kameran
- **South (89)**: Faller bort från kameran
- **East (90)**: Faller åt höger
- **West (91)**: Faller åt vänster

**Användning**: När spelaren faller (t.ex. från höga platser)

---

## 📐 Sprite Dimensioner

### Rekommenderad: 64x64 pixels

**Fördelar**:
- Tydlig detaljnivå
- Kompatibel med systemet
- Lätt att arbeta med i pixel-art program

### Alternativ: 52x113 pixels

Om du vill matcha nuvarande `tiles_player.png`:
- **Bredd**: 52 pixels
- **Höjd**: 113 pixels
- **Notera**: Högre än bred, passar för isometrisk vy

---

## 🎨 Pixel Art Tekniker

### 1. Outline
- **Tjocklek**: 1-2 pixels
- **Färg**: Mörkare än huvudfärg
- **Användning**: Definiera siluett

### 2. Shading
- **Ljus**: Överst, vänster
- **Mörk**: Underst, höger
- **Midtone**: I mitten
- **Antal nyanser**: 2-3 per färg

### 3. Dithering
- **Användning**: Gradient-effekter
- **Mönster**: Checkerboard, stippling
- **Exempel**: Kappa-färger, skuggor

### 4. Anti-aliasing
- **Stil**: Minimal eller ingen
- **Pixel-art**: Hård, skarp
- **Undvik**: Mjuka kanter

---

## 🔧 Teknisk Implementation

### Sprite Sheet File
- **Filnamn**: `tiles_player_complete.png`
- **Storlek**: 512x704 pixels (eller 512x512 för kompakt)
- **Format**: PNG med transparens

### JSON Definition
- **Fil**: `player_complete_3frames.json`
- **Sprite dimensions**: 64x64 (eller 52x113)
- **Frame indices**: Enligt layout ovan

---

## ✅ Checklista

### Design
- [ ] Mystisk figur designad
- [ ] Kappa/mantel designad
- [ ] Färgpalett vald (16-32 färger)
- [ ] Pixel-art stil konsekvent

### Animationer
- [ ] Idle: 4 riktningar
- [ ] Walk: 3 frames × 4 riktningar
- [ ] Run: 3 frames × 4 riktningar
- [ ] Jump: 4 riktningar
- [ ] Crouch: 4 riktningar
- [ ] Fall: 4 riktningar

### Teknisk
- [ ] Sprite sheet: 512x704 (eller 512x512)
- [ ] Grid: 64x64 pixels per sprite
- [ ] Frame indices korrekta
- [ ] JSON-definition uppdaterad
- [ ] Testat i spelet

---

## 🎯 Tips för Pixel Artist

1. **Börja med Idle**: Designa en bra bas-karaktär
2. **Använd "Onion Skin"**: Se föregående frame när du animerar
3. **Testa animationer**: Spela igenom frames för att se flow
4. **Konsistens**: Håll samma stil genom alla frames
5. **Referenser**: Titta på klassiska isometriska spel (Fairlight, Knight Lore)

---

**Obs**: Denna guide ger all information som behövs för att skapa sprite sheet:et. Jag kan inte faktiskt generera pixelgrafik, men specifikationen är komplett!

