# Testning

```
mvn test              # 166 snabba tester
mvn verify -Pfull     # 169 tester: även långa slumpkörningar och fartmätning
```

Testerna ligger under `src/test/java/org/entos/fairlight/`. De kör spelet utan fönster.

## Vad som prövas

| Slag | Var | Vad det prövar |
|---|---|---|
| Regler | `core/MoveTest`, `HandlingTest`, `CombatTest` | Gå, hoppa, landa, kliva upp, klättra, fallskada. Viktgränserna 10, 25 och 100 kg, knuffa, dra, dörrar, nycklar, regel, tryckplatta, korg. Hugg, vakter, hund, hövding och drakens båda skeden. Drakens klo och svans: varningens längd, att den som springer undan klarar sig, inga slag när huvudet är nere, och att vändningen bestäms halvvägs. Drakens flygning: den lyfter till rätt höjd och går inte att träffa i luften, elden bränner i linjen men inte en bit åt sidan, en sten skyddar bara den som står tätt bakom, en landning på Tyra skadar och kastar ut henne, draken flyger i båda skedena, och sparning mitt i en överflygning ger samma strid |
| Alltid sant | `testkit/Harness` med `core.sim.Invariants` | Kontrolleras efter varje steg i varje test: inget står inuti något fast, inga ogiltiga tal, hälsa inom gränserna, buret högst 25 kg, varje sak på ett ställe |
| Slumpkörning | `core/FuzzTest` | Slumpade knapptryck med fast frö. Den långa körningen är 900 000 steg |
| Kartor | `io/LevelIOTest`, `game/PlaythroughTest` | Kartfilen läses tillbaka oförändrad. Kartgranskningen godkänner grundkartan och hittar trasiga kartor |
| Hela spelet | `game/PlaythroughTest` | En testspelare vinner grundkartan med knapptryck. Den medföljande inspelningen vinner fortfarande |
| Sparning | `io/LevelIOTest` | Spara mitt i spelet, ladda och fortsätt: slutläget är detsamma som utan avbrott |
| Lägen | `game/FlowTest`, `CrossingTest` | Meny, paus, inventory, läsning, förlust, sparning. Byte av utrymme och kamerans glidning |
| Bildens uppbyggnad | `render/StructureTest`, `scene/SceneTest` | Varje sak ritas i en egen färg. Figuren täcks aldrig av en främre vägg, glimtar håller sig inom sina hål, djupordningen har inga ringar |
| Referensbilder | `render/ShotsTest`, `ScreensTest`, `editor/EditorViewTest` | Fasta scener och varje skärmläge jämförs bildpunkt för bildpunkt med sparade bilder. Gården klockan 12 och i regn, köket klockan 19 och fältet klockan 01 |
| Pixelramen | `render/TexelFrameTest`, `UpscalerTest` | Att flytta kameran eller glida i zoom ändrar inte en enda pixel i världen. Bilden blir densamma med och utan förrådet av färdiga bilder. Förstoringen ger jämna pixlar |
| Former | `render/SolidsTest` | Varje rund form hittar samma yta som en långsam sökning längs synlinjen. Tabellen med riktningar, grundljuset för varje riktning, och att delar av en figur möts lika oavsett ordning |
| Elden | `render/FireTest` | Det som stoppar elden i bilden är exakt det som skyddar i reglerna, på ett rutnät av punkter. Elden från luften ritas där reglerna bränner, under hela överflygningen |
| Ljus och skugga | `render/LightingTest` | Figuren syns i varje utrymme mitt i natten under moln: tillräckligt ljus, och minst hälften av pixlarna i hennes kant skiljer sig tydligt från omgivningen. En fackla gör golvet en ruta bort minst dubbelt så ljust, och ljuset avtar. Ljus läcker inte till glimtar. En skugga på ett bord stannar på bordet. Skyddet mot drakelden täcker minst 95 % av den zon reglerna räknar som skyddad. Sparning i skymningen och antal trådar ändrar inte bilden. Marken i brända skogen och på askfältet är ljus och omväxlande nog att läsa mitt i natten under moln |
| Ljud | `audio/AudioTest`, `SoundAnalysisTest`, `DspTest` | Varje händelse har ett ljud eller ett uttalat inget. Svärdet låter efter vad det träffar: trä, sten eller metall. Ljud hamnar på rätt sida och blir svagare på avstånd. Varje variant av varje ljud mäts och prövas mot sin kategori: ljushet, hur länge det klingar, längd, bas och styrka. Metall klingar längre än trä och sten. Filtren, efterklangen och begränsaren. Se [LJUD.md](LJUD.md) |
| Editor | `editor/EditorStateTest`, `EditorPanelTest` | En bana byggd steg för steg i editorn är giltig och går att vinna. Ett torn med trappa går att gå upp i. Ångra och gör om. Varje knapp, lista och fält i panelen |
| Effekter | `game/EffectsTest` | Gnistor, aska, flisor och damm följer händelserna och försvinner av sig själva. Bilden skakar när draken slår i en sten |
| Rörelser | `game/MotionTest` | Benen följer sträckan, och den som går mot en vägg står still. Ett trappsteg glider upp över några steg och foten sjunker aldrig in i det. En vändning går en åttondel i taget. En träff ger en röd ton som tonar bort utan att blinka, och figuren ryggar bort från slaget. Ett långt fall ger en djup landning och en ring av damm. Upplockning böjer figuren och saken flyger till handen. Hugget har nio bildrutor och ett spår. Spår blir kvar i askan |
| Lager | `arch/LayerRuleTest` | Regler, scen och lägen använder inga fönsterbibliotek |
| Fart | `game/PerfTest`, `render/LightCostProbeTest` | Ett simuleringssteg under 0,5 ms, en bildruta under 8 ms (median i det långsammaste utrymmet). Mäter även draken vaken, draken som sprutar eld, draken som flyger över och bränner, och vakter som går, på natten. Senast uppmätt: 0,12 ms och 6,1 ms med draken som sprutar eld, 5,9 ms när den flyger över. Ljuset i värsta fall: 4,4 ms på en tråd |

