package io.github.mgjuhler.villagertradeinfo.core;

import static io.github.mgjuhler.villagertradeinfo.core.Fixtures.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.mgjuhler.villagertradeinfo.core.model.EnchantInfo;
import io.github.mgjuhler.villagertradeinfo.core.model.TradeSnapshot;
import io.github.mgjuhler.villagertradeinfo.core.model.VillagerInfo;
import java.util.List;
import org.junit.jupiter.api.Test;

class BookCatalogTest {
	private static final TradeFilter NONE = TradeFilter.NONE;

	private static TradeRow row(List<TradeRow> rows, EnchantInfo e) {
		return rows.stream().filter(r -> r.key().equals("enchantment:" + e.id())).findFirst().orElse(null);
	}

	private static List<String> names(List<TradeRow> rows) {
		return rows.stream().map(TradeRow::name).toList();
	}

	@Test
	void oneRowPerTradeableEnchantmentSortedByName() {
		List<TradeRow> rows = BookCatalog.rows(snapshot(librarian(5, book(10, level(MENDING, 1)))), NONE, new Marks());
		assertEquals(List.of("Effektivitet", "Holdbarhed", "Reparation", "Silkeberøring"), names(rows));
		assertTrue(row(rows, EFFICIENCY).nobodySells());
		assertFalse(row(rows, MENDING).nobodySells());
		assertEquals(TradeRow.Kind.BOOK, row(rows, MENDING).kind());
	}

	@Test
	void enchantmentOnlyFoundInATradeIsAdded() {
		EnchantInfo custom = new EnchantInfo("somepack:vein_miner", "Åreminer", 2);
		List<TradeRow> rows = BookCatalog.rows(snapshot(librarian(5, book(30, level(custom, 2)))), NONE, new Marks());
		assertNotNull(row(rows, custom), "an enchantment that is really for sale must never be missing");
		assertEquals(5, rows.size());
	}

	@Test
	void bestIsHighestLevelThenCheapestThenNearest() {
		VillagerInfo lowLevel = librarian(1, book(5, level(EFFICIENCY, 3)));
		VillagerInfo dearMax = librarian(2, book(40, level(EFFICIENCY, 5)));
		VillagerInfo cheapMaxFar = librarian(30, book(20, level(EFFICIENCY, 5)));
		VillagerInfo cheapMaxNear = librarian(10, book(20, level(EFFICIENCY, 5)));
		TradeRow best = row(BookCatalog.rows(snapshot(lowLevel, dearMax, cheapMaxFar, cheapMaxNear), NONE, new Marks()), EFFICIENCY);
		assertEquals(5, best.level());
		assertEquals(20, best.price());
		assertEquals(cheapMaxNear.id(), best.villager().id());
		assertEquals(4, best.sellers());
		assertEquals(10.0, best.distance(), 0.001);
	}

	@Test
	void inStockBeatsOutOfStock() {
		VillagerInfo soldOutMax = librarian(1, soldOut(book(10, level(EFFICIENCY, 5))));
		VillagerInfo inStockLower = librarian(2, book(30, level(EFFICIENCY, 4)));
		TradeRow best = row(BookCatalog.rows(snapshot(soldOutMax, inStockLower), NONE, new Marks()), EFFICIENCY);
		assertEquals(inStockLower.id(), best.villager().id());
		assertFalse(best.outOfStock());

		TradeRow onlySoldOut = row(BookCatalog.rows(snapshot(soldOutMax), NONE, new Marks()), EFFICIENCY);
		assertTrue(onlySoldOut.outOfStock(), "a sold-out trade is shown when nobody else has the book");
	}

	@Test
	void maxPriceFiltersBeforeBestIsChosen() {
		TradeSnapshot s = snapshot(librarian(1, book(40, level(EFFICIENCY, 5))), librarian(2, book(15, level(EFFICIENCY, 4))));
		TradeFilter max20 = NONE.withMaxPrice(20);
		TradeRow best = row(BookCatalog.rows(s, max20, new Marks()), EFFICIENCY);
		assertEquals(4, best.level(), "the dearer book must not hide the cheaper one");
		assertEquals(15, best.price());
	}

	@Test
	void rowIsHiddenWhenThePriceFilterRemovesEverySeller() {
		TradeSnapshot s = snapshot(librarian(1, book(40, level(EFFICIENCY, 5))));
		List<TradeRow> rows = BookCatalog.rows(s, NONE.withMaxPrice(20), new Marks());
		assertNull(row(rows, EFFICIENCY), "it is sold, just not within the limit: not 'nobody sells it'");
		assertTrue(row(rows, MENDING).nobodySells(), "truly unsold enchantments still show");
	}

	@Test
	void maxLevelOnlyShowsNobodySellsWhenOnlyLowerLevels() {
		TradeSnapshot s = snapshot(librarian(1, book(15, level(EFFICIENCY, 4))), librarian(2, book(9, level(UNBREAKING, 3))));
		List<TradeRow> rows = BookCatalog.rows(s, NONE.withMaxLevelOnly(true), new Marks());
		assertTrue(row(rows, EFFICIENCY).nobodySells(), "level IV is not what is looked for");
		assertFalse(row(rows, UNBREAKING).nobodySells());
		assertEquals(3, row(rows, UNBREAKING).level());
	}

	@Test
	void inStockOnlyHidesUnsoldAndSoldOut() {
		TradeSnapshot s = snapshot(librarian(1, soldOut(book(10, level(EFFICIENCY, 5)))), librarian(2, book(9, level(UNBREAKING, 3))));
		List<TradeRow> rows = BookCatalog.rows(s, NONE.withInStockOnly(true), new Marks());
		assertEquals(List.of("Holdbarhed"), names(rows));
	}

