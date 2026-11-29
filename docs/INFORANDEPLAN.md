# Införandeplan: från ofärdig motor till komplett, testat spel

## Bakgrund

Projektet i `fairlight/` är i dag en ofärdig motor: 67 Java-filer, 8 333 rader, inga tester. Det går inte att spela. Hoppet låser figuren, rumsbytet studsar fram och tillbaka, väggar ritas på annan plats än där de står, och det finns varken motståndare, strid, ljud, sparning, editor eller mål.

Målet är ett färdigt spel som går att spela från start till seger, med en konstruktion som går att lita på: reglerna ska kunna prövas utan fönster, hela äventyret ska kunna spelas igenom automatiskt, och bilden ska kunna granskas mot sparade referensbilder.

Arbetet är stort. Det motsvarar att skriva om nästan all kod och lägga till lika mycket till. Därför är det delat i nio faser som var och en slutar med något du kan köra.

## Beslut som planen bygger på

Fattade av dig 2026-11-28:

| Område | Beslut |
|---|---|
| Kodbas | Ny regelkärna i ett nytt, testat paket utan grafikberoenden. Det som fungerar återbrukas. Gammal kod tas bort efter hand. |
| Sikt | Bilden är låst till det utrymme figuren står i. Vid kanten glider kameran till nästa utrymme. Figuren behåller sin plats i världen. |
| Främre väggar | De två väggarna närmast betraktaren antyds bara, med låg sockel och dörrkarmar. De två bakre ritas hela. |
| Vikt | Plocka upp högst 10 kg per sak, bära högst 25 kg, knuffa högst 100 kg. Tyngre är orubbligt. |
| Föremål | Nycklar, pergamentrullar, bröd och dryck. |
| Strid | Närstrid med svärd. Vakter, fiender och en drake. |
| Perspektiv | Kameran väljer zoom efter utrymme och zoomar ut när något stort måste synas helt. |
| Bild och ljud | Skapas av kod, utbytbart mot handgjort senare. |
| Omfång | Cirka 20 utrymmen, 30–45 minuters spel. |
| Editor | Ett redigeringsläge i spelet, med direkt växling till spelläge. |

Mina egna utfyllnader, som du kan ändra:

- **Spelet är ett eget verk med arbetsnamnet Askvinge.** Egen karta, egen berättelse, egna figurer och bilder. Paketnamnet i koden lämnas orört, men namnet i fönster och meny byts.
- **Texterna i spelet är på svenska.**
- **Volymgränsen i inventory tas bort.** Vikt och fem platser räcker.
- **Spelet får mål, förlust, paus och sparning**, eftersom inget av det finns i dag.
- **Väderstreck följer bilden.** Norr är uppåt höger på skärmen, alltså lägst Y. De bakre väggarna är då norr och väst, de främre syd och öst.

### Rättelse: hur mycket en vägg döljer

Jag har tidigare sagt att en vägg döljer golvet bakom sig till dubbla sin höjd. Det stämmer inte för dagens kod. Där är en höjdenhet 20 bildpunkter och en golvruta 40 × 20, och då döljer väggen golv till ett djup lika med sin höjd. Exemplen i `docs/FAIRLIGHT_ORIGINAL_KLON_OCH_ISOMETRI.md` är alltså fel: över en vägg på 3 syns 17 av 20 enheter, inte 14, och en dörr på 2 visar 2 enheter golv, inte 4. Dokumentet rättas i fas 0.

Det nya spelet får en skala där regeln om dubbla höjden faktiskt gäller:

| Mått | Värde |
|---|---|
| Logisk bild | 640 × 360 bildpunkter, visad i dubbel storlek i ett fönster på 1280 × 720 |
| En golvruta | 64 × 32 bildpunkter vid zoom 1 |
| En höjdenhet | 64 bildpunkter |
| Projektion | skärmX = (x − y) · 32, skärmY = (x + y) · 16 − z · 64 |
| Figuren | en halv ruta bred, en höjdenhet hög |

