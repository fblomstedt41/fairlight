# Redigeringsläget

Välj **Level editor** i spelets meny. Texterna i spelet och editorn är på engelska; här står deras namn som de syns. Editorn öppnar den karta som spelet använder, visar ett utrymme i taget och har en panel till höger. Esc går tillbaka till menyn.

Editorn ritar med spelets egen ritkod, med ljus och skuggor. Alla väggar visas som socklar, så att inget skymmer.

## Verktyg

| Verktyg | Gör |
|---|---|
| Select and move | Klick markerar en sak, en öppning eller en mekanism. Dra flyttar en sak. Klick på tomt golv markerar utrymmet |
| New space | Dra upp en rektangel på golvet. Typen väljs i panelen. Väggar dras automatiskt |
| Stairs up | Tryck där trappan ska börja och dra åt det håll den ska gå uppåt. Trappan når våningen ovanför, och våningen får ett hål där huvudet annars skulle slå i taket |
| Opening | Klick nära en vägg sätter ett dörrhål (Doorway), en dörr (Door), en låst dörr (Locked door), ett gallerfönster (Barred window) eller en öppen sida (Open side) |
| Place thing | Klick ställer den valda saken på golvet, eller ovanpå det som står där |
| Mechanism | Klick sätter en tryckplatta eller en korg, kopplad till den senast satta dörren |

Sakerna i listan är spelets alla arketyper: startplatsen (`player`), draken, fiender, möbler, föremål och ljuskällor (`walltorch`, `brazier`, `candle`, `lantern`, `torch`).

## Egenskaper

Det markerade visas under **Selected**. Ändra och tryck **Apply**.

- **Sak:** namn, etikett, text (för rullar), vilken dörr en nyckel öppnar (*Opens door*), vem som bär saken (*Carried by*), och om den är vriden ett kvarts varv.
- **Dörr:** namn, låst, mekanisk (öppnas bara av en mekanism), galler (går att se igenom), och regel på ena sidan.
- **Mekanism:** vilken dörr den styr och vilken vikt som krävs.
- **Utrymme:** namn, typ, golv, golvhöjd, höjd och atmosfär (*Atmosphere*: `mist`, `ash`, `embers`, `dust` eller `none`).

En nyckel öppnar dörren vars namn står i fältet *Opens door*. En fiende tappar det den bär när den dör.

**Make goal** gör den markerade varelsen till spelets mål: när den dör är spelet vunnet.

## Torn och våningar

1. Markera ett rum och tryck **New floor above**. En våning med samma golvyta läggs ovanpå, och editorn visar den.
2. Gå ned till rummet med PgDn, välj **Stairs up** och dra från trappans fot åt det håll den ska stiga.
3. Trappan har ett steg per kvarts höjd, 0,4 rutor långa. Får den inte plats säger statusraden hur lång den behöver vara.

Ångra tar bort hela trappan med sitt hål. **Remove floor hole** tar bort det senast gjorda hålet i det visade utrymmet. Ett utrymme utan tak, som en gård, kan inte ha en våning ovanpå.

## Tid och väder

- **Time of day shown** är ett reglage för vilken timme editorn visar, så att ett rum går att se i skymningen eller på natten medan man bygger. Det ändrar inte kartan.
- **Clock and weather...** ställer in kartans klocka och väder: starttimme, hur många minuter i verkligheten ett dygn tar, en fast timme (tomt betyder att klockan går), andel regn och andel moln.
- Atmosfären väljs per utrymme under **Selected**: markdimma (`mist`), aska (`ash`), aska och glöd (`embers`), damm (`dust`).
- Vid zoom under 0,5 visar editorn bara grundljuset, utan ljuskällor och partiklar, så att stora utrymmen förblir snabba.

## Tangenter

| Tangent | Gör |
|---|---|
| Delete | Tar bort det markerade |
| Ctrl+Z, Ctrl+Y | Ångra, gör om |
| PgUp, PgDn | Byter utrymme |
| F5 | Provspelar. F5 igen går tillbaka till editorn |
| Ctrl+S | Sparar |
| Esc | Till menyn |

## Granskning

Kartan granskas efter varje ändring. Överst i bilden står felen:

- **Fel i uppbyggnaden**, som en sak inuti en vägg eller en nyckel till en dörr som inte finns. Kartan går då inte att provspela eller spara.
- **Fel i nåbarhet**, som ett utrymme ingen kan komma till. De stoppar inte arbetet, eftersom en halvfärdig karta ofta ser ut så.

Står det *The level is valid and can be won* går varje utrymme, varje nyckel och målet att nå i rätt ordning.

## Filer

**Save** skriver kartan till `~/.askvinge/levels/<kartans namn>.json`, eller till filen som gavs med `--level`. Den sparade kartan blir också den som **New game** använder tills programmet stängs.

Starta spelet med en sparad karta:

```
java -jar target/askvinge.jar --level ~/.askvinge/levels/min-karta.json
```

## Att tänka på

- Ett utrymme måste vara minst 2 × 2 rutor och får inte överlappa ett annat.
- När ett utrymme läggs till eller tas bort dras väggarna om. Öppningar som fortfarande passar i en vägg följer med, övriga faller bort. Statusraden säger hur många.
- Luckor i golvet, som källarluckan i köket, går ännu inte att göra i editorn. De skrivs i kartfilen.
- Trappor går bara uppåt från det visade utrymmet. För en trappa ned: gå till våningen under och bygg den därifrån.
