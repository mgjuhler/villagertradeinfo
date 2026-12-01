package io.github.mgjuhler.villagertradeinfo.core.model;

/** An enchantment villagers can sell: id, name in the player's language, highest level. */
public record EnchantInfo(String id, String name, int maxLevel) {
}
