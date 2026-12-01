package io.github.mgjuhler.villagertradeinfo;

import io.github.mgjuhler.villagertradeinfo.core.config.ConfigIO;
import io.github.mgjuhler.villagertradeinfo.core.config.VtiConfig;
import java.nio.file.Path;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class VillagerTradeInfoClient implements ClientModInitializer {
	public static final String MOD_ID = "villagertradeinfo";
	public static final Logger LOG = LoggerFactory.getLogger(MOD_ID);

	private static volatile VtiConfig config = new VtiConfig();

	public static VtiConfig config() {
		return config;
	}

	/** The mod's own folder under config/. */
	public static Path configDir() {
		return FabricLoader.getInstance().getConfigDir().resolve(MOD_ID);
	}

	public static Path configFile() {
		return configDir().resolve("config.json");
	}

	public static Path marksFile() {
		return configDir().resolve("marks.json");
	}

	public static void saveConfig() {
		ConfigIO.save(configFile(), config);
	}

	@Override
	public void onInitializeClient() {
		config = ConfigIO.load(configFile());
		LOG.info("VillagerTradeInfo loaded");
	}
}
