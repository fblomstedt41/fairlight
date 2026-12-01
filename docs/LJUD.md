# Ljudet

Alla ljud i spelet räknas fram i koden när spelet startar, i `audio/SoundBank`, med byggstenarna i `audio/dsp/Dsp`. Det finns inga inspelningar och inga bibliotek. Ett ljud blir likadant varje gång.

Lyssna på alla ljud, före och efter, på `target/sounds/index.html`, som skrivs av varje testkörning (`audio/SoundPageTest`).

## Så görs ett ljud

Varje ljud byggs utifrån det som låter i verkligheten.

| Vad som låter | Hur det görs |
|---|---|
| Något som slås | **Modalsyntes.** Ett föremål som slås ringer med sina egna resonanser, deltonerna, och de dör ut olika fort. Järn har många ojämna deltoner som ringer länge. Trä har några få som dör fort, och glas har höga och tunna. Själva slaget är en kort stöt av brus, och dess ljushet säger hur hårt det träffar |
| Knaster, grus, kedjor, prassel | **Kornsyntes:** många små ljud strödda i tiden |
| Röster och vrål | En grov ton och brus genom strupens resonanser, **formanterna** |
| Svep | Brus genom ett band som följer bladets fart |
| Musik | En knäppt sträng (Karplus–Strong), en bordun och klockor |

Byggstenarna är:
- biquadfilter (lågpass, högpass, bandpass, topp och notch),
- vitt, rosa och brunt brus,
- exponentiell avklingning,
- mjuk mättning,
- oscillatorer som inte viker ned falska toner (polyBLEP).

Steg, slag och svep finns i två till sex varianter som turas om. Höjden varieras dessutom med upp till ±4 % varje gång ljudet spelas.

## Uppspelning

- Ljuden görs i mono i 44 100 Hz. Mixern spelar i stereo, med 32 röster. När alla är upptagna får det svagaste ljudet ge plats.
- Ett ljud placeras mellan högtalarna efter var i bilden det sker. Det blir svagare med avståndet, och svagare om det sker i ett annat utrymme än Tyras.
- Efterklangen (en liten Schroeder-reverb) följer typen av utrymme och glider över på en halv sekund när Tyra byter utrymme.
- Bakgrundsljudet tonar över på 0,6 s. I skogen och på borggården låter det annorlunda på natten, före 05.00 och efter 20.30.
- En mjuk begränsare håller summan under full nivå. Under 0,7 av full nivå rör den ingenting, och över det böjer den mjukt av mot 1.

| Utrymme | Efterklang (tid till −60 dB) | Dovhet | Andel eko |
|---|---|---|---|
| Rum | 0,9 s | 0,35 | 0,22 |
| Gång | 1,0 s | 0,30 | 0,25 |
| Sal | 1,6 s | 0,40 | 0,28 |
| Källare | 0,8 s | 0,70 | 0,20 |
| Torn | 1,4 s | 0,30 | 0,30 |
| Högt torn | 2,0 s | 0,30 | 0,34 |
| Borggård och mur | 0,9 s | 0,50 | 0,10 |
| Utomhus | 0,6 s | 0,60 | 0,06 |

## Material

**Varelser.** Vad svärdet träffar avgör ljudet.

| Mål | Ljud |
|---|---|
| Vakt eller hövding | `hit_armour` |
| Hund | `hit_hound` |
| Drakens huvud | `hit_dragon` |
| Drakens kropp | `hit_scale` |
| Tyra | `hurt` |

**Saker och väggar.** Träffar svärdet ingen varelse men något fast, skickas händelsen `Struck`. Den ändrar ingenting i spelet.

| Mål | Material | Ljud |
|---|---|---|
| Lådor, tunnor, bord, bänkar, pallar, kärror, stockar, stubbar, korgar och trädörrar | Trä | `strike_wood` |
| Städ, järnlod, tackor, klockor, fyrfat, krokar, lyktor och galler | Metall | `strike_metal` |
| Stenblock, menhirer, väggar och allt annat | Sten | `strike_stone` |

Saker låter efter vad de är när man plockar upp, släpper eller knuffar dem. Tyras steg låter efter underlaget. Vakternas steg klirrar i rustning och hundarnas tassar hörs.

## Hur ljuden mäts

`SoundAnalysis` i testerna mäter varje ljud:

| Mått | Vad det är |
|---|---|
| Ljudstyrka | De starkaste 50 ms, i dB under full nivå |
| Ljushet | Spektral tyngdpunkt: medelvärdet av frekvenserna, vägt med styrkan |
| Tid till toppen | I steg om 5 ms |
| Klingar | Tiden från toppen tills ljudet har fallit 20 dB |
| Bas | Andelen av energin under 250 Hz |

## Kategorier och gränser

`SoundAnalysisTest` prövar varje variant av varje ljud mot gränserna för dess kategori. Gränserna bygger på fysiken bakom ljuden och på hur sådana ljud brukar låta. De är inte uppmätta mot inspelningar.

