package io.github.mgjuhler.villagertradeinfo.core;

import static io.github.mgjuhler.villagertradeinfo.core.Fixtures.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.mgjuhler.villagertradeinfo.core.model.TradeSnapshot;
import java.util.List;
import org.junit.jupiter.api.Test;

class TradeListTest {
	private static final TradeFilter NONE = TradeFilter.NONE;

	private static List<String> names(List<TradeRow> rows) {
		return rows.stream().map(TradeRow::name).toList();
	}

	private static TradeSnapshot village() {
		return snapshot(
				librarian(5, book(12, level(MENDING, 1)), buy(PAPER, 24), book(9, level(EFFICIENCY, 3))),
				toolsmith(9, sell(DIAMOND_AXE, 17, EMERALD)));
	}

	@Test
	void everyTradeIsARowSortedByNameThenPrice() {
		TradeSnapshot s = snapshot(
				librarian(5, book(12, level(MENDING, 1)), buy(PAPER, 24)),
				librarian(6, book(8, level(MENDING, 1))),
				toolsmith(9, sell(DIAMOND_AXE, 17, EMERALD)));
		List<TradeRow> rows = TradeList.rows(s, NONE, new Marks());
		assertEquals(List.of("Diamantøkse", "Papir", "Reparation", "Reparation"), names(rows));
		assertEquals(8, rows.get(2).price());
		assertEquals(12, rows.get(3).price());
	}

	@Test
	void buyTradeIsNamedAfterWhatTheVillagerWants() {
		TradeRow paper = TradeList.rows(village(), NONE.withSearch("papir"), new Marks()).get(0);
		assertEquals(TradeRow.Kind.BUY, paper.kind());
		assertEquals("item:minecraft:paper", paper.key());
		assertEquals(24, paper.price(), "for a buy trade the 'price' is how many the villager wants");
	}

	@Test
	void sellAndBookRowsHaveTheirOwnKeys() {
		List<TradeRow> rows = TradeList.rows(village(), NONE, new Marks());
		assertEquals("item:minecraft:diamond_axe", rows.get(0).key());
		assertEquals(TradeRow.Kind.SELL, rows.get(0).kind());
		TradeRow mending = rows.stream().filter(r -> r.name().equals("Reparation")).findFirst().orElseThrow();
		assertEquals(TradeRow.Kind.BOOK, mending.kind());
		assertEquals("enchantment:minecraft:mending", mending.key());
	}

	@Test
	void maxPriceIgnoresBuyTradesAndTradesNotPaidInEmeralds() {
		TradeSnapshot s = snapshot(
				librarian(5, book(12, level(MENDING, 1)), buy(PAPER, 24)),
				toolsmith(9, sell(DIAMOND_AXE, 17, EMERALD), sell(DIAMOND_AXE, 30, DIAMOND)));
		List<TradeRow> rows = TradeList.rows(s, NONE.withMaxPrice(13), new Marks());
		// the 17-emerald axe goes; paper (a buy trade) and the axe for diamonds are not priced in emeralds
		assertEquals(List.of("Diamantøkse", "Papir", "Reparation"), names(rows));
		assertEquals(30, rows.get(0).price());
	}

	@Test
	void maxLevelOnlyLeavesNonBookRowsAlone() {
		List<TradeRow> rows = TradeList.rows(village(), NONE.withMaxLevelOnly(true), new Marks());
		assertEquals(List.of("Diamantøkse", "Papir", "Reparation"), names(rows), "Efficiency III is dropped, nothing else");
	}

	@Test
	void inStockOnlyDropsSoldOutRows() {
		TradeSnapshot s = snapshot(librarian(5, soldOut(book(12, level(MENDING, 1))), buy(PAPER, 24)));
		assertEquals(List.of("Papir"), names(TradeList.rows(s, NONE.withInStockOnly(true), new Marks())));
		assertTrue(TradeList.rows(s, NONE, new Marks()).stream().anyMatch(TradeRow::outOfStock));
	}

	@Test
	void professionFilter() {
		List<TradeRow> rows = TradeList.rows(village(), NONE.withProfession("minecraft:toolsmith"), new Marks());
		assertEquals(List.of("Diamantøkse"), names(rows));
	}

	@Test
	void searchMatchesResultPaymentAndProfession() {
		TradeSnapshot s = village();
		assertEquals(List.of("Diamantøkse"), names(TradeList.rows(s, NONE.withSearch("diamond_axe"), new Marks())), "id of the result");
		assertEquals(List.of("Diamantøkse"), names(TradeList.rows(s, NONE.withSearch("værktøjssmed"), new Marks())), "profession");
		assertEquals(List.of("Effektivitet", "Reparation"), names(TradeList.rows(s, NONE.withSearch("bog"), new Marks())), "second payment");
		assertEquals(List.of("Effektivitet"), names(TradeList.rows(s, NONE.withSearch("EFFICIENCY"), new Marks())), "enchantment id");
	}

	@Test
	void markedOnlyUsesTheRowKey() {
		Marks marks = new Marks();
		marks.toggle("item:minecraft:paper");
		List<TradeRow> rows = TradeList.rows(village(), NONE.withMarkedOnly(true), marks);
		assertEquals(List.of("Papir"), names(rows));
		assertTrue(rows.get(0).marked());
	}

	@Test
	void distanceAndHeightComeFromTheSnapshot() {
		TradeRow axe = TradeList.rows(village(), NONE.withSearch("diamantøkse"), new Marks()).get(0);
		assertEquals(9.0, axe.distance(), 0.001);
		assertEquals(0.0, axe.dy(), 0.001);
	}

	@Test
	void emptySnapshotGivesNoRows() {
		assertTrue(TradeList.rows(TradeSnapshot.empty(), NONE, new Marks()).isEmpty());
		assertTrue(BookCatalog.rows(TradeSnapshot.empty(), NONE, new Marks()).isEmpty());
	}

	@Test
	void searchFindsTheProfessionByItsEnglishIdToo() {
		// The game is in Danish: the profession is shown as "Værktøjssmed", but "toolsmith" must still find it.
		assertEquals(List.of("Diamantøkse"), names(TradeList.rows(village(), NONE.withSearch("toolsmith"), new Marks())));
	}
}