## Konstruktion

### Lager

Tre lager går att köra utan fönster: reglerna (`core`), vad som ska ritas och i vilken ordning (`scene`) och spelets lägen (`game`). Fönster, bild och ljud ligger utanför. Testerna kör därför exakt samma spel som fönstret gör.

Allt ligger under `src/main/java/org/entos/fairlight/`. Beroenden går bara nedåt i tabellen.

| Paket | Innehåll |
|---|---|
| `app` | `Main`, `GameWindow`, `GameLoop`, `KeyboardInput`, `MouseInput`, `ReplayPlayer` |
| `editor` | `EditorState`, verktyg, `Picking`, `EditorOverlay`, sidopanel |
| `audio` | `Synth`, `SoundBank`, `AudioDirector` (händelse till ljud), `AudioSink` med `JavaSoundSink` och `NullSink` |
| `render` | `Renderer` (scen till `Graphics2D`), `IdBufferRenderer`, `SpriteCache`, `BitmapFont`, `ui.Hud`, `ui.Menus` |
| `art` | `BoxPainter`, `TilePainter`, `FigurePainter`, `Palette`: bildgeneratorerna |
| `game` | `Session` (simulering, kamera, händelser), `GameFlow` (meny, spel, paus, inventory, läsning, förlust, seger, redigering) |
| `io` | `Json`, `LevelIO` med `Migrations`, `SaveIO`, `ReplayIO` |
| `scene` | `Projection`, `Camera`, `CameraDirector`, `SceneBuilder`, `DepthSorter`, `WallPresentation`, `GlimpseBuilder` |
| `core.sim` | `Simulation`, `InputFrame`, `MoveResolver`, `WallGeometry`, `Handling`, `Interaction`, `Mechanisms`, `Membership`, `Combat`, `Ai`, `Rng`, `Invariants` |
| `core.level`, `core.save` | `WorldFactory`, `LevelValidator`, `ReachabilityGraph`, `WorldSnapshot`, `StateHash` |
| `core.model`, `core.def`, `core.event`, `core.geom` | `World`, `Space`, `Wall`, `Opening`, `Body`, `Door`, `Trigger`, `Inventory`; `Catalog`, `Archetype`, `Rules`; `GameEvent`; `Point3D`, `Bounds3D` |

`core`, `scene` och `game` får inte använda `java.awt` eller `javax.swing`. Ett test läser källfilerna och fäller bygget om de gör det.

### Vad som händer med dagens kod

| Dagens kod | Öde |
|---|---|
| `core/Point3D`, `core/Bounds3D` | Flyttas till `core.geom` och får överlappstest |
| `graphics/viewport/Viewport.java` | Blir `scene.Projection` med den nya skalan och en omvänd funktion för editorns muspekare |
| `core/config/GameConfig.java` | Blir `io.Json` |
| `core/display/Display.java`, `GameLoop.java` | Blir `app.GameWindow` och `app.GameLoop`, med vila mellan bildrutor |
| `input/InputManager.java` | Ersätts av `KeyboardInput`, som lämnar en färdig `InputFrame` per steg |
| `FairlightGame.java`, `entities/`, `world/`, `inventory/`, `ui/`, övriga `graphics/`, `tools/` | Tas bort när fas 1 är klar |
| `resources/sprites`, `data`, `levels` | Tas bort när genererad bild och ny karta finns |
| `docs/` (41 filer) | Flyttas till `docs/arkiv/`. Nya skrivs: konstruktion, testning, editor, spelinnehåll |

### Kärnmodellen

