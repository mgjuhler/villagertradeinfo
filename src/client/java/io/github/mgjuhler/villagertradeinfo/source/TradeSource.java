package io.github.mgjuhler.villagertradeinfo.source;

import io.github.mgjuhler.villagertradeinfo.core.model.TradeSnapshot;
import java.util.concurrent.CompletableFuture;

/**
 * Where the trades come from. The screen and the guide only know this, so
 * another source (for servers) can be added without touching them.
 */
public interface TradeSource {
	/** Whether this source can deliver anything right now. */
	boolean available();

	/** The traders within {@code radius} blocks of the player, as plain data. Call on the client thread. */
	CompletableFuture<TradeSnapshot> scan(int radius);
}
