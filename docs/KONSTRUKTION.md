# Konstruktion

Koden ligger under `src/main/java/org/entos/fairlight/`. Tre lager går att köra utan fönster: reglerna, scenen och spellägena. Fönster, bild och ljud ligger ovanpå. Testerna kör därför exakt samma spel som fönstret.

## Lager

Beroenden går bara nedåt i tabellen. Ett test (`LayerRuleTest`) läser källfilerna och fäller bygget om `core`, `scene`, `game` eller `io` använder fönster-, bild- eller ljudbibliotek.

| Paket | Innehåll |
|---|---|
| `app` | `Main`, `Game` (det körande programmet), `SelfTest` (provkörning i riktigt fönster), `GameWindow`, `GameLoop`, `KeyboardInput`, `EditorController`, `Problems` (fellogg) |
| `editor` | `EditorState` (alla ändringar, utan fönster), `EditorView`, `EditorPanel` |
| `audio` | `SoundBank` (alla ljud, se [LJUD.md](LJUD.md)), `dsp.Dsp` (filter, brus, modalsyntes, formanter), `AudioDirector` (händelse till ljud, plats och avstånd), `JavaSoundSink` (mixer i stereo), `Reverb`, `Room`, `Sound`, `NullSink` |
| `art` | `PixelArt` (saker, väggar och golv), `Figures` (människor och hundar), `DragonArt` (draken), `Rig` (en figurs egen ram), `SwordPath` (svärdshuggets bana), `Materials` (färgskalor och ytor), `Icons` (bilder i inventory), `BoxPainter` och `Palette` (enkla lådor för testernas kontrollbilder) |
| `render` | `FrameComposer` (bildrutan), `TexelRaster`, `Solid` (runda och vridna former), `SpriteCache`, `FigureCache`, `LightPass`, `Outline`, `FireFx`, `SwingFx` (svärdets spår), `ShadowPass`, `Particles`, `Bloom`, `Upscaler`, `Bands`, `BitmapFont`, `ui.Ui`. `Renderer` och `IdPainter` ritar testernas kontrollbilder |
| `game` | `Session` (värld, regler, kamera, effekter), `Motion` (bildens minne av hur figurerna rör sig: stegfas, höjd i trappor, vändning, träff, landning, upplockning), `GameFlow` (lägen och menyer) |
| `io` | `LevelIO`, `SaveIO`, `ReplayIO`, `Json` |
| `scene` | `Projection`, `SceneBuilder`, `DepthSorter`, `WallPresentation`, `CameraDirector`, `Atmosphere` (ljus, skuggor och väder läggs till scenen), `LightBuilder`, `EnvironmentBuilder`, `FireGeometry` (vad som stoppar drakelden), `Noise` |
| `core.sim` | `Simulation`, `MoveResolver`, `Actions`, `Combat`, `Ai`, `DragonReach` (klons och svansens räckvidd), `Mechanisms`, `Membership`, `Los`, `Invariants` |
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
- **Pixelramen:** världen ritas först i en bild med låg upplösning där en pixel är 2 × 2 bildpunkter i grundskala, och rutnätet sitter fast i världen (`render/FrameComposer`). Sedan förstoras den till fönstret (`render/Upscaler`): varje bildpunkt får färgen av de pixlar den täcker, vägd efter andel, så pixlarna blir jämna även vid zoom som inte är ett heltal.
- **Rastrering:** `render/TexelRaster` räknar ut exakt vilka pixlar varje lådsida täcker, med halvöppna gränser, utan Javas linjeritning. Samma läge ger därför samma pixlar var kameran än står, och ett test kräver att en förflyttning av kameran inte ändrar en enda pixel.
- **Hjälpbufferten:** varje pixel bär, utöver färgen, ett tal med höjd, åt vilket håll ytan vetter, vilket utrymme den hör till (det egna, en glimt eller himlen), om den lyser själv, om den är figuren, materialklass, skuggans styrka och om den ligger i skydd mot drakelden. Ljus, skuggor och partiklar läser bara den bufferten.
- **Material:** `art/Materials` ger varje yta en färgskala som drar mot blått i mörker och mot varmt i ljus, och färgen räknas ur pixelns läge i världen. Kvadersten, hällar, kullersten, plank, gräs, jord, bränd mark och aska upprepar sig därför aldrig. Figurer och saker målas i `art/PixelArt` med material i sina egna koordinater.
- **Runda former:** `render/Solid` har ellipsoid, rundad kon, cylinder, vriden låda och hinna. Varje pixel får formens närmaste punkt längs synlinjen och dess riktning, som ett index i en tabell med 64 riktningar i hjälpbufferten (bit 26–31). `LightPass` ljussätter sådana pixlar efter riktningen. Längs en pixels synlinje är höjden också djupet, så ett litet z-förråd per figur räcker för att runda delar ska möta varandra rätt, och saker som står i rummet ritas med ett djuptest mot bilden.
- **Figurer:** människor och hundar byggs i `art/Figures` av runda former i figurens egen ram (`art/Rig`), åt åtta håll, och ställs i en pose per bildruta. Läget och bildrutan kommer från `SceneBuilder` som till exempel `walk:3`. Varje pose ritas en gång med foten i origo och sparas i `render/FigureCache`, och kopieras sedan in där figuren står.
- **Draken:** `art/DragonArt` ritar hela draken som en bild: kropp, hals till huvudet, käke, svans, ben och vingar. Bilden ritas om i steg om tre steg och sparas däremellan. Siktet avrundas till fyra grader. I luften dras benen in, vingarna slår och svansen sträcks rakt bakåt. En stor skugga på marken visar var den är, och kameran tar med den flygande draken.
- **Elden från luften:** reglerna och bilden räknar var elden når marken med samma funktion (`core.sim.DragonReach.strafeGround`). `render/FireFx` ritar strömmen från munnen ned till marken och det brinnande spåret ur `Scene.AirFire`. Det som räknade drakens höjd som marknivå använder nu markens höjd (`Brain.groundZ`).
- **Kontur och kantljus:** `render/Outline` ljusar figurers kanter mot sol eller måne och mörknar dem lite på dagen. Det som E påverkar får en guldkant.
- **Drakelden:** `render/FireFx` ritar inandningens gnistor, strålen, lågorna på marken, sotet och röken, utan eget tillstånd, ur stegnumret. Varje låga är en mjuk fläck av värme (och rök när den dör) som läggs i en buffert över eldens område. Där lågor överlappar blir elden hetare. Ett virvlande brusfält ger tungor och bolmande moln. Värmen färgas från mörkrött till vitt och läggs över bilden som ljus. En låga längre in i bilden än figuren döljs av henne. `scene/FireGeometry` avgör var elden stoppas, med samma regel som spelet (`core.sim.Los`); ett test kräver att de stämmer överens.
- **Färdiga bilder:** stilla saker ritas en gång och sparas i `render/SpriteCache`, per slag, läge och bildruta i animationen. Ett test kräver att bilden blir densamma med och utan förråden.
- **Fönstret:** varje bildruta ritas i en bild i minnet, och fönstret visar den senast färdiga. Spelslingan väntar alltså aldrig på skärmen. Ett tidigare sätt, att rita direkt i fönstrets skärmbuffert, gav på macOS frysningar på en hel sekund då och då.
- **Effekter:** `Session` gör gnistor, damm och aska av stegets händelser och lägger dem sist i scenen. De påverkar inte spelet. Kameran skakar när draken slår i en sten.

