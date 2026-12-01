package io.github.mgjuhler.villagertradeinfo.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.mgjuhler.villagertradeinfo.core.model.ItemRef;
import io.github.mgjuhler.villagertradeinfo.core.model.TradeInfo;
import java.util.List;
import org.junit.jupiter.api.Test;

class PriceCalculatorTest {
	private static final ItemRef EMERALD = new ItemRef("minecraft:emerald", "Emerald");
	private static final ItemRef BOOK = new ItemRef("minecraft:enchanted_book", "Enchanted Book");

	/** A trade with the numbers that decide the price; everything else neutral. */
	static TradeInfo trade(int base, int demand, float multiplier, int reputation, int heroLevel, int maxStack) {
		return new TradeInfo(EMERALD, base, maxStack, null, 0, BOOK, 1, List.of(), 0, 12, demand, multiplier, reputation, heroLevel);
	}

	@Test
	void basePriceWithoutModifiers() {
		assertEquals(12, PriceCalculator.price(trade(12, 0, 0.2f, 0, -1, 64)));
	}

	@Test
	void demandRaisesPrice() {
		assertEquals(12, PriceCalculator.price(trade(10, 4, 0.05f, 0, -1, 64)));
	}

	@Test
	void negativeDemandNeverLowersPrice() {
		assertEquals(10, PriceCalculator.price(trade(10, -8, 0.05f, 0, -1, 64)));
	}

	@Test
	void reputationLowersPrice() {
		assertEquals(19, PriceCalculator.price(trade(20, 0, 0.05f, 30, -1, 64)));
	}

	@Test
	void discountNeverGoesBelowOne() {
		assertEquals(1, PriceCalculator.price(trade(20, 0, 0.2f, 100, -1, 64)));
		assertEquals(1, PriceCalculator.price(trade(5, 0, 0.2f, 200, -1, 64)));
	}

	@Test
	void badReputationRaisesPrice() {
		assertEquals(22, PriceCalculator.price(trade(20, 0, 0.05f, -40, -1, 64)));
	}

	@Test
	void heroOfTheVillage() {
		assertEquals(14, PriceCalculator.price(trade(20, 0, 0.05f, 0, 0, 64)), "level I takes 30 %");
		assertEquals(9, PriceCalculator.price(trade(20, 0, 0.05f, 0, 4, 64)), "level V takes 55 %");
		assertEquals(1, PriceCalculator.price(trade(1, 0, 0.05f, 0, 0, 64)), "always at least one off, never below one");
		assertEquals(2, PriceCalculator.price(trade(3, 0, 0.05f, 0, 0, 64)), "30 % of 3 rounds down to 0, but at least 1 comes off");
	}

	@Test
	void heroAndReputationAdd() {
		// 20 - floor(30 * 0.05) - floor(0.3 * 20) = 20 - 1 - 6
		assertEquals(13, PriceCalculator.price(trade(20, 0, 0.05f, 30, 0, 64)));
	}

	@Test
	void demandAndDiscountsCombine() {
		// 10 + floor(10 * 4 * 0.05) - floor(40 * 0.05) = 10 + 2 - 2
		assertEquals(10, PriceCalculator.price(trade(10, 4, 0.05f, 40, -1, 64)));
	}

	@Test
	void clampsToStackSize() {
		assertEquals(64, PriceCalculator.price(trade(60, 100, 0.2f, 0, -1, 64)));
		assertEquals(16, PriceCalculator.price(trade(12, 100, 0.2f, 0, -1, 16)));
	}

	@Test
	void outOfStockWhenAllUsesAreSpent() {
		TradeInfo fresh = new TradeInfo(EMERALD, 5, 64, null, 0, BOOK, 1, List.of(), 11, 12, 0, 0.05f, 0, -1);
		TradeInfo spent = new TradeInfo(EMERALD, 5, 64, null, 0, BOOK, 1, List.of(), 12, 12, 0, 0.05f, 0, -1);
		assertFalse(PriceCalculator.outOfStock(fresh));
		assertTrue(PriceCalculator.outOfStock(spent));
	}
}