- **Allt är lådor.** Figurer, möbler, föremål och väggar är lådor med plats, mått och vikt i kilo.
- **Utrymmen är rektanglar som ligger kant i kant** i samma världskoordinater, med golvhöjd och takhöjd. Tornvåningar ligger staplade.
- **Väggen ägs av världen, inte av ett rum.** Den står på den delade kanten och har en lista öppningar: dörrhål, dörr eller fönster.
- **Golvet är också en skiva med öppningar.** Det behövs för källarluckan och för trapphålen i tornen.
- **En öppning beskrivs en gång.** `WallGeometry.solidPieces` ger väggen eller golvet minus öppningarna som en lista lådor. Samma lista används av kollision, ritning och sikt, så de kan inte bli oense.
- **En stängd dörr är en låda** som fyller öppningen. Den öppnas av en nyckel, av en regel på ena sidan eller av en mekanism.
- **Mekanismer är en utlösare kopplad till en dörr.** Utlösaren är vikt på en yta (tryckplatta, korg) eller ett handgrepp (regel, lucka). Verkan är att öppna, stänga eller låsa upp för gott.
- **Koordinater ligger på ett rutnät om 1/16 ruta**, och beräkningarna använder bara ordnade samlingar. Samma indata ger då samma spel varje gång.

### Ett steg i simuleringen

`Simulation.step(InputFrame)` körs 60 gånger per sekund, i denna ordning:

1. Spelarens knappar blir en avsikt.
2. Fienderna väljer avsikt, i id-ordning.
3. Handlingar: hugg, plocka upp, släpp, använd, dörrar, mekanismer.
4. Rörelse för varje låda: tyngdkraft, sedan led X, led Y, led Z var för sig.
5. Vilket utrymme varje låda tillhör.
6. Regler: död och seger.
7. Kontroll av det som alltid ska gälla (se Testning).
8. Stegets händelser lämnas ut.

**Rörelsen prövas ett led i taget.** Lådan dras ut längs förflyttningen, närmaste hinder hittas och lådan stannar kant i kant. Det löser hoppfelet i dagens `Player.java`, där hela förflyttningen godkänns eller nekas på en gång.

- **Kliva upp:** ett hinder som är högst 0,25 över fötterna kliver figuren upp på.
- **Klättra:** en kant upp till 1,0 över fötterna tar figuren sig upp på med hoppknappen.
- **Knuffa:** väger hindret högst 100 kg flyttas det, långsammare ju tyngre. Det som står ovanpå följer med.
- **Dra:** håller spelaren greppknappen och backar följer saken med. Det gör att inget kan knuffas fast för gott.
- **Knuffbara saker stannar i sitt utrymme** och kan inte ställas i en dörröppning eller på en trappa.
- **Landa:** kontakt nedåt ger händelsen `Landed` med fallhöjd, som styr fallskadan.

**Tillhörighet med marginal.** En låda stannar i sitt utrymme tills mittpunkten är 0,25 utanför kanten. Det ger en halv rutas tröghet, så bilden växlar inte fram och tillbaka på tröskeln. Ankomstpunkter och utlösarzoner försvinner helt.

**Händelser.** Kärnan vet inget om ljud. Den lämnar en lista händelser per steg (`Landed`, `PickedUp`, `DoorOpened`, `Hit`, `SpaceChanged` och så vidare). `Session` skickar dem vidare till ljud, effekter och gränssnitt, och testerna läser samma lista.

### Bilden

**Djupordning.** `DepthSorter` jämför lådor parvis: en låda ritas före en annan om den ligger helt bakom på något av de tre leden. Paren sorteras sedan topologiskt. Det gäller oavsett storlek, så en drake är bara en stor låda. Tre lådor kan i sällsynta fall bilda en ring; då delas den största i skivor och sorteringen görs om. En räknare för olösta ringar ska alltid vara noll i testerna.

**Väggregeln.** `WallPresentation` avgör per vägg utifrån det utrymme figuren står i:

- kanterna med lägst X och lägst Y ritas hela,
- kanterna med högst X och högst Y ritas som en sockel 0,2 hög, med dörrkarmar i full höjd.

Sockeln döljer 0,4 rutor golv. Inget som kan plockas upp läggs därför närmare en främre kant än 0,5.

**Glimtar.** För varje dörr och fönster i en bakre vägg ritas grannutrymmets golv och innehåll, klippt till hålets form och i mörkare färger. Bara ett utrymme djupt. En öppen sida mot ett bakre grannutrymme, som mellan två skogsdelar, räknas som en öppning i full bredd.