| Kategori | Ljushet | Klingar | Annat | Varför |
|---|---|---|---|---|
| Steg | 200–3 500 Hz | högst 80 ms | 40–250 ms långt, toppen inom 20 ms | Ett steg är en kort knack som börjar direkt |
| Stål mot stål | 1 800–6 500 Hz | minst 120 ms | | Många höga deltoner som ringer |
| Tungt järn | 400–3 200 Hz | minst 60 ms | | Dovare än en klinga, men ringer lite |
| Trä | 400–1 800 Hz | 15–150 ms | | Några låga resonanser som dör fort |
| Sten | 600–3 500 Hz | högst 120 ms | | Sten ringer inte |
| Kött och päls | högst 800 Hz | högst 100 ms | minst 50 % bas | Mjukt och dovt |
| Fjäll | 500–2 500 Hz | | | |
| Glas | 2 000–6 000 Hz | minst 80 ms | | Höga, tunna deltoner som klingar |
| Mjukt | 300–3 200 Hz | högst 80 ms | | Tyg, bröd, andning: inget ringer och inget skär |
| Papper | 2 500–6 000 Hz | högst 40 ms | | Torrt papper prasslar högt och ringer aldrig |
| Skrap | 500–4 500 Hz | | minst 300 ms | Något som släpas tar tid |
| Svep | 800–2 600 Hz | | 150–400 ms, toppen efter minst 40 ms, högst 10 % bas | Ett blad genom luften sväller och tonar ut, utan klick |
| Röst | 300–2 600 Hz | | | |
| Vrål | högst 1 400 Hz | | minst 500 ms | En väldig strupe |
| Eld | 800–2 800 Hz | | minst 500 ms | |
| Mekanik | 300–4 500 Hz | | minst 150 ms | |
| Vatten | 500–2 500 Hz | | | |
| Tungt | högst 1 200 Hz | | minst 45 % bas | Något tungt mot marken |
| Musik | | | minst 500 ms | |
| Bakgrund | | | minst 8 s | |

Testet prövar också att:
- varje ljud är så starkt som det är tänkt, inom 1 dB;
- varianterna skiljer sig åt men är lika starka, inom 1,5 dB;
- stål mot stål ringer minst en kvarts sekund, minst tre gånger så länge som trä och längre än sten, och är ljusare än trä;
- ett hugg i päls är dovare än ett i trä;
- järn som tappas klingar längre än trä;
- jord är dovast, sedan trä och sedan sten, och gräs prasslar ljusare än sten;
- alla Tyras steg ligger inom 2 dB från varandra;
- stegen är minst 3 dB tystare än slagen, draken är starkast, och bakgrunden ligger minst 3 dB under stegen;
- bakgrunden börjar om utan skarv.

`DspTest` prövar byggstenarna:
- filtren dämpar det de ska;
- en delton över halva samplingstakten ger tystnad i stället för en falsk ton;
- avklingningen följer tiden;
- efterklangen avtar som rummet säger och skiljer sig mellan vänster och höger;
- begränsaren klipper aldrig.

`AudioTest` prövar att:
- varje händelse har ett ljud eller ett uttalat inget;
- svärdet låter efter vad det träffar;
- ljud hamnar på rätt sida och blir svagare på avstånd;
- varje ljud blir likadant varje gång, inte klipper och inte knäpper.

## Fel som mätningarna hittade

Mätningarna avslöjade flera fel som annars hade hörts.

- **Brus genom ett bandpass släppte igenom för mycket högt.** Ett bandpass av andra ordningen faller bara 6 dB per oktav, så stegen, svepen och prasslet blev för ljusa. Nu tar ett lågpass bort det höga ovanför bandet.
- **Deltoner över halva samplingstakten (22 050 Hz) vek ned som falska toner,** så ringbrynjan lät pipig. Sådana deltoner tas nu bort, och deltoner över 8 kHz dämpas, som de gör i luften.
- **Avklingningen i modalsyntesen räknades två gånger,** så metall klingade för kort.
- **Deltonerna startade med slumpad fas.** Det gav ett hopp i första samplet. Toningen in tog bort hoppet men också slagets kant, och vissa steg blev 2 dB för svaga. Nu startar varje delton från vila, som en verklig resonans gör, och toningen in är 0,4 ms.

## Ljuden ett och ett

För varje ljud står vad det föreställer, vad som låter så i verkligheten, vad som var fel förr och hur det görs nu.

- **Mätvärdena** gäller den första varianten.
- **Förr** betyder ljuden före grenen `feature/ljud`. De gjordes i 22 050 Hz och mättes på samma sätt.
- Där ett ljud är **nytt** eller har **delats upp** jämförs det med ljudet som spelades förut.

## Steg och landningar

| Ljud | Kategori | Längd | Ljushet förr → nu | Klingar förr → nu | Bas nu |
|---|---|---|---|---|---|
| `step_stone` | Steg | 115 ms | 4 626 → 1 331 Hz | 30 → 25 ms | 98 % |
| `step_cobble` | Steg | 65 ms | 4 626 → 1 124 Hz | 30 → 20 ms | 100 % |
| `step_wood` | Steg | 110 ms | 2 987 → 936 Hz | 40 → 35 ms | 98 % |
| `step_grass` | Steg | 160 ms | 3 641 → 2 982 Hz | 45 → 45 ms | 13 % |
| `step_dirt` | Steg | 90 ms | 3 995 → 1 377 Hz | 35 → 20 ms | 90 % |
| `step_earth` | Steg | 110 ms | 3 104 → 306 Hz | 60 → 30 ms | 93 % |
| `step_ash` | Steg | 140 ms | 4 352 → 2 434 Hz | 75 → 55 ms | 37 % |
| `step_armour` | Steg | 122 ms | ny: 2 354 Hz | ny: 25 ms | 57 % |
| `step_paw` | Steg | 50 ms | ny: 1 886 Hz | ny: 25 ms | 94 % |
| `land_stone` | Steg | 105 ms | 3 318 → 694 Hz | 55 → 45 ms | 99 % |
| `land_wood` | Steg | 145 ms | 3 318 → 553 Hz | 55 → 45 ms | 91 % |
| `land_soft` | Steg | 145 ms | 3 318 → 283 Hz | 55 → 55 ms | 94 % |
| `land_hard` | Tungt | 260 ms | 3 778 → 722 Hz | 110 → 65 ms | 99 % |

**`step_stone`: Läderstövel på sten**

