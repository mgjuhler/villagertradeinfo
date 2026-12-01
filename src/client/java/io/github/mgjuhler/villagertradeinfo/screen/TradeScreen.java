package io.github.mgjuhler.villagertradeinfo.screen;

import io.github.mgjuhler.villagertradeinfo.VillagerTradeInfoClient;
import io.github.mgjuhler.villagertradeinfo.core.BookCatalog;
import io.github.mgjuhler.villagertradeinfo.core.Marks;
import io.github.mgjuhler.villagertradeinfo.core.MarksIO;
import io.github.mgjuhler.villagertradeinfo.core.TradeFilter;
import io.github.mgjuhler.villagertradeinfo.core.TradeList;
import io.github.mgjuhler.villagertradeinfo.core.TradeRow;
import io.github.mgjuhler.villagertradeinfo.core.config.VtiConfig;
import io.github.mgjuhler.villagertradeinfo.core.model.TradeSnapshot;
import io.github.mgjuhler.villagertradeinfo.core.model.VillagerInfo;
import io.github.mgjuhler.villagertradeinfo.guide.Guide;
import io.github.mgjuhler.villagertradeinfo.source.TradeSource;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.storage.LevelResource;

/**
 * The one screen of the mod: every trade of the traders around the player,
 * as a catalogue of enchanted books or as a plain list, with search and
 * filters. Picking a line starts the guide to that villager.
 */
public final class TradeScreen extends Screen {
	private static final int ON = 0xFF7CFF8A;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int GREY = 0xFF9A9A9A;
	private static final int ROW_FILTERS = 66;
	private static final int LIST_TOP = 92;

	// Remembered while the game runs, not between sessions: a filter left on yesterday hides things without a visible reason.
	private static String tab;
	private static TradeFilter filter = TradeFilter.NONE;
	private static final Set<String> EXPANDED = new HashSet<>();

	private final TradeSource source;
	private TradeSnapshot snapshot = TradeSnapshot.empty();
	private boolean scanning;
	private boolean scanned;
	private Marks marks = new Marks();
	private String worldKey = "";
	private List<TradeRow> rows = List.of();

	private TradeRowList list;
	private EditBox searchBox;
	private EditBox radiusBox;
	private EditBox maxPriceBox;
	private Button professionButton;

	public TradeScreen(TradeSource source) {
		super(Component.translatable("villagertradeinfo.screen.title"));
		this.source = source;
		// The tab follows the setting every time; only search and filters are remembered while the game runs.
		tab = VillagerTradeInfoClient.config().openTab;
	}

	/** Forgets search, filters and the open tab, as after a restart of the game. */
	public static void resetFilters() {
		tab = VillagerTradeInfoClient.config().openTab;
		filter = TradeFilter.NONE;
		EXPANDED.clear();
	}

	// ------------------------------------------------------------------ building

