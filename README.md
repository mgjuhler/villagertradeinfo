# VillagerTradeInfo

Fabric-klientmod til Minecraft, der viser alle handler hos villagers omkring dig på én skærm. Du kan søge, filtrere, se et kartotek over fortryllelsesbøger med dine egne markeringer, og blive ledt hen til den villager, der sælger det, du har valgt.

Understøtter Minecraft **26.1 – 26.1.2** i **singleplayer**. Kræver [Fabric API](https://modrinth.com/mod/fabric-api) og [Cloth Config](https://modrinth.com/mod/cloth-config). [Mod Menu](https://modrinth.com/mod/modmenu) er valgfri og giver adgang til indstillingerne.

## Sådan bruger du den

Tryk **V** (kan ændres under Indstillinger → Styring). Skærmen scanner villagers inden for radius og viser dem.

### To faner

- **Bøger** er kartoteket: én linje pr. fortryllelse, villagers kan sælge, med den bedste handel blandt dine villagers. Bedst betyder på lager, så højeste niveau, så laveste pris, så nærmest. Fortryllelser, ingen sælger, står der også. Sælger flere villagers den samme, kan linjen foldes ud.
- **Alle handler** viser hver handel hos alle villagers og omvandrende handlende i radius, også det, de køber.

### Søgning og filtre

- **Søg** finder på navn og på spillets engelske id, så "mending" virker, selv om spillet står på dansk. På fanen Alle handler søger den også i betalingen og i erhvervet, så "librarian" finder bibliotekarerne.
- **★ Markerede** viser kun det, du har sat stjerne på. Klik på stjernen yderst til venstre på en linje for at markere. Markeringerne gemmes pr. verden.
- **Kun maks-niveau** viser kun bøger på fortryllelsens højeste niveau.
- **Kan købes nu** skjuler udsolgte handler og bøger, ingen sælger.
- **Maks pris** er en grænse i smaragder.
- **Erhverv** findes på fanen Alle handler.

Filtrene kan kombineres. De huskes, mens spillet kører, men nulstilles, når du starter spillet igen.

### Prisen

Prisen er den, du selv får i villagerens handelsvindue lige nu: med rabat efter helbredelse, med Hero of the Village og med den aktuelle efterspørgsel. Udsolgte handler vises gennemstreget.

### Vejvisning

Klik på en linje. Skærmen lukker, villageren får et omrids, der kan ses gennem vægge, og øverst på skærmen står, hvad du er på vej efter, afstanden og en pil. Vejvisningen slutter, når du åbner villageren. Du kan også sætte en tast til "Stop vejvisning".

## Godt at vide

- En villager, der aldrig har været åbnet, får først fastlagt sine handler, når nogen kigger. Scanningen kigger for dig. Det låser dem ikke: handlerne låses stadig først, når du handler første gang, så du kan fortsat bytte arbejdsblokken ud for at få nye.
- Scanningen ændrer ellers intet hos villagers: ikke lager, ikke efterspørgsel og ikke dit omdømme.
- Kun villagers, spillet har indlæst omkring dig, kan findes. En stor radius giver ikke flere end dem.
- Modden virker ikke på servere endnu. Dér viser skærmen "Virker kun i singleplayer".

## Indstillinger

Mod Menu → VillagerTradeInfo, eller filen `config/villagertradeinfo/config.json`: radius, hvilken fane skærmen åbner på, om omvandrende handlende skal med, og om omrids og pil skal vises. Markeringerne ligger i `config/villagertradeinfo/marks.json`.

## Byg selv

Kræver JDK 25.

```
gradlew build              # jar i build/libs + enhedstests
gradlew runClientGameTest  # automatiske in-game-tests
```

## Licens

MIT.

---

## English

VillagerTradeInfo is a client-side Fabric mod that shows every trade of the villagers around you on one screen. Press **V**.

- **Books** is a catalogue of the enchanted books villagers can sell, with the best offer among your villagers for each, including the ones nobody sells.
- **All trades** lists every trade of every villager and wandering trader in range.
- Search by name or by the game's English id. Filters: marked, top level only, can be bought now, max price, profession. They combine.
- The price is the one you get in the villager's own trading window right now.
- Click a line to be led to that villager: an outline visible through walls, and an arrow with the distance on screen.

Singleplayer only for now. Requires Fabric API and Cloth Config; Mod Menu is optional. Scanning a villager that was never opened makes the game fix its trades, as opening it would; it does not lock them.