	@Test
	void markedOnly() {
		Marks marks = new Marks();
		marks.toggle("enchantment:minecraft:mending");
		List<TradeRow> rows = BookCatalog.rows(snapshot(librarian(1, book(9, level(UNBREAKING, 3)))), NONE.withMarkedOnly(true), marks);
		assertEquals(List.of("Reparation"), names(rows));
		assertTrue(rows.get(0).marked());
		assertTrue(rows.get(0).nobodySells(), "a marked book nobody sells is exactly what one wants to see");
	}

	@Test
	void searchMatchesNameAndIdAndIsCaseInsensitive() {
		TradeSnapshot s = snapshot(librarian(1, book(10, level(MENDING, 1))));
		assertEquals(List.of("Reparation"), names(BookCatalog.rows(s, NONE.withSearch("MEND"), new Marks())), "English id");
		assertEquals(List.of("Reparation"), names(BookCatalog.rows(s, NONE.withSearch("repar"), new Marks())), "shown name");
		assertEquals(List.of("Silkeberøring"), names(BookCatalog.rows(s, NONE.withSearch("  silk touch "), new Marks())), "spaces for underscores");
		assertTrue(BookCatalog.rows(s, NONE.withSearch("xyz"), new Marks()).isEmpty());
	}

	@Test
	void bookWithTwoEnchantmentsCountsUnderBoth() {
		TradeSnapshot s = snapshot(librarian(1, book(25, level(MENDING, 1), level(UNBREAKING, 3))));
		List<TradeRow> rows = BookCatalog.rows(s, NONE, new Marks());
		assertEquals(25, row(rows, MENDING).price());
		assertEquals(25, row(rows, UNBREAKING).price());
	}

	@Test
	void enchantedToolIsNotInTheCatalog() {
		// an enchanted axe carries enchantments, but it is not a book
		var axe = new io.github.mgjuhler.villagertradeinfo.core.model.TradeInfo(EMERALD, 17, 64, null, 0, DIAMOND_AXE, 1,
				List.of(level(EFFICIENCY, 3)), 0, 3, 0, 0.2f, 0, -1);
		List<TradeRow> rows = BookCatalog.rows(snapshot(toolsmith(1, axe)), NONE, new Marks());
		assertTrue(row(rows, EFFICIENCY).nobodySells());
	}

	@Test
	void sellersListsEveryVillagerSellingItBestFirst() {
		VillagerInfo a = librarian(1, book(40, level(EFFICIENCY, 5)));
		VillagerInfo b = librarian(2, book(15, level(EFFICIENCY, 4)));
		VillagerInfo c = librarian(3, book(20, level(EFFICIENCY, 5)));
		List<TradeRow> sellers = BookCatalog.sellers(snapshot(a, b, c), EFFICIENCY.id(), NONE, new Marks());
		assertEquals(List.of(c.id(), a.id(), b.id()), sellers.stream().map(r -> r.villager().id()).toList());
		assertEquals(1, BookCatalog.sellers(snapshot(a, b, c), EFFICIENCY.id(), NONE.withMaxPrice(16), new Marks()).size());
	}

	@Test
	void maxPriceIgnoresBooksNotPaidInEmeralds() {
		var odd = new io.github.mgjuhler.villagertradeinfo.core.model.TradeInfo(DIAMOND, 30, 64, null, 0, ENCHANTED_BOOK, 1,
				List.of(level(MENDING, 1)), 0, 12, 0, 0.2f, 0, -1);
		List<TradeRow> rows = BookCatalog.rows(snapshot(librarian(1, odd)), NONE.withMaxPrice(5), new Marks());
		assertFalse(row(rows, MENDING).nobodySells(), "the limit is in emeralds and says nothing about 30 diamonds");
	}

	@Test
	void filtersCombine() {
		Marks marks = new Marks();
		marks.toggle("enchantment:minecraft:efficiency");
		marks.toggle("enchantment:minecraft:unbreaking");
		TradeSnapshot s = snapshot(
				librarian(1, book(40, level(EFFICIENCY, 5))),
				librarian(2, book(15, level(EFFICIENCY, 4))),
				librarian(3, book(9, level(UNBREAKING, 3))),
				librarian(4, book(8, level(MENDING, 1))));
		TradeFilter f = NONE.withMarkedOnly(true).withMaxLevelOnly(true).withMaxPrice(20).withInStockOnly(true);
		assertEquals(List.of("Holdbarhed"), names(BookCatalog.rows(s, f, marks)));
	}

	@Test
	void topLevelOverThePriceLimitIsHiddenNotNobodySells() {
		// Hunting "top level at a good price": Efficiency V exists for 40, so it is sold, just not within the limit.
		TradeSnapshot s = snapshot(librarian(1, book(40, level(EFFICIENCY, 5))), librarian(2, book(15, level(EFFICIENCY, 4))),
				librarian(3, book(15, level(UNBREAKING, 2))));
		List<TradeRow> rows = BookCatalog.rows(s, NONE.withMaxLevelOnly(true).withMaxPrice(20), new Marks());
		assertNull(row(rows, EFFICIENCY), "Efficiency V is for sale; it must not say nobody sells it");
		assertTrue(row(rows, UNBREAKING).nobodySells(), "only lower levels of Unbreaking are sold at all");
		assertTrue(row(rows, MENDING).nobodySells());
	}

	@Test
	void topLevelSoldOutWithInStockOnlyIsHidden() {
		TradeSnapshot s = snapshot(librarian(1, soldOut(book(10, level(EFFICIENCY, 5)))), librarian(2, book(9, level(EFFICIENCY, 3))));
		assertNull(row(BookCatalog.rows(s, NONE.withMaxLevelOnly(true).withInStockOnly(true), new Marks()), EFFICIENCY));
	}
}
