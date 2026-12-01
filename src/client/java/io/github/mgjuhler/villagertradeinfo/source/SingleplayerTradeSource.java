package io.github.mgjuhler.villagertradeinfo.source;

import io.github.mgjuhler.villagertradeinfo.VillagerTradeInfoClient;
import io.github.mgjuhler.villagertradeinfo.core.model.EnchantInfo;
import io.github.mgjuhler.villagertradeinfo.core.model.EnchantLevel;
import io.github.mgjuhler.villagertradeinfo.core.model.ItemRef;
import io.github.mgjuhler.villagertradeinfo.core.model.TradeInfo;
import io.github.mgjuhler.villagertradeinfo.core.model.TradeSnapshot;
import io.github.mgjuhler.villagertradeinfo.core.model.VillagerInfo;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

/**
 * Reads the trades straight from the integrated server of a singleplayer
 * world. The reading happens on the server's own thread and comes back as
 * plain data, so nothing on the client ever touches a server object.
 *
 * <p>It only reads. It never starts or stops trading and never calls the
 * game's own price update, because those change the villager. Asking a
 * villager that was never opened for its trades makes the game fix them, just
 * as opening it would; that does not lock them.
 */
public final class SingleplayerTradeSource implements TradeSource {
	@Override
	public boolean available() {
		Minecraft mc = Minecraft.getInstance();
		return mc.getSingleplayerServer() != null && mc.player != null;
	}

	@Override
	public CompletableFuture<TradeSnapshot> scan(int radius) {
		Minecraft mc = Minecraft.getInstance();
		IntegratedServer server = mc.getSingleplayerServer();
		if (server == null || mc.player == null) {
			return CompletableFuture.completedFuture(TradeSnapshot.empty());
		}
		UUID playerId = mc.player.getUUID();
		boolean wanderingTraders = VillagerTradeInfoClient.config().showWanderingTraders;
		return server.submit(() -> read(server.getPlayerList().getPlayer(playerId), radius, wanderingTraders));
	}

	private static TradeSnapshot read(ServerPlayer player, int radius, boolean wanderingTraders) {
		if (player == null) {
			return TradeSnapshot.empty();
		}
		ServerLevel level = player.level();
		MobEffectInstance hero = player.getEffect(MobEffects.HERO_OF_THE_VILLAGE);
		int heroLevel = hero == null ? -1 : hero.getAmplifier();
		double maxDistanceSquared = (double) radius * radius;

		List<VillagerInfo> villagers = new ArrayList<>();
		for (AbstractVillager trader : level.getEntitiesOfClass(AbstractVillager.class, player.getBoundingBox().inflate(radius))) {
			if (!trader.isAlive() || trader.distanceToSqr(player) > maxDistanceSquared) {
				continue;
			}
			VillagerInfo info = trader instanceof Villager villager
					? villager(villager, player, heroLevel)
					: wanderingTraders ? wanderingTrader(trader) : null;
			if (info != null && !info.trades().isEmpty()) {
				villagers.add(info);
			}
		}
		return new TradeSnapshot(player.getX(), player.getY(), player.getZ(), villagers, tradeable(level),
				System.currentTimeMillis());
	}

	private static VillagerInfo villager(Villager villager, ServerPlayer player, int heroLevel) {
		VillagerData data = villager.getVillagerData();
		Holder<VillagerProfession> profession = data.profession();
		// Unemployed villagers and nitwits have nothing to sell.
		if (profession.is(VillagerProfession.NONE) || profession.is(VillagerProfession.NITWIT) || villager.isBaby()) {
			return null;
		}
		int reputation = villager.getPlayerReputation(player);
		List<TradeInfo> trades = new ArrayList<>();
		for (MerchantOffer offer : villager.getOffers()) {
			// Special prices belong to whoever has the villager open right now; take them out so the numbers are the plain ones.
			trades.add(trade(offer, reputation, heroLevel));
		}
		String id = profession.unwrapKey().map(k -> k.identifier().toString()).orElse("minecraft:none");
		return new VillagerInfo(villager.getUUID(), villager.getId(), villager.getX(), villager.getY(), villager.getZ(), id,
				profession.value().name().getString(), data.level(), false, trades);
	}

	private static VillagerInfo wanderingTrader(AbstractVillager trader) {
		List<TradeInfo> trades = new ArrayList<>();
		for (MerchantOffer offer : trader.getOffers()) {
			// A wandering trader keeps no reputation and gives no Hero of the Village discount.
			trades.add(trade(offer, 0, -1));
		}
		String id = BuiltInRegistries.ENTITY_TYPE.getKey(trader.getType()).toString();
		return new VillagerInfo(trader.getUUID(), trader.getId(), trader.getX(), trader.getY(), trader.getZ(), id,
				trader.getType().getDescription().getString(), 1, true, trades);
	}

	private static TradeInfo trade(MerchantOffer offer, int reputation, int heroLevel) {
		ItemStack baseA = offer.getBaseCostA();
		Optional<ItemCost> costB = offer.getItemCostB();
		ItemStack result = offer.getResult();
		List<EnchantLevel> enchantments = new ArrayList<>();
		if (result.is(Items.ENCHANTED_BOOK)) {
			ItemEnchantments stored = result.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
			for (var entry : stored.entrySet()) {
				Holder<Enchantment> enchantment = entry.getKey();
				enchantments.add(new EnchantLevel(id(enchantment), enchantment.value().description().getString(),
						entry.getIntValue(), enchantment.value().getMaxLevel()));
			}
		}
		return new TradeInfo(item(baseA), baseA.getCount(), baseA.getMaxStackSize(),
				costB.map(c -> item(c.itemStack())).orElse(null), costB.map(ItemCost::count).orElse(0),
				item(result), result.getCount(), enchantments, offer.getUses(), offer.getMaxUses(), offer.getDemand(),
				offer.getPriceMultiplier(), reputation, heroLevel);
	}

	/** The enchantments villagers can sell at all, by the game's own list. */
	private static List<EnchantInfo> tradeable(ServerLevel level) {
		Registry<Enchantment> registry = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		List<EnchantInfo> list = new ArrayList<>();
		for (Holder<Enchantment> enchantment : registry.getTagOrEmpty(EnchantmentTags.TRADEABLE)) {
			list.add(new EnchantInfo(id(enchantment), enchantment.value().description().getString(),
					enchantment.value().getMaxLevel()));
		}
		return list;
	}

	private static ItemRef item(ItemStack stack) {
		return new ItemRef(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.getHoverName().getString());
	}

	private static String id(Holder<Enchantment> enchantment) {
		return enchantment.unwrapKey().map(k -> k.identifier().toString()).orElse("unknown:unknown");
	}
}
