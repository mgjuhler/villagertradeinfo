package io.github.mgjuhler.villagertradeinfo.core.model;

/** An item as shown in a trade: the game's id ("minecraft:paper") and the name in the player's language. */
public record ItemRef(String id, String name) {
}
