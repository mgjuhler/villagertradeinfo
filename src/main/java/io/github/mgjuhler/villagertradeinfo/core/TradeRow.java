package io.github.mgjuhler.villagertradeinfo.core;

import io.github.mgjuhler.villagertradeinfo.core.model.TradeInfo;
import io.github.mgjuhler.villagertradeinfo.core.model.VillagerInfo;

/**
 * One line of the list.
 *
 * @param key         what a star on this line marks: "enchantment:&lt;id&gt;" or "item:&lt;id&gt;"
 * @param level       enchantment level for books, otherwise 0
 * @param price       count of the first payment as it is for the player now; for a BUY row how many the villager wants
 * @param nobodySells a catalogue line for a book no villager in range sells; villager and trade are null
 * @param sellers     how many villagers sell it (catalogue), otherwise 1
 * @param dy          how much higher (+) or lower (-) the villager is than the player
 */
public record TradeRow(Kind kind, String key, String name, int level, int maxLevel, int price, boolean outOfStock,
		boolean marked, boolean nobodySells, int sellers, double distance, double dy, VillagerInfo villager, TradeInfo trade) {
	/** BOOK: an enchanted book. SELL: the villager sells something. BUY: the villager buys something for emeralds. */
	public enum Kind { BOOK, SELL, BUY }
}
