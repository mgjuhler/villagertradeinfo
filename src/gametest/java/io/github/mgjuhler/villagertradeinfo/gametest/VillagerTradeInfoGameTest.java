package io.github.mgjuhler.villagertradeinfo.gametest;

import io.github.mgjuhler.villagertradeinfo.VillagerTradeInfoClient;
import io.github.mgjuhler.villagertradeinfo.core.PriceCalculator;
import io.github.mgjuhler.villagertradeinfo.core.TradeFilter;
import io.github.mgjuhler.villagertradeinfo.core.TradeRow;
import io.github.mgjuhler.villagertradeinfo.core.model.EnchantInfo;
import io.github.mgjuhler.villagertradeinfo.core.model.TradeInfo;
import io.github.mgjuhler.villagertradeinfo.core.model.TradeSnapshot;
import io.github.mgjuhler.villagertradeinfo.core.model.VillagerInfo;
import io.github.mgjuhler.villagertradeinfo.guide.Guide;
import io.github.mgjuhler.villagertradeinfo.guide.GuideHud;
import io.github.mgjuhler.villagertradeinfo.screen.TradeScreen;
import io.github.mgjuhler.villagertradeinfo.source.SingleplayerTradeSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Automated in-game checks: a real client and integrated server run the mod end to end. */
public class VillagerTradeInfoGameTest implements FabricClientGameTest {
	private static final Logger LOG = LoggerFactory.getLogger("villagertradeinfo-gametest");

	// The village built for the tests, around the player at 0.5 100 0.5.
	private UUID mendingLibrarian;   // Mending I for 12 emeralds + book, and buys 24 paper
	private UUID efficiencyLibrarian; // Efficiency V for 40, Unbreaking III for 9 with demand
	private UUID toolsmith;          // diamond axe for 17 emeralds
	private UUID farLibrarian;       // 60 blocks away: Efficiency IV for 15
	private UUID freshLibrarian;     // never opened, no trades fixed yet

