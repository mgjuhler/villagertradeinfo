package io.github.mgjuhler.villagertradeinfo.core;

import io.github.mgjuhler.villagertradeinfo.core.model.EnchantInfo;
import io.github.mgjuhler.villagertradeinfo.core.model.EnchantLevel;
import io.github.mgjuhler.villagertradeinfo.core.model.ItemRef;
import io.github.mgjuhler.villagertradeinfo.core.model.TradeInfo;
import io.github.mgjuhler.villagertradeinfo.core.model.TradeSnapshot;
import io.github.mgjuhler.villagertradeinfo.core.model.VillagerInfo;
import java.util.List;
import java.util.UUID;

/** Small builders for snapshots in tests. Names are Danish on purpose: search must also find the English id. */
final class Fixtures {
	static final ItemRef EMERALD = new ItemRef("minecraft:emerald", "Smaragd");
	static final ItemRef BOOK = new ItemRef("minecraft:book", "Bog");
	static final ItemRef ENCHANTED_BOOK = new ItemRef("minecraft:enchanted_book", "Fortryllet bog");
	static final ItemRef PAPER = new ItemRef("minecraft:paper", "Papir");
	static final ItemRef DIAMOND_AXE = new ItemRef("minecraft:diamond_axe", "Diamantøkse");
	static final ItemRef DIAMOND = new ItemRef("minecraft:diamond", "Diamant");

	static final EnchantInfo MENDING = new EnchantInfo("minecraft:mending", "Reparation", 1);
	static final EnchantInfo EFFICIENCY = new EnchantInfo("minecraft:efficiency", "Effektivitet", 5);
	static final EnchantInfo UNBREAKING = new EnchantInfo("minecraft:unbreaking", "Holdbarhed", 3);
	static final EnchantInfo SILK_TOUCH = new EnchantInfo("minecraft:silk_touch", "Silkeberøring", 1);

	private static int nextId = 1;

	private Fixtures() {
	}

	static EnchantLevel level(EnchantInfo e, int level) {
		return new EnchantLevel(e.id(), e.name(), level, e.maxLevel());
	}

	/** An enchanted book for {@code price} emeralds plus a book. */
	static TradeInfo book(int price, EnchantLevel... enchantments) {
		return new TradeInfo(EMERALD, price, 64, BOOK, 1, ENCHANTED_BOOK, 1, List.of(enchantments), 0, 12, 0, 0.2f, 0, -1);
	}

	static TradeInfo soldOut(TradeInfo t) {
		return new TradeInfo(t.costA(), t.baseCostA(), t.costAMaxStack(), t.costB(), t.costBCount(), t.result(), t.resultCount(),
				t.bookEnchantments(), t.maxUses(), t.maxUses(), t.demand(), t.priceMultiplier(), t.reputation(), t.heroLevel());
	}

	/** The villager sells {@code result} for {@code price} of {@code cost}. */
	static TradeInfo sell(ItemRef result, int price, ItemRef cost) {
		return new TradeInfo(cost, price, 64, null, 0, result, 1, List.of(), 0, 12, 0, 0.05f, 0, -1);
	}

	/** The villager buys {@code count} of {@code wanted} for one emerald. */
	static TradeInfo buy(ItemRef wanted, int count) {
		return new TradeInfo(wanted, count, 64, null, 0, EMERALD, 1, List.of(), 0, 16, 0, 0.05f, 0, -1);
	}

	static VillagerInfo villager(String professionId, String professionName, double x, TradeInfo... trades) {
		int id = nextId++;
		return new VillagerInfo(new UUID(0, id), id, x, 64, 0, professionId, professionName, 1, false, List.of(trades));
	}

	static VillagerInfo librarian(double x, TradeInfo... trades) {
		return villager("minecraft:librarian", "Bibliotekar", x, trades);
	}

	static VillagerInfo toolsmith(double x, TradeInfo... trades) {
		return villager("minecraft:toolsmith", "Værktøjssmed", x, trades);
	}

	/** Player at 0,64,0; the four enchantments above are the ones villagers can sell. */
	static TradeSnapshot snapshot(VillagerInfo... villagers) {
		return new TradeSnapshot(0, 64, 0, List.of(villagers), List.of(MENDING, EFFICIENCY, UNBREAKING, SILK_TOUCH), 0);
	}
}
