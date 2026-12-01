package io.github.mgjuhler.villagertradeinfo;

import io.github.mgjuhler.villagertradeinfo.core.config.ConfigIO;
import io.github.mgjuhler.villagertradeinfo.core.config.VtiConfig;
import io.github.mgjuhler.villagertradeinfo.guide.Guide;
import io.github.mgjuhler.villagertradeinfo.guide.GuideHud;
import io.github.mgjuhler.villagertradeinfo.screen.TradeScreen;
import io.github.mgjuhler.villagertradeinfo.source.SingleplayerTradeSource;
import java.nio.file.Path;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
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

	/** Stops the guide, as the stop key does. */
	public static void stopGuide() {
		Guide.clear(null);
	}

	@Override
	public void onInitializeClient() {
		config = ConfigIO.load(configFile());
		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "keys"));
		KeyMapping open = KeyMappingHelper.registerKeyMapping(
				// K, not V: V opens AutoFish in Fabulously Optimized, and K is free there and in vanilla.
				new KeyMapping("villagertradeinfo.key.open", InputConstants.KEY_K, category));
		KeyMapping stop = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("villagertradeinfo.key.stop_guide", InputConstants.UNKNOWN.getValue(), category));
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (open.consumeClick()) {
				if (mc.screen == null) {
					openScreen();
				}
			}
			while (stop.consumeClick()) {
				stopGuide();
			}
			Guide.tick(mc);
		});
		// Being at the villager and opening it is the end of the way.
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (level.isClientSide() && Guide.active() && entity.getUUID().equals(Guide.targetId())) {
				Guide.clear(null);
			}
			return InteractionResult.PASS;
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> Guide.clear(null));
		HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR,
				Identifier.fromNamespaceAndPath(MOD_ID, "guide"), GuideHud::extract);
		LOG.info("VillagerTradeInfo loaded");
	}
}