**Kameran.** `CameraDirector` räknar varje steg ut vad som måste synas:

1. Zoomen väljs så att utrymmet ryms, inom gränser för utrymmets typ.
2. Zoomen sänks ytterligare tills allt som är märkt "måste synas" ryms, till exempel draken.
3. Kameran centreras på figuren men stannar vid utrymmets kanter. Ryms utrymmet helt står bilden still.
4. Läge och zoom glider mjukt mot målet.

Rumsbytet kräver ingen egen kod: när figuren byter utrymme flyttas bara målet, och kameran glider dit, även uppåt och nedåt i tornen. Zoomen vid draken fungerar på samma sätt.

**Skärpa.** Pixelgrafiken ritas i hel förstoring och skalas ned en gång till aktuell zoom. Om det blir för långsamt låses vilozoomen till hela tal.

### Fiender och strid

- **Tillstånd:** vilar, upptäcker, jagar, hugger (ansats, träff, återhämtning), återvänder. Skadad och död bryter in.
- **Uppfattning:** en fiende ser figuren när de är i samma utrymme och inom räckhåll. Fienden lämnar inte sitt utrymme, så en dörr är en flyktväg.
- **Träff:** under träffögonblicket är träffytan angriparens låda förlängd framåt. Varje hugg träffar ett mål en gång.
- **Knuff bakåt:** en fartstöt som den vanliga rörelsen tar hand om. Draken är för tung för att knuffas.
- **Draken består av delar:** kropp (fast, osårbar), huvud (sårbart när det är sänkt), svans och eldkägla. Den följer ett schema med fasta tider.
- **Skydd:** eld skadar inte den som har en sten mellan sig och drakens huvud.
- **Inget är slumpat i fiendernas beteende.** Alla tider är fasta, så varje strid går att spela om exakt.

### Editorn

- **Samma modell och samma ritning som spelet.** Editorn ändrar kartans beskrivning, och spelets egen ritkod visar den, med rutnät och markeringar ovanpå. Alla väggar visas som socklar.
- **Verktyg:** utrymme, vägg, öppning, sak, fiende, mekanismkoppling, startplats och mål. Egenskaper som vikt och nyckel ställs i en sidopanel.
- **Musen:** skärmpunkten räknas om till en golvruta. För saker väljs den främsta under pekaren.
- **Ångra:** varje ändring sparar en kopia av kartan. Kartan är några kilobyte, så det är billigt.
- **Provspela:** en knapp granskar kartan, startar spelet från den och går tillbaka till editorn med Esc.
- **Granskning före sparning:** fel i uppbyggnaden stoppar sparningen. Att något inte går att nå blir en varning under arbetet.
- **Filformat:** JSON med versionsnummer och fast fältordning, så att läsa och spara ger samma fil.

### Sparning

Ett sparat spel innehåller kartans namn, stegnummer och läget för allt rörligt: platser, hälsa, dörrar, mekanismer, fiendernas tillstånd, inventory och lästa rullar. Tre platser, och automatisk sparning vid varje byte av utrymme. Vid förlust fortsätter spelet från senaste sparning.

## Spelet i korthet

Hela innehållet står i bilagan sist. Det ska sparas som `docs/SPELINNEHALL.md` i fas 0.

- **Berättelse:** Tyra, en kolares dotter, hittar ett brev i skogen söder om borgen Korpnäs. Draken Askvinge har bränt åkrarna i norr, och borgens vakter är nu tomma rustningar fyllda med aska. Enda vägen till fältet går genom borgen.
- **Mål:** besegra Askvinge på fältet. **Förlust:** hälsan tar slut.
- **Karta:** 20 utrymmen. Fyra skogsdelar, porthus, borggård, sal, kök, källare, smedja, kapell, portgång, rustkammare, klocktorn i tre våningar, murgång, vakttorn i två våningar och askfältet.
- **Lås:** fyra nycklar och fem mekanismer (tryckplatta, lucka, korg med motvikt, regel, fallgaller).
- **Sex ställen där vikt löser något:** tunna på tryckplatta, låda bort från lucka, fat ur en rad, bänk under en nisch, 15 kg i en korg, stenblock som skydd mot eld.
- **Fiender:** 7 askhundar, 9 askknektar, en hövding och draken.
- **Drakmötet:** kameran zoomar ut till 0,5 så att hela fältet och hela draken syns. Tyra blir då ungefär 16 × 32 bildpunkter.

