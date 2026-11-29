# Spelanalys ur fem roller

**Datum:** 2026-11-28
**Analyserad version:** grenen `feature/render-try-n-error`, commit `db3164a`, med nivån `castle.json` som spelet laddar i dag.

Det här dokumentet bedömer Fairlight-klonen som *spel*, inte som kodbas. Fem roller tittar på samma underlag och svarar på var sin fråga. Sist finns en sammanvägning och en föreslagen arbetsordning.

## Kort slutsats

Projektet är i dag en motorprototyp, inte ett spel. Man kan gå runt i tre rum och plocka upp en kista, men det finns inget mål, inget hot och inget att använda föremål till.

Fem fel gör dessutom att en vanlig spelomgång går sönder: vid första hoppet, när man håller nere I, när man stannar i en dörr, när man väljer Quit och redan i valet av startrum. Det allvarligaste är att ett enda hopp låser spelaren för gott. Alla fem rollerna landar i samma råd: laga de fem felen och bygg sedan *en* komplett spelslinga i tre rum, innan fler system eller fler rum läggs till.

## Så gjordes analysen

- **Kodläsning** av spellogik, nivådata, gränssnitt och rendering.
- **Simulering utan grafik:** spelets egna klasser för värld, spelare och kollision kördes bildruta för bildruta med samma ordning som i `FairlightGame.updateGame()`. Resultat därifrån är märkta *simulerat*.
- **Granskning av bildfilerna** i `src/main/resources/sprites/`.

Spelet har inte startats med fönster. Påståenden om hur något *ser ut* på skärmen bygger därför på kod och bildfiler och är märkta *läst i koden*.

## Underlag: vad som händer när man spelar

### Fel som stoppar spelet