- I verkligheten: Klacken ger ett kort, ganska ljust klick och kroppens tyngd en dov duns. Stenen själv klingar inte.
- Förr: Vitt brus i 45 ms och en svag ton. Det lät som ett fräs, med tyngdpunkten högt upp.
- Nu: Ett klick i ett band kring 1,5 kHz, en duns kring 105 Hz och ett svagt skrap av tån. Sex varianter.

**`step_cobble`: Stövel på kullersten**

- I verkligheten: Som sten, men ojämnare: de runda stenarna rör sig lite, och det finns grus mellan dem.
- Förr: Samma ljud som sten.
- Nu: Klick, duns och några gruskorn. Sex varianter.

**`step_wood`: Stövel på golvplankor**

- I verkligheten: Plankorna ligger fritt över bjälkar och ger en ihålig knack med några låga resonanser. Ibland knarrar en planka.
- Förr: En sinuston som föll från 150 till 90 Hz, och lite brus. Det lät mer som en trumma än som trä.
- Nu: Modalsyntes med träets deltoner (1 : 1,48 : 2,32 : 3,61 : 4,4) och en duns. En av sex varianter knarrar.

**`step_grass`: Fot genom gräs**

- I verkligheten: Stråna sveper mot skon med ett mjukt prassel, och marken under dämpar dunsen.
- Förr: Vitt brus i 70 ms.
- Nu: Ett svep av rosa brus vars band glider från 900 till 2 400 Hz, en dämpad duns och några få korn.

**`step_dirt`: Stövel på packad jord**

- I verkligheten: Jorden dämpar: en dov duns och lite grus.
- Förr: Vitt brus, med tyngdpunkten kring 4 000 Hz. Det lät som grus överallt.
- Nu: Brunt brus under 650 Hz, en duns och några gruskorn.

**`step_earth`: Fot på fuktig jord i källaren**

- I verkligheten: Nästan bara en mjuk, låg duns.
- Förr: Vitt brus med tyngdpunkten kring 3 100 Hz.
- Nu: Brunt brus under 380 Hz och en duns.

**`step_ash`: Fot i aska och bränd skorpa**

- I verkligheten: Askan pyser mjukt, och brända skorpor knastrar.
- Förr: Vitt brus med tyngdpunkten kring 4 350 Hz.
- Nu: Korta knaster mellan 1,2 och 2,6 kHz över ett mjukt pys.

**`step_armour`: Askvaktens steg**

- I verkligheten: En klack mot sten och ringbrynjans små ringar som slår mot varandra.
- Förr: Fanns inte. Fiendernas steg hördes inte alls.
- Nu: Klick, duns och fyra små metallklingningar med få, täta deltoner. Hörs svagare med avståndet.

**`step_paw`: Hundens tass**

- I verkligheten: En mjuk trampdyna och klorna som klickar.
- Förr: Fanns inte.
- Nu: Dovt brus under 500 Hz och ett mycket kort klick.

**`land_stone`: Landning på sten**

- I verkligheten: Två fötter slår i strax efter varandra. Det är tyngre än ett steg men lika torrt.
- Förr: Ett gemensamt landningsljud för alla underlag, med tyngdpunkten kring 3 300 Hz.
- Nu: Två slag 25 ms isär: klick och duns.

**`land_wood`: Landning på trä**

- I verkligheten: Som på sten, men plankorna resonerar.
- Förr: Samma landningsljud för alla underlag.
- Nu: Två slag med träets deltoner och en duns.

**`land_soft`: Landning på jord, gräs eller aska**

- I verkligheten: Två dova dunsar.
- Förr: Samma landningsljud för alla underlag.
- Nu: Två slag av brunt brus och en duns.

**`land_hard`: Hårt fall**

- I verkligheten: Hela kroppen slår i marken, utrustningen skramlar, och det kommer ett stön.
- Förr: Brus och en sinuston nära full nivå, med tyngdpunkten kring 3 800 Hz. Det lät som en smäll.
- Nu: En djup duns, ett kort skrammel och ett stön som formas av vokalens formanter.

## Rörelse

| Ljud | Kategori | Längd | Ljushet förr → nu | Klingar förr → nu | Bas nu |
|---|---|---|---|---|---|
| `jump` | Mjukt | 160 ms | 314 → 2 642 Hz | 85 → 45 ms | 9 % |
| `climb` | Mjukt | 360 ms | 4 394 → 1 766 Hz | 45 → 10 ms | 3 % |
| `scrape_wood` | Skrap | 420 ms | 3 382 → 1 635 Hz | 165 → 120 ms | 45 % |
| `scrape_stone` | Skrap | 450 ms | 3 382 → 1 149 Hz | 165 → 95 ms | 84 % |
| `scrape_metal` | Skrap | 380 ms | 3 382 → 3 999 Hz | 165 → 115 ms | 0 % |

**`jump`: Hopp**

- I verkligheten: Kläderna sveper uppåt, och man andas ut kort.
- Förr: En sinuston som steg från 240 till 420 Hz. Det lät som en signal i ett gammalt spel, inte som något i världen.
- Nu: Ett tygsvep vars band stiger, och en nästan tonlös utandning.

**`climb`: Dra sig upp över en kant**

- I verkligheten: Händerna slår mot stenen, tyget prasslar, och man andas ansträngt.
- Förr: Två brusstötar med tyngdpunkten kring 4 400 Hz.
- Nu: Två dova handslag, tygprassel och en ansträngd andning.

**`scrape_wood`: Trälåda eller tunna som släpas över sten**

- I verkligheten: Trä som släpas fastnar och släpper i snabb följd. Det ger ett knarr, med grus under.
- Förr: Ett gemensamt skrapljud för allt: vitt brus i 260 ms.
- Nu: Ett knarr av täta pulser genom träets formanter, grus och ett dovt muller.

**`scrape_stone`: Stenblock som knuffas över sten**