Tiderna, skadorna och avståndet på 30–45 minuter är räknade på papper och inte spelade. De justeras i fas 8.

## Testning

Allt körs med `mvn test` (snabbt) och `mvn verify -Pfull` (allt). `pom.xml` får `maven.compiler.release` 17, låst surefire och körning utan fönster.

| Slag | Vad det prövar |
|---|---|
| Regeltester | Landning, kliva upp, klättra, hörn, viktgränserna 10, 25 och 100 kg, väggbitar, tillhörighet, mekanismer, stridens tider, djupordning för par, projektion fram och tillbaka |
| Lägestabell | Varje läge i `GameFlow` mot varje knapp: meny, spel, paus, inventory, läsning, förlust, seger, redigering |
| Scenarier | En liten värld byggs i koden, knapptryck matas in steg för steg, och tillstånd och händelser kontrolleras. Exempel: 120 steg på en tröskel ger högst ett byte av utrymme |
| Alltid sant, varje steg i varje test | Inget står inuti något fast. Inga ogiltiga tal. Hälsa inom gränserna. Buret högst 25 kg. Varje föremål finns på exakt ett ställe. Två körningar ger samma resultat |
| Slumpkörning | Slumpade knapptryck med fast frö, 100 000 steg per utrymme |
| Kartgranskning | Väggar på kanter, öppningar inom väggar, inget överlappar från start. Varje utrymme, varje nyckel och målet går att nå i rätt ordning, med hänsyn till mekanismer och vikter |
| Hela spelet | En testspelare vinner spelet utan fönster. Den följer ett manus med kommandon som "gå till", "knuffa till" och "hugg tills död", ser spelets läge men påverkar det bara genom knapptryck. Inspelningen körs om som skydd mot försämringar och kan visas med `--replay` |
| Alternativa vägar | Pall i stället för bänk, pallar i stället för lod, tillbaka upp i vakttornet med lådan |
| Sparning | Spara vid steg T, ladda och fortsätt: slutläget är detsamma som utan avbrott |
| Referensbilder | Fasta scener ritas till en bild i minnet och jämförs med sparade bilder |
| Bildens uppbyggnad | Varje sak ritas i en egen färg i en dold bild. På ett rutnät över varje utrymme kontrolleras att figuren aldrig täcks av en främre vägg, att glimtar håller sig inom sina hål, och att det som ska synas genom ett fönster faktiskt syns (fältnyckeln från köket) |
| Ljud | Varje händelse har ett ljud eller ett uttalat "inget". Ljuden är inte tysta, klipper inte och blir lika varje gång |
| Fart | Simuleringssteg högst 0,5 ms vid 200 lådor, ritning högst 8 ms, ingen fil läses efter start |

**Referensbilderna görs lika på alla maskiner** genom egen punktfont i stället för systemfont, animation som följer stegnumret i stället för klockan, och fasta frön i bildgeneratorerna. När en bild avviker skrivs faktisk bild, förväntad bild och skillnaden till `target/golden-diff/`. En referens byts med en flagga och granskas som bild i git.

**Ett galleri** skrivs till `target/gallery/` med varje utrymme, varje bild och varje skärmläge, så att du kan bläddra igenom allt utan att spela.

## Faser

Varje fas slutar med något du kan köra och en namngiven uppsättning tester som går igenom. Det tekniskt svåraste ligger tidigt.

