package io.github.mgjuhler.villagertradeinfo.core.model;

import java.util.List;
import java.util.UUID;

/** A villager or wandering trader with its trades, as plain data. */
public record VillagerInfo(UUID id, int entityId, double x, double y, double z, String professionId, String professionName,
		int level, boolean wandering, List<TradeInfo> trades) {
	public VillagerInfo {
		trades = List.copyOf(trades);
	}
}