## Ljus, dygn och väder

En bildruta byggs i den här ordningen:

| Steg | Var | Innehåll |
|---|---|---|
| 1 | `scene/Atmosphere` | Scenen får tid på dygnet, väder, ljuskällor och skuggor, som ren data utan fönster |
| 2 | `TexelRaster`, `PixelArt` | Glimtar, golv, väggar, saker och figurer, i djupordning |
| 3 | `FrameComposer.sky` | Himmel med övertoning, stjärnor och moln, eller mörker inomhus, där inget annat ritats |
| 4 | `ShadowPass` | Skuggor under saker, från sol och måne, och skyddet bakom sten mot drakelden |
| 5 | `LightPass` | Ljus per pixel: grundljus för utrymmet och ytans riktning, ljuskällor, markdimma och grässvaj |
| 5b | `Outline`, `FireFx`, `SwingFx` | Figurers kanter, drakens eld och svärdets spår |
| 6 | `Particles` | Regn och stänk, aska, glöd, damm, gnistor och fåglar |
| 7 | `Bloom` | Glöd kring eld, räknad i kvarts upplösning och lagd tillbaka med jämn övergång (bilinjärt), så att den inte syns som rutor. Bilden ritas 12 pixlar utanför det som visas, så att glöden vid kanten aldrig beror på var bilden slutar |
| 8 | `Upscaler` | Förstoring till fönstret |