| Fas | Mål | Huvudarbete | Klar när |
|---|---|---|---|
| 0 | Testgrund | `pom.xml`, paketstomme, `InputFrame`, testramverk, bildjämförare, punktfont, importregeln. Bilagan sparas i `docs/`, analysdokumentet rättas, gamla dokument arkiveras | `mvn test` är grön med ett test av varje slag |
| 1 | Gå och hoppa | Modell, `MoveResolver`, enkla lådbilder, `Projection`, nytt fönster. Gammal kod tas bort | Figuren går, hoppar, klättrar och landar på lådor i ett utrymme |
| 2 | Utrymmen och bild | Väggar, golv och öppningar, tillhörighet, `DepthSorter`, väggregeln, glimtar, kamera, skärpa | Tre utrymmen, från litet rum till gård och en våning upp: bilden glider och zoomar, och figuren skyms aldrig |
| 3 | Saker | Vikt, knuffa, dra, plocka upp, släppa, dörrar, nycklar, mekanismer, rullar, mat, fallskada, gränssnitt, lägen | En liten bana med nyckel, tryckplatta, dörr och mål går att vinna |
| 4 | Bevis | Kartfil, kartgranskning, sparning, testspelare, inspelning | Testspelaren vinner den lilla banan utan fönster |
| 5 | Strid | Fiender, tillstånd, hugg, knuff bakåt, drakens delar och schema, inramning av stora varelser | Testspelaren besegrar en knekt och en provdrake |
| 6 | Editor | Verktyg, mus, ångra, provspela | Den lilla banan byggs om i editorn och vinns |
| 7 | Bild och ljud | Generatorer, ljudsyntes, koppling händelse till ljud | Galleriet saknar platshållare |
| 8 | Innehåll | Hela kartan skrivs en gång som kod och sparas som kartfil, som sedan går att ändra i editorn. Avvägning, paketering | Hela spelet vinns av testspelaren och av dig |

Fas 7 kan löpa parallellt från fas 2, eftersom bild och ljud ligger bakom egna gränssnitt.

## Risker

| Risk | Hur planen begränsar den |
|---|---|
| Kollision i hörn och kanter | Ett led i taget, kontroll varje steg, slumpkörning, och felande lägen sparas så att de går att ladda |
| Ringar i djupordningen | Exakt parregel, delning av största lådan, räknaren ska vara noll; prövas i fas 2 med en låda i drakstorlek |
| Referensbilder skiljer mellan maskiner | Egen font, få referensbilder; kontrollen av bildens uppbyggnad bär huvudvikten |
| Skalning vid zoom blir långsam | Mäts i fas 2, med heltalszoom som reserv |
| Omfånget (editor, generatorer, karta) | Enkla lådbilder duger tills fas 7, editorn delar ritkod med spelet, kartan görs sist |
| Testspelarens manus går sönder när kartan ändras | Kartgranskningen bevisar vinnbarhet oberoende av manuset, och manuset anger mål med namn, inte koordinater |
| Spelet är obalanserat eller fel långt | Talen ligger i en regelfil, inte i koden; testspelaren mäter tid och kvarvarande hälsa |
| Genererad bild blir för enkel | Bild och ljud ligger bakom gränssnitt, så handgjort material kan läggas in utan kodändring |

## Arbetsgång

- **Gren:** arbetet görs på en ny gren utgående från `feature/render-try-n-error`.
- **Commit:** jag föreslår en commit per fas när fasens tester går igenom, utan push. Det gäller bara om du godkänner det här.
- **Avstämning:** efter fas 2 bör du titta på bilden och kameran, eftersom känslan avgörs där.

## Så provar du

- `mvn test` kör de snabba testerna, `mvn verify -Pfull` kör allt inklusive hela genomspelningen.
- `java -jar target/<spelet>.jar` startar spelet. `--replay <fil>` visar testspelarens genomspelning i fönstret.
- `target/gallery/` innehåller bilder av alla utrymmen, figurer och skärmlägen.
- `target/golden-diff/index.html` visar avvikande referensbilder sida vid sida.

---