- I verkligheten: Sten mot sten mal lågt och ojämnt, och det smular.
- Förr: Samma skrapljud för allt.
- Nu: Brunt brus under 420 Hz som varierar i styrka, och smulor.

**`scrape_metal`: Järn som släpas över sten**

- I verkligheten: Ett hårt, ljust skrap och ett svagt gnissel.
- Förr: Samma skrapljud för allt.
- Nu: Ett smalt brusband kring 3,4 kHz som varierar, och en svag ton som darrar.

## Saker

| Ljud | Kategori | Längd | Ljushet förr → nu | Klingar förr → nu | Bas nu |
|---|---|---|---|---|---|
| `pickup` | Mjukt | 167 ms | 1 536 → 3 062 Hz | 55 → 20 ms | 5 % |
| `pickup_key` | Stål mot stål | 375 ms | 1 536 → 5 124 Hz | 55 → 155 ms | 0 % |
| `pickup_bread` | Mjukt | 160 ms | 1 536 → 2 667 Hz | 55 → 40 ms | 38 % |
| `pickup_flask` | Glas | 420 ms | 1 536 → 2 881 Hz | 55 → 125 ms | 2 % |
| `pickup_scroll` | Papper | 260 ms | 1 536 → 4 781 Hz | 55 → 10 ms | 0 % |
| `pickup_sword` | Stål mot stål | 1 190 ms | 1 536 → 3 997 Hz | 55 → 275 ms | 0 % |
| `pickup_metal` | Tungt järn | 437 ms | 1 536 → 650 Hz | 55 → 110 ms | 1 % |
| `pickup_wood` | Trä | 147 ms | 1 536 → 998 Hz | 55 → 40 ms | 35 % |
| `drop_metal` | Tungt järn | 598 ms | 2 398 → 811 Hz | 40 → 155 ms | 0 % |
| `drop_wood` | Trä | 185 ms | 2 398 → 580 Hz | 40 → 40 ms | 80 % |
| `drop_glass` | Glas | 380 ms | 2 398 → 3 999 Hz | 40 → 105 ms | 0 % |
| `drop_soft` | Mjukt | 135 ms | 2 398 → 2 675 Hz | 40 → 35 ms | 31 % |
| `eat` | Mjukt | 810 ms | 4 648 → 2 643 Hz | 50 → 45 ms | 48 % |
| `drink` | Vatten | 680 ms | 4 648 → 865 Hz | 50 → 35 ms | 21 % |
| `well` | Vatten | 1 290 ms | 2 633 → 2 251 Hz | 300 → 130 ms | 6 % |
| `scroll` | Papper | 450 ms | 4 818 → 4 370 Hz | 185 → 25 ms | 1 % |
| `refuse` | Röst | 300 ms | 2 802 → 1 342 Hz | 80 → 45 ms | 58 % |

**`pickup`: Plocka upp något**

- I verkligheten: Tyget prasslar, och saken tar emot i handen.
- Förr: En triangelton som steg från 520 till 780 Hz. Det var en signal, inte ett ljud från världen.
- Nu: Prassel mellan 1,1 och 2,6 kHz och en dov knack.

**`pickup_key`: Plocka upp en nyckel**

- I verkligheten: Små järnbitar klirrar mot varandra. Deltonerna är höga och klingar en stund.
- Förr: Samma signal som allt annat man plockade upp.
- Nu: Tre klirr med deltonerna hos en liten järnstav.

**`pickup_bread`: Plocka upp bröd**

- I verkligheten: Skorpan knastrar och tyget prasslar.
- Förr: Samma signal.
- Nu: Knaster och prassel.

**`pickup_flask`: Plocka upp en flaska**

- I verkligheten: Glaset klingar högt och tunt, och det som finns i flaskan skvalpar.
- Förr: Samma signal.
- Nu: Glasets deltoner (1 : 2,32 : 4,25 : 6,63) och ett skvalp.

**`pickup_scroll`: Plocka upp en rulle**

- I verkligheten: Torrt papper prasslar högt och klingar inte alls.
- Förr: Samma signal.
- Nu: Tätt prassel mellan 2,2 och 4,6 kHz.

**`pickup_sword`: Ta svärdet**

- I verkligheten: Klingan glider mot något och ringer sedan fritt.
- Förr: Samma signal.
- Nu: Ett glidande drag, sedan bladets deltoner. Bladet räknas som en fri stav: 1 : 2,76 : 5,40 : 8,93.

**`pickup_metal`: Lyfta ett järnlod eller en tacka**

- I verkligheten: En tung, dov duns som klingar lite.
- Förr: Samma signal.
- Nu: Järnplåtens deltoner med låg grundton och en duns.

**`pickup_wood`: Lyfta en pall**

- I verkligheten: Trä knackar mot trä.
- Förr: Samma signal.
- Nu: Träets deltoner och lite prassel.

**`drop_metal`: Järn som släpps på golvet**

- I verkligheten: En klang och en liten studs.
- Förr: Ett gemensamt ljud för allt som släpptes: en sinuston och brus.
- Nu: Järnets deltoner, en duns och ett andra, svagare slag 130 ms senare.

**`drop_wood`: Trä som släpps**

- I verkligheten: En knack, och ett skrammel när saken lägger sig.
- Förr: Samma ljud för allt.
- Nu: Två träslag.

**`drop_glass`: En flaska som ställs ned**

- I verkligheten: Glaset klingar och knackar mjukt.
- Förr: Samma ljud för allt.
- Nu: Glasets deltoner och en mjuk knack.

**`drop_soft`: Något mjukt som släpps**

- I verkligheten: En dämpad duns och tyg.
- Förr: Samma ljud för allt.
- Nu: Brunt brus under 500 Hz och prassel.

