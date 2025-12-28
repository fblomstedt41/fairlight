# Sprite Sheet Template - Användningsguide

## 📋 Översikt

En **template PNG-fil** har skapats för att hjälpa dig att skapa spelarens sprite sheet. Filen innehåller:
- ✅ Rutnät (grid) med 64x64 pixel rutor
- ✅ Text i varje ruta som visar:
  - Frame index (nummer)
  - Action (IDLE, WALK, RUN, etc.)
  - Riktning och frame (N-F0, S-F1, etc.)

## 📁 Fil

**Plats**: `src/main/resources/sprites/tiles_player_template.png`
**Storlek**: 512x768 pixels
**Grid**: 8 kolumner × 12 rader
**Sprite-storlek**: 64x64 pixels per ruta

## 🎨 Hur man använder template

### Steg 1: Öppna template
1. Öppna `tiles_player_template.png` i ditt pixel-art program
2. Template har mörk bakgrund med rutnät och text

### Steg 2: Skapa sprites
1. **Varje ruta** är 64x64 pixels
2. **Text i rutan** visar:
   - **Övre vänstra hörnet**: Frame index (t.ex. "0", "8", "16")
   - **Mitten**: Action (t.ex. "IDLE", "WALK", "RUN")
   - **Nederst**: Riktning och frame (t.ex. "N", "S-F0", "E-F1")

### Steg 3: Rita sprites
1. Rita varje sprite **inom sin ruta**
2. Följ text-beskrivningen för varje ruta
3. **Tips**: Du kan använda texten som guide och sedan ta bort den när du är klar

### Steg 4: Spara
1. Spara som `tiles_player_complete.png`
2. **Viktigt**: Behåll samma storlek (512x768) och grid (8x12)

## 📐 Template Layout

```
Row 0:  [0] [1] [2] [3] [ ] [ ] [ ] [ ]   IDLE (N, S, E, W)
Row 1:  [8] [9] [10][ ] [ ] [ ] [ ] [ ]   WALK North (F0, F1, F2)
Row 2:  [16][17][18][ ] [ ] [ ] [ ] [ ]   WALK South (F0, F1, F2)
Row 3:  [24][25][26][ ] [ ] [ ] [ ] [ ]   WALK East (F0, F1, F2)
Row 4:  [32][33][34][ ] [ ] [ ] [ ] [ ]   WALK West (F0, F1, F2)
Row 5:  [40][41][42][ ] [ ] [ ] [ ] [ ]   RUN North (F0, F1, F2)
Row 6:  [48][49][50][ ] [ ] [ ] [ ] [ ]   RUN South (F0, F1, F2)
Row 7:  [56][57][58][ ] [ ] [ ] [ ] [ ]   RUN East (F0, F1, F2)
Row 8:  [64][65][66][ ] [ ] [ ] [ ] [ ]   RUN West (F0, F1, F2)
Row 9:  [72][73][74][75][ ] [ ] [ ] [ ]   JUMP (N, S, E, W)
Row 10: [80][81][82][83][ ] [ ] [ ] [ ]   CROUCH (N, S, E, W)
Row 11: [88][89][90][91][ ] [ ] [ ] [ ]   FALL (N, S, E, W)
```

## 🔧 Regenerera Template

Om du behöver regenerera template-filen:

```bash
cd fairlight-v2
mvn compile
java -cp target/classes org.entos.fairlight.tools.SpriteSheetTemplateGenerator
```

Eller med Maven:

```bash
mvn exec:java -Dexec.mainClass="org.entos.fairlight.tools.SpriteSheetTemplateGenerator"
```

## 📝 Tips

1. **Använd grid**: Aktivera grid-visning i ditt pixel-art program (64x64 pixels)
2. **Följ texten**: Varje ruta har text som visar vad som ska ritas där
3. **Behåll storleken**: Template är 512x768 pixels - behåll samma storlek
4. **Transparent bakgrund**: När du är klar, ta bort template-texten och använd transparent bakgrund
5. **Testa**: När du är klar, testa sprite sheet:et i spelet med `player_complete_3frames.json`

## ✅ Checklista

- [ ] Template öppnad i pixel-art program
- [ ] Grid aktiverat (64x64 pixels)
- [ ] Alla 40 sprites ritade
- [ ] Text från template borttagen (eller behållen som guide)
- [ ] Sparat som `tiles_player_complete.png`
- [ ] Testat i spelet

---

**Obs**: Template-filen är bara en guide. Du kan antingen:
1. **Rita direkt i template-filen** (ta bort texten efteråt)
2. **Använda template som referens** och skapa en ny fil med samma layout

