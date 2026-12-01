package io.github.mgjuhler.villagertradeinfo.core;

import java.util.Locale;

/**
 * Text search over names and ids. Case does not matter, and underscores count
 * as spaces, so "silk touch" finds minecraft:silk_touch whatever the game's
 * language is.
 */
final class Search {
	private Search() {
	}

	static String normalize(String text) {
		return text == null ? "" : text.toLowerCase(Locale.ROOT).replace('_', ' ').trim().replaceAll("\\s+", " ");
	}

	/** @param query already normalized */
	static boolean matches(String query, String... texts) {
		if (query.isEmpty()) {
			return true;
		}
		for (String text : texts) {
			if (text != null && normalize(text).contains(query)) {
				return true;
			}
		}
		return false;
	}
}
