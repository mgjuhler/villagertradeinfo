package io.github.mgjuhler.villagertradeinfo.core.config;

/** User settings, stored as config/villagertradeinfo/config.json. */
public final class VtiConfig {
	public static final String TAB_BOOKS = "books";
	public static final String TAB_ALL = "all";
	public static final int MIN_RADIUS = 8;
	public static final int MAX_RADIUS = 256;

	/** How far around the player villagers are looked for, in blocks. */
	public int radius = 64;
	/** The tab the screen opens on: "books" or "all". */
	public String openTab = TAB_BOOKS;
	public boolean showWanderingTraders = true;
	/** Outline the villager being guided to. */
	public boolean glowTarget = true;
	/** Arrow and distance on screen while guiding. */
	public boolean hudArrow = true;

	public VtiConfig clamp() {
		radius = Math.max(MIN_RADIUS, Math.min(MAX_RADIUS, radius));
		if (!TAB_ALL.equals(openTab)) {
			openTab = TAB_BOOKS;
		}
		return this;
	}
}
