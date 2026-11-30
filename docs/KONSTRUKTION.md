# Konstruktion

Koden ligger under `src/main/java/org/entos/fairlight/`. Tre lager går att köra utan fönster: reglerna, scenen och spellägena. Fönster, bild och ljud ligger ovanpå. Testerna kör därför exakt samma spel som fönstret.

## Lager

Beroenden går bara nedåt i tabellen. Ett test (`LayerRuleTest`) läser källfilerna och fäller bygget om `core`, `scene`, `game` eller `io` använder fönster-, bild- eller ljudbibliotek.

| Paket | Innehåll |
|---|---|
| `app` | `Main`, `Game` (det körande programmet), `SelfTest` (provkörning i riktigt fönster), `GameWindow`, `GameLoop`, `KeyboardInput`, `EditorController`, `Problems` (fellogg) |
| `editor` | `EditorState` (alla ändringar, utan fönster), `EditorView`, `EditorPanel` |
| `audio` | `Synth`, `SoundBank`, `AudioDirector`, `JavaSoundSink`, `NullSink` |
| `art` | `ArtPainter` (spelets bilder), `BoxPainter` (enkla lådor), `Palette` |
| `render` | `Renderer`, `FrameComposer`, `IdPainter`, `BitmapFont`, `ui.Ui` |
| `game` | `Session` (värld, regler, kamera), `GameFlow` (lägen och menyer) |
| `io` | `LevelIO`, `SaveIO`, `ReplayIO`, `Json` |
| `scene` | `Projection`, `SceneBuilder`, `DepthSorter`, `WallPresentation`, `CameraDirector` |
| `core.sim` | `Simulation`, `MoveResolver`, `Actions`, `Combat`, `Ai`, `Mechanisms`, `Membership`, `Los`, `Invariants` |
| `core.level` | `LevelDef`, `LevelBuilder`, `WorldFactory`, `LevelValidator`, `BaseLevel`, `MiniLevel` |
| `core.model`, `core.def`, `core.event`, `core.save`, `core.geom` | Världens delar, spelets tal, händelser, sparat läge, geometri |

## Världen

- **Allt är lådor.** Figurer, möbler, föremål, dörrar och trappsteg är `Body`: en låda med plats, mått och vikt i kilo.
- **Utrymmen ligger kant i kant** i samma koordinater. Tornvåningar ligger staplade.
- **Väggar ägs av världen**, inte av ett rum. `LevelBuilder.autoWalls` drar en vägg längs varje kant, en per granne.
- **En öppning beskrivs en gång.** `WallGeometry` ger väggen minus öppningarna som lådor. Kollision, ritning och sikt använder samma lådor.
- **Golv är skivor med hål**, för källarluckan och trapporna.
- **Väderstreck följer bilden.** Norr är lägst Y, uppåt höger på skärmen.

## Ett steg

`Simulation.step(InputFrame)` körs 60 gånger per sekund:

1. spelarens knappar blir avsikt (gå, greppa, hoppa, hugga, använda),
2. fienderna väljer avsikt,
3. spelarens hugg träffar,
4. varje låda rör sig: led X, led Y, sedan höjdled,
5. mekanismerna läser av sin vikt,
6. varje låda får sitt utrymme,
7. klockor räknas ned.

Steget lämnar ut en lista händelser. Ljud, gränssnitt och tester läser samma lista.

**Rörelsen prövas ett led i taget** i `MoveResolver`. Lådan dras ut längs förflyttningen, närmaste hinder hittas, och lådan stannar kant i kant. En figur kliver upp på hinder som är högst 0,25 och klättrar med hoppknappen upp på kanter som är högst 1,0.

**Inget i spelet är slumpat.** Samma knappar ger samma spel, vilket sparning, omspelning och tester bygger på.

## Bilden

- **Projektion:** skärmX = (x − y) · 32, skärmY = (x + y) · 16 − z · 64. En vägg döljer därför golv till dubbla sin höjd.
- **Djupordning:** `DepthSorter` jämför lådor parvis. En låda ritas före en annan om den ligger helt bakom på något led. Paren sorteras topologiskt. Antalet olösta ringar räknas och ska vara noll; testerna kräver det i varje utrymme.
- **Väggregeln:** kanterna med lägst X och Y ritas hela. Kanterna med högst X och Y ritas som sockel med dörrkarmar. Väggar längs X dras ut över hörnen och väggar längs Y kortas in, så att två väggar aldrig tränger in i varandra.
- **Glimtar:** genom dörrar och fönster i bakre väggar ritas grannutrymmet, klippt till hålet och i mörkare färger.
- **Kameran:** `CameraDirector` väljer zoom efter utrymmets typ och sänker den tills stora varelser ryms. Läge och zoom glider mot målet. Rumsbytet har ingen egen kod: när figuren byter utrymme flyttas bara målet.
- **Pixelramen:** världen ritas först i en bild med låg upplösning där en pixel är 2 × 2 bildpunkter i grundskala, och rutnätet sitter fast i världen (`render/FrameComposer`). Sedan förstoras den till fönstret (`render/Upscaler`): varje bildpunkt får färgen av de pixlar den täcker, vägd efter andel, så pixlarna blir jämna även vid zoom som inte är ett heltal. Arbetet delas på flera trådar (`render/Bands`).
- **Ramens kant:** ramen ritas 16 pixlar större än det som syns, och dess hörn låses till ett rutnät om 32 pixlar. Javas linjeritning ger något olika pixlar nära en kant beroende på var kanten ligger; inom samma ruta blir bilden därför exakt densamma, och över en rutgräns ändras bara ett fåtal pixlar. Den nya rastreringen i grafiklyftets fas 2 tar bort skillnaden helt.
- **Fönstret:** varje bildruta ritas i en bild i minnet, och fönstret visar den senast färdiga. Spelslingan väntar alltså aldrig på skärmen. Ett tidigare sätt, att rita direkt i fönstrets skärmbuffert, gav på macOS frysningar på en hel sekund då och då.
- **Effekter:** `Session` gör gnistor, damm och aska av stegets händelser och lägger dem sist i scenen. De påverkar inte spelet. Kameran skakar när draken slår i en sten.

## Kartor och sparning

- En karta är en `LevelDef`, sparad som JSON med versionsnummer. Att läsa och skriva en karta ger samma text.
- Grundkartan skrivs i `BaseLevel` och följer med som `levels/askvinge.json`. Ett test kräver att filen och koden stämmer överens.
- Ett sparat spel (`WorldSnapshot`) innehåller allt föränderligt. Det fasta läses från kartan.

## Avvikelser från införandeplanen

| Planen sade | Det blev | Skäl |
|---|---|---|
| Bild i hel förstoring, sedan nedskalning | En pixelram i låg upplösning som förstoras till fönstret | Ger pixelkonst med jämna pixlar vid all zoom, och gör ljus per pixel möjligt utan grafikkort |
| Drakens kropp 5 × 2 rutor | Kroppen är 3 × 3 i kollisionen, svans och vingar ritas utanför | En kvadratisk kropp kan vända sig utan att fastna i något |
| En lucka på 1,0 i trappan till klockkammaren | Trappan är hel | Ett hopp uppför en trappa gick inte ihop med hopphöjden |
| Ringar i djupordningen löses genom att dela lådor | Ringar räknas och ska vara noll | Inga ringar uppstår sedan väggarna slutat tränga in i varandra i hörnen |
| Murgångens bröstvärn 0,5 högt | 2,0 högt | Ett lågt bröstvärn gick att klättra över, ned i låsta rum |
