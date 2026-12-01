package io.github.mgjuhler.villagertradeinfo.guide;

import io.github.mgjuhler.villagertradeinfo.VillagerTradeInfoClient;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/**
 * The villager the player is being led to, if any. Lives on the client only
 * and changes nothing in the world: the outline is drawn for this player alone.
 */
public final class Guide {
	/** How long a villager may be missing from a loaded area close by before it counts as gone. */
	private static final int MISSING_TICKS_UNTIL_GONE = 40;
	private static final double CLOSE_ENOUGH_TO_KNOW = 24.0;

	private static UUID targetId;
	/** The dimension the villager was found in; the coordinates only mean something there. */
	private static ResourceKey<Level> dimension;
	private static int targetEntityId;
	private static String label = "";
	private static double x;
	private static double y;
	private static double z;
	private static int missingTicks;
	private static String lastMessageKey;

	private Guide() {
	}

	/** Starts leading the player to a villager, last seen at the given place. */
	public static void setTarget(UUID villagerId, int entityId, String what, double atX, double atY, double atZ) {
		targetId = villagerId;
		targetEntityId = entityId;
		label = what;
		x = atX;
		y = atY;
		z = atZ;
		missingTicks = 0;
		lastMessageKey = null;
		Minecraft mc = Minecraft.getInstance();
		dimension = mc.level == null ? null : mc.level.dimension();
	}

	/** True while the player is in another dimension than the villager. */
	public static boolean elsewhere(Minecraft mc) {
		return targetId != null && mc.level != null && dimension != null && !dimension.equals(mc.level.dimension());
	}

	/** Stops guiding. With a message key the player is told why, above the hotbar. */
	public static void clear(String messageKey) {
		if (targetId != null && messageKey != null) {
			lastMessageKey = messageKey;
			Minecraft.getInstance().gui.setOverlayMessage(Component.translatable(messageKey, label), false);
		}
		targetId = null;
		label = "";
	}

	public static boolean active() {
		return targetId != null;
	}

	public static UUID targetId() {
		return targetId;
	}

	public static String label() {
		return label;
	}

	public static double x() {
		return x;
	}

	public static double y() {
		return y;
	}

	public static double z() {
		return z;
	}

	/** The message the last guide ended with, or null when it ended silently. */
	public static String lastMessageKey() {
		return lastMessageKey;
	}

	/** Whether this entity gets the outline. */
	public static boolean shouldGlow(Entity entity) {
		return targetId != null && VillagerTradeInfoClient.config().glowTarget && targetId.equals(entity.getUUID());
	}

	/** Once per client tick: follow the villager while the client can see it, and notice when it is gone. */
	public static void tick(Minecraft mc) {
		if (targetId == null) {
			return;
		}
		if (mc.level == null || mc.player == null) {
			clear(null);
			return;
		}
		if (elsewhere(mc)) {
			// Through a portal: nothing to follow here, and nothing can be declared gone. Wait for the way back.
			missingTicks = 0;
			return;
		}
		Entity entity = mc.level.getEntity(targetEntityId);
		if (entity == null || !targetId.equals(entity.getUUID())) {
			entity = mc.level.getEntity(targetId);
		}
		if (entity != null) {
			if (!entity.isAlive()) {
				clear("villagertradeinfo.guide.gone");
				return;
			}
			targetEntityId = entity.getId();
			x = entity.getX();
			y = entity.getY();
			z = entity.getZ();
			missingTicks = 0;
			return;
		}
		// The client does not know the villager. Far away that is normal: keep pointing at where it was.
		// Close by, in an area that is loaded, it means the villager no longer exists.
		boolean close = mc.player.distanceToSqr(x, y, z) < CLOSE_ENOUGH_TO_KNOW * CLOSE_ENOUGH_TO_KNOW;
		boolean loaded = mc.level.getChunkSource().getChunk((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4, ChunkStatus.FULL, false) != null;
		if (close && loaded) {
			if (++missingTicks > MISSING_TICKS_UNTIL_GONE) {
				clear("villagertradeinfo.guide.gone");
			}
		} else {
			missingTicks = 0;
		}
	}
}
