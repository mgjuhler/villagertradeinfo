package io.github.mgjuhler.villagertradeinfo;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class VillagerTradeInfoClient implements ClientModInitializer {
	public static final String MOD_ID = "villagertradeinfo";
	public static final Logger LOG = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitializeClient() {
		LOG.info("VillagerTradeInfo loaded");
	}
}
