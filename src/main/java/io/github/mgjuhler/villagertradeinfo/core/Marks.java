package io.github.mgjuhler.villagertradeinfo.core;

import java.util.Collection;
import java.util.Collections;
import java.util.Set;
import java.util.TreeSet;

/**
 * The player's stars for one world. A key is "enchantment:&lt;id&gt;" (any
 * level) or "item:&lt;id&gt;", with the game's own ids.
 */
public final class Marks {
	private final Set<String> keys = new TreeSet<>();

	public Marks() {
	}

	public Marks(Collection<String> keys) {
		this.keys.addAll(keys);
	}

	public boolean isMarked(String key) {
		return keys.contains(key);
	}

	/** @return true when the key is marked afterwards */
	public boolean toggle(String key) {
		if (keys.remove(key)) {
			return false;
		}
		keys.add(key);
		return true;
	}

	public Set<String> keys() {
		return Collections.unmodifiableSet(keys);
	}
}
