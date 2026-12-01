package io.github.mgjuhler.villagertradeinfo.core;

import io.github.mgjuhler.villagertradeinfo.core.model.TradeInfo;

/**
 * The price a trade has for the player right now, computed the way the game
 * does when the player opens the villager (Villager.updateSpecialPrices and
 * MerchantOffer.getCostA in 26.1.2). Computed here from plain numbers, because
 * the game's own method changes the villager.
 */
public final class PriceCalculator {
	private PriceCalculator() {
	}

	/** Extra cost from demand: the more a trade is used, the dearer it gets. Never negative. */
	public static int demandDiff(TradeInfo t) {
		return Math.max(0, floor((float) (t.baseCostA() * t.demand()) * t.priceMultiplier()));
	}

	/** The player's own adjustment: reputation with this villager, and Hero of the Village. Negative is a discount. */
	public static int specialDiff(TradeInfo t) {
		int diff = -floor((float) t.reputation() * t.priceMultiplier());
		if (t.heroLevel() >= 0) {
			double share = 0.3 + 0.0625 * t.heroLevel();
			diff -= Math.max(1, (int) Math.floor(share * t.baseCostA()));
		}
		return diff;
	}

	public static int price(TradeInfo t) {
		int price = t.baseCostA() + demandDiff(t) + specialDiff(t);
		return Math.max(1, Math.min(price, Math.max(1, t.costAMaxStack())));
	}

	public static boolean outOfStock(TradeInfo t) {
		return t.uses() >= t.maxUses();
	}

	private static int floor(float value) {
		return (int) Math.floor(value);
	}
}
