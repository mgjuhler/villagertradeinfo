package io.github.mgjuhler.villagertradeinfo.core.model;

import java.util.List;

/**
 * One trade of one villager, as plain data.
 *
 * @param costA            what the first payment is
 * @param baseCostA        its count before demand and discounts
 * @param costAMaxStack    the most the game lets the first payment cost
 * @param costB            the second payment, or null
 * @param bookEnchantments the enchantments when the result is an enchanted book, otherwise empty
 * @param reputation       this player's reputation with the villager (0 for wandering traders)
 * @param heroLevel        Hero of the Village amplifier (0 = level I), or -1 without the effect
 */
public record TradeInfo(ItemRef costA, int baseCostA, int costAMaxStack, ItemRef costB, int costBCount, ItemRef result,
		int resultCount, List<EnchantLevel> bookEnchantments, int uses, int maxUses, int demand, float priceMultiplier,
		int reputation, int heroLevel) {
	public TradeInfo {
		bookEnchantments = List.copyOf(bookEnchantments);
	}
}
