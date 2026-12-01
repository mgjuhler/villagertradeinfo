package io.github.mgjuhler.villagertradeinfo;

import io.github.mgjuhler.villagertradeinfo.core.config.VtiConfig;
import java.util.List;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The settings screen (Mod Menu, built with Cloth Config). */
public final class ConfigScreenBuilder {
	private ConfigScreenBuilder() {
	}

	public static Screen build(Screen parent) {
		VtiConfig cfg = VillagerTradeInfoClient.config();
		VtiConfig defaults = new VtiConfig();
		ConfigBuilder builder = ConfigBuilder.create()
				.setParentScreen(parent)
				.setTitle(Component.translatable("villagertradeinfo.config.title"))
				.setSavingRunnable(VillagerTradeInfoClient::saveConfig);
		ConfigEntryBuilder e = builder.entryBuilder();
		ConfigCategory general = builder.getOrCreateCategory(Component.translatable("villagertradeinfo.config.title"));

		general.addEntry(e.startIntSlider(Component.translatable("villagertradeinfo.config.radius"), cfg.radius,
						VtiConfig.MIN_RADIUS, VtiConfig.MAX_RADIUS)
				.setDefaultValue(defaults.radius).setSaveConsumer(v -> cfg.radius = v).build());
		general.addEntry(e.startSelector(Component.translatable("villagertradeinfo.config.open_tab"),
						List.of(VtiConfig.TAB_BOOKS, VtiConfig.TAB_ALL).toArray(String[]::new), cfg.openTab)
				.setDefaultValue(defaults.openTab)
				.setNameProvider(tab -> Component.translatable("villagertradeinfo.tab." + tab))
				.setSaveConsumer(v -> cfg.openTab = v).build());
		general.addEntry(e.startBooleanToggle(Component.translatable("villagertradeinfo.config.wandering_traders"), cfg.showWanderingTraders)
				.setDefaultValue(defaults.showWanderingTraders).setSaveConsumer(v -> cfg.showWanderingTraders = v).build());
		general.addEntry(e.startBooleanToggle(Component.translatable("villagertradeinfo.config.glow_target"), cfg.glowTarget)
				.setDefaultValue(defaults.glowTarget).setSaveConsumer(v -> cfg.glowTarget = v).build());
		general.addEntry(e.startBooleanToggle(Component.translatable("villagertradeinfo.config.hud_arrow"), cfg.hudArrow)
				.setDefaultValue(defaults.hudArrow).setSaveConsumer(v -> cfg.hudArrow = v).build());
		return builder.build();
	}
}