	@Override
	protected void init() {
		worldKey = worldKey();
		marks = MarksIO.load(VillagerTradeInfoClient.marksFile(), worldKey);
		int left = Math.max(12, (width - 560) / 2);
		int right = width - left;

		// row 1: radius, count (drawn), scan
		radiusBox = digits(left + font.width(Component.translatable("villagertradeinfo.screen.radius")) + 6, 20, 34, 3,
				String.valueOf(VillagerTradeInfoClient.config().radius));
		radiusBox.setResponder(text -> {
			int value = parse(text);
			if (value >= VtiConfig.MIN_RADIUS && value <= VtiConfig.MAX_RADIUS && value != VillagerTradeInfoClient.config().radius) {
				applyRadius(value);
			}
		});
		addRenderableWidget(radiusBox);
		addRenderableWidget(Button.builder(Component.translatable("villagertradeinfo.screen.scan"), b -> scan())
				.bounds(right - 60, 18, 60, 20).build());
		// the profession filter belongs to the All trades tab only; it sits on the first row, where there is room
		professionButton = Button.builder(professionLabel(), b -> nextProfession()).bounds(right - 60 - 4 - 140, 18, 140, 20).build();
		professionButton.visible = !onBooksTab();
		addRenderableWidget(professionButton);

		// row 2: search, tabs
		int tabWidth = 84;
		searchBox = new EditBox(font, left, 43, right - left - 2 * tabWidth - 12, 18, Component.translatable("villagertradeinfo.screen.search"));
		searchBox.setMaxLength(60);
		searchBox.setHint(Component.translatable("villagertradeinfo.screen.search"));
		searchBox.setValue(filter.search());
		searchBox.setResponder(text -> {
			filter = filter.withSearch(text);
			refresh();
		});
		addRenderableWidget(searchBox);
		addRenderableWidget(Button.builder(tabLabel(VtiConfig.TAB_BOOKS), b -> setTab(VtiConfig.TAB_BOOKS))
				.bounds(right - 2 * tabWidth - 4, 42, tabWidth, 20).build());
		addRenderableWidget(Button.builder(tabLabel(VtiConfig.TAB_ALL), b -> setTab(VtiConfig.TAB_ALL))
				.bounds(right - tabWidth, 42, tabWidth, 20).build());

		// row 3: filters
		int x = left;
		x = toggle(x, "villagertradeinfo.filter.marked", filter.markedOnly(), () -> setFilter(filter.withMarkedOnly(!filter.markedOnly())));
		x = toggle(x, "villagertradeinfo.filter.max_level", filter.maxLevelOnly(), () -> setFilter(filter.withMaxLevelOnly(!filter.maxLevelOnly())));
		x = toggle(x, "villagertradeinfo.filter.in_stock", filter.inStockOnly(), () -> setFilter(filter.withInStockOnly(!filter.inStockOnly())));
		x += font.width(Component.translatable("villagertradeinfo.filter.max_price")) + 6;
		maxPriceBox = digits(x, ROW_FILTERS + 2, 30, 2, filter.maxPrice() > 0 ? String.valueOf(filter.maxPrice()) : "");
		maxPriceBox.setResponder(text -> {
			filter = filter.withMaxPrice(parse(text));
			refresh();
		});
		addRenderableWidget(maxPriceBox);

		list = new TradeRowList(this, minecraft, width, height - LIST_TOP - 8, LIST_TOP);
		addRenderableWidget(list);
		setInitialFocus(searchBox);
		if (!scanned && !scanning) {
			scan();
		} else {
			refresh();
		}
	}

	private EditBox digits(int x, int y, int w, int maxLength, String value) {
		EditBox box = new EditBox(font, x, y, w, 16, Component.empty());
		box.setMaxLength(maxLength);
		box.setValue(value);
		return box;
	}

	private int toggle(int x, String key, boolean on, Runnable action) {
		MutableComponent label = Component.translatable(key);
		int w = font.width(label) + 12;
		addRenderableWidget(Button.builder(on ? label.withColor(ON) : label, b -> action.run()).bounds(x, ROW_FILTERS, w, 20).build());
		return x + w + 4;
	}

	private Component tabLabel(String which) {
		MutableComponent label = Component.translatable("villagertradeinfo.tab." + which);
		return which.equals(tab) ? label.withColor(ON) : label;
	}

	private Component professionLabel() {
		Component name = Component.translatable("villagertradeinfo.filter.all_professions");
		if (filter.professionId() != null) {
			name = Component.literal(professions().getOrDefault(filter.professionId(), filter.professionId()));
		}
		return Component.translatable("villagertradeinfo.filter.profession", name);
	}

	private static int parse(String text) {
		try {
			return text.isBlank() ? 0 : Integer.parseInt(text.trim());
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	private String worldKey() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.getSingleplayerServer() == null) {
			return "";
		}
		return mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName().toString();
	}

	// ------------------------------------------------------------------ data

	private void scan() {
		if (!source.available()) {
			snapshot = TradeSnapshot.empty();
			scanned = true;
			refresh();
			return;
		}
		scanning = true;
		refresh();
		source.scan(VillagerTradeInfoClient.config().radius).whenComplete((result, error) -> Minecraft.getInstance().execute(() -> {
			if (error != null) {
				VillagerTradeInfoClient.LOG.warn("Scan failed", error);
			}
			snapshot = result == null ? TradeSnapshot.empty() : result;
			scanning = false;
			scanned = true;
			refresh();
		}));
	}

	private void applyRadius(int value) {
		VillagerTradeInfoClient.config().radius = value;
		VillagerTradeInfoClient.saveConfig();
		scan();
	}

	/** Recomputes the lines from snapshot, tab and filter. */
	private void refresh() {
		refresh(false);
	}

	private void refresh(boolean keepScroll) {
		List<TradeRow> shown = new ArrayList<>();
		List<Boolean> children = new ArrayList<>();
		if (scanning || snapshot.villagers().isEmpty()) {
			rows = List.of();
		} else if (onBooksTab()) {
			rows = BookCatalog.rows(snapshot, filter, marks);
			for (TradeRow row : rows) {
				shown.add(row);
				children.add(false);
				if (row.sellers() > 1 && EXPANDED.contains(row.key())) {
					for (TradeRow seller : BookCatalog.sellers(snapshot, row.key().substring("enchantment:".length()), filter, marks)) {
						shown.add(seller);
						children.add(true);
					}
				}
			}
		} else {
			rows = TradeList.rows(snapshot, filter, marks);
			shown.addAll(rows);
			rows.forEach(r -> children.add(false));
		}
		if (list != null) {
			list.setRows(shown, children, keepScroll);
		}
	}

