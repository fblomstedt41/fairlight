# Askvinge

Ett isometriskt äventyrsspel i Java. Tyra, en kolares dotter, tar sig genom borgen Korpnäs för att möta draken Askvinge på fältet norr om borgen. Kartan har 20 utrymmen: skog, porthus, borggård, sal, kök, källare, smedja, kapell, två torn med en murgång emellan, och askfältet.

Spelet är ett eget verk. Karta, berättelse, figurer, bilder och ljud är gjorda för det här projektet, och alla bilder och ljud räknas fram av koden. Texterna i spelet är på engelska.

Bilden är pixelkonst med ljus per pixel: facklor, eldkorgar och drakeld lyser och fladdrar, saker kastar skuggor, och tiden går från eftermiddag genom skymning till natt med måne och stjärnor. Utomhus regnar det ibland, dimma ligger i skogen och aska driver över fältet. Figurerna och draken är byggda av runda former och rör sig i egna rörelser åt åtta håll, och drakens eld bryts synligt mot stenar. Allt ritas i datorns minne utan grafikkort.

## Köra

Kräver Java 17 eller senare och Maven.

```
mvn package
java -jar target/askvinge.jar
```

| Flagga | Verkan |
|---|---|
| `--demo` | Visar den medföljande genomspelningen, där en testspelare vinner hela spelet på drygt tre minuter. Esc avbryter och lämnar över styrningen. |
| `--level fil` | Startar med en egen karta i stället för grundkartan. |
| `--replay fil` | Spelar upp en inspelning. |
| `--mute` | Startar utan ljud. |
| `--selftest` | Provkör det riktiga fönstret: tangenter, mus, editorn, provspelning och hela genomspelningen. Skriver en rapport och skärmbilder till mappen `askvinge-selftest/` och avslutar med felkod 0 om allt gick igenom. Ett fönster visas under ungefär en minut. |

Sparade spel och egna kartor hamnar i `~/.askvinge/`.

## Styrning

| Handling | Knapp |
|---|---|
| Gå | Piltangenter eller WASD |
| Springa | Håll Skift |
| Hoppa, klättra upp på en kant | Mellanslag |
| Hugga | J eller X |
| Plocka upp, öppna, läsa, dricka ur brunnen | E |
| Greppa och dra något tungt | Håll E och gå bakåt |
| Knuffa | Gå emot saken |
| Välja plats | 1–5 |
| Äta eller dricka det valda | R |
| Släppa det valda | Q |
| Inventory och dagbok | I eller Tabb |
| Paus | Esc eller P |

Piltangenterna följer världens axlar: upp går uppåt höger på skärmen, höger går nedåt höger. Två knappar samtidigt ger rakt upp, ned eller åt sidan.

## Regler i korthet

- **Vikt styr allt.** Det som väger högst 10 kg går att plocka upp. Du bär högst 25 kg på fem platser. Det som väger högst 100 kg går att knuffa och dra. Tyngre saker står där de står.
- **Tung last märks.** Över 12,5 kg kan du inte springa och hoppar kortare.
- **Rummet är bilden.** Du ser utrymmet du står i. Går du över en kant glider bilden till nästa.
- **Fiender stannar i sitt utrymme.** En dörr är en flyktväg.
- **Bröd ger 5 i hälsa, dryck 8.** Brunnen på gården fyller alltid upp till 10.
- **Draken tar bara skada när huvudet ligger mot marken.** Medan huvudet är uppe slår den med klon mot den som står framför och med svansen mot den som står bakom. Varje slag varnar först: tassen lyfts eller svansen spänns.
- **Draken flyger.** Den lyfter och svävar en sekund vänd längs en linje genom där du står; linjen glöder svagt på marken. Sedan flyger den över och bränner linjen ovanifrån. Kliv åt sidan. En sten skyddar bara den som står tätt bakom den. Efter landningen vilar den med huvudet nere.

Hela innehållet, med karta, lås, föremål och tal, står i [docs/SPELINNEHALL.md](docs/SPELINNEHALL.md).

## Redigeringsläget

Välj Level editor i menyn. Där bygger du utrymmen, öppningar, saker, fiender och mekanismer med musen, och provspelar med F5. Ett reglage visar rummet vid valfri tid på dygnet. Se [docs/EDITOR.md](docs/EDITOR.md).

## Testa

```
mvn test              # snabba tester, några sekunder
mvn verify -Pfull     # allt, även långa slumpkörningar och fartmätning
```

Testerna kör samma spel som fönstret, utan fönster. Bland dem finns en testspelare som vinner hela spelet med knapptryck, och referensbilder av varje skärmläge. Se [docs/TESTNING.md](docs/TESTNING.md).

Efter en testkörning finns bilder av alla utrymmen klockan 12, 19 och 01, av regn och dimma, av alla saker och av skärmarna i `target/gallery/`.

## Vad som är prövat och inte

Prövat genom automatiska tester (135 snabba, 138 med de långa; alla gröna vid senaste körning):

- reglerna för rörelse, vikt, dörrar, mekanismer, strid och drake,
- att hela spelet går att vinna från start till slut,
- att sparning och omspelning ger exakt samma spel,
- att varje utrymme ritas utan fel i djupordningen och att figuren aldrig skyms av en främre vägg,
- att figuren syns i varje utrymme mitt i natten, att ljus inte läcker mellan utrymmen, att skyddet mot drakelden syns där reglerna säger, och att kameran aldrig får pixlarna att glida,
- att varje händelse har ett ljud, att svärdet låter efter vad det träffar, och att varje ljud håller måttet för vad det föreställer: ljushet, klang, längd och styrka (se [docs/LJUD.md](docs/LJUD.md)),
- varje knapp, lista och fält i editorns panel, och att ett torn byggt i editorn går att gå upp i.

Prövat i det riktiga fönstret med `--selftest`:

- att fönstret öppnas i rätt storlek och ritar i ungefär 60 bildrutor per sekund, med 4 ms per bildruta i mitten av fördelningen,
- att tangenter och mus når spelet och editorn,
- att ljudkortet öppnas,
- att hela genomspelningen går igenom alla 18 utrymmen på vägen och slutar på segerskärmen.

Inte prövat av en människa:

- **Känslan.** Hur styrningen, kameran och ljudet upplevs.
- **Svårighetsgrad och speltid.** Testspelaren vet vägen och duckar felfritt. Talen för skada, hälsa och tider är satta på papper.

## Mer att läsa

- [docs/KONSTRUKTION.md](docs/KONSTRUKTION.md): hur koden är uppbyggd
- [docs/TESTNING.md](docs/TESTNING.md): vilka tester som finns och hur referensbilder byts
- [docs/EDITOR.md](docs/EDITOR.md): redigeringsläget
- [docs/SPELINNEHALL.md](docs/SPELINNEHALL.md): karta, föremål, fiender och tal
- [docs/INFORANDEPLAN.md](docs/INFORANDEPLAN.md): planen som bygget följde
- `docs/arkiv/`: dokument från den tidigare motorn
