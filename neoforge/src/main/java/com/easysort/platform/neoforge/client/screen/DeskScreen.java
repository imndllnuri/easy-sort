package com.easysort.platform.neoforge.client.screen;

import com.easysort.core.talent.DeskLayout;
import com.easysort.core.talent.PlayerTalents;
import com.easysort.core.desk.ChestPacking;
import com.easysort.core.desk.CoreCost;
import com.easysort.core.desk.MemoryPairs;
import com.easysort.core.desk.Puzzle;
import com.easysort.core.desk.PuzzleType;
import com.easysort.core.desk.ScrollCost;
import com.easysort.core.desk.StackMerge;
import com.easysort.core.talent.Talent;
import com.easysort.core.talent.Upgrade;
import com.easysort.platform.common.desk.DeskMenu;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** The talent tree on the left, the chosen skill on the right, or the puzzle. */
public final class DeskScreen extends AbstractContainerScreen<DeskMenu> {

	private static final int WIDTH = 320;
	private static final int HEIGHT = 196;
	// The tree view is bigger than the puzzles; it shrinks to fit a small screen.
	private static final int TREE_W = 440;
	private static final int TREE_H = 262;
	private static final int NODE = 28;
	private static final int CELL_W = 44;
	private static final int CELL_H = 40;
	private static final int PANEL_W = 130;
	private static final int BODY_TOP = 60;
	private static final String[] FILTERS = {"all", "can_learn", "learned", "locked"};
	private static final int BUTTON_TOP = 168;
	private static final int CARD = 30;
	// Chest Packing: a board cell, and a square of a waiting piece.
	private static final int CELL = 24;
	private static final int MINI = 7;
	private static final int[] PIECE_COLORS = {
			0xFFB5523B, 0xFF4F8A3D, 0xFF3E6FA8, 0xFFE0A81C, 0xFF8E5BA8, 0xFF3D9A94, 0xFFC97B2D, 0xFF7A8B2E};

	private static final int INK = 0xFF222222;
	private static final int ACTIVE = 0xFF4F8A3D;
	private static final int WAITING = 0xFF3E6FA8;
	private static final int OPEN = 0xFFE0A81C;
	private static final int LOCKED = 0xFF6F6F6F;

	// The first talent that was added, as it always was. Scroll numbers are in id order, not this one.
	private int selected = Talent.all().getFirst().wireIndex();
	private DeskLayout.Tab tab = DeskLayout.Tab.INVENTORY;
	private int filter;
	private String query = "";
	private EditBox search;
	/** A short warning in red, for example "all slots are used". It fades after a few seconds. */
	private Component notice;
	private long noticeUntil;
	// The size of the window drawn now: the tree view and the puzzles differ.
	private int winW = WIDTH;
	private int winH = HEIGHT;