	private Map<String, String> professions() {
		Map<String, String> byId = new TreeMap<>();
		for (VillagerInfo v : snapshot.villagers()) {
			byId.put(v.professionId(), v.professionName());
		}
		return byId;
	}

	private void nextProfession() {
		List<String> ids = new ArrayList<>(professions().keySet());
		int next = filter.professionId() == null ? 0 : ids.indexOf(filter.professionId()) + 1;
		setFilter(filter.withProfession(next < ids.size() ? ids.get(next) : null));
	}

	// ------------------------------------------------------------------ what buttons and tests call

	public String tab() {
		return tab;
	}

	public boolean onBooksTab() {
		return !VtiConfig.TAB_ALL.equals(tab);
	}

	public void setTab(String which) {
		tab = VtiConfig.TAB_ALL.equals(which) ? VtiConfig.TAB_ALL : VtiConfig.TAB_BOOKS;
		rebuildWidgets();
	}

	public void setFilter(TradeFilter value) {
		filter = value;
		rebuildWidgets();
	}

	public void setSearch(String text) {
		searchBox.setValue(text);
	}

	public void setRadius(int value) {
		radiusBox.setValue(String.valueOf(value));
	}

	public void toggleMark(String key) {
		marks.toggle(key);
		MarksIO.save(VillagerTradeInfoClient.marksFile(), worldKey, marks);
		refresh(true);
	}

	boolean isExpanded(String key) {
		return EXPANDED.contains(key);
	}

	public void toggleExpanded(String key) {
		if (!EXPANDED.remove(key)) {
			EXPANDED.add(key);
		}
		refresh(true);
	}

	/** Where the list is scrolled to, in pixels. */
	public double listScroll() {
		return list.scrollAmount();
	}

	public void setListScroll(double value) {
		list.setScrollAmount(Math.min(value, list.maxScrollAmount()));
	}

	/** Picks a line: lead the player to its villager and get out of the way. */
	public void choose(TradeRow row) {
		if (row.villager() == null) {
			return;
		}
		VillagerInfo v = row.villager();
		Guide.setTarget(v.id(), v.entityId(), rowName(row).getString(), v.x(), v.y(), v.z());
		onClose();
	}

	/** The lines in the list, without the unfolded extra sellers. */
	public List<TradeRow> visibleRows() {
		return rows;
	}

	public TradeSnapshot snapshot() {
		return snapshot;
	}

	public boolean scanning() {
		return scanning || !scanned;
	}

	/** The message shown instead of lines, or null when there are lines. */
	public String statusKey() {
		if (!source.available()) {
			return "villagertradeinfo.status.singleplayer_only";
		}
		if (scanning()) {
			return "villagertradeinfo.status.scanning";
		}
		if (snapshot.villagers().isEmpty()) {
			return "villagertradeinfo.status.no_villagers";
		}
		return rows.isEmpty() ? "villagertradeinfo.status.no_matches" : null;
	}

	/** "Efficiency V", "Mending" or the item's name. */
	static Component rowName(TradeRow row) {
		if (row.kind() == TradeRow.Kind.BOOK && row.level() > 0 && row.maxLevel() > 1) {
			return Component.literal(row.name() + " ").append(Component.translatable("enchantment.level." + row.level()));
		}
		return Component.literal(row.name());
	}

	// ------------------------------------------------------------------ drawing

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		super.extractRenderState(g, mouseX, mouseY, delta);
		int left = Math.max(12, (width - 560) / 2);
		int right = width - left;
		g.centeredText(font, title, width / 2, 6, WHITE);
		g.text(font, Component.translatable("villagertradeinfo.screen.radius"), left, 24, WHITE);
		if (scanned && !scanning) {
			g.text(font, Component.translatable("villagertradeinfo.screen.count", snapshot.villagers().size()), radiusBox.getX() + radiusBox.getWidth() + 8, 24, GREY);
		}
		Component maxPrice = Component.translatable("villagertradeinfo.filter.max_price");
		g.text(font, maxPrice, maxPriceBox.getX() - font.width(maxPrice) - 4, ROW_FILTERS + 6, WHITE);
		String status = statusKey();
		if (status != null) {
			g.centeredText(font, Component.translatable(status), width / 2, LIST_TOP + 30, GREY);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