- **Klockan** räknas ur stegnumret och kartans `day` (`core/model/DaySettings`). Sparade spel och inspelningar får därför rätt tid utan egna fält. Grundkartan börjar klockan 15, och ett dygn tar 72 minuter.
- **Grundljuset** kommer från `scene/EnvironmentBuilder`: en tabell över dygnet ger himmel, sol eller måne och deras riktning. Moln och regn dämpar det. Inomhus är grundljuset svagare och varmare.
- **Ljuskällorna** kommer från `scene/LightBuilder`: facklor, väggfacklor, eldkorgar, ljus, lyktor, ässja, spis, drakeld längs eldkäglan, ljus genom dörrar och fönster från ljusare grannrum, och ett svagt sken kring figuren. Eld fladdrar efter stegnumret och lyser svagare i fullt dagsljus.
- **Ljuset stannar i sitt utrymme.** En ljuskälla lyser bara på pixlar från samma utrymme, så eld i ett rum lyser aldrig på det som syns genom en öppning. Varje ruta om 16 × 16 pixlar räknar högst fyra ljus per utrymme.
- **Skuggor:** en oval under varje sak hamnar bara på ytan den står på. Sol och måne kastar skuggor utomhus, långa i skymningen. Skyddet bakom sten mot drakelden ritas ur samma beräkning som reglerna använder (`core.sim.Los`).
- **Väder per utrymme:** kartan anger `weather` (frö, andel regn, andel moln) och per utrymme `ambience`: `mist`, `ash`, `embers`, `dust` eller inget. Regn faller bara utomhus. Partiklarna har inget eget tillstånd; varje partikels läge räknas ur stegnumret, så allt blir lika vid omspelning.
- **Mörkret är bara för ögat.** Reglerna och fiendernas syn påverkas inte av tid eller väder.
- **Trådar:** ljuset och förstoringen kan delas på flera trådar (`render/Bands`, egenskapen `askvinge.threads`). En tråd är förvalt, eftersom fler trådar gav ojämnare tider per bildruta på macOS. Bilden blir densamma oavsett antal trådar.

## Kartor och sparning

- En karta är en `LevelDef`, sparad som JSON med versionsnummer. Att läsa och skriva en karta ger samma text. Version 2 lade till `day`, `weather` och `ambience`; äldre kartor lyfts automatiskt (`io/Migrations`).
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
| Grafiklyftet: utrymmenas fasta lager ritas i förväg och kopieras in | Golv och väggar rastreras varje bildruta; bara stilla saker sparas som färdiga bilder | Den exakta rastreringen är snabb nog (hela bildrutan 2–5 ms), och utan förberedda lager kan djupordningen inte bli fel |
| Grafiklyftet: fyra trådar | En tråd är förvald | Fler trådar gav enstaka bildrutor på 30–40 ms på macOS |
| Draken ritas om varje bildruta | Draken ritas om var tredje steg och siktet avrundas till fyra grader | Att rita om den varje steg kostade 2 ms och spräckte gränsen på 8 ms med eld; tjugo bilder i sekunden är vanligt för pixelkonst |
