# Hur man använder Template-filen

## ✅ Template-filen är redo!

**Fil**: `src/main/resources/sprites/tiles_player_template.png`

## 🎨 Två sätt att använda den

### Alternativ 1: Rita sprites direkt i template (Rekommenderat)

1. **Öppna template-filen** i ditt pixel-art program:
   - Aseprite (rekommenderat)
   - Piskel (gratis, online)
   - Photoshop
   - GIMP

2. **Rita sprites**:
   - Varje ruta är 64x64 pixels
   - Text i rutan visar vad som ska ritas där
   - Följ layouten: Idle → Walk → Run → Jump → Crouch → Fall

3. **Ta bort texten** (eller behåll som guide):
   - När du är klar med alla sprites
   - Ta bort text-lagret eller fyll med transparent

4. **Spara som**:
   - Filnamn: `tiles_player_complete.png`
   - Plats: `src/main/resources/sprites/`
   - Format: PNG med transparens

5. **Använd i spelet**:
   - JSON-filen `player_complete_3frames.json` är redan konfigurerad
   - Uppdatera `FairlightGame.java` att använda `player_complete_3frames.json` istället för `player.json`

### Alternativ 2: Använd template som referens

1. **Öppna template** som referens
2. **Skapa ny fil**: 512x768 pixels
3. **Följ layouten** från template
4. **Rita sprites** i rätt positioner
5. **Spara** som `tiles_player_complete.png`

---

## 🧪 Testa med Template (tillfälligt)

Om du vill testa att systemet fungerar **innan** du ritat alla sprites:

### Steg 1: Kopiera template som sprite sheet

```bash
cd fairlight-v2
cp src/main/resources/sprites/tiles_player_template.png \
   src/main/resources/sprites/tiles_player_complete.png
```

### Steg 2: Uppdatera spelet att använda nya JSON

Se nästa avsnitt för hur man gör detta.

---

## 🔧 Konfigurera spelet att använda nya sprite sheet

### Steg 1: Hitta var player.json laddas

I `FairlightGame.java`, sök efter:
```java
PlayerDefinition playerDef = GameConfig.loadPlayer("/data/player.json");
```

### Steg 2: Ändra till nya JSON

```java
PlayerDefinition playerDef = GameConfig.loadPlayer("/data/player_complete_3frames.json");
```

### Steg 3: Kompilera och kör

```bash
mvn clean compile
mvn exec:java -Dexec.mainClass="org.entos.fairlight.FairlightGame"
```

---

## 📋 Checklista

### För att rita sprites:
- [ ] Template öppnad i pixel-art program
- [ ] Grid aktiverat (64x64 pixels)
- [ ] Alla 40 sprites ritade
- [ ] Text från template borttagen
- [ ] Sparat som `tiles_player_complete.png`

### För att använda i spelet:
- [ ] `tiles_player_complete.png` finns i `src/main/resources/sprites/`
- [ ] `FairlightGame.java` uppdaterad att använda `player_complete_3frames.json`
- [ ] Spelet kompilerat
- [ ] Testat i spelet

---

## 🎯 Snabbstart

**Om du vill börja rita NU**:
1. Öppna `tiles_player_template.png` i ditt pixel-art program
2. Börja rita sprites enligt text-guiden i varje ruta
3. Spara som `tiles_player_complete.png` när du är klar

**Om du vill testa systemet NU** (med template som placeholder):
1. Kopiera template: `cp tiles_player_template.png tiles_player_complete.png`
2. Uppdatera `FairlightGame.java` (se ovan)
3. Kompilera och kör

---

## ⚠️ Viktigt

- **Template-filen** är bara en guide med text
- **För att använda i spelet** behöver du faktiska sprites i `tiles_player_complete.png`
- **JSON-definitionen** (`player_complete_3frames.json`) är redan klar och matchar template-layouten

---

**Template-filen är redo att användas!** 🎨

