# VillagerTradeInfo

A Fabric client mod for Minecraft that shows every trade of the villagers around you on one screen. Search, filter, keep a catalogue of enchanted books with your own marks, and get guided to the villager that sells what you picked.

Supports Minecraft **26.1 – 26.1.2** in **singleplayer**. Requires [Fabric API](https://modrinth.com/mod/fabric-api) and [Cloth Config](https://modrinth.com/mod/cloth-config). [Mod Menu](https://modrinth.com/mod/modmenu) is optional and gives access to the settings.

## How to use it

Press **K** (can be changed under Options → Controls). The screen scans the villagers within the radius and lists them.

### Two tabs

- **Books** is the catalogue: one line per enchantment villagers can sell, with the best offer among your villagers. Best means in stock, then highest level, then lowest price, then nearest. Enchantments nobody sells are listed too. When several villagers sell the same one, the line can be expanded.
- **All trades** lists every trade of every villager and wandering trader in range, including what they buy.

### Search and filters

- **Search** matches the name and the game's English id, so "mending" works whatever language your game is in. On the All trades tab it also searches the payment and the profession, so "librarian" finds your librarians.
- **★ Marked** shows only what you starred. Click the star at the far left of a line to mark it. Marks are saved per world.
- **Top level only** shows only books at the enchantment's highest level.
- **Can be bought now** hides sold-out trades and books nobody sells.
- **Max price** is a limit in emeralds.
- **Profession** is on the All trades tab.

Filters can be combined. They are kept while the game runs and reset when you restart it.

### The price

The price is what you would pay in the villager's own trading window right now: with the discount from curing, with Hero of the Village and with the current demand. Sold-out trades are struck through.

### Guide

Click a line. The screen closes, the villager gets an outline you can see through walls, and the top of the screen shows what you are after, the distance and an arrow. The guide ends when you open the villager. You can also bind a key to "Stop the guide".

## Good to know

- A villager that has never been opened only gets its trades fixed when someone looks. The scan looks for you. It does not lock them: trades are still only locked when you trade the first time, so you can keep swapping the job block to reroll.
- Otherwise the scan changes nothing for the villagers: not stock, not demand and not your reputation.
- Only villagers the game has loaded around you can be found. A large radius does not find more than those.
- The mod does not work on servers yet. There the screen shows "Works in singleplayer only".

## Settings

Mod Menu → VillagerTradeInfo, or the file `config/villagertradeinfo/config.json`: radius, which tab the screen opens on, whether wandering traders are included, and whether the outline and the arrow are shown. Marks are stored in `config/villagertradeinfo/marks.json`.

## Building

Requires JDK 25.

```
gradlew build              # jar in build/libs + unit tests
gradlew runClientGameTest  # automated in-game tests
```

## License

MIT.
