package io.github.mgjuhler.villagertradeinfo.core;

import io.github.mgjuhler.villagertradeinfo.core.model.EnchantLevel;
import io.github.mgjuhler.villagertradeinfo.core.model.ItemRef;
import io.github.mgjuhler.villagertradeinfo.core.model.TradeInfo;
import io.github.mgjuhler.villagertradeinfo.core.model.TradeSnapshot;
import io.github.mgjuhler.villagertradeinfo.core.model.VillagerInfo;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/** Every trade of every trader in range, one line each. */
public final class TradeList {
	private TradeList() {
	}

	public static String itemKey(String itemId) {
		return "item:" + itemId;
	}

	public static List<TradeRow> rows(TradeSnapshot snapshot, TradeFilter filter, Marks marks) {
		String query = Search.normalize(filter.search());
		List<TradeRow> rows = new ArrayList<>();
		for (VillagerInfo villager : snapshot.villagers()) {
			if (filter.professionId() != null && !filter.professionId().equals(villager.professionId())) {
				continue;
			}
			double distance = BookCatalog.distance(snapshot, villager);
			double dy = villager.y() - snapshot.playerY();
			for (TradeInfo trade : villager.trades()) {
				TradeRow row = row(villager, trade, distance, dy, marks);
				if (passes(row, filter) && matches(query, row)) {
					rows.add(row);
				}
			}
		}
		rows.sort(Comparator.comparing(TradeRow::name, String.CASE_INSENSITIVE_ORDER)
				.thenComparing(TradeRow::price)
				.thenComparing(TradeRow::distance));
		return rows;
	}

	private static TradeRow row(VillagerInfo villager, TradeInfo trade, double distance, double dy, Marks marks) {
		int price = PriceCalculator.price(trade);
		boolean outOfStock = PriceCalculator.outOfStock(trade);
		boolean book = BookCatalog.ENCHANTED_BOOK.equals(trade.result().id()) && !trade.bookEnchantments().isEmpty();
		if (book) {
			EnchantLevel first = trade.bookEnchantments().get(0);
			String name = trade.bookEnchantments().stream().map(EnchantLevel::name).collect(Collectors.joining(", "));
			String key = BookCatalog.key(first.id());
			return new TradeRow(TradeRow.Kind.BOOK, key, name, first.level(), first.maxLevel(), price, outOfStock,
					marks.isMarked(key), false, 1, distance, dy, villager, trade);
		}
		// A villager paying emeralds for something is buying: the line is about what it wants.
		boolean buying = BookCatalog.EMERALD.equals(trade.result().id()) && !BookCatalog.EMERALD.equals(trade.costA().id());
		ItemRef subject = buying ? trade.costA() : trade.result();
		String key = itemKey(subject.id());
		return new TradeRow(buying ? TradeRow.Kind.BUY : TradeRow.Kind.SELL, key, subject.name(), 0, 0, price, outOfStock,
				marks.isMarked(key), false, 1, distance, dy, villager, trade);
	}

	private static boolean passes(TradeRow row, TradeFilter filter) {
		if (filter.markedOnly() && !row.marked()) {
			return false;
		}
		if (filter.inStockOnly() && row.outOfStock()) {
			return false;
		}
		if (filter.maxLevelOnly() && row.kind() == TradeRow.Kind.BOOK
				&& row.trade().bookEnchantments().stream().noneMatch(e -> e.level() >= e.maxLevel())) {
			return false;
		}
		// The limit is what one pays in emeralds. Buy trades and trades paid in other things are not priced that way.
		boolean pricedInEmeralds = row.kind() != TradeRow.Kind.BUY && BookCatalog.EMERALD.equals(row.trade().costA().id());
		return filter.maxPrice() <= 0 || !pricedInEmeralds || row.price() <= filter.maxPrice();
	}

	private static boolean matches(String query, TradeRow row) {
		TradeInfo t = row.trade();
		List<String> texts = new ArrayList<>(List.of(row.name(), t.result().name(), t.result().id(), t.costA().name(),
				t.costA().id(), row.villager().professionName(), row.villager().professionId()));
		if (t.costB() != null) {
			texts.add(t.costB().name());
			texts.add(t.costB().id());
		}
		for (EnchantLevel e : t.bookEnchantments()) {
			texts.add(e.name());
			texts.add(e.id());
		}
		return Search.matches(query, texts.toArray(String[]::new));
	}
}