**`eat`: Äta bröd**

- I verkligheten: Tre knastriga bett och tuggande.
- Förr: Tre brusstötar med tyngdpunkten kring 4 650 Hz.
- Nu: Tre bett av knaster, vart och ett följt av ett dovt, pulserande tuggande.

**`drink`: Dricka ur flaskan**

- I verkligheten: Tre klunkar: ett dovt, kort ljud med en ton som faller.
- Förr: Samma ljud som att äta.
- Nu: Tre klunkar i smala, dova band med fallande ton, och ett litet klick efter varje.

**`well`: Ösa ur brunnen**

- I verkligheten: Hinken plaskar, droppar faller, sedan klunkar.
- Förr: Brus och en stigande ton.
- Nu: Ett plask, droppar som små stigande toner, sedan två klunkar.

**`scroll`: Rulla upp och läsa en rulle**

- I verkligheten: Papperet prasslar upp, och rullens trästav knackar.
- Förr: Vitt brus med tyngdpunkten kring 4 800 Hz.
- Nu: Prassel och en knack av trä.

**`refuse`: För tungt att lyfta**

- I verkligheten: En ansträngd andning, och något tungt som inte rör sig.
- Förr: Två fyrkantstoner, som ett felljud i ett gammalt spel.
- Nu: En ansträngd andning och en dov duns.

## Dörrar och mekanik

| Ljud | Kategori | Längd | Ljushet förr → nu | Klingar förr → nu | Bas nu |
|---|---|---|---|---|---|
| `door_open` | Mekanik | 720 ms | 2 724 → 971 Hz | 210 → 45 ms | 54 % |
| `hatch_open` | Mekanik | 580 ms | 2 724 → 467 Hz | 210 → 55 ms | 94 % |
| `door_locked` | Mekanik | 185 ms | 2 484 → 1 598 Hz | 40 → 35 ms | 43 % |
| `unlock` | Mekanik | 600 ms | 2 841 → 2 272 Hz | 35 → 50 ms | 12 % |
| `bolt` | Mekanik | 539 ms | 4 002 → 1 328 Hz | 35 → 75 ms | 7 % |
| `chain_up` | Mekanik | 1 250 ms | 4 236 → 4 018 Hz | 485 → 25 ms | 0 % |
| `chain_down` | Mekanik | 2 060 ms | 3 721 → 2 391 Hz | 90 → 265 ms | 82 % |
| `plate` | Mekanik | 238 ms | 4 842 → 723 Hz | 60 → 30 ms | 64 % |

**`door_open`: En tung trädörr öppnas**

- I verkligheten: Järnregeln klickar, gångjärnet knarrar, och dörren sveper med en fläkt av luft.
- Förr: En sågtand som steg från 90 till 140 Hz.
- Nu: Klick, knarr, luft, och en duns när dörren stannar.

**`hatch_open`: En lucka i golvet**

- I verkligheten: Ett kort knarr, och en tung duns när luckan faller bakåt.
- Förr: Samma ljud som en dörr.
- Nu: Knarr, och sedan trä och en duns.

**`door_locked`: En låst dörr**

- I verkligheten: Handtaget skramlar två gånger, och dörren knackar i karmen.
- Förr: Två fyrkantstoner.
- Nu: Två skrammel av regel och trä, och en knack.

**`unlock`: Låsa upp**

- I verkligheten: Nyckeln skrapar in, låsets delar klickar, låset vrids med en duns, och regeln glider undan.
- Förr: Fyrkantstoner.
- Nu: Skrap, tre klick, ett slag av järn och trä, och en glidning.

**`bolt`: Dra en tung regel**

- I verkligheten: Järn som skrapar längs en hylsa och stannar med en duns.
- Förr: Brus och en fyrkantston.
- Nu: Ett glidande skrap och ett slag av järn och trä.

**`chain_up`: Gallret vinschas upp**

- I verkligheten: Kedjan rasslar länk för länk, spärrhaken klickar, och vinschen knarrar.
- Förr: En fyrkantston som steg, och brus.
- Nu: 38 länkar som klingar var för sig, 15 klick från spärrhaken och ett långsamt knarr.

**`chain_down`: Gallret faller**

- I verkligheten: Kedjan rusar ut, och järngallret slår i marken med en lång klang.
- Förr: En fyrkantston som föll, och brus.
- Nu: En snabb rad av länkar och gallrets klang med många ojämna deltoner, och en duns.

**`plate`: En tryckplatta sjunker**

- I verkligheten: Sten skaver lite, och något därunder slår i.
- Förr: En fyrkantston och brus.
- Nu: Ett dovt skav, och ett slag av trä och järn.

## Strid

| Ljud | Kategori | Längd | Ljushet förr → nu | Klingar förr → nu | Bas nu |
|---|---|---|---|---|---|
| `swing` | Svep | 230 ms | 5 052 → 2 107 Hz | 105 → 85 ms | 1 % |
| `swing_heavy` | Svep | 320 ms | 5 052 → 1 549 Hz | 105 → 165 ms | 1 % |
| `swing_hound` | Röst | 235 ms | ny: 2 212 Hz | ny: 45 ms | 6 % |
| `hit_armour` | Stål mot stål | 1 265 ms | 3 887 → 1 985 Hz | 60 → 295 ms | 0 % |
| `hit_hound` | Kött och päls | 140 ms | 3 978 → 337 Hz | 65 → 35 ms | 99 % |
| `hit_dragon` | Fjäll | 440 ms | 3 706 → 769 Hz | 95 → 90 ms | 72 % |
| `hit_scale` | Stål mot stål | 462 ms | 4 721 → 3 267 Hz | 110 → 130 ms | 0 % |
| `hurt` | Röst | 225 ms | 3 113 → 1 615 Hz | 100 → 25 ms | 57 % |
| `strike_wood` | Trä | 140 ms | ny: 776 Hz | ny: 45 ms | 43 % |
| `strike_stone` | Sten | 330 ms | ny: 3 032 Hz | ny: 95 ms | 0 % |
| `strike_metal` | Stål mot stål | 1 800 ms | ny: 2 043 Hz | ny: 500 ms | 0 % |
| `notice` | Röst | 280 ms | 3 447 → 2 283 Hz | 40 → 90 ms | 4 % |
| `notice_hound` | Röst | 520 ms | 3 447 → 1 412 Hz | 40 → 55 ms | 12 % |
| `guard_fall` | Tungt järn | 950 ms | 4 381 → 2 903 Hz | 160 → 190 ms | 4 % |
| `yelp` | Röst | 450 ms | 3 657 → 1 733 Hz | 160 → 85 ms | 5 % |

