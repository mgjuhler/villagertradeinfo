# VillagerTradeInfo — projektnoter

Ren Fabric-**klientmod** til Minecraft **26.1.2** (range `~26.1`): én skærm med alle handler hos villagers i en radius, med søgning, filtre, kartotek over fortryllelsesbøger, egne markeringer og vejvisning hen til den valgte villager. Kun singleplayer i første udgave.

- Spec: `docs/superpowers/specs/2026-12-01-villagertradeinfo-design.html`
- Plan: `docs/superpowers/plans/2026-12-01-villagertradeinfo.html`

## Status (2026-12-01)

- Opgave 1–9 i planen er bygget og testet automatisk: 65 JUnit-tests og 61 in-game-tjek, alle grønne. Uafhængigt review af hele grenen er kørt (Opus; Fable-reviewet ramte grænsen), og syv fund er rettet med test først.
- Standardtasten er **K**, ikke V som i spec'en: V åbner AutoFish i Mads' Fabulously Optimized-instans (tjekket i `options.txt` 01-12).
- Jarren ligger i Mads' instans (`Fabulously Optimized (1)\mods`).
- **Udestår:** Mads' egen afprøvning (find en bog blandt hans villagers, sammenlign tre priser, mærk efter hak med alle villagers i radius), CurseForge-projektet (oprettes af Mads), release 1.0.0.
- Fase 2 (servere) er ikke bestilt.

## Build og test

```powershell
$env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\jdk-25.0.3.9-hotspot'   # JDK 25 påkrævet
.\gradlew.bat build              # kompilerer + JUnit; jar i build\libs\
.\gradlew.bat runClientGameTest  # automatiske in-game-tests (ca. 1 min)
```

Fra WSL: `powershell.exe -NoProfile -ExecutionPolicy Bypass -File 'C:\dev\villagertradeinfo\gradle-task.ps1' build runClientGameTest --no-daemon`. `build` kompilerer ikke gametest-kildesættet. Git i `/mnt/c` via Windows-git.

Toolchain som MapPregen og AutoToolSwap: Java 25, Gradle 9.5.1, loom 1.17-SNAPSHOT, Fabric Loader 0.19.3, Fabric API 0.155.2+26.1.2, Cloth Config 26.1.154, Mod Menu 18.0.0. API-navne slås op med javap mod `C:\Users\mgjuh\.gradle\caches\fabric-loom\26.1.2\minecraft-client.jar`.

### API-noter for 26.1.2

- Villagers: `net.minecraft.world.entity.npc.villager.{Villager,AbstractVillager,VillagerData,VillagerProfession}`, `...npc.wanderingtrader.WanderingTrader`.
- Prisen, som spillet regner den (`Villager.updateSpecialPrices`, `MerchantOffer.getCostA`): `clamp(grund + max(0, floor(grund·demand·mult)) − floor(omdømme·mult) − [hero: max(1, floor((0,3 + 0,0625·niveau)·grund))], 1, stakstørrelse)`.
- `AbstractVillager.getOffers()` fastlægger handlerne første gang, den kaldes.
- Bogens fortryllelser: `DataComponents.STORED_ENCHANTMENTS`. Handelsbare: tagget `EnchantmentTags.TRADEABLE`.
- Fra klient til server i singleplayer: `mc.getSingleplayerServer().submit(Supplier)`.
- GUI: `Screen.extractRenderState(GuiGraphicsExtractor, …)`, `ObjectSelectionList.Entry.extractContent(…)`, `g.text / centeredText / fill / fakeItem`. Museklik: `mouseClicked(MouseButtonEvent, boolean)`.
- HUD: Fabric `HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR, id, element)`.
- Omrids: `Minecraft.shouldEntityAppearGlowing(Entity)`.
- Fabrics `UseEntityCallback` fyres på klienten kun ved et rigtigt højreklik (`Minecraft.startUseItem`), ikke ved et direkte kald af `gameMode.interact`.
- I gametests kører serveren kun, mens testen tikker spillet. En test, der venter på en `CompletableFuture` fra serveren, skal tikke imens.

## Arkitektur

