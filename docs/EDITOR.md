# Redigeringsläget

Välj **Redigera** i spelets meny. Editorn öppnar den karta som spelet använder, visar ett utrymme i taget och har en panel till höger. Esc går tillbaka till menyn.

Editorn ritar med spelets egen ritkod. Alla väggar visas som socklar, så att inget skymmer.

## Verktyg

| Verktyg | Gör |
|---|---|
| Markera och flytta | Klick markerar en sak, en öppning eller en mekanism. Dra flyttar en sak. Klick på tomt golv markerar utrymmet |
| Nytt utrymme | Dra upp en rektangel på golvet. Typen väljs i panelen. Väggar dras automatiskt |
| Öppning | Klick nära en vägg sätter ett dörrhål, en dörr, en låst dörr, ett gallerfönster eller en öppen sida |
| Sätt ut sak | Klick ställer den valda saken på golvet, eller ovanpå det som står där |
| Mekanism | Klick sätter en tryckplatta eller en korg, kopplad till den senast satta dörren |

Sakerna i listan är spelets alla arketyper: startplatsen (`player`), draken, fiender, möbler och föremål.

## Egenskaper

Det markerade visas under **Markerat**. Ändra och tryck **Verkställ**.

- **Sak:** namn, etikett, text (för rullar), vilken dörr en nyckel öppnar, vem som bär saken, och om den är vriden ett kvarts varv.
- **Dörr:** namn, låst, mekanisk (öppnas bara av en mekanism), galler (går att se igenom), och regel på ena sidan.
- **Mekanism:** vilken dörr den styr och vilken vikt som krävs.
- **Utrymme:** namn, typ, golv, golvhöjd och höjd.

En nyckel öppnar dörren vars namn står i fältet *Öppnar dörr*. En fiende tappar det den bär när den dör.

**Gör till mål** gör den markerade varelsen till spelets mål: när den dör är spelet vunnet.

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

Står det *Kartan är giltig och går att vinna* går varje utrymme, varje nyckel och målet att nå i rätt ordning.

## Filer

**Spara** skriver kartan till `~/.askvinge/levels/<kartans namn>.json`, eller till filen som gavs med `--level`. Den sparade kartan blir också den som **Nytt spel** använder tills programmet stängs.

Starta spelet med en sparad karta:

```
java -jar target/askvinge.jar --level ~/.askvinge/levels/min-karta.json
```

## Att tänka på

- Ett utrymme måste vara minst 2 × 2 rutor och får inte överlappa ett annat.
- När ett utrymme läggs till eller tas bort dras väggarna om. Öppningar som fortfarande passar i en vägg följer med, övriga faller bort. Statusraden säger hur många.
- Trappor byggs av trappsteg (`step`) om 0,25 i höjd. Golvhål för trappor mellan våningar och luckor i golvet går ännu inte att göra i editorn; de skrivs i kartfilen.
- Editorns panel är inte provkörd av en människa. Dess logik och bild är testade automatiskt.