**`swing`: Tyras svärd genom luften**

- I verkligheten: Ett blad som skär genom luften ger brus vars band stiger och faller med farten. Det sväller och klingar av, utan klick.
- Förr: Brus i 120 ms med toppen direkt, och tyngdpunkten kring 5 050 Hz. Det lät som ett fräs.
- Nu: Rosa brus genom ett band som följer svepets fart, från 420 till 2 100 Hz och tillbaka. Fyra varianter.

**`swing_heavy`: Askvaktens tyngre hugg**

- I verkligheten: En större klinga med större kraft: djupare och längre, och rustningen rör sig.
- Förr: Samma ljud som Tyras hugg.
- Nu: Ett djupare och längre svep, och brynjan som klirrar.

**`swing_hound`: Hunden hugger**

- I verkligheten: Ett morrande och käkarna som slår ihop.
- Förr: Inget ljud.
- Nu: Ett morr som formas av formanter och darrar, och ett hårt klick.

**`hit_armour`: Stål mot en bröstplåt av järn**

- I verkligheten: Först en skarp kontakt. Sedan klingar plåten med ojämna deltoner, och klingan ringer, i flera tiondelar av en sekund.
- Förr: En fyrkantston som föll från 900 till 500 Hz och klingade 60 ms.
- Nu: Kontakten, plåtens deltoner, bladets deltoner och några gnistor. Klingar cirka 300 ms.

**`hit_hound`: Ett hugg på en hund**

- I verkligheten: En dov duns i päls och kött. Nästan allt ligger lågt.
- Förr: Brus och en sågtand, med tyngdpunkten kring 4 000 Hz.
- Nu: En sinusduns som faller från 135 till 90 Hz, och dovt brus.

**`hit_dragon`: Ett hugg på drakens sänkta huvud**

- I verkligheten: Fjällen knäcks, skallen dunsar, och draken grymtar.
- Förr: Brus och en sågtand.
- Nu: Knäck, en djup duns och ett kort, lågt vrål.

**`hit_scale`: Svärdet glider av drakens kropp**

- I verkligheten: Ett skarpt klick, ett skrap, och bladet ringer.
- Förr: En fyrkantston.
- Nu: Klick, bladets deltoner och ett skrap som glider nedåt.

**`hurt`: Tyra blir träffad eller faller**

- I verkligheten: Ett slag genom tyg och läder och en kort andning av smärta.
- Förr: En sågtand som föll från 320 till 180 Hz.
- Nu: En dov duns och en stönande utandning som formas av vokalen "uh".

**`strike_wood`: Svärdet hugger i trä**

- I verkligheten: En fast knack, träets resonans och flisor. Klingar kort.
- Förr: Fanns inte. Ett hugg mot en låda hördes inte.
- Nu: Knack, träets deltoner, några flisor och en svag ring från bladet.

**`strike_stone`: Svärdet slår i sten**

- I verkligheten: Ett hårt klack, grus och en gnista. Stenen klingar inte, men stål mot sten är skarpt.
- Förr: Fanns inte.
- Nu: Ett hårt klack, grus, en kort ring från bladet och en duns.

**`strike_metal`: Svärdet slår i städet**

- I verkligheten: Stål mot stål: en lång, ljus klang. Städet klingar med sina egna deltoner i nästan en sekund.
- Förr: Fanns inte.
- Nu: Kontakten, städets deltoner (1 : 2 : 2,41 : 3 : 4,18 : 5,43) och bladets ring. Klingar cirka 500 ms.

**`notice`: En askvakt får syn på Tyra**

- I verkligheten: Rustningen skramlar när den vänder sig, och den grymtar lågt.
- Förr: Två fyrkantstoner, som ett larm.
- Nu: Brynjan klirrar och ett lågt grymt.

**`notice_hound`: En hund får syn på Tyra**

- I verkligheten: Ett lågt, mullrande morr.
- Förr: Samma larm som för vakterna.
- Nu: Ett morr kring 85 Hz med formanter och ett snabbt darr.

**`guard_fall`: En askvakt faller sönder**

- I verkligheten: Plåtarna rasar till marken, den ena efter den andra, och askan fräser.
- Förr: Brus och en fyrkantston som föll.
- Nu: Sex järnslag efter varandra, en duns och ett fräs av aska.

**`yelp`: En hund dör**

- I verkligheten: Ett högt gnäll som faller, och kroppen som faller.
- Förr: En sågtand som föll från 700 till 300 Hz.
- Nu: Ett gnäll som formas av formanter och faller, och en dov duns.

## Draken

