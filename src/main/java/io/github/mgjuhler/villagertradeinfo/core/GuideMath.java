package io.github.mgjuhler.villagertradeinfo.core;

/** Where the target is, seen from the player. */
public final class GuideMath {
	/** Arrows for {@link #arrow}: ahead, ahead-right, right, behind-right, behind, behind-left, left, ahead-left. */
	public static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
	private static final double SAME_LEVEL = 2.0;

	private GuideMath() {
	}

	/** Horizontal distance in blocks. */
	public static double distance(double px, double pz, double tx, double tz) {
		return Math.hypot(tx - px, tz - pz);
	}

	/**
	 * Direction to the target relative to where the player looks, in eighths
	 * of a turn clockwise: 0 = straight ahead, 2 = to the right, 4 = behind,
	 * 6 = to the left. Minecraft yaw: 0 looks south (+z), 90 west (-x).
	 */
	public static int arrow(double px, double pz, float playerYaw, double tx, double tz) {
		double dx = tx - px;
		double dz = tz - pz;
		if (dx == 0 && dz == 0) {
			return 0;
		}
		double yawToTarget = Math.toDegrees(Math.atan2(-dx, dz));
		double relative = yawToTarget - playerYaw;
		return (int) Math.floorMod(Math.round(relative / 45.0), 8L);
	}

	/** +1 when the target is clearly above the player, -1 clearly below, 0 about level. */
	public static int vertical(double py, double ty) {
		double dy = ty - py;
		if (dy > SAME_LEVEL) {
			return 1;
		}
		return dy < -SAME_LEVEL ? -1 : 0;
	}
}
