package io.github.mgjuhler.villagertradeinfo;

import io.github.mgjuhler.villagertradeinfo.core.config.ConfigIO;
import io.github.mgjuhler.villagertradeinfo.core.config.VtiConfig;
import io.github.mgjuhler.villagertradeinfo.screen.TradeScreen;
import io.github.mgjuhler.villagertradeinfo.source.SingleplayerTradeSource;
import java.nio.file.Path;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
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

	/** Opens the trade screen, as the key does. */
	public static void openScreen() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) {
			mc.setScreen(new TradeScreen(new SingleplayerTradeSource()));
		}
	}

	@Override
	public void onInitializeClient() {
		config = ConfigIO.load(configFile());
		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "keys"));
		KeyMapping open = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("villagertradeinfo.key.open", InputConstants.KEY_V, category));
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (open.consumeClick()) {
				if (mc.screen == null) {
					openScreen();
				}
			}
		});
		LOG.info("VillagerTradeInfo loaded");
	}
}