| Ljud | Kategori | Längd | Ljushet förr → nu | Klingar förr → nu | Bas nu |
|---|---|---|---|---|---|
| `dragon_wake` | Vrål | 1 300 ms | 2 626 → 957 Hz | 420 → 240 ms | 29 % |
| `dragon_rage` | Vrål | 1 500 ms | 2 921 → 978 Hz | 340 → 295 ms | 25 % |
| `dragon_crouch` | Vrål | 700 ms | 2 338 → 1 069 Hz | 180 → 35 ms | 28 % |
| `dragon_inhale` | Eld | 620 ms | 4 117 → 2 576 Hz | 80 → 80 ms | 9 % |
| `dragon_fire` | Eld | 1 600 ms | 3 595 → 1 790 Hz | 1 130 → 275 ms | 74 % |
| `dragon_charge` | Tungt | 920 ms | 3 376 → 533 Hz | 80 → 60 ms | 97 % |
| `dragon_thud` | Tungt | 760 ms | 3 003 → 380 Hz | 160 → 160 ms | 100 % |
| `dragon_stunned` | Tungt | 1 200 ms | 3 361 → 771 Hz | 160 → 110 ms | 68 % |
| `dragon_claw_raise` | Vrål | 600 ms | 3 247 → 1 046 Hz | 300 → 65 ms | 30 % |
| `dragon_claw` | Tungt | 390 ms | 2 765 → 716 Hz | 130 → 60 ms | 52 % |
| `dragon_tail_coil` | Fjäll | 720 ms | 4 237 → 1 936 Hz | 145 → 10 ms | 17 % |
| `dragon_tail` | Tungt | 530 ms | 4 831 → 551 Hz | 195 → 60 ms | 55 % |
| `dragon_death` | Vrål | 2 800 ms | 2 930 → 1 029 Hz | 710 → 295 ms | 29 % |
| `dragon_takeoff` | Tungt | 1 350 ms | ny: 1 113 Hz | ny: 165 ms | 85 % |
| `dragon_wings` | Tungt | 360 ms | ny: 391 Hz | ny: 100 ms | 87 % |
| `dragon_strafe` | Eld | 1 700 ms | ny: 1 539 Hz | ny: 240 ms | 39 % |
| `dragon_land` | Tungt | 680 ms | ny: 499 Hz | ny: 90 ms | 99 % |

**`dragon_wake`: Draken vaknar**

- I verkligheten: Ett djupt morr som stiger till ett vrål, och marken som skakar.
- Förr: Två sågtänder.
- Nu: Ett vrål ur en stor strupe: grov, darrande grundton med en undertom, fyra formanter som glider, och ett muller.

**`dragon_rage`: Drakens raseri**

- I verkligheten: Ett längre, grövre vrål, högre än när den vaknar.
- Förr: Två sågtänder.
- Nu: Samma vrål, högre och grövre, och ett muller.

**`dragon_crouch`: Draken laddar en rusning**

- I verkligheten: Ett lågt morr och fjäll som prasslar.
- Förr: En sågtand.
- Nu: Ett lågt morr och fjällprassel.

**`dragon_inhale`: Draken drar efter andan**

- I verkligheten: Ett sug av luft som stiger, och ett knaster djupt i svalget.
- Förr: Brus som svepte.
- Nu: Brus vars band stiger från 300 till 1 400 Hz och tystnar tvärt, knaster och ett muller.

**`dragon_fire`: Drakeld**

- I verkligheten: Först ett djupt "whoomph", sedan en dånande ström av lågor som mullrar och sprakar.
- Förr: Vitt brus i 1,4 s, med tyngdpunkten kring 3 600 Hz. Det lät som ett fräs, inte som eld.
- Nu: Brunt och rosa brus med turbulens som varierar, sprakande knaster och en djup inledande stöt.

**`dragon_charge`: Draken rusar**

- I verkligheten: Fyra väldiga steg som skakar marken, och fjäll som skramlar.
- Förr: Tre brusstötar.
- Nu: Fyra djupa dunsar med grus, och ett morr.

**`dragon_thud`: Draken krockar med fältets kant**

- I verkligheten: En väldig smäll och nedfallande skräp.
- Förr: Brus och en sinuston.
- Nu: En djup duns som faller från 45 till 30 Hz, en smäll och skräp.

**`dragon_stunned`: Draken springer in i en sten**

- I verkligheten: En krasch och sedan ett omtöcknat, fallande stön.
- Förr: Brus och en sågtand.
- Nu: Krasch, grus och ett vrål som sjunker.

**`dragon_claw_raise`: Draken drar tillbaka klon**

- I verkligheten: Ett stigande morr och prassel av fjäll och läderartade vingar.
- Förr: En sågtand och brus.
- Nu: Ett stigande vrål och prassel.

**`dragon_claw`: Klon river nedåt**

- I verkligheten: Ett tungt svep, rivande skrap och tassen som slår i marken.
- Förr: Brus och en sågtand.
- Nu: Ett djupt svep, tre rivande skrap och en duns.

**`dragon_tail_coil`: Draken rullar ihop svansen**

- I verkligheten: Fjällen prasslar allt snabbare, och draken morrar lågt.
- Förr: Brus som svepte och en sågtand.
- Nu: Prassel som tätnar och ett lågt morr.

**`dragon_tail`: Svansen sveper**

- I verkligheten: Ett väldigt svep som slutar i en smäll och en duns.
- Förr: Brus, med tyngdpunkten kring 4 800 Hz.
- Nu: Ett djupt svep, en smäll och en duns.

**`dragon_death`: Draken dör**

- I verkligheten: Ett långt vrål som sjunker bort, kroppen som rasar ihop, och glöd som knastrar.
- Förr: En sågtand som föll, och brus.
- Nu: Ett vrål som sjunker från 95 till 30 Hz, ett muller och knaster.

**`dragon_takeoff`: Draken lyfter**

- I verkligheten: Tre väldiga vingslag som pressar luften nedåt, och damm som virvlar.
- Förr: Fanns inte.
- Nu: Tre vingslag av dovt brus och duns, och ett virvlande brus.

