# Fairlight, klonen och det isometriska rummet – analys ur fem roller

**Datum:** 2026-11-28

Dokumentet granskar tre saker:

1. **Originalet** – *Fairlight* för ZX Spectrum (The Edge, 1985).
2. **Klonen** – PC-porten [j-pastor/fairlight](https://github.com/j-pastor/fairlight) på GitHub, byggd i Godot.
3. **Önskelistan** – ett isometriskt spel med rum, borggårdar, stora och små ytor, höga tornrum, låga utrymmen, och där man ser flera rum samtidigt genom fönster och öppna dörrar.

Fem roller bedömer alla tre. Sist finns en sammanvägning och vad det betyder för det egna projektet.

## Kort slutsats

- **Originalet** är ett litet antal regler som gäller för allt. Varje sak i världen är en låda med mått och vikt, och samma regler styr spelare, fiender och möbler. Det är därför en borg på under hundra rum känns som en plats och inte som en bana.
- **Klonen** är stark som bevarande: båda spelen, 208 rum, färg, ljud och sparfunktion, utgiven med rättighetshavarens tillstånd. Som kodbas att bygga vidare på är den svagare.
- **Varken originalet eller klonen visar mer än ett rum åt gången.** Fönster är dekor, och varje dörr är ett skärmbyte. Önskelistan går alltså längre än båda.
- **Att se flera rum är i grunden lätt i isometri, och det svåra är att välja vad som ska döljas.** Kameran ser redan över väggarna. En vägg döljer bara golvet närmast bakom sig. Hur djupt beror på bildens skala: i det egna projektets gamla kod och i klonen är djupet lika med vägghöjden.

## Underlag och hur säkert det är

| Källa | Använd till | Säkerhet |
|---|---|---|
| Klonens källkod, läst i sin helhet (26 skript, urval av 212 rumsscener) | Allt om klonen | Hög. Koden har inte körts, så inget om hur den beter sig i drift är prövat. |
| Klonens skärmbilder och den medföljande kartan över originalet (Pavero, 2015) | Rumstyper och utseende | Hög för det som syns i bild. |
| Kommenterad disassemblering av originalet, [VilleKrumlinde/FairlightZ80](https://github.com/VilleKrumlinde/FairlightZ80) | Hur originalet fungerar inuti | Blandad. Projektets egna anteckningar har flera feltolkningar. Siffror märkta *(asm)* nedan kommer från en egen läsning av assemblerkoden och är inte dubbelkontrollerade. |
| Dokumentation av Fairlight II, [mjwilson/Fairlight2-ZXSpectrum](https://github.com/mjwilson/Fairlight2-ZXSpectrum) | Vad uppföljaren lade till | God. |
| Wikipedia och Spectrum Computing | Historik och mottagande | God för årtal och betyg. Försäljningssiffran saknar källa. |

---

## Del 1. Originalet och klonen i siffror

### Originalet (1985)

| Område | Fakta |
|---|---|
| Upphov | Bo Jangeborg, utgivet av The Edge den 20 augusti 1985. Utvecklat på sju månader. |
| Mål | Äventyraren Isvar ska hitta Ljusets bok och ta sig ut ur borgen Avars. |
| Mottagande | Crash 95 %, Sinclair User 5/5, Your Sinclair 9/10. Snitt 93 % över fem recensioner. |
| Antal rum | 78 spelbara *(asm)*. |
| Förbindelser | 174 utgångar, en till fyra per rum, varav 12 går uppåt eller nedåt och 21 är låsta *(asm)*. |
| Rumsstorlek | 19 olika mått. Standardrummet är ungefär 128 × 124 enheter och 130 högt. Fyra olika takhöjder förekommer *(asm)*. |
| Färg | En enda färg per skärm. Rummets färg är första värdet i rumsbeskrivningen. |
| Rumsbyte | Skärmen släcks och nästa rum ritas upp från början *(asm)*. |
| Spelaren | Livskraft 0–99. Fem fickor. Sammanlagd vikt under 8, där en tunna väger 6 och en pall 3 *(asm)*. |
| Rörelse | 2 enheter per steg. Hopp 16 enheter. Konstant fall utan acceleration. Fallskada efter 20 steg i luften *(asm)*. |
| Knuffa | En sak går att knuffa om den som knuffar väger högst 5 mindre än saken *(asm)*. |
| Ritordning | Sortering av upp till 30 saker efter lådornas hörn *(asm)*. |
| Hastighet | Ingen bildtakt. Spelet går så fort processorn hinner, och bör därför sakta in när mycket rör sig. |
| Spara | Finns inte. Död betyder omstart från början. Sparfunktion kom först i uppföljaren. |

Kartan över originalet visar att borgen hänger ihop geometriskt: en stor borggård, hallar, långa korridorer, små kammare, tre torn med tre våningar vardera, hemliga rum och ett grottsystem under marken.

### Klonen (2026)

| Område | Fakta |
|---|---|
| Upphov | j-pastor. Godot 4.5. Senaste ändring 2026-01-16. |
| Omfång | Fairlight och hela Fairlight II, ordnade i tre kapitel. |
| Tillstånd | Utgiven med uttryckligt tillstånd från EDGE Games. Bo Jangeborg tackas för att ha granskat porten. |
| Antal rum | 208 rumsscener: 82 i kapitel 1, 72 i kapitel 2 och 54 i kapitel 3. |
| Rumsstorlek | Från 30 × 30 till 150 × 210 enheter. Vanligast är 150 × 150 (59 rum). Korridorer är 35 × 180. |
| Höjd | Upp till 13 vägglager, det vill säga 260 enheter. 21 rum har flera golvnivåer och 15 har nivåer under marken. |
| Trappor och dörrar | 385 trappsteg som egna lådor. 49 dörrar sitter ovanför marknivå, som högst 120 enheter upp. |
| Utomhus | Gårdar, skog, ravin, strand, skepp och bro. 20 rum har hav, 5 har lava, 2 har regn. |
| Rumsbyte | Svart skärm, nästa rum laddas, intoning på 0,3 sekunder. Bara ett rum finns i minnet. |
| Kamera | Fast, inställd för hand i varje rum. Följer aldrig spelaren. |
| Spelaren | Livskraft 99. Fem fickor. Viktgräns 16. Hopp 18 enheter. |
| Strid | Varje hugg har 85 % chans att träffa och gör 25 i skada på en fiende med 99 i liv. |
| Spara | Tre sparplatser, F10 i spelet. |
| Bild och ljud | Pixelgrafik i fullfärg, 136 ljuskällor med skuggor, värmedis i lavarum. 22 musikstycken och 37 ljudeffekter. |
| Språk | Engelska. |
| Kodbas | 26 skript, cirka 4 500 rader. Inga tester. |

---

## Del 2. Det isometriska rummet

Det här avsnittet är fristående från Fairlight och handlar om önskelistan: varierade utrymmen och sikt mellan dem.

### Tre regler som styr allt

I den vanliga isometriska projektionen (2:1, samma som i klonen och i det egna projektet) gäller:

1. **Djup och höjd delar på samma skärmriktning.** En sak som flyttas en enhet längre bort hamnar en halv enhet högre upp på skärmen. En sak som lyfts en enhet hamnar en hel enhet högre upp. Ögat kan inte skilja de två åt utan hjälp.
2. **Bara de två bortre väggarna kan ritas.** De två närmaste väggarna skulle täcka rummet och måste utelämnas, sänkas eller göras genomskinliga.
3. **En vägg döljer golvet bakom sig till ett djup som står i fast förhållande till sin höjd.** Förhållandet k är antalet bildpunkter per höjdenhet delat med golvrutans höjd i bildpunkter. I det egna projektets gamla kod (20 delat med 20) och i klonen är k = 1. Allt längre bort syns över väggkrönet, om det ritas.

> **Rättelse 2026-11-29.** En tidigare version angav att en vägg alltid döljer golv till dubbla sin höjd. Det gäller bara när en höjdenhet ritas dubbelt så hög som golvrutan (k = 2), vilket är skalan i det nya spelet enligt `INFORANDEPLAN.md`. För den gamla koden och för klonen är k = 1, och exemplen nedan är omräknade.

Den tredje regeln avgör hela frågan om att se flera rum.

### Vad man ser av grannrummet

| Öppning eller hinder | Vad som syns av grannrummets golv |
|---|---|
| Vägg med höjden H | Ingenting närmare än k × H. Allt bortom det syns över väggen. |
| Dörr med höjden h | Golvet från väggen och k × h in i rummet. |
| Fönster mellan höjderna a och b | En remsa av golvet mellan k × a och k × b in i rummet. Inte golvet närmast väggen. |
| Vägg vars höjd gånger k är minst grannrummets djup | Grannrummet döljs helt, utom genom öppningar. |

Två räkneexempel:

- **Det egna projektet:** väggarna är 3 höga, dörröppningen 2 hög och rummen 20 djupa. Genom dörren syns 2 enheter golv. Över väggen syns de bortersta 17 av 20 enheterna.
- **Klonen:** en dörr är 40 hög och ett standardrum 150 djupt. En öppen dörr skulle visa 40 enheter, alltså drygt en fjärdedel av grannrummet. En vägg på fyra lager (80 hög) skulle dölja drygt halva grannrummet.

Slutsatsen är att vägghöjden är reglaget. Låga murar ger utblick av sig själva. Höga väggar stänger in, och då blir dörrar och fönster de enda siktlinjerna.

### Rumstyperna i önskelistan

| Utrymme | Svårigheten | Så löser originalet och klonen det | Råd |
|---|---|---|---|
| Litet rum | Ser tomt ut mitt på en stor skärm. | Rummet ritas litet mot svart. | Låt små rum vara små på skärmen. Kontrasten mot hallarna är en del av upplevelsen. |
| Stor hall | Ska rymmas på skärmen utan att figuren blir för liten. | Klonens största rum är bara 1,4 gånger standardrummet på längden. Kameran står still. | Sätt en övre gräns som ryms på skärmen, eller inför följande kamera för just de rummen. |
| Borggård och utomhus | Saknar tak och ofta väggar. Kanten måste förklaras. | Målad bakgrund: himmel, hav och berg. Klonens gård rymmer dessutom en upphöjd murgång och en tornkropp i samma rum. | Bygg gården som ett sammansatt rum med låga murar. Då syns omgivningen enligt regel 3. |
| Högt tornrum | Väggarna tar hela skärmens höjd. Höjd och djup blandas ihop. | Tornen delas i en våning per rum, förbundna med trappor, höga dörrar och takluckor. | Dela på våningar när varje våning har eget innehåll. Använd ett enda högt rum när poängen är att klättra och kunna falla. |
| Lågt utrymme | Taket går inte att visa uppifrån. | Taket är en osynlig låda som stoppar hopp och staplar. Originalet har fyra takhöjder. | Visa låg höjd med låga väggar och mörkare ljus. Låt taket påverka reglerna: inget hopp, inga höga föremål. |
| Korridor | Lång och smal, lätt att tappa bort figuren bakom väggen. | Egna smala mått, 35 × 180 i klonen. | Lägg korridorer så att långsidan är en bortre vägg. |
| Flera nivåer i ett rum | Figuren på en avsats kan se ut att stå längre bort på golvet. | Trappsteg och avsatser är lådor. Klonen har 21 rum med flera golvnivåer. | Rita alltid skugga rakt under figuren och föremål. Det är det enda som säkert skiljer höjd från djup. |

### Fem sätt att visa mer än ett rum

| Metod | Vad den ger | Kostnad | Fallgrop |
|---|---|---|---|
| 1. Sammansatt rum | Flera utrymmen i samma rum, till exempel gård med murgång. | Ingen ny teknik. | Rummet blir stort, och allt i det måste simuleras. |
| 2. Målad utsikt | Fönster och bakgrund som bild. | Mycket låg. | Utsikten stämmer inte med världen och kan aldrig förändras. |
| 3. Grannrum över låga väggar | Man ser in i rummen bakom, nedtonade. | Kräver att alla rum delar samma koordinater. | Hemliga rum avslöjas om de inte undantas. |
| 4. Sikt genom öppningar | Grannrummet syns bara i dörrens eller fönstrets form. | Grannrummet ritas och klipps mot öppningens fyrhörning. | Remsan är smal. Kräver att dörrar har lägena öppen och stängd. |
| 5. Sammanhängande värld | Inga rumsbyten alls. Närmaste väggar sänks eller tonas bort där figuren står. | Störst. Rullande kamera och ritordning över rumsgränser. | Rummens karaktär som avgränsade scener försvinner. |

Originalet använder ingen av dem. Klonen använder metod 1 och 2.

Metod 3 och 4 kompletterar varandra: låga murar och gårdar får utblick med metod 3, och slutna rum med höga väggar får den med metod 4.

### Frågor som följer av att man ser grannrummen

- **Lever grannrummen?** I originalet finns världen utanför det aktuella rummet inte. Vakter återuppstår och räknare nollställs vid varje rumsbyte. Syns grannrummet måste dess invånare åtminstone röra sig.
- **Får fiender gå genom dörrar?** I originalet kan bara spelaren utlösa en utgång.
- **Vad får synas?** Hemliga rum, fällor och skatter behöver en regel för när de döljs.
- **Vad händer med ritordningen?** Lådor från flera rum måste sorteras tillsammans. Det fungerar bara om alla rum mäts i samma koordinatsystem.

---

## Del 3. De fem rollerna

| Roll | Frågan rollen ställer |
|---|---|
| Spelaren | Hur känns det att vara i borgen? |
| Speldesignern | Vilka regler bär spelet, och tål de fler slags utrymmen? |
| Världsbyggaren | Hur är borgen uppbyggd, och hur bygger man varierade utrymmen? |
| Bildteknikern | Hur ritas världen, och vad krävs för att se flera rum? |
| Arkitekten | Hur är programmen byggda, och vad går att bygga vidare på? |

### 1. Spelaren

**Originalet**
- Styrkan är känslan av en verklig plats. Saker har vikt, går att flytta, stapla och bära med sig, och ligger kvar där man lämnade dem.
- Varje rum har en egen färg, vilket hjälper minnet. På kartan är salarna gula, gården turkos och grottorna röda.
- Priset är otydlighet. Spelet förklarar inte vad något gör. De enda meddelandena är BLOCKED, LOCKED och TOO HEAVY.
- Det finns ingen sparfunktion, och spelet går långsamt när mycket rör sig.
- Varje dörr är ett steg ut i det okända. Står en fiende precis innanför får man bara beskedet BLOCKED.

**Klonen**
- Den löser de värsta hindren: tre sparplatser, färg, musik, mjuka övergångar och en mätare för hur stor del av världen man har utforskat.
- Styrningen följer originalets logik med siffertangenter: 1–5 väljer ficka, 6 plockar upp, 7 släpper, 8 använder. Det är troget men ovant.
- Menyn sköts bara med mus, medan spelet sköts bara med tangentbord. Handkontroll ser inte ut att fungera, enligt koden.
- Striden avgörs delvis av tärning. Det kan upplevas som orättvist.
- Det finns inga svårighetsgrader och inget annat språk än engelska.

**Önskelistan**
- Att se in i nästa rum tar bort det blinda steget genom dörren. Man kan planera: där står en vakt, där ligger nyckeln.
- Det hjälper också orienteringen. I ett torn förstår man var man är om gården syns genom fönstret.
- Stora ytor kräver att man kan springa, annars blir de transportsträckor.
- Höjd måste gå att läsa av direkt. Utan skugga under figuren blir varje hopp en gissning.

**Spelarens slutsats:** klonen är det bästa sättet att uppleva spelet i dag. Önskelistan skulle göra borgen ännu mer till en plats, så länge överraskningarna inte försvinner.

### 2. Speldesignern

**Originalet**
- Allt vilar på en idé: världen är lådor med mått och massa, och samma regler gäller alla. Därav följer stapling, knuffande och bärande utan särskilda regler för varje föremål.
- Fem fickor och en snäv viktgräns tvingar fram val. En tunna tar nästan hela bärförmågan.
- Hoppet är 16 enheter och dörrar sitter på olika höjd. Vissa dörrar nås bara genom att stapla saker.
- Föremål samverkar på oväntade sätt. En besegrad vakt blir en hjälm, och vakten återuppstår ur hjälmen när man kommer tillbaka. En virvelvind förstör det den rör vid, också hjälmen.
- En nyckel är helt enkelt det föremål man håller i när man går mot dörren.
- Slutet prövar vad man bär. Går man ut utan rätt föremål får man beskedet att uppdraget misslyckades *(asm)*.
- Svagheten är att spelet aldrig lär ut sina regler.

**Klonen**
- Reglerna är desamma i sak, men siffrorna är ändrade: viktgräns 16 i stället för under 8, hopp 18 i stället för 16.
- Från uppföljaren kommer flygande matta, kristall som förgör fiender, amulett som byter skepnad och timglas som fryser fiender.
- Fallskadan är grövre: två fasta steg på 10 och 30, i stället för originalets gradvisa avdrag *(asm)*.
- Kapitel 3 slutar med skylten "THE END?". En färdig slutscen med text för lyckat och misslyckat uppdrag finns i projektet men används inte.

**Önskelistan**

| Utrymme eller sikt | Vad det kan betyda för reglerna |
|---|---|
| Höga rum | Stapling, klättring och fallskada får större spelrum. |
| Låga utrymmen | Hopp och höga föremål fungerar inte. Det blir en egen sorts pussel. |
| Stora ytor | Jakt och flykt blir möjliga. Fiender behöver kunna förfölja längre än 30 enheter. |
| Sikt genom dörr och fönster | Kunskap blir en resurs. Man ser nyckeln innan man vet vägen dit. |
| Öppna och stängda dörrar | Att öppna en dörr blir en handling med följder, eftersom den också avslöjar spelaren. |

**Speldesignerns slutsats:** låt varje ny rumstyp ändra minst en regel. Ett högt rum som fungerar likadant som ett lågt är bara dekor.

### 3. Världsbyggaren

**Originalet**
- Borgen är byggd som en riktig byggnad. Rum ligger intill varandra, tornen står ovanpå sina bottenvåningar och grottorna ligger under.
- Variationen är större än man väntar sig av 48 kB: 19 olika rumsmått och fyra takhöjder.
- Rummen är byggda av delade byggblock. 56 gemensamma ritmallar återanvänds mellan rummen *(asm)*.
- Förbindelserna är täta, med i snitt drygt två utgångar per rum.
- Tornen är uppdelade i våningar. Höjden upplevs genom att man går uppför trappor, inte genom att man ser den.

**Klonen**
- Den håller sig till samma modell men i större skala och med fler miljöer.
- Rum är rena data: golv och väggar i lager, fasta föremål, lösa föremål och varelser. Inget rum har egen programkod utom hav, lava och oväder.
- Klonen blandar tre sätt att byta rum: gå över kanten (77 rum), dörr med angiven målpunkt, och luckor i golv och tak.
- Varje rum har sitt eget origo. Var man hamnar i nästa rum står i dörren, inte i geometrin.
- Rummen är byggda för hand utan gemensam mall. Fyra av rumsfilerna är dubbletter som blivit kvar efter en filsynkronisering.

**Önskelistan**
- Ska grannrum synas måste världen vara geometriskt sann. Alla rum behöver gemensamma koordinater, och en dörr måste vara samma hål sett från båda sidor.
- Klonens modell, där dörren själv säger var man hamnar, räcker inte för det.
- Bestäm vägghöjd per rum med avsikt. Den avgör om rummet är slutet eller har utblick.
- Variera i tre led samtidigt: yta, höjd och öppenhet. Ett litet högt rum och ett stort lågt rum känns helt olika trots samma volym.
- Märk rum som aldrig får synas utifrån.

**Världsbyggarens slutsats:** originalets borg är redan nästan geometriskt sann, och det är därför den håller för en sammanhängande karta. Det är rätt grund för sikt mellan rum.

### 4. Bildteknikern

**Originalet**
- Ett rum är linjer, mönstrade fyllningar och utplacerade bilder. Det finns 26 mönster på 16 × 16 punkter och 42 dekorbilder.
- Bakgrunden ritas en gång och sparas. Fasta föremål och dörrkarmar bakas in i den.
- Rörliga saker ritas i en sidobuffert och klistras in ruta för ruta, bara där något har rört sig.
- En färg per skärm gör att färgkrockar aldrig uppstår. Begränsningen blev en stil.
- Ritordningen bestäms av en enkel regel: en låda ritas före en annan om den ligger helt bakom i alla tre led.

**Klonen**
- Ren 2D med vanliga bilder, ingen 3D och ingen inbyggd djupsortering.
- Skärmpunkten räknas som x minus y i sidled och halva summan av x och y, minus höjden, i höjdled. Hela bilden förstoras tre gånger.
- Ritordningen är klonens bästa lösning. Alla lådor sorteras vid rumsstart med samma regel som i originalet, men som en riktig topologisk sortering. Saker som rör sig räknas om varje bildruta.
- Väggarna ligger alltid under alla föremål. Det fungerar eftersom bara de bortre väggarna ritas.
- En svaghet i sorteringen: om lådor överlappar så att ordningen går runt ger koden bara en varning och ritar det som blev sorterat.
- Ljussättningen är ett tillägg som passar: 69 rum har dämpat ljus och facklor ger punktljus.

**Önskelistan**
- **Sortering över rumsgränser** fungerar med samma lådregel, förutsatt gemensamma koordinater. Väggar måste då också vara lådor, uppdelade vid varje öppning.
- **Närmaste väggar** behöver en regel. Enklast är att aldrig rita dem för det rum figuren står i, men rita dem för rum längre bort.
- **Sikt genom öppning** ritas genom att grannrummet klipps mot öppningens fyrhörning på skärmen. Räkna med regeln om k gånger höjden för att veta hur mycket som behöver ritas.
- **Nedtoning** av grannrum gör det tydligt vilket rum som är det aktiva.
- **Höga rum** ritas lager för lager. Övre lager kan tonas ned när de skymmer något viktigt.
- **Kostnaden** växer med antalet lådor i kvadrat om alla jämförs med alla, som i klonen. Begränsa till det aktiva rummet och dess närmaste grannar.

**Bildteknikerns slutsats:** lådregeln från 1985 håller fortfarande. Det som behöver läggas till är gemensamma koordinater, väggar som lådor och klippning mot öppningar.

### 5. Arkitekten

**Originalet**
- Ett enda format för allt som finns i världen: en post på 20 byte med läge, mått, bild, typ och massa.
- Rummets golv, tak och väggar är sex osynliga lådor i samma tabell *(asm)*. Kollision behöver därför inga specialfall.
- Utgångar är också poster i samma lista, med mål, lås och ankomstpunkt.
- Världens tillstånd är beständigt. Föremålens lägen skrivs tillbaka till den globala listan vid varje rumsbyte.
- Uppföljaren gjorde rumsformatet till ett skriptspråk med variabler och villkor.

**Klonen**

| Styrka | Svaghet |
|---|---|
| Rum är data, inte kod. | En global fil på 1 403 rader sköter laddning, kollision, sortering, tyngdkraft, musik och fickor. |
| Egen kollision med lådor, oberoende av motorns fysik. | Rumsnamn och föremålsnamn står inskrivna i logiken. |
| Samma lådmodell för spelare, fiender och föremål. | Fiendeskripten delar kopierade kodblock. |
| Exportinställningar för Windows, Linux, macOS, Android och webb. | Inga tester och ingen automatisk byggkontroll. |
| | Rörelse räknas per bildruta, inte per tidsenhet. |
| | Kvarlämnat i projektet: dubblettfiler, två ovidkommande PDF-filer och ett utvecklarläge som ger odödlighet. |
| | 559 MB att hämta, varav musiken är 174 MB. |

**Licensen** är egen och tillåter att koden studeras och återanvänds, också kommersiellt, men bara i projekt som inte använder Fairlights namn eller innehåll. Allt innehåll från spelen tillhör EDGE Games och får inte användas kommersiellt.

**Önskelistan**
- Skilj på tre mängder rum: det aktiva, de som ritas och de som simuleras. I originalet och klonen är alla tre samma enda rum.
- Beskriv en öppning en gång, som delad mellan två rum. Kollision, rumsbyte och sikt ska alla läsa samma uppgift.
- Räkna ut vilka rum som syns genom att följa öppningar från det aktiva rummet, ett eller två steg.
- Håll logiken fri från bild, så att den kan prövas utan fönster.

**Arkitektens slutsats:** låna originalets datamodell och klonens sorteringsidé, men inte klonens kod.

---

## Del 4. Sammanvägning

### De tre sida vid sida

| Fråga | Originalet | Klonen | Önskelistan |
|---|---|---|---|
| Rum som visas samtidigt | 1 | 1 | Aktivt rum och dess grannar |
| Rumsbyte | Skärmen släcks och ritas om | Svart skärm och intoning | Helst inget byte alls |
| Fönster | Dekor | Dekor | Siktlinje |
| Dörr | Utgång | Utgång, öppen eller stängd bild | Öppning som går att se igenom |
| Kamera | Fast | Fast | Fast i små rum, följande i stora |
| Koordinater | Egna per rum, men borgen stämmer geometriskt | Egna per rum | Gemensamma för hela världen |
| Höjd | Fyra takhöjder, höga dörrar, våningar som egna rum | Upp till 13 vägglager, flera golvnivåer | Höga och låga rum som påverkar reglerna |
| Världen utanför rummet | Stilla | Stilla | Rör sig där den syns |

### Där rollerna är överens

- **Lådmodellen är kärnan.** Alla fem roller pekar på samma sak: en enda sorts föremål med mått och massa, och samma regler för allt.
- **Gemensamma koordinater är förutsättningen** för sikt mellan rum. Världsbyggaren, bildteknikern och arkitekten kommer alla fram till det från var sitt håll.
- **Vägghöjden är det viktigaste reglaget** för hur öppet ett utrymme känns.
- **Klonen är värd att spela och studera, men inte att bygga på.**

### Där rollerna drar åt olika håll

- **Sikt mot överraskning.** Spelaren vill se in i nästa rum. Speldesignern vill behålla osäkerheten. Rimlig lösning: visa bara genom öppna dörrar och fönster, och låt hemliga rum vara undantagna.
- **Trohet mot bekvämlighet.** Klonen behåller siffertangenterna för att vara trogen. Spelaren hade hellre haft handkontroll.
- **Levande värld mot kostnad.** Speldesignern vill att synliga grannrum lever. Arkitekten vill hålla nere antalet simulerade lådor. Rimlig lösning: rörelse och animation i synliga rum, men full fiendelogik bara i det aktiva.

### Föreslagen väg mot önskelistan

1. **Börja med sammansatta rum.** En gård med murgång och tornfot i samma rum ger variation i höjd och yta utan ny teknik.
2. **Inför gemensamma koordinater och delade öppningar.** Det är grunden för allt som följer.
3. **Rita grannrum bakom låga väggar, nedtonade.** Det ger borggårdar och murar utblick.
4. **Lägg till sikt genom dörrar och fönster** för slutna rum, klippt mot öppningen.
5. **Låt synliga grannrum röra sig**, och bestäm om fiender får gå genom dörrar.
6. **Inför följande kamera** först när ett rum är för stort för skärmen.

### Vad det betyder för det egna projektet

Läget i det egna spelet beskrivs i [SPELANALYS_ROLLER.md](SPELANALYS_ROLLER.md). Jämfört med originalet och klonen gäller:

- **Gemensamma koordinater finns redan.** I `castle.json` ligger västra rummet på x −20 till 0 och borggården på 0 till 20. Det är mer än klonen har, och rätt grund för sikt mellan rum.
- **Början till sikt mellan rum finns redan** i `RoomVisibilitySystem`, `WindowRenderer` och `PortalRenderer`, men fönsterritningen är inte färdig.
- **Ritordningen behöver bytas.** I dag sorteras på y och höjd. Lådregeln som originalet och klonen använder löser de fall som nu blir fel.
- **Väggar och rumsgränser bör bli lådor** i samma kollision som allt annat, som i originalet. Då försvinner behovet av särskild väggkod.
- **Rörelsen bör prövas ett led i taget**, som i originalet. Då glider figuren längs hinder och landar på golvet i stället för att fastna strax ovanför det.
- **Öppningar bör beskrivas en gång.** I dag är väggöppning och övergångszon två skilda uppgifter som inte stämmer överens.
- **Vikt, fickor och knuffregel** går att ta rakt från originalets siffror som utgångspunkt.
- **Ordningen står kvar:** de fem stoppande felen och en hel spelslinga först. Sikt mellan rum är steg två.

En sak att vara uppmärksam på: klonens licens tillåter inte att dess kod används i ett projekt som bär Fairlights namn eller innehåll. Idéerna och metoderna är fria att lära av.

---

## Källor

- Klonen: [github.com/j-pastor/fairlight](https://github.com/j-pastor/fairlight), läst i versionen från 2026-01-16.
- Disassemblering av originalet: [github.com/VilleKrumlinde/FairlightZ80](https://github.com/VilleKrumlinde/FairlightZ80).
- Dokumentation av Fairlight II: [github.com/mjwilson/Fairlight2-ZXSpectrum](https://github.com/mjwilson/Fairlight2-ZXSpectrum).
- Wikipedia: [Fairlight (video game)](https://en.wikipedia.org/wiki/Fairlight_(video_game)) och [Fairlight II](https://en.wikipedia.org/wiki/Fairlight_II_(video_game)).
- Spectrum Computing: [Fairlight](https://spectrumcomputing.co.uk/entry/1712/ZX-Spectrum/Fairlight).
- Karta över originalet av Pavero (2015), som följer med klonens källkod i mappen `reference-maps`.