## Självtest i det riktiga fönstret

Testerna ovan körs utan fönster. Det riktiga fönstret prövas med

```
java -jar target/askvinge.jar --selftest
```

Självtestet öppnar fönstret och skickar tangenter och musklick genom samma lyssnare som en människa använder. Det startar ett spel, går, plockar upp svärdet, hoppar, hugger, öppnar inventory och paus, går in i editorn, klickar på panelens knappar, sätter ut en sak med musen, provspelar med F5, ångrar, och spelar sedan hela genomspelningen i fönstret med åtta steg per bildruta.

Rapporten (`report.txt`) och skärmbilderna hamnar i `askvinge-selftest/`. Programmet avslutas med felkod 0 om allt gick igenom och 1 annars. Sparade spel under testet skrivs till en tillfällig mapp som tas bort efteråt.

Skärmbilderna kräver att terminalen får spela in skärmen (Systeminställningar, Integritet och säkerhet, Skärminspelning). Utan det säger rapporten det, och resten av testet körs ändå.

Fel som uppstår medan spelet körs skrivs till `~/.askvinge/errors.log`, och spelet fortsätter.

## Testspelaren

`testkit/Bot` ser spelets läge men påverkar det bara genom knapptryck, som en människa. Den kan gå till en punkt (med vägsökning runt hinder), plocka upp, slåss och äta. `testkit/BaseRun` är dess väg genom hela grundkartan och `testkit/DragonTactics` dess sätt att möta draken.

Ändras kartan så att vägen inte längre fungerar säger testet var testspelaren fastnade, med koordinater.

## Referensbilder

Bilderna ligger i `src/test/resources/golden/`. När en bild avviker skrivs faktisk bild, förväntad bild och skillnaden till `target/golden-diff/`, med en sida `index.html` som visar dem bredvid varandra.

Efter en avsedd ändring av bilden:

```
mvn test -Dgolden.update=true                       # skriv om alla
mvn test -Dgolden.update=true -Dgolden.only=font    # bara en
```

Titta på de ändrade bilderna i git innan de checkas in. Samma flagga skriver om kartfilen och den medföljande inspelningen när `BaseLevel` har ändrats. Kör testerna en gång till efteråt, utan flaggan.

Bilderna blir lika på alla maskiner eftersom texten ritas med spelets egen punktfont, och animation, fladder, moln och partiklar följer stegnumret, inte klockan. Allt som avgör en pixels färg räknas med heltal, fasta tabeller eller `StrictMath`.

## Galleri

Varje testkörning skriver bilder till `target/gallery/`:

- `space_<utrymme>_12.png`, `_19.png`, `_01.png`: varje utrymme i grundkartan mitt på dagen, i skymningen och på natten
- `weather_C.png`, `weather_F2.png`: regn på borggården och morgondimma på granstigen
- `things.png`: alla saker och figurer med namn och vikt
- `figures.png`: Tyra, vakterna, hövdingen och hundarna i alla poser och åt alla håll: hugget i nio bildrutor, träff, landning, hopp, fall, upplockning, äta, dricka, brunnen, dörren, klättring, trappor, knuffa och dra
- `dragon_poses.png`: drakens alla lägen, med klons och svansens varning och slag, och flygningens lyft, svävning, överflygning och landning
- `dragon_fire_day.png`, `dragon_fire_night.png`: elden som bryts mot en sten
- `dragon_fire_air_day.png`, `dragon_fire_air_night.png`: elden från luften och det brinnande spåret
- `screen_*.png`: titel, spel och inventory

## Lyssningssida

Varje testkörning skriver `target/sounds/index.html`. Där finns varje ljud i spelet med vad det föreställer, kategori och mätvärden. Det går att spela varje variant av ljudet och, bredvid, ljudet som spelades före omgörningen. Ljuden ligger som WAV-filer i `target/sounds/new/` och `target/sounds/old/`. Analysen av varje ljud står i [LJUD.md](LJUD.md).

## Se spelet spelas

```
java -jar target/askvinge.jar --demo
```

visar testspelarens genomspelning i fönstret.
