package io.github.mgjuhler.villagertradeinfo.core;

import io.github.mgjuhler.villagertradeinfo.core.model.EnchantInfo;
import io.github.mgjuhler.villagertradeinfo.core.model.EnchantLevel;
import io.github.mgjuhler.villagertradeinfo.core.model.TradeInfo;
import io.github.mgjuhler.villagertradeinfo.core.model.TradeSnapshot;
import io.github.mgjuhler.villagertradeinfo.core.model.VillagerInfo;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The catalogue of enchanted books: one line per enchantment villagers can
 * sell, with the best offer among the villagers in range, including the
 * enchantments nobody sells.
 */
public final class BookCatalog {
	static final String ENCHANTED_BOOK = "minecraft:enchanted_book";
	static final String EMERALD = "minecraft:emerald";

	/** One book offer for one enchantment. */
	private record Offer(VillagerInfo villager, TradeInfo trade, EnchantLevel enchantment, int price, boolean outOfStock,
			double distance) {
	}

	/** Best first: in stock, then highest level, then cheapest, then nearest. */
	private static final Comparator<Offer> BEST_FIRST = Comparator
			.comparing(Offer::outOfStock)
			.thenComparing(o -> -o.enchantment().level())
			.thenComparing(Offer::price)
			.thenComparing(Offer::distance);

	private BookCatalog() {
	}

	public static String key(String enchantmentId) {
		return "enchantment:" + enchantmentId;
	}

	public static List<TradeRow> rows(TradeSnapshot snapshot, TradeFilter filter, Marks marks) {
		Map<String, EnchantInfo> enchantments = new LinkedHashMap<>();
		for (EnchantInfo e : snapshot.tradeableEnchantments()) {
			enchantments.put(e.id(), e);
		}
		Map<String, List<Offer>> offers = offers(snapshot);
		// An enchantment that is really for sale is never missing, whatever the game's list says.
		for (List<Offer> list : offers.values()) {
			EnchantLevel e = list.get(0).enchantment();
			enchantments.putIfAbsent(e.id(), new EnchantInfo(e.id(), e.name(), e.maxLevel()));
		}

		String query = Search.normalize(filter.search());
		List<TradeRow> rows = new ArrayList<>();
		for (EnchantInfo e : enchantments.values()) {
			boolean marked = marks.isMarked(key(e.id()));
			if (filter.markedOnly() && !marked) {
				continue;
			}
			if (!Search.matches(query, e.name(), e.id())) {
				continue;
			}
			List<Offer> all = offers.getOrDefault(e.id(), List.of());
			if (all.isEmpty()) {
				// Nobody sells it at all. Not something that "can be bought now".
				if (!filter.inStockOnly()) {
					rows.add(nobodySells(e, marked));
				}
				continue;
			}
			// What is looked for: with "top level only", only top-level offers count as selling it at all.
			List<Offer> sold = filter.maxLevelOnly()
					? all.stream().filter(o -> o.enchantment().level() >= e.maxLevel()).toList()
					: all;
			if (sold.isEmpty()) {
				// Sold, but not at the top level, and the top level is what is looked for.
				if (!filter.inStockOnly()) {
					rows.add(nobodySells(e, marked));
				}
				continue;
			}
			// Then price and stock: when they remove every seller the line goes, because it IS sold somewhere.
			List<Offer> wanted = sold.stream().filter(o -> passesPriceAndStock(o, filter)).toList();
			if (wanted.isEmpty()) {
				continue;
			}
			Offer best = wanted.stream().min(BEST_FIRST).orElseThrow();
			rows.add(row(best, marked, wanted.size(), snapshot));
		}
		rows.sort(Comparator.comparing(TradeRow::name, String.CASE_INSENSITIVE_ORDER));
		return rows;
	}

	/** Every villager selling the enchantment that passes the filter, best first. */
	public static List<TradeRow> sellers(TradeSnapshot snapshot, String enchantmentId, TradeFilter filter, Marks marks) {
		boolean marked = marks.isMarked(key(enchantmentId));
		return offers(snapshot).getOrDefault(enchantmentId, List.of()).stream()
				.filter(o -> passesPriceAndStock(o, filter))
				.filter(o -> !filter.maxLevelOnly() || o.enchantment().level() >= o.enchantment().maxLevel())
				.sorted(BEST_FIRST)
				.map(o -> row(o, marked, 1, snapshot))
				.toList();
	}

	private static Map<String, List<Offer>> offers(TradeSnapshot snapshot) {
		Map<String, List<Offer>> byEnchantment = new LinkedHashMap<>();
		for (VillagerInfo villager : snapshot.villagers()) {
			double distance = distance(snapshot, villager);
			for (TradeInfo trade : villager.trades()) {
				if (!ENCHANTED_BOOK.equals(trade.result().id())) {
					continue;
				}
				for (EnchantLevel e : trade.bookEnchantments()) {
					byEnchantment.computeIfAbsent(e.id(), id -> new ArrayList<>()).add(new Offer(villager, trade, e,
							PriceCalculator.price(trade), PriceCalculator.outOfStock(trade), distance));
				}
			}
		}
		return byEnchantment;
	}

	private static boolean passesPriceAndStock(Offer o, TradeFilter filter) {
		if (filter.inStockOnly() && o.outOfStock()) {
			return false;
		}
		// The limit is in emeralds; it says nothing about a trade paid in something else.
		return filter.maxPrice() <= 0 || !EMERALD.equals(o.trade().costA().id()) || o.price() <= filter.maxPrice();
	}

	private static TradeRow row(Offer o, boolean marked, int sellers, TradeSnapshot snapshot) {
		EnchantLevel e = o.enchantment();
		return new TradeRow(TradeRow.Kind.BOOK, key(e.id()), e.name(), e.level(), e.maxLevel(), o.price(), o.outOfStock(),
				marked, false, sellers, o.distance(), o.villager().y() - snapshot.playerY(), o.villager(), o.trade());
	}

	private static TradeRow nobodySells(EnchantInfo e, boolean marked) {
		return new TradeRow(TradeRow.Kind.BOOK, key(e.id()), e.name(), 0, e.maxLevel(), 0, false, marked, true, 0, 0, 0,
				null, null);
	}

	static double distance(TradeSnapshot snapshot, VillagerInfo v) {
		double dx = v.x() - snapshot.playerX();
		double dy = v.y() - snapshot.playerY();
		double dz = v.z() - snapshot.playerZ();
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}
}
