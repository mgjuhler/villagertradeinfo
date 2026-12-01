package io.github.mgjuhler.villagertradeinfo.screen;

import io.github.mgjuhler.villagertradeinfo.core.GuideMath;
import io.github.mgjuhler.villagertradeinfo.core.TradeRow;
import io.github.mgjuhler.villagertradeinfo.core.model.ItemRef;
import io.github.mgjuhler.villagertradeinfo.core.model.TradeInfo;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** The scrolling list of trades. One entry per line; lines of other sellers are indented under their book. */
final class TradeRowList extends ObjectSelectionList<TradeRowList.Entry> {
	static final int ROW_HEIGHT = 20;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int GREY = 0xFF9A9A9A;
	private static final int DIM = 0xFF707070;
	private static final int GOLD = 0xFFFFC83C;
	private static final int STAR_WIDTH = 14;
	private static final int EXPANDER_WIDTH = 26;

	private final TradeScreen screen;
	private final Map<String, ItemStack> icons = new HashMap<>();

	TradeRowList(TradeScreen screen, Minecraft mc, int width, int height, int top) {
		super(mc, width, height, top, ROW_HEIGHT);
		this.screen = screen;
	}

	/** @param keepScroll stay where the player was (a star, a fold); false starts at the top (new search, filter, tab, scan) */
	void setRows(List<TradeRow> rows, List<Boolean> children, boolean keepScroll) {
		double scroll = scrollAmount();
		clearEntries();
		for (int i = 0; i < rows.size(); i++) {
			addEntry(new Entry(rows.get(i), children.get(i)));
		}
		setScrollAmount(keepScroll ? Math.min(scroll, maxScrollAmount()) : 0);
	}

	@Override
	public int getRowWidth() {
		return Math.min(width - 24, 560);
	}

	private ItemStack icon(ItemRef item) {
		return icons.computeIfAbsent(item.id(), id -> {
			Identifier parsed = Identifier.tryParse(id);
			return parsed == null ? ItemStack.EMPTY
					: BuiltInRegistries.ITEM.getOptional(parsed).map(ItemStack::new).orElse(ItemStack.EMPTY);
		});
	}

	final class Entry extends ObjectSelectionList.Entry<Entry> {
		private final TradeRow row;
		private final boolean child;

		Entry(TradeRow row, boolean child) {
			this.row = row;
			this.child = child;
		}

		@Override
		public void extractContent(GuiGraphicsExtractor g, int mouseX, int mouseY, boolean hovered, float delta) {
			Font font = minecraft.font;
			int x = getContentX();
			int y = getContentY();
			int w = getContentWidth();
			int textY = y + (getContentHeight() - font.lineHeight) / 2 + 1;
			int nameX = x + STAR_WIDTH + (child ? 10 : 0);

			if (!child) {
				g.text(font, row.marked() ? "★" : "☆", x + 2, textY, row.marked() ? GOLD : DIM);
			}
			int nameColor = row.nobodySells() ? DIM : row.outOfStock() ? GREY : WHITE;
			Component name = TradeScreen.rowName(row);
			g.text(font, name, nameX, textY, nameColor);
			if (row.outOfStock()) {
				g.fill(nameX, textY + font.lineHeight / 2 - 1, nameX + font.width(name), textY + font.lineHeight / 2, GREY);
			}
			if (row.nobodySells()) {
				g.text(font, Component.translatable("villagertradeinfo.row.nobody"), x + (int) (w * 0.42), textY, DIM);
				return;
			}

			// price: what is paid, as counts and item icons
			int px = x + (int) (w * 0.42);
			TradeInfo t = row.trade();
			int priceColor = row.outOfStock() ? GREY : WHITE;
			px = cost(g, font, px, y, textY, row.price(), t.costA(), priceColor);
			if (t.costB() != null) {
				g.text(font, "+", px + 2, textY, GREY);
				px = cost(g, font, px + 10, y, textY, t.costBCount(), t.costB(), priceColor);
			}
			if (row.kind() == TradeRow.Kind.BUY) {
				g.text(font, "→", px + 3, textY, GREY);
				cost(g, font, px + 13, y, textY, t.resultCount(), t.result(), priceColor);
			}

			g.text(font, row.villager().professionName(), x + (int) (w * 0.68), textY, GREY);

			String distance = Math.round(row.distance()) + " m";
			int vertical = GuideMath.vertical(0, row.dy());
			if (vertical != 0) {
				distance += vertical > 0 ? " ↑" : " ↓";
			}
			int right = x + w - (showsExpander() ? EXPANDER_WIDTH : 2);
			g.text(font, distance, right - font.width(distance), textY, WHITE);
			if (showsExpander()) {
				String more = (screen.isExpanded(row.key()) ? "▾ " : "▸ ") + row.sellers();
				g.text(font, more, x + w - font.width(more) - 2, textY, GOLD);
			}
		}

		private int cost(GuiGraphicsExtractor g, Font font, int x, int rowY, int textY, int count, ItemRef item, int color) {
			String text = String.valueOf(count);
			g.text(font, text, x, textY, color);
			int iconX = x + font.width(text) + 1;
			g.fakeItem(icon(item), iconX, rowY + (getContentHeight() - 16) / 2);
			return iconX + 16;
		}

		private boolean showsExpander() {
			return !child && row.sellers() > 1 && screen.onBooksTab();
		}

		@Override
		public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
			double rx = event.x() - getContentX();
			if (!child && rx < STAR_WIDTH) {
				screen.toggleMark(row.key());
				return true;
			}
			if (showsExpander() && rx > getContentWidth() - EXPANDER_WIDTH) {
				screen.toggleExpanded(row.key());
				return true;
			}
			if (!row.nobodySells()) {
				screen.choose(row);
				return true;
			}
			return false;
		}

		@Override
		public Component getNarration() {
			return TradeScreen.rowName(row);
		}
	}
}