	public DeskScreen(DeskMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	private boolean playing() {
		return menu.puzzleType() != null;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
		super.extractBackground(graphics, mouseX, mouseY, partial);
		fit();
		graphics.fill(leftPos, topPos, leftPos + winW, topPos + winH, 0xFFC6C6C6);
		graphics.outline(leftPos, topPos, winW, winH, 0xFF000000);
		if (playing()) {
			extractPuzzle(graphics, mouseX, mouseY);
		} else {
			extractTree(graphics, mouseX, mouseY);
		}
		// Opens the handbook at the page about what is on screen.
		button(graphics, Component.literal("?"), helpX(), topPos + 4, 16, mouseX, mouseY);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		// Drawn with the rest: this screen has no inventory to label.
	}

	private void extractTree(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		text(graphics, title, 8, 8);
		extractHeader(graphics, mouseX, mouseY);
		extractTabs(graphics, mouseX, mouseY);
		extractFilters(graphics, mouseX, mouseY);

		int bodyTop = topPos + BODY_TOP;
		graphics.fill(treeLeft(), bodyTop, treeLeft() + treeWidth(), bodyTop + bodyHeight(), 0xFF8B8B8B);
		graphics.outline(treeLeft(), bodyTop, treeWidth(), bodyHeight(), 0xFF555555);
		extractHeadings(graphics);
		extractEdges(graphics);
		int hovered = -1;
		for (int scroll = 0; scroll < DeskMenu.SCROLLS; scroll++) {
			if (!onTab(scroll, tab)) {
				continue;
			}
			int x = nodeX(scroll);
			int y = nodeY(scroll);
			int color = color(scroll);
			graphics.fill(x, y, x + NODE, y + NODE, scroll == selected ? 0xFFFFFFFF : 0xFF222222);
			graphics.fill(x + 2, y + 2, x + NODE - 2, y + NODE - 2, color);
			graphics.item(new ItemStack(DeskMenu.scrollItem(scroll)), x + (NODE - 16) / 2, y + (NODE - 16) / 2);
			badge(graphics, x + NODE - 6, y - 3, color);
			if (scroll >= DeskMenu.TALENTS) {
				Upgrade upgrade = Upgrade.byWire(scroll - DeskMenu.TALENTS);
				String steps = menu.level(upgrade) + "/" + upgrade.steps();
				graphics.text(font, steps, x + NODE / 2 - font.width(steps) / 2, y + NODE + 2, 0xFF222222, false);
			}
			if (!matches(scroll)) {
				graphics.fill(x, y, x + NODE, y + NODE, 0xAA8B8B8B);
			}
			if (inside(mouseX, mouseY, x, y, NODE, NODE)) {
				hovered = scroll;
			}
		}
		if (hovered >= 0) {
			graphics.setTooltipForNextFrame(font, List.of(name(hovered), status(hovered)), Optional.empty(), mouseX, mouseY);
		}
		extractPanel(graphics, mouseX, mouseY);

		int footer = winH - 12;
		text(graphics, Component.translatable("easy-sort.desk.slots", usedSlots(), slots()), 8, footer);
		Component xp = Component.translatable("easy-sort.desk.your_xp", minecraft.player.experienceLevel);
		text(graphics, xp, winW - 8 - font.width(xp), footer);
		if (notice != null && System.currentTimeMillis() < noticeUntil) {
			// A red bar over the bottom of the window, so it cannot be missed.
			int width = Math.min(winW - 16, font.width(notice) + 12);
			int x = winW / 2 - width / 2;
			graphics.fill(x, footer - 6, x + width, footer + 11, 0xFF7A1F1F);
			graphics.fill(x + 1, footer - 5, x + width - 1, footer + 10, 0xFFB03030);
			graphics.text(font, notice, leftPos + x + 6, topPos + footer, 0xFFFFFFFF, false);
		}
	}

	private void extractHeader(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		int slot = slotScroll();
		Upgrade upgrade = Upgrade.TALENT_SLOT;
		boolean maxed = menu.level(upgrade) >= upgrade.steps();
		Component label = maxed ? Component.translatable("easy-sort.desk.slot_max")
				: Component.translatable("easy-sort.desk.slot_buy", ScrollCost.of(upgrade, menu.level(upgrade)).xpLevels());
		int width = font.width(label) + 10;
		int x = slotButtonX(width);
		int y = topPos + 4;
		boolean over = inside(mouseX, mouseY, x, y, width, 16);
		graphics.fill(x, y, x + width, y + 16, 0xFF000000);
		graphics.fill(x + 1, y + 1, x + width - 1, y + 15, maxed ? 0xFF8B8B8B : over ? 0xFF8F9BD0 : 0xFF6F6F6F);
		graphics.centeredText(font, label, x + width / 2, y + 4, maxed ? 0xFFCCCCCC : 0xFFFFFFFF);
		if (over && !maxed) {
			List<Component> lines = new ArrayList<>();
			lines.add(name(slot));
			ScrollCost cost = cost(slot);
			lines.add(Component.translatable("easy-sort.desk.xp", cost.xpLevels()));
			for (ScrollCost.Material material : cost.materials()) {
				lines.add(Component.literal(material.count() + " ").append(new ItemStack(DeskMenu.item(material.itemId())).getHoverName()));
			}
			graphics.setTooltipForNextFrame(font, lines, Optional.empty(), mouseX, mouseY);
		}
	}

	private int slotScroll() {
		return DeskMenu.TALENTS + Upgrade.TALENT_SLOT.wireIndex();
	}

	private int slotButtonX(int width) {
		return leftPos + winW - 22 - 4 - width;
	}

	private Component slotLabel() {
		Upgrade upgrade = Upgrade.TALENT_SLOT;
		return menu.level(upgrade) >= upgrade.steps() ? Component.translatable("easy-sort.desk.slot_max")
				: Component.translatable("easy-sort.desk.slot_buy", ScrollCost.of(upgrade, menu.level(upgrade)).xpLevels());
	}

	private Component tabLabel(DeskLayout.Tab target) {
		int done = 0;
		int total = 0;
		for (int scroll = 0; scroll < DeskMenu.SCROLLS; scroll++) {
			if (onTab(scroll, target)) {
				total++;
				done += learned(scroll) ? 1 : 0;
			}
		}
		return Component.translatable(target.translationKey()).append(" " + done + "/" + total);
	}

	private int tabX(DeskLayout.Tab target) {
		int x = leftPos + 8;
		for (DeskLayout.Tab other : DeskLayout.tabs()) {
			if (other == target) {
				break;
			}
			x += font.width(tabLabel(other)) + 14;
		}
		return x;
	}

	private void extractTabs(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		int y = topPos + 22;
		for (DeskLayout.Tab other : DeskLayout.tabs()) {
			Component label = tabLabel(other);
			int x = tabX(other);
			int width = font.width(label) + 10;
			boolean on = other == tab;
			graphics.fill(x, y, x + width, y + 16, 0xFF000000);
			graphics.fill(x + 1, y + 1, x + width - 1, y + 16, on ? 0xFF8B8B8B : inside(mouseX, mouseY, x, y, width, 16) ? 0xFF8F9BD0 : 0xFF6F6F6F);
			graphics.text(font, label, x + 5, y + 4, on ? 0xFF222222 : 0xFFFFFFFF, false);
		}
	}

	private int filterX(int index) {
		int x = leftPos + winW - 8;
		for (int i = FILTERS.length - 1; i >= index; i--) {
			x -= font.width(filterLabel(i)) + 8 + (i == FILTERS.length - 1 ? 0 : 3);
		}
		return x;
	}

	private Component filterLabel(int index) {
		return Component.translatable("easy-sort.desk.filter." + FILTERS[index]);
	}

	private void extractFilters(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		int y = topPos + 41;
		for (int i = 0; i < FILTERS.length; i++) {
			Component label = filterLabel(i);
			int x = filterX(i);
			int width = font.width(label) + 8;
			graphics.fill(x, y, x + width, y + 14, 0xFF000000);
			graphics.fill(x + 1, y + 1, x + width - 1, y + 13, i == filter ? 0xFF3E6FA8 : inside(mouseX, mouseY, x, y, width, 14) ? 0xFF8F9BD0 : 0xFF6F6F6F);
			graphics.text(font, label, x + 4, y + 3, 0xFFFFFFFF, false);
		}
	}

	private void extractHeadings(GuiGraphicsExtractor graphics) {
		List<String> seen = new ArrayList<>();
		for (int scroll = 0; scroll < DeskMenu.SCROLLS; scroll++) {
			if (!onTab(scroll, tab) || seen.contains(place(scroll).branch())) {
				continue;
			}
			String branch = place(scroll).branch();
			seen.add(branch);
			int first = Integer.MAX_VALUE;
			int last = -1;
			for (int other = 0; other < DeskMenu.SCROLLS; other++) {
				if (onTab(other, tab) && place(other).branch().equals(branch)) {
					first = Math.min(first, place(other).column());
					last = Math.max(last, place(other).column());
				}
			}
			int left = gridLeft() + first * CELL_W + 2;
			int right = gridLeft() + (last + 1) * CELL_W - 2;
			Component name = Component.translatable(place(scroll).branchKey());
			int y = topPos + BODY_TOP + 4;
			graphics.fill(left, y + 10, right, y + 11, 0xFF222222);
			graphics.text(font, name, (left + right) / 2 - font.width(name) / 2, y, 0xFFFFFFFF, true);
		}
	}

	private void extractEdges(GuiGraphicsExtractor graphics) {
		for (int scroll = 0; scroll < DeskMenu.SCROLLS; scroll++) {
			int parent = parentScroll(scroll);
			if (parent < 0 || !onTab(scroll, tab) || !onTab(parent, tab)) {
				continue;
			}
			int color = learned(parent) && learned(scroll) ? 0xFF4F8A3D : 0xFF444444;
			int px = nodeX(parent) + NODE / 2;
			int cx = nodeX(scroll) + NODE / 2;
			if (place(parent).row() == place(scroll).row()) {
				int y = nodeY(scroll) + NODE / 2;
				graphics.fill(Math.min(px, cx) + NODE / 2, y - 1, Math.max(px, cx) - NODE / 2, y + 1, color);
				continue;
			}
			int top = nodeY(parent) + NODE + (parent >= DeskMenu.TALENTS ? 10 : 0);
			int mid = nodeY(scroll) - 6;
			graphics.fill(px - 1, top, px + 1, mid + 1, color);
			graphics.fill(Math.min(px, cx) - 1, mid - 1, Math.max(px, cx) + 1, mid + 1, color);
			graphics.fill(cx - 1, mid, cx + 1, nodeY(scroll), color);
		}
	}

	/** The scroll number of the talent this one needs first, or -1. */
	private static int parentScroll(int scroll) {
		if (scroll < DeskMenu.TALENTS) {
			Talent parent = Talent.byWire(scroll).parent();
			return parent == null ? -1 : parent.wireIndex();
		}
		Talent needs = Upgrade.byWire(scroll - DeskMenu.TALENTS).needs();
		return needs == null ? -1 : needs.wireIndex();
	}

	/** A small square in the corner of a node. The shape says the state too, not only the colour. */
	private void badge(GuiGraphicsExtractor graphics, int x, int y, int color) {
		graphics.fill(x, y, x + 9, y + 9, 0xFF000000);
		graphics.fill(x + 1, y + 1, x + 8, y + 8, color);
		int ink = color == OPEN ? 0xFF222222 : 0xFFFFFFFF;
		if (color == ACTIVE) {
			graphics.fill(x + 2, y + 4, x + 3, y + 5, ink);
			graphics.fill(x + 3, y + 5, x + 4, y + 6, ink);
			graphics.fill(x + 4, y + 4, x + 5, y + 5, ink);
			graphics.fill(x + 5, y + 3, x + 6, y + 4, ink);
			graphics.fill(x + 6, y + 2, x + 7, y + 3, ink);
		} else if (color == WAITING) {
			graphics.fill(x + 3, y + 2, x + 4, y + 7, ink);
			graphics.fill(x + 5, y + 2, x + 6, y + 7, ink);
		} else if (color == OPEN) {
			graphics.fill(x + 4, y + 2, x + 5, y + 7, ink);
			graphics.fill(x + 2, y + 4, x + 7, y + 5, ink);
		} else {
			graphics.fill(x + 2, y + 4, x + 7, y + 7, ink);
			graphics.fill(x + 3, y + 2, x + 6, y + 3, ink);
			graphics.fill(x + 3, y + 3, x + 4, y + 4, ink);
			graphics.fill(x + 5, y + 3, x + 6, y + 4, ink);
		}
	}

	private void extractPanel(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		int left = panelLeft() + 4;
		int top = topPos + BODY_TOP;
		graphics.fill(panelLeft(), top, leftPos + winW - 6, top + bodyHeight(), 0xFFB0B0B0);
		graphics.outline(panelLeft(), top, PANEL_W, bodyHeight(), 0xFF555555);
		int y = top + 6;
		y = wrapped(graphics, name(selected), left, y);
		y = wrapped(graphics, Component.translatable(aboutKey(selected)), left, y + 2);
		y = wrapped(graphics, status(selected), left, y + 4);
		if (canMake(selected)) {
			ScrollCost cost = cost(selected);
			boolean free = minecraft.player.hasInfiniteMaterials();
			y = line(graphics, Component.translatable("easy-sort.desk.xp", cost.xpLevels()), left, y + 2,
					free || minecraft.player.experienceLevel >= cost.xpLevels());
			for (ScrollCost.Material material : cost.materials()) {
				ItemStack stack = new ItemStack(DeskMenu.item(material.itemId()));
				boolean has = free || minecraft.player.getInventory().countItem(stack.getItem()) >= material.count();
				y = line(graphics, Component.literal(material.count() + " ").append(stack.getHoverName()), left, y, has);
			}
		}
		CoreCost core = core(selected);
		if (core != null) {
			boolean free = minecraft.player.hasInfiniteMaterials();
			y = wrapped(graphics, Component.translatable(core.langKey()), left, y + 2);
			y = line(graphics, Component.translatable("easy-sort.desk.xp", core.xpLevels()), left, y,
					free || minecraft.player.experienceLevel >= core.xpLevels());
			for (ScrollCost.Material material : core.materials()) {
				ItemStack stack = new ItemStack(DeskMenu.item(material.itemId()));
				boolean has = free || minecraft.player.getInventory().countItem(stack.getItem()) >= material.count();
				y = line(graphics, Component.literal(material.count() + " ").append(stack.getHoverName()), left, y, has);
			}
		}
		if (selected < DeskMenu.TALENTS && menu.learned(Talent.byWire(selected)) && !menu.active(Talent.byWire(selected))
				&& usedSlots() >= slots()) {
			wrapped(graphics, Component.translatable("easy-sort.desk.full"), left, y + 2);
		}
		if (menu.state() == DeskMenu.State.CANNOT_PAY && menu.target() == selected) {
			wrapped(graphics, Component.translatable("easy-sort.desk.cannot_pay"), left, y + 2);
		}
		Component action = action(selected);
		if (action != null) {
			button(graphics, action, left, actionY(), PANEL_W - 8, mouseX, mouseY);
		}
		if (extraCore()) {
			button(graphics, Component.translatable("easy-sort.desk.make"), left, actionY() - 22, PANEL_W - 8, mouseX, mouseY);
		}
	}

	/** An upgrade with a part (Cable Tier) has two buttons: learn the next step, and make the part. */
	private boolean extraCore() {
		return core(selected) != null && canMake(selected);
	}

	private int actionY() {
		return topPos + BODY_TOP + bodyHeight() - 24;
	}

	private int bodyHeight() {
		return winH - BODY_TOP - 18;
	}

	private int treeLeft() {
		return leftPos + 8;
	}

	private int treeWidth() {
		return winW - PANEL_W - 22;
	}

	private int panelLeft() {
		return leftPos + winW - PANEL_W - 6;
	}

	/** Left edge of column 0, with the grid centred in the tree area. */
	private int gridLeft() {
		return treeLeft() + (treeWidth() - DeskLayout.columns(tab) * CELL_W) / 2;
	}

	/** True when the talent is learned, or an upgrade has at least one step. */
	private boolean learned(int scroll) {
		return scroll < DeskMenu.TALENTS ? menu.learned(Talent.byWire(scroll))
				: menu.level(Upgrade.byWire(scroll - DeskMenu.TALENTS)) > 0;
	}

	/** False when the search words or the filter hide this node. */
	private boolean matches(int scroll) {
		int color = color(scroll);
		boolean shown = switch (filter) {
			case 1 -> color == OPEN;
			case 2 -> learned(scroll);
			case 3 -> color == LOCKED;
			default -> true;
		};
		return shown && (query.isEmpty() || name(scroll).getString().toLowerCase(Locale.ROOT).contains(query));
	}

	private static DeskLayout.Place place(int scroll) {
		return scroll < DeskMenu.TALENTS ? DeskLayout.of(Talent.byWire(scroll))
				: DeskLayout.of(Upgrade.byWire(scroll - DeskMenu.TALENTS));
	}

	private static boolean onTab(int scroll, DeskLayout.Tab target) {
		DeskLayout.Place place = place(scroll);
		return place != null && place.tab() == target;
	}

	private int firstOnTab(DeskLayout.Tab target) {
		// In the order they were added, not the order of scroll numbers (which is by id).
		for (Talent talent : Talent.all()) {
			if (onTab(talent.wireIndex(), target)) {
				return talent.wireIndex();
			}
		}
		for (Upgrade upgrade : Upgrade.all()) {
			if (onTab(DeskMenu.TALENTS + upgrade.wireIndex(), target)) {
				return DeskMenu.TALENTS + upgrade.wireIndex();
			}
		}
		return selected;
	}

	/** The tree gets a big window; the puzzles keep their own size, centred. */
	private void fit() {
		if (playing()) {
			winW = WIDTH;
			winH = HEIGHT;
		} else {
			winW = Math.min(TREE_W, width - 10);
			winH = Math.min(TREE_H, height - 10);
		}
		leftPos = (width - winW) / 2;
		topPos = (height - winH) / 2;
		if (search != null) {
			search.visible = !playing();
			search.setX(leftPos + 8);
			search.setY(topPos + 41);
		}
	}

	@Override
	protected void init() {
		super.init();
		search = new EditBox(font, leftPos + 8, topPos + 41, 100, 14, Component.translatable("easy-sort.desk.search"));
		search.setHint(Component.translatable("easy-sort.desk.search"));
		search.setMaxLength(20);
		search.setValue(query);
		search.setResponder(text -> query = text.trim().toLowerCase(Locale.ROOT));
		addRenderableWidget(search);
		fit();
	}

	private int usedSlots() {
		int used = 0;
		for (Talent talent : Talent.values()) {
			used += talent.needsSlot() && menu.active(talent) ? 1 : 0;
		}
		return used;
	}

	private int slots() {
		return PlayerTalents.FIRST_SLOTS + menu.level(Upgrade.TALENT_SLOT);
	}

	private void extractPuzzle(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		PuzzleType type = menu.puzzleType();
		text(graphics, Component.translatable("easy-sort.desk.puzzle",
				Component.translatable("easy-sort.book." + type.id() + ".title"), name(menu.target())), 8, 7);
		Component status = switch (menu.state()) {
			case WON -> Component.translatable("easy-sort.desk.won");
			case LOST -> Component.translatable("easy-sort.desk.lost");
			case CANNOT_PAY -> Component.translatable("easy-sort.desk.cannot_pay");
			default -> Component.translatable("easy-sort.desk.goal." + type.id(), menu.movesLeft(),
					1 << menu.view(StackMerge.SIDE * StackMerge.SIDE));
		};
		text(graphics, status, 8, 20);
		switch (type) {
			case MEMORY_PAIRS -> extractCards(graphics);
			case CHEST_PACKING -> extractPacking(graphics, mouseX, mouseY);
			case STACK_MERGE -> extractMerge(graphics, mouseX, mouseY);
		}
		button(graphics, Component.translatable("gui.back"), leftPos + 8, topPos + BUTTON_TOP, 80, mouseX, mouseY);
		if (menu.state() == DeskMenu.State.PLAYING && canChange()) {
			button(graphics, Component.translatable("easy-sort.desk.change"), leftPos + 100, topPos + BUTTON_TOP, 120,
					mouseX, mouseY);
		}
		if (canBuy()) {
			button(graphics, Component.translatable("easy-sort.desk.buy", type.moreTries(), PuzzleType.MORE_TRIES_XP),
					leftPos + 100, topPos + BUTTON_TOP, 120, mouseX, mouseY);
		}
		if (menu.state() == DeskMenu.State.LOST) {
			button(graphics, Component.translatable("easy-sort.desk.again"), leftPos + 232, topPos + BUTTON_TOP, 80, mouseX, mouseY);
		}
	}

	/** One level for another puzzle, while keeping enough for the scroll itself. */
	private boolean canChange() {
		return minecraft.player.hasInfiniteMaterials() || minecraft.player.experienceLevel > cost(menu.target()).xpLevels();
	}

	/** After a loss, with enough XP left for the scroll itself. */
	private boolean canBuy() {
		return menu.state() == DeskMenu.State.LOST && menu.canGoOn() && (minecraft.player.hasInfiniteMaterials()
				|| minecraft.player.experienceLevel >= cost(menu.target()).xpLevels() + PuzzleType.MORE_TRIES_XP);
	}

	private void extractCards(GuiGraphicsExtractor graphics) {
		for (int card = 0; card < cards(); card++) {
			int x = cardX(card);
			int y = cardY(card);
			int value = menu.view(card);
			int face = value % MemoryPairs.FOUND - 2;
			boolean found = value >= MemoryPairs.FOUND;
			tile(graphics, x, y, CARD, face < 0 ? 0xFF7A5530 : found ? ACTIVE : 0xFFE6D39C);
			if (face >= 0) {
				graphics.item(new ItemStack(DeskMenu.scrollItem(face)), x + 7, y + 7);
			}
		}
	}

	private int cards() {
		int count = 0;
		while (count < Puzzle.VIEW_SIZE && menu.view(count) != 0) {
			count++;
		}
		return count;
	}

	private void extractPacking(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		int width = menu.view(ChestPacking.VIEW_WIDTH);
		int height = menu.view(ChestPacking.VIEW_HEIGHT);
		int selected = menu.view(ChestPacking.VIEW_SELECTED) - 1;
		for (int cell = 0; cell < width * height; cell++) {
			int piece = menu.view(ChestPacking.VIEW_BOARD + cell) - 1;
			tile(graphics, cellX(cell), cellY(cell), CELL, piece < 0 ? 0xFF8B8B8B : PIECE_COLORS[piece]);
		}
		// Where the chosen piece would go.
		int hovered = hoveredCell(mouseX, mouseY);
		if (selected >= 0 && hovered >= 0 && menu.view(ChestPacking.VIEW_BOARD + hovered) == 0) {
			for (int cell : ChestPacking.cells(menu.view(ChestPacking.VIEW_SHAPES + selected), hovered, width, height)) {
				graphics.fill(cellX(cell) + 4, cellY(cell) + 4, cellX(cell) + CELL - 4, cellY(cell) + CELL - 4, 0xAAFFFFFF);
			}
		}
		for (int piece = 0; piece < menu.view(ChestPacking.VIEW_PIECES); piece++) {
			int x = trayX(piece);
			int y = trayY(piece);
			graphics.fill(x - 2, y - 2, x + 4 * MINI + 2, y + 4 * MINI + 2, piece == selected ? 0xFFFFFFFF : 0xFFB0B0B0);
			if (placed(piece)) {
				continue;
			}
			int shape = menu.view(ChestPacking.VIEW_SHAPES + piece);
			for (int bit = 0; bit < ChestPacking.BOX * ChestPacking.BOX; bit++) {
				if ((shape & 1 << bit) != 0) {
					tile(graphics, x + bit % 4 * MINI, y + bit / 4 * MINI, MINI, PIECE_COLORS[piece]);
				}
			}
		}
		if (menu.state() == DeskMenu.State.PLAYING) {
			button(graphics, Component.translatable("easy-sort.desk.rotate"), leftPos + 232, topPos + BUTTON_TOP, 80,
					mouseX, mouseY);
		}
	}

	private boolean placed(int piece) {
		for (int cell = 0; cell < ChestPacking.MAX_CELLS; cell++) {
			if (menu.view(ChestPacking.VIEW_BOARD + cell) == piece + 1) {
				return true;
			}
		}
		return false;
	}

	private void extractMerge(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		for (int cell = 0; cell < StackMerge.SIDE * StackMerge.SIDE; cell++) {
			int x = leftPos + 60 + cell % StackMerge.SIDE * (CARD + 4);
			int y = topPos + 32 + cell / StackMerge.SIDE * (CARD + 4);
			int power = menu.view(cell);
			tile(graphics, x, y, CARD, power == 0 ? 0xFF8B8B8B : PIECE_COLORS[(power - 1) % PIECE_COLORS.length]);
			if (power > 0) {
				graphics.centeredText(font, Integer.toString(1 << power), x + CARD / 2, y + 11, 0xFFFFFFFF);
			}
		}
		if (menu.state() == DeskMenu.State.PLAYING) {
			String[] arrows = {"^", "v", "<", ">"};
			for (int direction = 0; direction < arrows.length; direction++) {
				button(graphics, Component.literal(arrows[direction]), arrowX(direction), arrowY(direction), 20, mouseX, mouseY);
			}
		}
	}

	private int arrowX(int direction) {
		return leftPos + (direction == StackMerge.LEFT ? 224 : direction == StackMerge.RIGHT ? 272 : 248);
	}

	private int arrowY(int direction) {
		return topPos + (direction == StackMerge.UP ? 66 : direction == StackMerge.DOWN ? 114 : 90);
	}

	private static void tile(GuiGraphicsExtractor graphics, int x, int y, int size, int color) {
		graphics.fill(x, y, x + size, y + size, 0xFF222222);
		graphics.fill(x + 1, y + 1, x + size - 1, y + size - 1, color);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		fit();
		double x = event.x();
		double y = event.y();
		if (menu.puzzleType() == PuzzleType.CHEST_PACKING && event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
			return press(DeskMenu.ACT + ChestPacking.ROTATE);
		}
		if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
			return super.mouseClicked(event, doubleClick);
		}
		if (inside(x, y, helpX(), topPos + 4, 16, 16)) {
			String page = playing() ? menu.puzzleType().id() : HandbookScreen.DESK;
			minecraft.setScreenAndShow(new HandbookScreen(this, page));
			return true;
		}
		if (playing()) {
			if (inside(x, y, leftPos + 8, topPos + BUTTON_TOP, 80, 20)) {
				return press(DeskMenu.LEAVE);
			}
			if (menu.state() == DeskMenu.State.LOST && inside(x, y, leftPos + 232, topPos + BUTTON_TOP, 80, 20)) {
				return press(DeskMenu.SOLVE + menu.target());
			}
			if (canBuy() && inside(x, y, leftPos + 100, topPos + BUTTON_TOP, 120, 20)) {
				return press(DeskMenu.BUY);
			}
			if (menu.state() == DeskMenu.State.PLAYING) {
				// Not on a double click: this appears where "more tries" was just pressed.
				if (!doubleClick && canChange() && inside(x, y, leftPos + 100, topPos + BUTTON_TOP, 120, 20)) {
					return press(DeskMenu.CHANGE);
				}
				int action = actionAt(x, y);
				if (action >= 0) {
					return press(DeskMenu.ACT + action);
				}
			}
		} else {
			if (inside(x, y, search.getX(), search.getY(), search.getWidth(), search.getHeight())) {
				return super.mouseClicked(event, doubleClick);
			}
			// Let go of the focus on the screen, not only on the box: the screen would think the box still has it
			// and not give it back when it is clicked again.
			setFocused(null);
			int slotWidth = font.width(slotLabel()) + 10;
			if (menu.level(Upgrade.TALENT_SLOT) < Upgrade.TALENT_SLOT.steps()
					&& inside(x, y, slotButtonX(slotWidth), topPos + 4, slotWidth, 16)) {
				return press(DeskMenu.SOLVE + slotScroll());
			}
			for (DeskLayout.Tab other : DeskLayout.tabs()) {
				if (inside(x, y, tabX(other), topPos + 22, font.width(tabLabel(other)) + 10, 16)) {
					tab = other;
					selected = firstOnTab(other);
					return click();
				}
			}
			for (int i = 0; i < FILTERS.length; i++) {
				if (inside(x, y, filterX(i), topPos + 41, font.width(filterLabel(i)) + 8, 14)) {
					filter = i;
					return click();
				}
			}
			for (int scroll = 0; scroll < DeskMenu.SCROLLS; scroll++) {
				if (onTab(scroll, tab) && inside(x, y, nodeX(scroll), nodeY(scroll), NODE, NODE)) {
					selected = scroll;
					return click();
				}
			}
			if (extraCore() && inside(x, y, panelLeft() + 4, actionY() - 22, PANEL_W - 8, 20)) {
				return press(DeskMenu.CRAFT + selected);
			}
			if (action(selected) != null && inside(x, y, panelLeft() + 4, actionY(), PANEL_W - 8, 20)) {
				if (core(selected) != null && !canMake(selected)) {
					return press(DeskMenu.CRAFT + selected);
				}
				boolean toggle = selected < DeskMenu.TALENTS && menu.learned(Talent.byWire(selected));
				if (toggle && !menu.active(Talent.byWire(selected)) && usedSlots() >= slots()) {
					// The server would refuse. Say why, here, where the player looks.
					notice = Component.translatable("easy-sort.desk.full_click", slots());
					noticeUntil = System.currentTimeMillis() + 6000;
					minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.VILLAGER_NO, 1.0F));
					return true;
				}
				return press((toggle ? DeskMenu.TOGGLE : DeskMenu.SOLVE) + selected);
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	/** The puzzle action under the mouse, or -1. */
	private int actionAt(double x, double y) {
		switch (menu.puzzleType()) {
			case MEMORY_PAIRS -> {
				for (int card = 0; card < cards(); card++) {
					if (inside(x, y, cardX(card), cardY(card), CARD, CARD)) {
						return card;
					}
				}
			}
			case CHEST_PACKING -> {
				int cell = hoveredCell(x, y);
				if (cell >= 0) {
					return ChestPacking.CELL + cell;
				}
				for (int piece = 0; piece < menu.view(ChestPacking.VIEW_PIECES); piece++) {
					if (inside(x, y, trayX(piece), trayY(piece), 4 * MINI, 4 * MINI)) {
						return ChestPacking.SELECT + piece;
					}
				}
				if (inside(x, y, leftPos + 232, topPos + BUTTON_TOP, 80, 20)) {
					return ChestPacking.ROTATE;
				}
			}
			case STACK_MERGE -> {
				for (int direction = StackMerge.UP; direction <= StackMerge.RIGHT; direction++) {
					if (inside(x, y, arrowX(direction), arrowY(direction), 20, 20)) {
						return direction;
					}
				}
			}
		}
		return -1;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		PuzzleType type = menu.puzzleType();
		if (menu.state() == DeskMenu.State.PLAYING && type == PuzzleType.STACK_MERGE) {
			int[] keys = {InputConstants.KEY_UP, InputConstants.KEY_DOWN, InputConstants.KEY_LEFT, InputConstants.KEY_RIGHT};
			for (int direction = 0; direction < keys.length; direction++) {
				if (event.key() == keys[direction]) {
					return press(DeskMenu.ACT + direction);
				}
			}
		}
		if (menu.state() == DeskMenu.State.PLAYING && type == PuzzleType.CHEST_PACKING && event.key() == InputConstants.KEY_R) {
			return press(DeskMenu.ACT + ChestPacking.ROTATE);
		}
		return super.keyPressed(event);
	}

	private boolean click() {
		minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
		return true;
	}

	private boolean press(int button) {
		minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
		minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
		return true;
	}

	private boolean canMake(int scroll) {
		if (scroll < DeskMenu.TALENTS) {
			Talent talent = Talent.byWire(scroll);
			return !menu.learned(talent) && (talent.parent() == null || menu.learned(talent.parent()));
		}
		Upgrade upgrade = Upgrade.byWire(scroll - DeskMenu.TALENTS);
		return menu.level(upgrade) < upgrade.steps() && (upgrade.needs() == null || menu.learned(upgrade.needs()));
	}

	private ScrollCost cost(int scroll) {
		if (scroll < DeskMenu.TALENTS) {
			return ScrollCost.of(Talent.byWire(scroll));
		}
		Upgrade upgrade = Upgrade.byWire(scroll - DeskMenu.TALENTS);
		return ScrollCost.of(upgrade, menu.level(upgrade));
	}

	/** The machine part the chosen talent makes, once it is learned. */
	private CoreCost core(int scroll) {
		if (scroll < DeskMenu.TALENTS) {
			return menu.learned(Talent.byWire(scroll)) ? CoreCost.of(Talent.byWire(scroll)) : null;
		}
		Upgrade upgrade = Upgrade.byWire(scroll - DeskMenu.TALENTS);
		return CoreCost.of(upgrade, menu.level(upgrade));
	}

	private Component action(int scroll) {
		if (core(scroll) != null && !canMake(scroll)) {
			return Component.translatable("easy-sort.desk.make");
		}
		if (scroll < DeskMenu.TALENTS && menu.learned(Talent.byWire(scroll))) {
			// A talent with no slot is on as soon as it is learned: there is nothing to stop or use (the server would refuse).
			if (!Talent.byWire(scroll).needsSlot()) {
				return null;
			}
			return Component.translatable(menu.active(Talent.byWire(scroll)) ? "easy-sort.desk.stop" : "easy-sort.desk.use");
		}
		return canMake(scroll) ? Component.translatable("easy-sort.desk.solve") : null;
	}

	private int color(int scroll) {
		if (scroll < DeskMenu.TALENTS && menu.learned(Talent.byWire(scroll))) {
			return menu.active(Talent.byWire(scroll)) ? ACTIVE : WAITING;
		}
		if (scroll >= DeskMenu.TALENTS) {
			Upgrade upgrade = Upgrade.byWire(scroll - DeskMenu.TALENTS);
			if (menu.level(upgrade) >= upgrade.steps()) {
				return ACTIVE;
			}
		}
		return canMake(scroll) ? OPEN : LOCKED;
	}

	private Component status(int scroll) {
		if (scroll >= DeskMenu.TALENTS) {
			Upgrade upgrade = Upgrade.byWire(scroll - DeskMenu.TALENTS);
			if (upgrade.needs() != null && !menu.learned(upgrade.needs())) {
				return Component.translatable("easy-sort.scroll.needs", Component.translatable(upgrade.needs().translationKey()));
			}
			return Component.translatable("easy-sort.desk.step", menu.level(upgrade), upgrade.steps());
		}
		Talent talent = Talent.byWire(scroll);
		if (menu.active(talent) && talent.worksWith() != null && !menu.active(talent.worksWith())) {
			return Component.translatable("easy-sort.desk.needs_also", Component.translatable(talent.worksWith().translationKey()));
		}
		if (menu.learned(talent)) {
			if (!talent.needsSlot()) {
				return Component.translatable("easy-sort.desk.learned");
			}
			return Component.translatable(menu.active(talent) ? "easy-sort.desk.active" : "easy-sort.desk.waiting");
		}
		return canMake(scroll) ? Component.translatable("easy-sort.desk.open")
				: Component.translatable("easy-sort.scroll.needs", Component.translatable(talent.parent().translationKey()));
	}

	private static String aboutKey(int scroll) {
		return scroll < DeskMenu.TALENTS ? Talent.byWire(scroll).aboutKey()
				: Upgrade.byWire(scroll - DeskMenu.TALENTS).aboutKey();
	}

	private static Component name(int scroll) {
		return new ItemStack(DeskMenu.scrollItem(scroll)).getHoverName();
	}

	private int nodeX(int scroll) {
		return gridLeft() + place(scroll).column() * CELL_W + (CELL_W - NODE) / 2;
	}

	private int nodeY(int scroll) {
		return topPos + BODY_TOP + 20 + place(scroll).row() * CELL_H;
	}

	private int columns() {
		return cards() > 16 ? 5 : 4;
	}

	private int cellX(int cell) {
		return leftPos + 24 + cell % menu.view(ChestPacking.VIEW_WIDTH) * CELL;
	}

	private int cellY(int cell) {
		return topPos + 36 + cell / menu.view(ChestPacking.VIEW_WIDTH) * CELL;
	}

	private int hoveredCell(double x, double y) {
		int cells = menu.view(ChestPacking.VIEW_WIDTH) * menu.view(ChestPacking.VIEW_HEIGHT);
		for (int cell = 0; cell < cells; cell++) {
			if (inside(x, y, cellX(cell), cellY(cell), CELL, CELL)) {
				return cell;
			}
		}
		return -1;
	}

	private int trayX(int piece) {
		return leftPos + 190 + piece % 3 * (4 * MINI + 10);
	}

	private int trayY(int piece) {
		return topPos + 40 + piece / 3 * (4 * MINI + 10);
	}

	private int cardX(int card) {
		int width = columns() * (CARD + 4) - 4;
		return leftPos + (WIDTH - width) / 2 + card % columns() * (CARD + 4);
	}

	private int cardY(int card) {
		return topPos + 32 + card / columns() * (CARD + 4);
	}

	private int helpX() {
		return leftPos + winW - 22;
	}

	private void text(GuiGraphicsExtractor graphics, Component text, int x, int y) {
		graphics.text(font, text, leftPos + x, topPos + y, INK, false);
	}

	private int wrapped(GuiGraphicsExtractor graphics, Component text, int x, int y) {
		for (var part : font.split(text, 122)) {
			graphics.text(font, part, x, y, INK, false);
			y += 10;
		}
		return y;
	}

	private int line(GuiGraphicsExtractor graphics, Component text, int x, int y, boolean has) {
		graphics.text(font, text, x, y, has ? 0xFF1D5C12 : 0xFF9C2F2F, false);
		return y + 10;
	}

	private void button(GuiGraphicsExtractor graphics, Component label, int x, int y, int width, int mouseX, int mouseY) {
		// A button as narrow as the help button is square.
		int height = width < 20 ? width : 20;
		graphics.fill(x, y, x + width, y + height, 0xFF000000);
		graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, inside(mouseX, mouseY, x, y, width, height) ? 0xFF8F9BD0 : 0xFF6F6F6F);
		graphics.centeredText(font, label, x + width / 2, y + (height - 8) / 2, 0xFFFFFFFF);
	}

	private static boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
		return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
	}
}
