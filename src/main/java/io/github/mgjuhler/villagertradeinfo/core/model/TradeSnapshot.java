package io.github.mgjuhler.villagertradeinfo.core.model;

import java.util.List;

/**
 * Everything the screen knows: the traders around the player at one moment,
 * and which enchantments villagers can sell at all.
 */
public record TradeSnapshot(double playerX, double playerY, double playerZ, List<VillagerInfo> villagers,
		List<EnchantInfo> tradeableEnchantments, long takenAtMillis) {
	public TradeSnapshot {
		villagers = List.copyOf(villagers);
		tradeableEnchantments = List.copyOf(tradeableEnchantments);
	}

	public static TradeSnapshot empty() {
		return new TradeSnapshot(0, 0, 0, List.of(), List.of(), 0);
	}
}
