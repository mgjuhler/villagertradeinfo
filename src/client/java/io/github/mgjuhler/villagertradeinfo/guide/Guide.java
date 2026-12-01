package io.github.mgjuhler.villagertradeinfo.guide;

import java.util.UUID;

/** The villager the player is being led to, if any. */
public final class Guide {
	private static UUID targetId;
	private static int targetEntityId;
	private static String label = "";
	private static double x;
	private static double y;
	private static double z;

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
	}

	public static void clear() {
		targetId = null;
		label = "";
	}

	public static boolean active() {
		return targetId != null;
	}

	public static UUID targetId() {
		return targetId;
	}

	public static int targetEntityId() {
		return targetEntityId;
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

	static void moveTo(double atX, double atY, double atZ) {
		x = atX;
		y = atY;
		z = atZ;
	}
}