**`dragon_wings`: Ett vingslag i flykten**

- I verkligheten: Ett djupt, dovt luftslag.
- Förr: Fanns inte.
- Nu: Dovt brus under 420 Hz och en duns.

**`dragon_strafe`: Draken sprutar eld i flykten**

- I verkligheten: Ett vrål över en ström av lågor.
- Förr: Fanns inte.
- Nu: Eldens brus och knaster, ett vrål, och mjuk mättning så att vrålets toppar rundas av.

**`dragon_land`: Draken landar**

- I verkligheten: Fötterna slår i marken, vingarna lägger sig, och skräp faller.
- Förr: Fanns inte.
- Nu: Två djupa dunsar, ett vingslag och grus.

## Musik

| Ljud | Kategori | Längd | Ljushet förr → nu | Klingar förr → nu | Bas nu |
|---|---|---|---|---|---|
| `music_title` | Musik | 8 000 ms | 632 → 1 965 Hz | 250 → 615 ms | 74 % |
| `music_win` | Musik | 2 810 ms | 3 969 → 2 600 Hz | 145 → 460 ms | 0 % |
| `music_gameover` | Musik | 2 880 ms | 571 → 1 803 Hz | 670 → 755 ms | 87 % |
| `music_key` | Musik | 680 ms | 3 942 → 1 613 Hz | 75 → 240 ms | 0 % |

**`music_title`: Titelmelodin**

- I verkligheten: En knäppt luta över en mjuk bordun.
- Förr: En triangelvåg.
- Nu: En knäppt sträng (Karplus–Strong: en stöt av brus som cirkulerar i en kort, dämpad fördröjning) över en bordun.

**`music_win`: Seger**

- I verkligheten: En ljus fanfar på luta, där de sista tonerna klingar som klockor.
- Förr: En fyrkantsvåg.
- Nu: Knäppt sträng och klockor med klockans deltoner.

**`music_gameover`: Förlust**

- I verkligheten: Långsamma, låga toner på luta över en bordun som tonar bort.
- Förr: En triangelvåg.
- Nu: Knäppt sträng och bordun.

**`music_key`: En nyckel passar**

- I verkligheten: Tre små klockor.
- Förr: En fyrkantsvåg.
- Nu: Tre klockor.

## Bakgrund

| Ljud | Kategori | Längd | Ljushet förr → nu | Klingar förr → nu | Bas nu |
|---|---|---|---|---|---|
| `amb_forest` | Bakgrund | 8 500 ms | 2 702 → 3 322 Hz | 3 620 → 7 630 ms | 22 % |
| `amb_forest_night` | Bakgrund | 8 500 ms | 2 702 → 2 110 Hz | 3 620 → 1 805 ms | 30 % |
| `amb_burnt` | Bakgrund | 8 500 ms | 2 886 → 2 181 Hz | 2 575 → 1 440 ms | 26 % |
| `amb_field` | Bakgrund | 8 500 ms | 2 414 → 1 908 Hz | 1 450 → 3 235 ms | 37 % |
| `amb_yard` | Bakgrund | 8 500 ms | 2 903 → 2 352 Hz | 3 470 → 485 ms | 20 % |
| `amb_yard_night` | Bakgrund | 8 500 ms | 2 903 → 2 246 Hz | 3 470 → 1 365 ms | 23 % |
| `amb_room` | Bakgrund | 8 500 ms | 2 295 → 279 Hz | 2 225 → 10 ms | 95 % |
| `amb_cellar` | Bakgrund | 8 500 ms | 2 169 → 254 Hz | 2 805 → 140 ms | 98 % |
| `amb_tower` | Bakgrund | 8 500 ms | 3 164 → 2 294 Hz | 115 → 5 505 ms | 16 % |

**`amb_forest`: Skogen på dagen**

- I verkligheten: Vind i granarna, löv som prasslar, fåglar då och då.
- Förr: 4 s brus.
- Nu: 8,5 s: vind med byar, löv och sju fågelsånger.

**`amb_forest_night`: Skogen på natten**

- I verkligheten: En svag vind, syrsor och en uggla långt borta.
- Förr: Samma som på dagen.
- Nu: Vind, två syrsor som spelar i takt, och en uggla.

**`amb_burnt`: Den brända skogen**

- I verkligheten: Vind genom döda stammar och glöd som knastrar.
- Förr: 4 s brus.
- Nu: Vind, knaster och ett lågt muller.

**`amb_field`: Askfältet**

- I verkligheten: Vindbyar över öppen mark, glöd som tickar.
- Förr: 4 s brus.
- Nu: Byig vind och glesa knaster.

**`amb_yard`: Borggården på dagen**

- I verkligheten: Vind över murarna och kråkor långt borta.
- Förr: 4 s brus.
- Nu: Vind och tre kråkor.

**`amb_yard_night`: Borggården på natten**

- I verkligheten: Vind över murarna och en uggla.
- Förr: Samma som på dagen.
- Nu: Vind och en uggla.

**`amb_room`: Ett stenrum**

- I verkligheten: Stillastående luft med ett lågt sus, en droppe då och då.
- Förr: 4 s brus med tyngdpunkten kring 2 300 Hz, för ljust för ett stilla rum.
- Nu: Brunt brus under 220 Hz och två droppar.

**`amb_cellar`: Källaren**

- I verkligheten: Ett djupt, fuktigt sus, vatten som droppar, en bräda som knarrar.
- Förr: 4 s brus med tyngdpunkten kring 2 200 Hz.
- Nu: Brunt brus under 160 Hz, fyra droppar och ett knarr.

**`amb_tower`: Ett torn**

- I verkligheten: Vinden viner genom skottgluggarna.
- Förr: 4 s brus.
- Nu: Vind och två smala band som viner och varierar med byarna.
