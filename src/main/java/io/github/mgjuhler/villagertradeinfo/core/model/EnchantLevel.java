package io.github.mgjuhler.villagertradeinfo.core.model;

/** One enchantment at one level, as found on an enchanted book for sale. */
public record EnchantLevel(String id, String name, int level, int maxLevel) {
}