| Vad händer | Orsak | Belagt |
|---|---|---|
| **Ett hopp låser spelaren.** Efter hoppet blir figuren hängande strax över golvet (höjd 0,02 rutor) och kan varken landa eller gå. Enda vägen ut är Esc och omstart. | Position uppdateras allt-eller-inget. Det sista fallsteget skulle hamna under golvet och underkänns av rumsgränsen, så villkoret `z <= 0` nås aldrig. Se [Player.java:114-177](../src/main/java/org/entos/fairlight/entities/Player.java#L114-L177). | Simulerat |
| **Spelet startar i fel rum.** Man börjar i det tomma West Chamber, inte på borggården. | Rummen ligger i en `HashMap` och "första rummet" plockas ur den, så ordningen i JSON-filen spelar ingen roll. Se [World.java:99](../src/main/java/org/entos/fairlight/world/World.java#L99). | Simulerat |
| **Rumsbyten flimrar.** Släpper man tangenten i samma ögonblick som man byter rum, växlar spelet rum 60 gånger per sekund tills man rör sig igen. | Ankomstpunkten i varje rum ligger inuti rummets egen utgångszon. Se `transitions` i [castle.json](../src/main/resources/levels/castle.json). | Simulerat |
| **Inventariet flimrar.** Håller man nere I öppnas och stängs rutan varannan bildruta, och slutläget blir slumpmässigt. | Både öppna och stänga läser "tangent nere" i stället för "tangent nyss nedtryckt". Se [FairlightGame.java:137](../src/main/java/org/entos/fairlight/FairlightGame.java#L137) och [rad 399](../src/main/java/org/entos/fairlight/FairlightGame.java#L399). | Läst i koden |
| **Quit i menyn fungerar inte.** Menyn visar två val men logiken räknar med tre. Valet "Quit" gör ingenting; avslut ligger på ett tredje, osynligt val. | Se [FairlightGame.java:114-126](../src/main/java/org/entos/fairlight/FairlightGame.java#L114-L126) och [GameUI.java:279](../src/main/java/org/entos/fairlight/ui/GameUI.java#L279). | Läst i koden |

### Sådant som saknas eller inte gör det som utlovas

| Område | Läge | Belagt |
|---|---|---|
| Mål och slut | Inget mål, ingen vinst, inget sparläge. | Läst i koden |
| Liv | Livmätaren står alltid på 100/100. Inget i spelet anropar skada eller läkning, och det finns inga fiender eller faror. Game Over kan alltså inte inträffa. | Läst i koden |
| Plocka upp | E i närheten av kistan lägger *hela kistan* i inventariet, som "CHEST_WOOD". Kistan går inte att öppna. | Simulerat |
| Släppa och använda | Finns inte. Koden för att ställa ner ett föremål anropas aldrig. | Läst i koden |
| Klättra | Tunnan och stolen är märkta som klättringsbara, vilket i praktiken betyder att man går rakt igenom dem på golvnivå. | Simulerat |
| Knuffa | Koden finns, men inget föremål i den laddade nivån är knuffbart. | Simulerat |
| Dörrar | Kollisionen bryr sig inte om väggöppningar. Västra dörren fungerar bara för att utgångszonen sticker in en ruta i rummet. | Läst i koden, simulerat |
| Östra väggen | Borggården och hallen saknar dörr mellan sig. Går man nära östväggen *var som helst* flyttas man genom den solida väggen till hallens mitt. | Simulerat |
| Tornet | Går inte att nå. Ingen övergång leder dit. | Läst i koden |
| Ljud | Finns inte. | Läst i koden |
| Paus | Esc går till huvudmenyn, och Start Game laddar om allt från början. | Läst i koden |
| Felmeddelanden | Misslyckas laddningen av nivån hamnar man tyst tillbaka i menyn. | Läst i koden |

### Mätvärden från simuleringen

| Mått | Värde |
|---|---|
| Gånghastighet | 2 rutor per sekund |
| Springhastighet | 4 rutor per sekund |
| Springa diagonalt | 5,7 rutor per sekund (riktningen normaliseras inte) |
| Tid att korsa ett rum på 20 rutor | 10 s gående, 5 s springande |
| Hopphöjd | 1,3 rutor |
| Rum i nivån | 4, varav 3 nåbara |
| Föremål i nivån | 4 (tunna, kista, stol, bord) |

## De fem rollerna

| Roll | Frågan rollen ställer |
|---|---|
| Spelaren | Hur är den första kvarten? |
| Speldesignern | Finns det en spelslinga, och håller reglerna ihop? |
| Nivådesignern | Är världen värd att utforska? |
| Grafikern och gränssnittsdesignern | Går spelet att läsa av, och har det en egen stil? |
| Producenten | Vad ska göras härnäst, och vad ska vänta? |

---

## 1. Spelaren

*Jag startar spelet utan att ha läst någon dokumentation.*

Berättelsen nedan bygger på simuleringen, koden och bildfilerna, inte på en körning med fönster.

**Första kvarten.** Menyn ser inbjudande ut, med titel i guld och en lista över tangenter. Nedre delen av listan hamnar utanför fönstret, så raderna om inventarie och Esc syns inte. Jag väljer Start Game.

Jag står i ett tomt rum som heter West Chamber. Min figur är en ruta med texten "IDLE S". Piltangenterna går diagonalt: upp tar mig snett upp åt höger. Det tar en stund att vänja sig, och menyn kallar riktningarna norr, söder, öst och väst utan att visa var norr är.

Jag hittar öppningen i östväggen och hamnar på borggården. Där finns en tunna och en kista. Tunnan går jag rakt igenom. Vid kistan trycker jag E, eftersom menyn lovade "Open chests". Kistan försvinner. I inventariet står det "CHEST_WOOD".

Jag trycker mellanslag för att hoppa. Figuren går upp, kommer ner och fastnar. Ingenting svarar längre utom Esc. Jag startar om och är tillbaka i det tomma rummet.

**Det som fungerar**
- Rörelsen är jämn och hastigheten känns rimlig.
- Väggar stoppar mig, och kistan och bordet går inte att gå igenom.
- Livmätare, rumsnamn och inventarieräknare syns hela tiden.

**Det som brister**
- Jag vet inte vad jag ska göra. Det finns inget uppdrag, ingen ledtråd och inget att vara rädd för.
- Menyn lovar saker som inte stämmer: S plockar inte upp eller släpper, E öppnar inga kistor och Esc pausar inte.
- Ett hopp förstör omgången, och det finns inget sparläge att gå tillbaka till.

**Spelarens önskemål**
1. Hoppet får inte låsa spelet.
2. Ge mig ett mål inom de första tio sekunderna.
3. Låt hjälptexten säga det som faktiskt händer.

---

## 2. Speldesignern

*Jag letar efter spelslingan: vad gör spelaren om och om igen, och varför?*

**Slingan saknas.** Genren bygger på fyra led: utforska, hitta föremål, använda föremålen för att komma vidare, och överleva under tiden. I dag finns bara det första ledet, och det andra till hälften. Ingenting kan användas, och ingenting hotar.

**Systemen är bredare än spelet.** Regelverket för föremål är genomtänkt på papperet:

- vikt, volym och styrka avgör vad som kan lyftas, bäras och knuffas
- inventariet har tre gränser: 10 platser, 100 i vikt och 50 i volym
- föremål kan vara fasta, flyttbara, knuffbara, klättringsbara eller väggmonterade

Inget av detta ger ännu ett enda beslut för spelaren. Alla föremål i nivån väger 0, så gränserna slår aldrig till. En regel som aldrig begränsar något är inte en regel.

**Två ord betyder fel sak.**
- *Interaktiv* betyder i praktiken "kan plockas upp". Därför hamnar kistan i fickan. Att öppna, läsa, dra i en spak och plocka upp behöver vara olika handlingar.
- *Klättringsbar* betyder i praktiken "inte solid". Det är motsatsen till vad ordet lovar.

**Hoppet är redan rätt avstämt.** Hopphöjden är 1,3 rutor och ett standardföremål är 1,0 högt. Den dag föremål går att stå på räcker hoppet precis för att ta sig upp på en tunna, men inte på två staplade. Det är en bra grund för pussel med staplade föremål.

**Liv utan fara.** Livmätaren tar plats på skärmen men kan inte ändras. Antingen ska något skada spelaren, eller så ska mätaren bort tills det gör det.

**Speldesignerns önskemål**
1. Skriv målet i en mening och bygg slutskärmen först. Exempel: "Hitta nyckeln, öppna tornet, ta ut skatten."
2. Bygg en hel kedja med tre länkar: plocka upp nyckel, använd nyckel på låst dörr, nå målet.
3. Inför en enda fara som gör livmätaren meningsfull, till exempel en fälla eller en vakt som går fram och tillbaka.

---

## 3. Nivådesignern

*Jag bedömer rummen, vägarna mellan dem och vad som finns att upptäcka.*

**Världen i dag**

| Rum | Storlek | Innehåll | Nåbart |
|---|---|---|---|
| West Chamber | 20 × 20 | Tomt | Ja (startrum) |
| Courtyard | 20 × 20 | Tunna, kista | Ja |
| Great Hall | 20 × 20 | Stol, bord | Ja |
| Tower | 10 × 10, en våning upp | Tomt | Nej |

**Rummen är för stora för sitt innehåll.** Fyra föremål är utspridda på 1 300 golvrutor. Att gå tvärs över ett rum tar tio sekunder, och på vägen händer ingenting. Rum i den här genren fungerar bäst när varje rum har en poäng: ett föremål, ett hinder eller en ledtråd.

**Dörrar och övergångar hänger inte ihop.** En vägg kan ha en öppning, och en övergång har en utgångszon, men de två beskrivs var för sig och behöver inte stämma överens. Följderna syns direkt:

- Mellan borggården och hallen finns en övergång men ingen dörr.
- Övergångszonen där täcker hela östsidan, så man flyttas till hallens mitt oavsett var man går in i väggen.
- Hallen har bara tre väggar i datat. Den fjärde sidan är öppen för ögat men stängd för spelaren.
- Ankomstpunkterna ligger i utgångszonerna, vilket ger flimret mellan rum.

**Nivån har ingen startpunkt.** Filen kan inte säga var spelet börjar. Det avgörs i dag av slumpen i hur rummen lagras, och blev det tomma rummet.

**Det stora slottet är inte spelbart.** `castle_complete.json` beskriver nio rum med torn, bro, stegar, väggfacklor och knuffbara tunnor. Den har noll övergångar och laddas inte. Den är en skiss, inte en nivå.

**Nivådesignerns önskemål**
1. Låt en dörr vara *en* sak: en öppning som två rum delar. Övergången ska följa av dörren, och ankomstpunkten ska ligga en bit in i nästa rum.
2. Lägg till `startRoom` och startposition i nivåfilen.
3. Krymp rummen eller fyll dem. Sikta på tre små rum där varje rum har en uppgift, hellre än nio stora utan innehåll.

---

## 4. Grafikern och gränssnittsdesignern

*Jag bedömer om bilden går att läsa och om spelet har en egen ton.*

**Bildmaterialet är platshållare.**

| Bildfil | Innehåll |
|---|---|
| Spelarfigur | Mall med 40 numrerade rutor ("IDLE S", "WALK N-F0"). Filen är identisk med mallfilen. |
| Föremål | Mall med 96 namngivna rutor, från "TORCH" till "DRUM". Filen är identisk med mallfilen. |
| Golv, nya arket | 32 rutor, varav en är ritad. |
| Golv och vägg, äldre ark (två granskade) | En ritad gräsruta och en ritad tegelruta. Övriga rutor i arken är tomma konturer. |

Föremålskatalogen är en bra produktionslista, men den är nästan hundra bilder lång. Nivån använder fyra av dem.

**Två fel i vad som ritas** *(läst i koden)*
- Bordet i hallen har typen `table`, som saknas i katalogen. Det ritas därför med rutan för "TORCH".
- Golvtypen "stone" pekar på gräsarket. Borggårdens stengolv ritas med gräsrutan.

**Ritordningen ger fel överlapp** *(läst i koden)*
- Alla väggar ritas sist, ovanpå figur och föremål. En vägg närmast betraktaren kommer att täcka spelaren.
- Djupet sorteras bara på y och höjd. I den här projektionen beror djupet på x + y, så två föremål på samma y men olika x kan hamna i fel ordning.
- Senaste committen heter "first rendering, offset wrong". Golvet ser ut att ritas en halv ruta för högt jämfört med väggar och föremål, se [FloorRenderer.java:39-55](../src/main/java/org/entos/fairlight/graphics/renderers/FloorRenderer.java#L39-L55). Det är inte bekräftat i körning.

**Tonen spretar.** Menyn säger "ZX Spectrum 48k Clone", men gränssnittet är byggt som ett modernt rollspel: guldtext med glöd, toningar, Arial och kantutjämning. Kantutjämningen gör dessutom pixelgrafik suddig när den skalas. Välj en riktning och håll den.

**Gränssnittet**
- Bra: livmätare, rumsnamn och inventarieräknare är tydliga och sitter på väntade ställen.
- Inventariet visar interna typnamn som "CHEST_WOOD" i stället för riktiga namn.
- Hjälptexten i menyn ryms inte i fönstret och är delvis osann.
- Skärmen för Game Over säger "Press ESC", men ingen tangent fungerar där.
- Det finns inget ljud alls, varken steg, upplock eller musik.

**Grafikerns önskemål**
1. Rita bara det som en liten nivå behöver: figuren i fyra riktningar, fem eller sex föremål, ett golv och en vägg.
2. Rätta ritordningen innan riktig grafik läggs in. Annars syns felen bara tydligare.
3. Bestäm stilen: antingen skarpa pixlar och begränsad palett, eller modern rollspelsstil. Inte båda.

---

## 5. Producenten

*Jag bedömer läget mot insatsen och bestämmer vad som görs först.*

**Läget.** Det här är tredje versionen av samma spel: originalkoden, en första omskrivning och den nuvarande. Varje version har fått bättre struktur. Ingen av dem har ännu blivit spelbar från start till slut.

| Mått | Värde |
|---|---|
| Kod | 8 333 rader i 67 filer |
| Dokumentation | 11 298 rader i 41 filer |
| Automatiska tester | 0 |
| Commits | 2 |
| Stoppande fel i en vanlig spelomgång | 5 |

**Risken är bredd före djup.** Arbetet har lagts på system som ska bära ett stort spel: synlighet mellan rum, zoomnivåer, objektpooler, 96 föremålstyper. Samtidigt saknas det enklaste: att kunna hoppa och landa.

**Dokumentationen säger mer än spelet gör.** README har åtta gröna bockar, bland annat för att plocka upp och knuffa föremål. Det finns ett dokument som heter `IMPLEMENTATION_COMPLETE.md`. En ny läsare får en felaktig bild av läget, och det gör det svårt att planera.

**Logiken går att testa utan fönster.** Simuleringen i den här analysen körde värld, spelare och kollision helt utan grafik. Det är en styrka i arkitekturen. Samma upplägg kan bli automatiska tester som fångar fel av typen "hoppet landar aldrig" på en sekund.

**Namn och förlaga.** Titeln och undertiteln pekar ut ett befintligt spel. Som privat övningsprojekt är det oproblematiskt. Ska spelet någon gång spridas behöver det eget namn, egna banor och egen grafik.

**Producentens beslut**
1. Frys alla nya system tills en liten nivå går att spela klart.
2. Definiera "klart" som: starta, lösa en uppgift, se en slutskärm, utan att något går sönder.
3. Rätta README så att bockarna betyder "fungerar i spelet", inte "finns i koden".

---

## Sammanvägning

### Där rollerna är överens

| Fråga | Spelare | Speldesigner | Nivådesigner | Grafiker | Producent |
|---|---|---|---|---|---|
| De fem stoppande felen ska lagas först | Ja | Ja | Ja | Ja | Ja |
| Spelet behöver ett mål | Ja | Ja | Ja | – | Ja |
| Mindre värld med mer innehåll | Ja | Ja | Ja | Ja | Ja |
| Dörr och övergång ska vara samma sak | Ja | – | Ja | – | – |
| Riktig grafik kan vänta | – | Ja | Ja | Delvis | Ja |

### Där rollerna drar åt olika håll

- **Grafik nu eller senare.** Grafikern vill rätta ritordningen tidigt, eftersom det är svårt att bedöma rum med fel överlapp. Producenten vill ha spelslingan först. Rimlig kompromiss: rätta ritordning och förskjutning, men rita inga nya bilder förrän slingan fungerar.
- **Behålla eller rensa system.** Speldesignern vill behålla vikt och volym för framtida pussel. Producenten vill rensa det som inte används. Rimlig kompromiss: behåll reglerna, men ge föremålen i nivån riktiga vikter så att reglerna prövas.

### Föreslagen arbetsordning

**Steg 1 – Gör det som finns stabilt**
1. Låt hoppet landa: hantera höjdled för sig och kläm fast figuren mot golvet.
2. Inför `startRoom` i nivåfilen och sluta välja rum ur en `HashMap`.
3. Flytta ankomstpunkterna ut ur utgångszonerna.
4. Låt I och Esc reagera på nedtryckning, inte på nedhållen tangent.
5. Rätta menyn: två val, två index, och en hjälptext som ryms och stämmer.

**Steg 2 – Bygg en hel spelslinga i tre rum**
1. Skilj på att plocka upp och att använda. Kistan öppnas, nyckeln plockas upp.
2. Lägg till att släppa föremål.
3. Inför en låst dörr som kräver nyckeln.
4. Lägg till ett mål och en slutskärm.
5. Gör dörrar till delade öppningar som kollisionen respekterar.

**Steg 3 – Ge spelet insats**
1. Inför en fara som skadar.
2. Låt Game Over leda tillbaka till menyn.
3. Gör föremål möjliga att stå på, så att hoppet och staplingen får en funktion.

**Steg 4 – Gör det snyggt**
1. Rätta ritordning och förskjutning.
2. Rita de bilder som den lilla nivån behöver.
3. Lägg till tre ljud: steg, upplock och dörr.

**Löpande:** gör om simuleringen till automatiska tester, ett per fel som lagas.

### Omdöme per roll

| Roll | Omdöme i dag | Viktigaste åtgärd |
|---|---|---|
| Spelaren | Omgången låser sig vid första hoppet | Laga hoppet |
| Speldesignern | Regler finns, spel saknas | Bygg en kedja nyckel – dörr – mål |
| Nivådesignern | Stora tomma rum med trasiga förbindelser | Dörr och övergång som en sak, tre täta rum |
| Grafikern | Platshållare och fel ritordning | Rätta ritordningen, rita litet urval |
| Producenten | God arkitektur, ingen spelbar leverans | Frys nya system tills en nivå går att klara |
