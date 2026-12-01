package io.github.mgjuhler.villagertradeinfo.core;

/**
 * What the player wants to see. All parts combine with "and".
 *
 * @param search       text to find; empty = everything
 * @param maxPrice     highest price in emeralds; 0 = no limit
 * @param professionId only this profession (All trades tab); null = all
 */
public record TradeFilter(String search, boolean markedOnly, boolean maxLevelOnly, boolean inStockOnly, int maxPrice,
		String professionId) {
	public static final TradeFilter NONE = new TradeFilter("", false, false, false, 0, null);

	public TradeFilter {
		search = search == null ? "" : search;
		maxPrice = Math.max(0, maxPrice);
	}

	public TradeFilter withSearch(String value) {
		return new TradeFilter(value, markedOnly, maxLevelOnly, inStockOnly, maxPrice, professionId);
	}

	public TradeFilter withMarkedOnly(boolean value) {
		return new TradeFilter(search, value, maxLevelOnly, inStockOnly, maxPrice, professionId);
	}

	public TradeFilter withMaxLevelOnly(boolean value) {
		return new TradeFilter(search, markedOnly, value, inStockOnly, maxPrice, professionId);
	}

	public TradeFilter withInStockOnly(boolean value) {
		return new TradeFilter(search, markedOnly, maxLevelOnly, value, maxPrice, professionId);
	}

	public TradeFilter withMaxPrice(int value) {
		return new TradeFilter(search, markedOnly, maxLevelOnly, inStockOnly, value, professionId);
	}

	public TradeFilter withProfession(String value) {
		return new TradeFilter(search, markedOnly, maxLevelOnly, inStockOnly, maxPrice, value);
	}
}