	@Override
	public void runTest(ClientGameTestContext ctx) {
		TestWorldSave save;
		try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
			TestServerContext server = sp.getServer();
			server.runCommand("gamemode creative @a");
			server.runCommand("difficulty peaceful");
			server.runCommand("tp @a 0.5 100 0.5 0 0");
			ctx.waitTicks(40);
			server.runCommand("setblock 0 99 0 minecraft:stone");
			server.runCommand("tp @a 0.5 100 0.5 0 0");
			ctx.waitTicks(10);
			buildVillage(server);
			ctx.waitTicks(10);

			snapshotContainsVillagersInRadiusOnly(ctx);
			snapshotCarriesEnchantmentLevelAndCosts(ctx);
			tradeableEnchantmentsListed(ctx);

			openKeyOpensTheScreen(ctx);
			screenOpensWithBooksTab(ctx);
			searchNarrowsTheList(ctx);
			filtersChangeTheList(ctx);
			allTradesTabShowsEveryTrade(ctx);
			radiusChangeRescans(ctx);
			emptyStateWithoutVillagers(ctx, server);
			starIsSavedForThisWorld(ctx);

			selectingARowTargetsThatVillager(ctx);
			guideEndsWhenTheVillagerIsOpened(ctx, server);
			guideEndsWithMessageWhenTheVillagerIsGone(ctx, server);
			guidePointsAtLastKnownPlaceWhenFarAway(ctx, server);
			guideInAnotherDimensionWaitsInsteadOfPointing(ctx, server);
			stopKeyClearsTheGuide(ctx);
			starAndExpandKeepTheScrollPosition(ctx, server);
			tabWhenOpeningFollowsTheSetting(ctx);
			configScreenOpensAndSaves(ctx);

			priceMatchesTheMerchantScreen(ctx, server);
			scanDoesNotChangeTheVillager(ctx, server);
			unopenedVillagerCanStillBeRerolled(ctx, server);
			wanderingTraderIncludedUnlessDisabled(ctx, server);
			// leave the world with a guide running
			chooseBook(ctx, "enchantment:minecraft:mending");
			save = sp.getWorldSave();
		}
		check("guide is cleared when the world is left", () -> ctx.computeOnClient(mc -> Guide.active() ? "still guiding with no world open" : null));
		// Close the world and open it again: the star must still be there.
		try (TestSingleplayerContext sp = save.open()) {
			ctx.waitTicks(40);
			starSurvivesClosingTheWorld(ctx);
		}
		LOG.info("All VillagerTradeInfo client gametests passed");
	}

	// ---------------------------------------------------------------- the screen

	private void openKeyOpensTheScreen(ClientGameTestContext ctx) {
		check("open key is registered on V", () -> ctx.computeOnClient(mc -> {
			for (net.minecraft.client.KeyMapping key : mc.options.keyMappings) {
				if ("villagertradeinfo.key.open".equals(key.getName())) {
					return key.isUnbound() ? "the open key has no default" : null;
				}
			}
			return "no key mapping named villagertradeinfo.key.open";
		}));
		ctx.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_V);
		ctx.waitTicks(5);
		check("open key opens the screen", () -> ctx.computeOnClient(mc -> mc.screen instanceof TradeScreen ? null : "screen is " + mc.screen));
		ctx.runOnClient(mc -> mc.setScreen(null));
		ctx.waitTicks(2);
	}

	/** Opens the screen with a clean filter and waits for its first scan. */
	private TradeScreen open(ClientGameTestContext ctx, int radius) {
		ctx.runOnClient(mc -> {
			VillagerTradeInfoClient.config().radius = radius;
			TradeScreen.resetFilters();
			mc.setScreen(new TradeScreen(new SingleplayerTradeSource()));
		});
		return waitForRows(ctx);
	}

	private TradeScreen waitForRows(ClientGameTestContext ctx) {
		for (int waited = 0; waited < 200; waited++) {
			ctx.waitTick();
			TradeScreen screen = ctx.computeOnClient(mc -> mc.screen instanceof TradeScreen t && !t.scanning() ? t : null);
			if (screen != null) {
				return screen;
			}
		}
		throw new AssertionError("the screen never finished scanning");
	}

	private static List<TradeRow> rows(ClientGameTestContext ctx, TradeScreen screen) {
		return ctx.computeOnClient(mc -> List.copyOf(screen.visibleRows()));
	}

	private static TradeRow row(List<TradeRow> rows, String key) {
		return rows.stream().filter(r -> r.key().equals(key)).findFirst().orElse(null);
	}

	private void screenOpensWithBooksTab(ClientGameTestContext ctx) {
		TradeScreen screen = open(ctx, 32);
		List<TradeRow> rows = rows(ctx, screen);
		check("screen opens with the book catalogue", () -> {
			if (!"books".equals(ctx.computeOnClient(mc -> screen.tab()))) return "tab is " + screen.tab();
			TradeRow mending = row(rows, "enchantment:minecraft:mending");
			if (mending == null || mending.nobodySells()) return "no Mending row with a seller";
			if (mending.price() != 12 || !mending.villager().id().equals(mendingLibrarian)) return "Mending row is " + mending;
			TradeRow efficiency = row(rows, "enchantment:minecraft:efficiency");
			if (efficiency == null || efficiency.level() != 5 || efficiency.price() != 40) return "Efficiency row is " + efficiency;
			TradeRow unbreaking = row(rows, "enchantment:minecraft:unbreaking");
			if (unbreaking == null || unbreaking.price() != 19) return "Unbreaking III with demand should cost 19, row is " + unbreaking;
			TradeRow silk = row(rows, "enchantment:minecraft:silk_touch");
			if (silk == null || !silk.nobodySells()) return "Silk Touch should be listed as sold by nobody";
			if (rows.size() < 20) return "only " + rows.size() + " rows in the catalogue";
			return null;
		});
		ctx.takeScreenshot("villagertradeinfo-books");
	}

	private void searchNarrowsTheList(ClientGameTestContext ctx) {
		TradeScreen screen = open(ctx, 32);
		ctx.runOnClient(mc -> screen.setSearch("MEND"));
		ctx.waitTicks(2);
		List<TradeRow> rows = rows(ctx, screen);
		check("search narrows the list", () -> rows.size() == 1 && rows.get(0).key().equals("enchantment:minecraft:mending")
				? null : "rows are " + rows.stream().map(TradeRow::key).toList());
		ctx.runOnClient(mc -> screen.setSearch(""));
		ctx.waitTicks(2);
		check("clearing the search brings everything back", () -> rows(ctx, screen).size() >= 20 ? null : "list stayed narrow");
	}

	private void filtersChangeTheList(ClientGameTestContext ctx) {
		TradeScreen screen = open(ctx, 32);
		ctx.runOnClient(mc -> screen.setFilter(TradeFilter.NONE.withMaxPrice(20)));
		ctx.waitTicks(2);
		List<TradeRow> cheap = rows(ctx, screen);
		check("max price filter", () -> {
			if (row(cheap, "enchantment:minecraft:efficiency") != null) return "Efficiency V for 40 is still shown with max price 20";
			if (row(cheap, "enchantment:minecraft:mending") == null || row(cheap, "enchantment:minecraft:unbreaking") == null) return "cheap books went too";
			return null;
		});
		ctx.runOnClient(mc -> screen.setFilter(TradeFilter.NONE.withInStockOnly(true)));
		ctx.waitTicks(2);
		List<TradeRow> buyable = rows(ctx, screen);
		check("in stock filter", () -> buyable.size() == 3 ? null : "rows are " + buyable.stream().map(TradeRow::key).toList());
		ctx.takeScreenshot("villagertradeinfo-books-in-stock");
		ctx.runOnClient(mc -> screen.setFilter(TradeFilter.NONE.withMaxLevelOnly(true).withInStockOnly(true)));
		ctx.waitTicks(2);
		check("max level filter combined with in stock", () -> rows(ctx, screen).size() == 3 ? null : "all three are top level and must stay");
	}

	private void allTradesTabShowsEveryTrade(ClientGameTestContext ctx) {
		TradeScreen screen = open(ctx, 32);
		ctx.runOnClient(mc -> screen.setTab("all"));
		ctx.waitTicks(2);
		List<TradeRow> rows = rows(ctx, screen);
		check("all trades tab shows every trade", () -> {
			if (rows.size() != 5) return rows.size() + " rows, expected 5: " + rows.stream().map(TradeRow::key).toList();
			TradeRow axe = row(rows, "item:minecraft:diamond_axe");
			if (axe == null || axe.kind() != TradeRow.Kind.SELL || axe.price() != 17) return "axe row is " + axe;
			TradeRow paper = row(rows, "item:minecraft:paper");
			if (paper == null || paper.kind() != TradeRow.Kind.BUY || paper.price() != 24) return "paper row is " + paper;
			return null;
		});
		ctx.takeScreenshot("villagertradeinfo-all-trades");
		ctx.runOnClient(mc -> screen.setFilter(TradeFilter.NONE.withProfession("minecraft:toolsmith")));
		ctx.waitTicks(2);
		check("profession filter", () -> rows(ctx, screen).size() == 1 ? null : "toolsmith filter left " + rows(ctx, screen).size() + " rows");
	}

	private void radiusChangeRescans(ClientGameTestContext ctx) {
		TradeScreen screen = open(ctx, 32);
		check("radius 32 has three villagers", () -> ctx.computeOnClient(mc -> screen.snapshot().villagers().size()) == 3 ? null : "count is wrong");
		ctx.runOnClient(mc -> screen.setRadius(80));
		waitForRows(ctx);
		check("changing the radius scans again", () -> {
			int count = ctx.computeOnClient(mc -> screen.snapshot().villagers().size());
			if (count != 4) return count + " villagers at radius 80, expected 4";
			return VillagerTradeInfoClient.config().radius == 80 ? null : "the radius was not remembered";
		});
	}

	private void emptyStateWithoutVillagers(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("tp @a 600.5 100 600.5");
		ctx.waitTicks(40);
		TradeScreen screen = open(ctx, 16);
		check("empty state without villagers", () -> {
			if (!rows(ctx, screen).isEmpty()) return rows(ctx, screen).size() + " rows without any villager";
			String status = ctx.computeOnClient(mc -> screen.statusKey());
			return "villagertradeinfo.status.no_villagers".equals(status) ? null : "status is " + status;
		});
		ctx.takeScreenshot("villagertradeinfo-empty");
		ctx.runOnClient(mc -> mc.setScreen(null));
		server.runCommand("tp @a 0.5 100 0.5 0 0");
		ctx.waitTicks(40);
	}

	private void starIsSavedForThisWorld(ClientGameTestContext ctx) {
		TradeScreen screen = open(ctx, 32);
		ctx.runOnClient(mc -> screen.toggleMark("enchantment:minecraft:mending"));
		ctx.waitTicks(2);
		check("a star marks the row", () -> row(rows(ctx, screen), "enchantment:minecraft:mending").marked() ? null : "row is not marked");
		ctx.runOnClient(mc -> screen.setFilter(TradeFilter.NONE.withMarkedOnly(true)));
		ctx.waitTicks(2);
		check("marked only", () -> rows(ctx, screen).size() == 1 ? null : rows(ctx, screen).size() + " rows");
		ctx.runOnClient(mc -> mc.setScreen(null));
		ctx.waitTicks(2);
	}

	// ---------------------------------------------------------------- the guide

	/** Opens the screen and picks the line of a book, as a click on it does. */
	private void chooseBook(ClientGameTestContext ctx, String key) {
		TradeScreen screen = open(ctx, 32);
		ctx.runOnClient(mc -> screen.choose(row(screen.visibleRows(), key)));
		ctx.waitTicks(5);
	}

	private void selectingARowTargetsThatVillager(ClientGameTestContext ctx) {
		chooseBook(ctx, "enchantment:minecraft:mending");
		check("selecting a row targets that villager", () -> ctx.computeOnClient(mc -> {
			if (mc.screen != null) return "the screen stayed open";
			if (!Guide.active() || !mendingLibrarian.equals(Guide.targetId())) return "target is " + Guide.targetId();
			var target = mc.level.getEntity(mendingLibrarian);
			var other = mc.level.getEntity(toolsmith);
			if (target == null || other == null) return "villagers are not known to the client";
			if (!mc.shouldEntityAppearGlowing(target)) return "the target has no outline";
			if (mc.shouldEntityAppearGlowing(other)) return "another villager has an outline too";
			String hud = GuideHud.text(mc);
			if (hud == null || !hud.contains("Mending") || !hud.contains("3 m")) return "HUD says: " + hud;
			return null;
		}));
		ctx.takeScreenshot("villagertradeinfo-guide");
		VillagerTradeInfoClient.config().glowTarget = false;
		VillagerTradeInfoClient.config().hudArrow = false;
		try {
			check("outline and arrow can be switched off", () -> ctx.computeOnClient(mc -> {
				if (mc.shouldEntityAppearGlowing(mc.level.getEntity(mendingLibrarian))) return "outline still on";
				return GuideHud.text(mc) == null ? null : "HUD still shows " + GuideHud.text(mc);
			}));
		} finally {
			VillagerTradeInfoClient.config().glowTarget = true;
			VillagerTradeInfoClient.config().hudArrow = true;
		}
	}

	private void guideEndsWhenTheVillagerIsOpened(ClientGameTestContext ctx, TestServerContext server) {
		chooseBook(ctx, "enchantment:minecraft:efficiency");
		// opening another villager does not end it
		rightClickVillagerAt(ctx, server, 0.5, 6.5);
		check("opening another villager keeps the guide", () -> ctx.computeOnClient(mc ->
				Guide.active() && efficiencyLibrarian.equals(Guide.targetId()) ? null : "guide ended or changed target"));
		rightClickVillagerAt(ctx, server, -4.5, 2.5);
		check("guide ends when the villager is opened", () -> ctx.computeOnClient(mc -> Guide.active() ? "still guiding" : null));
		server.runCommand("tp @a 0.5 100 0.5 0 0");
		ctx.waitTicks(10);
	}

	/** Stands the player in front of the villager at x,z and right-clicks it with the real mouse button. */
	private void rightClickVillagerAt(ClientGameTestContext ctx, TestServerContext server, double x, double z) {
		// something to stand on, or the player falls out of reach while the villager floats
		server.runCommand("setblock " + (int) Math.floor(x) + " 99 " + (int) Math.floor(z - 2) + " minecraft:stone");
		server.runCommand("tp @a " + x + " 100 " + (z - 2) + " 0 0");
		ctx.waitTicks(10);
		ctx.getInput().pressMouse(1);
		ctx.waitTicks(10);
		check("right-click opened a trading window", () -> ctx.computeOnClient(mc ->
				mc.screen instanceof net.minecraft.client.gui.screens.inventory.MerchantScreen ? null : "screen is " + mc.screen));
		ctx.runOnClient(mc -> mc.player.closeContainer());
		ctx.waitTicks(5);
	}

	private void guideEndsWithMessageWhenTheVillagerIsGone(ClientGameTestContext ctx, TestServerContext server) {
		UUID doomed = server.computeOnServer(s -> spawnVillager(s.overworld(), VillagerProfession.LIBRARIAN, 2.5, 100, -3.5,
				offers(book(s.overworld(), 7, Enchantments.SILK_TOUCH, 1, 0))));
		ctx.waitTicks(10);
		chooseBook(ctx, "enchantment:minecraft:silk_touch");
		check("guide targets the new villager", () -> ctx.computeOnClient(mc -> doomed.equals(Guide.targetId()) ? null : "target is " + Guide.targetId()));
		server.runOnServer(s -> s.overworld().getEntity(doomed).discard());
		ctx.waitTicks(10);
		check("a villager out of sight for a moment is not given up at once", () -> ctx.computeOnClient(mc -> Guide.active() ? null : "gave up after half a second"));
		// the mod waits two seconds before a villager missing from a loaded area close by counts as gone
		ctx.waitTicks(60);
		check("guide ends with a message when the villager is gone", () -> ctx.computeOnClient(mc -> {
			if (Guide.active()) return "still guiding to a villager that no longer exists";
			return "villagertradeinfo.guide.gone".equals(Guide.lastMessageKey()) ? null : "message was " + Guide.lastMessageKey();
		}));
	}

	private void guidePointsAtLastKnownPlaceWhenFarAway(ClientGameTestContext ctx, TestServerContext server) {
		chooseBook(ctx, "enchantment:minecraft:mending");
		server.runCommand("tp @a 600.5 100 0.5 0 0");
		ctx.waitTicks(60);
		check("guide keeps pointing at the last known place", () -> ctx.computeOnClient(mc -> {
			if (!Guide.active()) return "the guide gave up because the villager is out of sight";
			if (Math.abs(Guide.x() - 3.5) > 0.5) return "last known x is " + Guide.x();
			String hud = GuideHud.text(mc);
			return hud != null && hud.contains("597 m") ? null : "HUD says: " + hud;
		}));
		server.runCommand("tp @a 0.5 100 0.5 0 0");
		ctx.waitTicks(40);
		check("guide still on after coming back", () -> ctx.computeOnClient(mc -> Guide.active() ? null : "guide ended on the way back"));
	}

	/** In the Nether the overworld coordinates mean nothing: no arrow, and the villager is not declared gone. */
	private void guideInAnotherDimensionWaitsInsteadOfPointing(ClientGameTestContext ctx, TestServerContext server) {
		chooseBook(ctx, "enchantment:minecraft:mending");
		// right on the villager's overworld coordinates, but in the Nether
		server.runCommand("execute in minecraft:the_nether run tp @a 3.5 120 0.5");
		ctx.waitTicks(100);
		check("guide in another dimension waits instead of pointing", () -> ctx.computeOnClient(mc -> {
			if (!Guide.active()) return "the guide ended (" + Guide.lastMessageKey() + ") although the villager is alive in the overworld";
			String hud = GuideHud.text(mc);
			if (hud == null) return "nothing on screen";
			if (hud.contains(" m ")) return "HUD shows a distance into another dimension: " + hud;
			return null;
		}));
		server.runCommand("execute in minecraft:overworld run tp @a 0.5 100 0.5 0 0");
		ctx.waitTicks(40);
		check("guide points again back in the overworld", () -> ctx.computeOnClient(mc -> {
			String hud = GuideHud.text(mc);
			return Guide.active() && hud != null && hud.contains("3 m") ? null : "HUD says: " + hud;
		}));
	}

	/** Clicking a star or unfolding a line far down the list must not throw the player back to the top. */
	private void starAndExpandKeepTheScrollPosition(ClientGameTestContext ctx, TestServerContext server) {
		server.runOnServer(s -> {
			// a second Unbreaking seller, so its line can be unfolded
			spawnVillager(s.overworld(), VillagerProfession.LIBRARIAN, -6.5, 100, -2.5, offers(book(s.overworld(), 11, Enchantments.UNBREAKING, 3, 0)));
		});
		ctx.waitTicks(10);
		TradeScreen screen = open(ctx, 32);
		ctx.runOnClient(mc -> screen.setListScroll(10_000));
		ctx.waitTicks(2);
		double before = ctx.computeOnClient(mc -> screen.listScroll());
		check("test setup: the list is scrolled down", () -> before > 0 ? null : "the list cannot scroll; scroll is " + before);
		ctx.runOnClient(mc -> screen.toggleMark("enchantment:minecraft:unbreaking"));
		ctx.waitTicks(2);
		check("a star keeps the scroll position", () -> {
			double after = ctx.computeOnClient(mc -> screen.listScroll());
			return after == before ? null : "scroll went from " + before + " to " + after;
		});
		ctx.runOnClient(mc -> screen.toggleExpanded("enchantment:minecraft:unbreaking"));
		ctx.waitTicks(2);
		check("unfolding keeps the scroll position", () -> {
			double after = ctx.computeOnClient(mc -> screen.listScroll());
			return after >= before ? null : "scroll went from " + before + " to " + after;
		});
		ctx.runOnClient(mc -> screen.setSearch("unbr"));
		ctx.waitTicks(2);
		check("a new search starts at the top", () -> ctx.computeOnClient(mc -> screen.listScroll()) == 0 ? null : "list did not go back to the top");
		ctx.runOnClient(mc -> {
			screen.toggleMark("enchantment:minecraft:unbreaking");
			mc.setScreen(null);
		});
		ctx.waitTicks(2);
	}

	/** The setting decides the tab every time the screen opens. */
	private void tabWhenOpeningFollowsTheSetting(ClientGameTestContext ctx) {
		ctx.runOnClient(mc -> {
			VillagerTradeInfoClient.config().openTab = "all";
			mc.setScreen(new TradeScreen(new SingleplayerTradeSource()));
		});
		ctx.waitTicks(5);
		check("tab when opening: all", () -> ctx.computeOnClient(mc -> mc.screen instanceof TradeScreen t && "all".equals(t.tab()) ? null : "wrong tab"));
		ctx.runOnClient(mc -> {
			((TradeScreen) mc.screen).setTab("all");
			mc.setScreen(null);
			VillagerTradeInfoClient.config().openTab = "books";
			mc.setScreen(new TradeScreen(new SingleplayerTradeSource()));
		});
		ctx.waitTicks(5);
		check("tab when opening: books, after the other tab was used", () -> ctx.computeOnClient(mc ->
				mc.screen instanceof TradeScreen t && "books".equals(t.tab()) ? null : "the tab used last time won over the setting"));
		ctx.runOnClient(mc -> mc.setScreen(null));
		ctx.waitTicks(2);
	}

	private void stopKeyClearsTheGuide(ClientGameTestContext ctx) {
		check("stop key is registered without a default key", () -> ctx.computeOnClient(mc -> {
			for (net.minecraft.client.KeyMapping key : mc.options.keyMappings) {
				if ("villagertradeinfo.key.stop_guide".equals(key.getName())) {
					return key.isUnbound() ? null : "the stop key must not claim a key by default";
				}
			}
			return "no key mapping named villagertradeinfo.key.stop_guide";
		}));
		ctx.runOnClient(mc -> VillagerTradeInfoClient.stopGuide());
		ctx.waitTicks(2);
		check("stop key clears the guide", () -> ctx.computeOnClient(mc -> Guide.active() ? "still guiding" : null));
	}

	private void configScreenOpensAndSaves(ClientGameTestContext ctx) {
		ctx.setScreen(() -> io.github.mgjuhler.villagertradeinfo.ConfigScreenBuilder.build(null));
		ctx.waitTicks(5);
		check("config screen opens", () -> ctx.computeOnClient(mc -> mc.screen != null ? null : "config screen did not open"));
		ctx.takeScreenshot("villagertradeinfo-config");
		if (!ctx.tryClickScreenButton("Save & Quit") && !ctx.tryClickScreenButton("Save & Done")) {
			ctx.runOnClient(mc -> mc.setScreen(null));
		}
		ctx.waitTicks(2);
		check("config screen closes", () -> ctx.computeOnClient(mc -> mc.screen == null ? null : "config screen did not close"));
		int before = VillagerTradeInfoClient.config().radius;
		VillagerTradeInfoClient.config().radius = 111;
		VillagerTradeInfoClient.saveConfig();
		int stored = io.github.mgjuhler.villagertradeinfo.core.config.ConfigIO.load(VillagerTradeInfoClient.configFile()).radius;
		VillagerTradeInfoClient.config().radius = before;
		VillagerTradeInfoClient.saveConfig();
		check("config save and load round trip", () -> stored == 111 ? null : "stored radius is " + stored);
	}

	private void starSurvivesClosingTheWorld(ClientGameTestContext ctx) {
		TradeScreen screen = open(ctx, 32);
		check("star survives closing the world", () -> {
			TradeRow mending = row(rows(ctx, screen), "enchantment:minecraft:mending");
			if (mending == null) return "no Mending row after reopening";
			return mending.marked() ? null : "the star is gone";
		});
		ctx.runOnClient(mc -> {
			screen.toggleMark("enchantment:minecraft:mending");
			mc.setScreen(null);
		});
		ctx.waitTicks(2);
	}

	// ---------------------------------------------------------------- the village

	private void buildVillage(TestServerContext server) {
		server.runOnServer(s -> {
			ServerLevel level = s.overworld();
			mendingLibrarian = spawnVillager(level, VillagerProfession.LIBRARIAN, 3.5, 100, 0.5, offers(
					book(level, 12, Enchantments.MENDING, 1, 0),
					new MerchantOffer(new ItemCost(Items.PAPER, 24), new ItemStack(Items.EMERALD), 16, 2, 0.05f)));
			efficiencyLibrarian = spawnVillager(level, VillagerProfession.LIBRARIAN, -4.5, 100, 2.5, offers(
					book(level, 40, Enchantments.EFFICIENCY, 5, 0),
					book(level, 9, Enchantments.UNBREAKING, 3, 6)));
			toolsmith = spawnVillager(level, VillagerProfession.TOOLSMITH, 0.5, 100, 6.5, offers(
					new MerchantOffer(new ItemCost(Items.EMERALD, 17), new ItemStack(Items.DIAMOND_AXE), 3, 10, 0.2f)));
			farLibrarian = spawnVillager(level, VillagerProfession.LIBRARIAN, 60.5, 100, 0.5, offers(
					book(level, 15, Enchantments.EFFICIENCY, 4, 0)));
		});
	}

	private static MerchantOffers offers(MerchantOffer... list) {
		MerchantOffers offers = new MerchantOffers();
		for (MerchantOffer o : list) {
			offers.add(o);
		}
		return offers;
	}

	/** An enchanted book for {@code price} emeralds and a book, with the given demand. */
	private static MerchantOffer book(ServerLevel level, int price, ResourceKey<Enchantment> enchantment, int enchantmentLevel, int demand) {
		Holder<Enchantment> holder = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(enchantment);
		ItemEnchantments.Mutable enchantments = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
		enchantments.set(holder, enchantmentLevel);
		ItemStack stack = new ItemStack(Items.ENCHANTED_BOOK);
		stack.set(DataComponents.STORED_ENCHANTMENTS, enchantments.toImmutable());
		return new MerchantOffer(new ItemCost(Items.EMERALD, price), Optional.of(new ItemCost(Items.BOOK)), stack, 0, 12, 1, 0.2f, demand);
	}

	/** @param offers fixed trades, or null to leave the villager as one that was never opened */
	private static UUID spawnVillager(ServerLevel level, ResourceKey<VillagerProfession> profession, double x, double y, double z, MerchantOffers offers) {
		Villager villager = EntityType.VILLAGER.create(level, EntitySpawnReason.COMMAND);
		villager.setPos(x, y, z);
		villager.setNoAi(true);
		villager.setInvulnerable(true);
		villager.setPersistenceRequired();
		villager.setVillagerData(villager.getVillagerData().withProfession(level.registryAccess(), profession));
		if (offers != null) {
			villager.setOffers(offers);
		}
		level.addFreshEntity(villager);
		return villager.getUUID();
	}

	// ---------------------------------------------------------------- scenarios

	private void snapshotContainsVillagersInRadiusOnly(ClientGameTestContext ctx) {
		TradeSnapshot near = scan(ctx, 32);
		check("snapshot contains villagers in radius only", () -> {
			if (find(near, farLibrarian) != null) return "the librarian 60 blocks away is in a 32-block scan";
			for (UUID id : new UUID[] {mendingLibrarian, efficiencyLibrarian, toolsmith}) {
				if (find(near, id) == null) return "a villager within 32 blocks is missing";
			}
			if (Math.abs(near.playerX() - 0.5) > 0.01 || Math.abs(near.playerY() - 100) > 0.01) return "player position is " + near.playerX() + "," + near.playerY();
			return null;
		});
		TradeSnapshot wide = scan(ctx, 80);
		check("a wider radius finds the far villager", () -> find(wide, farLibrarian) == null ? "still missing at radius 80" : null);
	}

	private void snapshotCarriesEnchantmentLevelAndCosts(ClientGameTestContext ctx) {
		TradeSnapshot s = scan(ctx, 32);
		check("snapshot carries enchantment, level and costs", () -> {
			VillagerInfo v = find(s, mendingLibrarian);
			if (!"minecraft:librarian".equals(v.professionId())) return "profession id is " + v.professionId();
			if (v.professionName().isBlank()) return "profession name is empty";
			if (v.wandering()) return "a villager is flagged as wandering trader";
			if (Math.abs(v.x() - 3.5) > 0.01 || Math.abs(v.z() - 0.5) > 0.01) return "position is " + v.x() + "," + v.z();
			if (v.trades().size() != 2) return v.trades().size() + " trades, expected 2";
			TradeInfo book = v.trades().get(0);
			if (!"minecraft:emerald".equals(book.costA().id()) || book.baseCostA() != 12) return "first payment is " + book.baseCostA() + " " + book.costA().id();
			if (book.costB() == null || !"minecraft:book".equals(book.costB().id()) || book.costBCount() != 1) return "second payment is wrong";
			if (!"minecraft:enchanted_book".equals(book.result().id())) return "result is " + book.result().id();
			if (book.bookEnchantments().size() != 1) return book.bookEnchantments().size() + " enchantments";
			var e = book.bookEnchantments().get(0);
			if (!"minecraft:mending".equals(e.id()) || e.level() != 1 || e.maxLevel() != 1 || e.name().isBlank()) return "enchantment is " + e;
			if (book.maxUses() != 12 || book.uses() != 0 || book.costAMaxStack() != 64) return "stock numbers are wrong: " + book;
			TradeInfo paper = v.trades().get(1);
			if (!"minecraft:paper".equals(paper.costA().id()) || paper.baseCostA() != 24 || paper.costB() != null) return "paper trade is " + paper;
			if (!"minecraft:emerald".equals(paper.result().id()) || !paper.bookEnchantments().isEmpty()) return "paper trade result is wrong";
			TradeInfo efficiency = find(s, efficiencyLibrarian).trades().get(0);
			if (efficiency.bookEnchantments().get(0).level() != 5 || efficiency.bookEnchantments().get(0).maxLevel() != 5) return "Efficiency V is " + efficiency.bookEnchantments();
			if (find(s, efficiencyLibrarian).trades().get(1).demand() != 6) return "demand was not carried over";
			return null;
		});
	}

	private void tradeableEnchantmentsListed(ClientGameTestContext ctx) {
		TradeSnapshot s = scan(ctx, 32);
		check("tradeable enchantments are listed", () -> {
			List<String> ids = s.tradeableEnchantments().stream().map(EnchantInfo::id).toList();
			if (!ids.contains("minecraft:mending") || !ids.contains("minecraft:efficiency")) return "mending or efficiency missing from " + ids;
			if (ids.contains("minecraft:swift_sneak")) return "swift sneak is listed although villagers never sell it";
			EnchantInfo efficiency = s.tradeableEnchantments().stream().filter(e -> e.id().equals("minecraft:efficiency")).findFirst().orElseThrow();
			if (efficiency.maxLevel() != 5 || efficiency.name().isBlank()) return "efficiency is " + efficiency;
			return null;
		});
	}

	/** The price shown must be the price in the villager's own trading window, whatever the player's standing is. */
	private void priceMatchesTheMerchantScreen(ClientGameTestContext ctx, TestServerContext server) {
		comparePrices(ctx, server, "price matches the merchant screen (plain)");

		server.runOnServer(s -> {
			ServerPlayer player = player(s);
			villager(s, efficiencyLibrarian).getGossips().add(player.getUUID(), GossipType.MAJOR_POSITIVE, 20);
			villager(s, mendingLibrarian).getGossips().add(player.getUUID(), GossipType.MINOR_NEGATIVE, 25);
		});
		comparePrices(ctx, server, "price matches the merchant screen (reputation)");
		check("reputation really changed a price", () -> {
			TradeInfo efficiency = find(scan(ctx, 32), efficiencyLibrarian).trades().get(0);
			return PriceCalculator.price(efficiency) < 40 ? null : "Efficiency V still costs " + PriceCalculator.price(efficiency);
		});

		server.runCommand("effect give @a minecraft:hero_of_the_village 600 2 true");
		ctx.waitTicks(5);
		comparePrices(ctx, server, "price matches the merchant screen (hero of the village)");
		check("hero of the village is in the snapshot", () -> {
			int hero = find(scan(ctx, 32), toolsmith).trades().get(0).heroLevel();
			return hero == 2 ? null : "hero level is " + hero + ", expected 2";
		});
		server.runCommand("effect clear @a");
		ctx.waitTicks(5);
	}

	private void comparePrices(ClientGameTestContext ctx, TestServerContext server, String name) {
		TradeSnapshot s = scan(ctx, 32);
		for (UUID id : new UUID[] {mendingLibrarian, efficiencyLibrarian, toolsmith}) {
			List<Integer> real = server.computeOnServer(srv -> {
				ServerPlayer player = player(srv);
				Villager villager = villager(srv, id);
				villager.mobInteract(player, InteractionHand.MAIN_HAND);
				List<Integer> costs = new ArrayList<>();
				if (player.containerMenu instanceof MerchantMenu menu) {
					for (MerchantOffer offer : menu.getOffers()) {
						costs.add(offer.getCostA().getCount());
					}
				}
				player.closeContainer();
				return costs;
			});
			ctx.waitTicks(3);
			List<Integer> shown = find(s, id).trades().stream().map(PriceCalculator::price).toList();
			check(name + " for " + find(s, id).professionId(), () -> {
				if (real.isEmpty()) return "the trading window did not open";
				return real.equals(shown) ? null : "the game asks " + real + " but the mod shows " + shown;
			});
		}
	}

	/** Scanning may read, never change: stock, demand, reputation and trading state stay as they were. */
	private void scanDoesNotChangeTheVillager(ClientGameTestContext ctx, TestServerContext server) {
		String before = server.computeOnServer(this::fingerprint);
		scan(ctx, 80);
		scan(ctx, 80);
		ctx.waitTicks(5);
		String after = server.computeOnServer(this::fingerprint);
		check("scan does not change the villagers", () -> before.equals(after) ? null : "before: " + before + " after: " + after);
	}

	private String fingerprint(MinecraftServer s) {
		StringBuilder sb = new StringBuilder();
		ServerPlayer player = player(s);
		for (UUID id : new UUID[] {mendingLibrarian, efficiencyLibrarian, toolsmith, farLibrarian}) {
			Villager v = villager(s, id);
			sb.append(v.isTrading()).append('/').append(v.getPlayerReputation(player)).append('/').append(v.getVillagerXp()).append('/');
			for (MerchantOffer o : v.getOffers()) {
				sb.append(o.getUses()).append(',').append(o.getDemand()).append(',').append(o.getSpecialPriceDiff()).append(';');
			}
			sb.append(' ');
		}
		return sb.toString();
	}

	/** A villager nobody opened gets its trades fixed by the scan, as by opening it, but is not locked. */
	private void unopenedVillagerCanStillBeRerolled(ClientGameTestContext ctx, TestServerContext server) {
		freshLibrarian = server.computeOnServer(srv -> spawnVillager(srv.overworld(), VillagerProfession.LIBRARIAN, 0.5, 100, -5.5, null));
		ctx.waitTicks(5);
		TradeSnapshot s = scan(ctx, 32);
		check("an unopened villager shows its trades", () -> find(s, freshLibrarian).trades().isEmpty() ? "no trades for the fresh librarian" : null);
		check("an unopened villager is not locked by the scan", () -> server.computeOnServer(srv -> {
			Villager v = villager(srv, freshLibrarian);
			// The game lets a villager take a new profession (and new trades) while it has no experience.
			if (v.getVillagerXp() != 0) return "villager experience is " + v.getVillagerXp();
			for (MerchantOffer o : v.getOffers()) {
				if (o.getUses() != 0) return "a trade was used";
			}
			return v.isTrading() ? "the villager is left in trading state" : null;
		}));
	}

	private void wanderingTraderIncludedUnlessDisabled(ClientGameTestContext ctx, TestServerContext server) {
		UUID trader = server.computeOnServer(s -> {
			WanderingTrader t = EntityType.WANDERING_TRADER.create(s.overworld(), EntitySpawnReason.COMMAND);
			t.setPos(-2.5, 100, -3.5);
			t.setNoAi(true);
			t.setInvulnerable(true);
			s.overworld().addFreshEntity(t);
			return t.getUUID();
		});
		ctx.waitTicks(5);
		TradeSnapshot with = scan(ctx, 32);
		check("wandering trader is included", () -> {
			VillagerInfo v = find(with, trader);
			if (v == null) return "the wandering trader is missing";
			if (!v.wandering() || v.trades().isEmpty() || v.professionName().isBlank()) return "wandering trader is " + v;
			return null;
		});
		VillagerTradeInfoClient.config().showWanderingTraders = false;
		try {
			TradeSnapshot without = scan(ctx, 32);
			check("wandering trader can be switched off", () -> find(without, trader) == null ? null : "still listed");
		} finally {
			VillagerTradeInfoClient.config().showWanderingTraders = true;
		}
	}

	// ---------------------------------------------------------------- helpers

	private static TradeSnapshot scan(ClientGameTestContext ctx, int radius) {
		// In the test harness the server only runs while the test lets the game tick, so tick while waiting.
		var future = ctx.computeOnClient(mc -> new SingleplayerTradeSource().scan(radius));
		for (int waited = 0; !future.isDone(); waited++) {
			if (waited > 200) {
				throw new AssertionError("scan did not answer within 200 ticks");
			}
			ctx.waitTick();
		}
		try {
			return future.get(1, TimeUnit.SECONDS);
		} catch (Exception e) {
			throw new AssertionError("scan failed", e);
		}
	}

	private static VillagerInfo find(TradeSnapshot s, UUID id) {
		return s.villagers().stream().filter(v -> v.id().equals(id)).findFirst().orElse(null);
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().get(0);
	}

	private static Villager villager(MinecraftServer server, UUID id) {
		return (Villager) server.overworld().getEntity(id);
	}

	private interface Check {
		String run();
	}

	private static void check(String name, Check check) {
		String error = check.run();
		if (error != null) {
			throw new AssertionError(name + ": " + error);
		}
		LOG.info("PASS: {}", name);
	}
}
