package com.easysort.platform.neoforge.client.screen;

import com.easysort.core.desk.ScrollCost;
import com.easysort.core.handbook.HandbookSearch;
import com.easysort.core.talent.Talent;
import com.easysort.core.talent.Upgrade;
import com.easysort.platform.common.ClientTalents;
import com.easysort.platform.common.desk.DeskMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** The Sorter's Handbook: a page list with a search box, and the chosen page. */
public final class HandbookScreen extends Screen {

	/** Page ids, in the order they are listed. */
	public static final String BASICS = "basics";
	public static final String DESK = "desk";
	private static final List<String> PAGES = List.of(BASICS, "keys", "talents", "slots", DESK,
			"memory_pairs", "chest_packing", "stack_merge");

	private static final int WIDTH = 320;
	private static final int HEIGHT = 196;
	private static final int TEXT_LEFT = 104;
	private static final int TEXT_TOP = 24;
	private static final int TEXT_WIDTH = 208;
	private static final int TEXT_HEIGHT = 140;
	private static final int LINE = 10;
	private static final int INK = 0xFF222222;

	private final Screen parent;
	private final List<Button> pageButtons = new ArrayList<>();
	private String page;
	private String query = "";
	private List<FormattedCharSequence> lines = List.of();
	private int scroll;

	public HandbookScreen(Screen parent, String page) {
		super(Component.translatable("item.easysort.handbook"));
		this.parent = parent;
		this.page = page;
	}

	private int left() {
		return (this.width - WIDTH) / 2;
	}

	private int top() {
		return (this.height - HEIGHT) / 2;
	}

	@Override
	protected void init() {
		EditBox search = new EditBox(this.font, left() + 8, top() + 24, 88, 16, Component.translatable("easy-sort.book.search"));
		search.setHint(Component.translatable("easy-sort.book.search"));
		search.setValue(query);
		search.setResponder(value -> {
			query = value;
			scroll = 0;
			listPages();
		});
		this.addRenderableWidget(search);
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose())
				.bounds(left() + 8, top() + HEIGHT - 26, 88, 20)
				.build());
		pageButtons.clear();
		listPages();
		this.setInitialFocus(search);
	}

	/** One button for each page the search finds; moves to the first if the open one is not among them. */
	private void listPages() {
		pageButtons.forEach(this::removeWidget);
		pageButtons.clear();
		List<String> found = PAGES.stream()
				.filter(id -> HandbookSearch.matches(query, title(id).getString() + " " + body(id, "").getString()))
				.toList();
		if (!found.isEmpty() && !found.contains(page)) {
			page = found.get(0);
			scroll = 0;
		}
		for (int i = 0; i < found.size(); i++) {
			String id = found.get(i);
			Button button = Button.builder(title(id), pressed -> {
						page = id;
						scroll = 0;
						listPages();
					})
					.bounds(left() + 8, top() + 43 + i * 15, 88, 14)
					.build();
			button.active = !id.equals(page);
			pageButtons.add(this.addRenderableWidget(button));
		}
		lines = found.isEmpty()
				? this.font.split(Component.translatable("easy-sort.book.nothing"), TEXT_WIDTH)
				: this.font.split(body(page, query), TEXT_WIDTH);
		scroll = Math.min(scroll, maxScroll());
	}

	private static Component title(String id) {
		return Component.translatable("easy-sort.book." + id + ".title");
	}

	/** The page's text, and the entries that follow it on the pages that list things. */
	private static Component body(String id, String query) {
		List<Component> entries = entries(id);
		// While searching, only the entries that match, so the wanted one is on top.
		List<Component> wanted = query.isBlank() ? entries
				: entries.stream().filter(entry -> HandbookSearch.matches(query, entry.getString())).toList();
		MutableComponent text = Component.empty();
		if (wanted.isEmpty() || wanted.size() == entries.size()) {
			text.append(Component.translatable("easy-sort.book." + id + ".text"));
			wanted = entries;
		}
		for (Component entry : wanted) {
			if (!text.getString().isEmpty()) {
				text.append("\n\n");
			}
			text.append(entry);
		}
		return text;
	}

	// Built from the same numbers the desk uses, so the book cannot disagree with it.
	private static List<Component> entries(String id) {
		List<Component> entries = new ArrayList<>();
		if (id.equals("talents")) {
			for (Talent talent : Talent.values()) {
				MutableComponent text = Component.translatable(talent.translationKey());
				if (ClientTalents.has(talent)) {
					text.append(" ").append(Component.translatable("easy-sort.book.yours"));
				}
				text.append("\n").append(Component.translatable("easy-sort.desk.about." + talent.id()));
				if (talent.parent() != null) {
					text.append("\n").append(Component.translatable("easy-sort.book.needs",
							Component.translatable(talent.parent().translationKey())));
				}
				appendCost(text, ScrollCost.of(talent));
				entries.add(text);
			}
		} else if (id.equals("slots")) {
			for (Upgrade upgrade : Upgrade.values()) {
				MutableComponent text = Component.empty()
						.append(new ItemStack(DeskMenu.scrollItem(Talent.values().length + upgrade.ordinal())).getHoverName());
				text.append("\n").append(Component.translatable("easy-sort.desk.about." + upgrade.id()));
				for (int level = 0; level < upgrade.steps(); level++) {
					text.append("\n").append(Component.translatable("easy-sort.desk.step", level + 1, upgrade.steps()));
					appendCost(text, ScrollCost.of(upgrade, level));
				}
				entries.add(text);
			}
		}
		return entries;
	}

	private static void appendCost(MutableComponent text, ScrollCost cost) {
		text.append("\n").append(Component.translatable("easy-sort.desk.xp", cost.xpLevels()));
		for (ScrollCost.Material material : cost.materials()) {
			text.append(", " + material.count() + " ").append(new ItemStack(DeskMenu.item(material.itemId())).getHoverName());
		}
	}

	private int maxScroll() {
		return Math.max(0, lines.size() * LINE - TEXT_HEIGHT);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		scroll = Math.clamp(scroll - (int) Math.round(scrollY * LINE * 3), 0, maxScroll());
		return true;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
		super.extractBackground(graphics, mouseX, mouseY, partial);
		graphics.fill(left(), top(), left() + WIDTH, top() + HEIGHT, 0xFFC6C6C6);
		graphics.outline(left(), top(), WIDTH, HEIGHT, 0xFF000000);
		graphics.fill(left() + TEXT_LEFT - 4, top() + TEXT_TOP - 4, left() + WIDTH - 4, top() + TEXT_TOP + TEXT_HEIGHT + 4, 0xFFF1E2B8);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
		super.extractRenderState(graphics, mouseX, mouseY, partial);
		graphics.text(this.font, this.title, left() + 8, top() + 8, INK, false);
		int x = left() + TEXT_LEFT;
		int y = top() + TEXT_TOP;
		graphics.enableScissor(x, y, x + TEXT_WIDTH, y + TEXT_HEIGHT);
		for (int i = 0; i < lines.size(); i++) {
			graphics.text(this.font, lines.get(i), x, y + i * LINE - scroll, INK, false);
		}
		graphics.disableScissor();
		if (maxScroll() > 0) {
			graphics.text(this.font, Component.translatable("easy-sort.book.more"), x, top() + HEIGHT - 20, INK, false);
		}
	}

	@Override
	public void onClose() {
		this.minecraft.setScreenAndShow(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