- `core/` (kildesæt `main`) — ren JVM-logik, ingen Minecraft-imports, JUnit-testet: `model/` (øjebliksbillede som records), `PriceCalculator`, `BookCatalog`, `TradeList`, `TradeFilter`, `TradeRow`, `Search`, `Marks` + `MarksIO`, `GuideMath`, `config/`.
- `source/` — `TradeSource` er grænsen: skærm og vejvisning kender kun den. `SingleplayerTradeSource` læser på serverens tråd og returnerer rene data. En serverkilde (fase 2) sættes på her.
- `screen/` — `TradeScreen` og `TradeRowList`.
- `guide/` — `Guide` (målet, følger villageren, opdager når den er væk) og `GuideHud`.
- `mixin/MinecraftGlowMixin` — den eneste mixin. Spillet afgør omrids ud fra et flag, serveren sætter; der er ingen anden måde at give ét væsen omrids for én spiller.

### Adfærdsregler der er nemme at glemme

- **Scanningen læser kun.** Den kalder aldrig `updateSpecialPrices`, `startTrading` eller `stopTrading`. Prisen beregnes fra tallene i øjebliksbilledet og sammenlignes med spillets eget vindue i gametests.
- **Filtre før bedste handel.** Først maks-niveau: sælges fortryllelsen ikke på højeste niveau, vises "ingen sælger den". Derefter pris og lager: fjerner de alle sælgere, skjules linjen, for den sælges jo. "Ingen sælger den" skjules, når "Kan købes nu" er slået til.
- **Maks pris gælder kun betaling i smaragder**, og ikke handler, hvor villageren køber.
- **En købs-handel har det købte som emne** (linjen hedder Papir, nøglen er `item:minecraft:paper`).
- **Kartoteket = handelsbare fortryllelser plus alt, der faktisk sælges.**
- **Niveau vises ikke for fortryllelser med højeste niveau 1** ("Mending", ikke "Mending I"), som spillet selv gør.
- **Markeringer** ligger i `config/villagertradeinfo/marks.json` med verdenens mappenavn som nøgle. En ulæselig fil overskrives aldrig uden en `.bak`.
- **Søgning og filtre er statiske felter** i `TradeScreen`: de huskes, mens spillet kører, ikke mellem sessioner. **Fanen** følger altid indstillingen "Fane ved åbning".
- **Listen bliver stående** ved stjerne og udfoldning; den går til toppen ved ny søgning, filter, fane eller scanning.
- **Markeringsfilen** skrives til en `.tmp` og flyttes på plads. En ulæselig fil flyttes til `.bak`, `.bak2` osv.; en ældre backup overskrives aldrig.
- **Vejvisning i en anden dimension** viser kun "i en anden dimension" og erklærer aldrig villageren væk; den fortsætter, når spilleren er tilbage.
- **En villager regnes først som væk** efter 2 sekunder fraværende i et indlæst område inden for 24 blokke. Længere væk peger vejvisningen på sidste kendte sted.
- **Vejvisningen slutter** ved højreklik på målet, nyt mål, stop-tasten, og når verdenen forlades.

## Tests

- JUnit (`src/test`): pris, kartotek, liste, filtre, søgning, markeringer, config, retning, og at de to sprogfiler har samme nøgler og pladsholdere.
- Client gametests (`VillagerTradeInfoGameTest`): bygger en lille landsby med faste handler i kode og efterprøver øjebliksbilledet, at prisen er den samme som i spillets handelsvindue (almindeligt, med omdømme, med Hero of the Village), at en scanning intet ændrer, skærmens faner, søgning og filtre, tom tilstand, markeringer der overlever at verdenen lukkes, vejvisning med omrids, rigtigt højreklik, forsvundet villager, og indstillingsskærmen.

## Udskudt fra review (01-12-2026)

- Erhvervsknappen kan vise et rå id, til et andet filter klikkes, når et erhvervsfilter huskes fra før.
- Radius-feltet gemmer og scanner ved hvert tastetryk (indtast 200 giver en scanning ved 20 først). Ugyldige tal giver ingen besked.
- Tekst kan løbe ind i hinanden ved meget smalle vinduer (GUI-bredde 320–360); navne forkortes ikke.
- HUD'en viser vandret afstand, listen 3D-afstand, så tallene kan afvige ved højdeforskel.
- På fanen Bøger søges kun på fortryllelsens navn og id, ikke på sælgerens erhverv.

## Release

Som MapPregen: grønne tests, bump `mod_version`, tag, `gh release create`, derefter `scripts/upload-curseforge.sh` (tjek først, om Mads selv har uploadet; `PROJECT_ID=TODO`, indtil projektet er oprettet). Display name er altid kun "VillagerTradeInfo X.Y.Z". Miljø på CurseForge: kun Client.
