package com.easysort.platform.neoforge.client.screen;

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
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** The talent tree on the left, the chosen skill on the right, or the puzzle. */
public final class DeskScreen extends AbstractContainerScreen<DeskMenu> {

	private static final int WIDTH = 320;
	private static final int HEIGHT = 196;
	private static final int NODE = 24;
	private static final int PANEL_LEFT = 186;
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

	// Column and row of every scroll number, in the order of the two enums.
	private static final int[][] PLACES = {
			{0, 0}, {1, 0}, {3, 0}, {0, 1}, {1, 1}, {3, 1}, {0, 2}, {2, 1}, {4, 3}, {0, 3},
			{4, 0}, {4, 1}, {4, 2}, {1, 3}, {2, 3}};

	private int selected;

	public DeskScreen(DeskMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	private boolean playing() {
		return menu.puzzleType() != null;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
		super.extractBackground(graphics, mouseX, mouseY, partial);
		graphics.fill(leftPos, topPos, leftPos + WIDTH, topPos + HEIGHT, 0xFFC6C6C6);
		graphics.outline(leftPos, topPos, WIDTH, HEIGHT, 0xFF000000);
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
		text(graphics, title, 8, 7);
		String[] columns = {"packing", "keeping", "hauling", "more"};
		// The middle of each heading; Keeping spans two columns.
		int[] middles = {22, 73, 124, 158};
		for (int i = 0; i < columns.length; i++) {
			Component name = Component.translatable("easy-sort.desk." + columns[i]);
			graphics.text(font, name, leftPos + middles[i] - font.width(name) / 2, topPos + 22, INK, false);
		}
		for (int scroll = 0; scroll < DeskMenu.SCROLLS; scroll++) {
			int x = nodeX(scroll);
			int y = nodeY(scroll);
			// The line down from the talent this one needs.
			if (scroll < DeskMenu.TALENTS && Talent.values()[scroll].parent() != null) {
				int parent = nodeX(Talent.values()[scroll].parent().ordinal());
				graphics.fill(Math.min(parent, x) + NODE / 2 - 1, y - 7, Math.max(parent, x) + NODE / 2 + 1, y - 5, 0xFF444444);
				graphics.fill(x + NODE / 2 - 1, y - 6, x + NODE / 2 + 1, y, 0xFF444444);
				graphics.fill(parent + NODE / 2 - 1, y - 12, parent + NODE / 2 + 1, y - 6, 0xFF444444);
			}
			graphics.fill(x, y, x + NODE, y + NODE, scroll == selected ? 0xFFFFFFFF : 0xFF222222);
			graphics.fill(x + 2, y + 2, x + NODE - 2, y + NODE - 2, color(scroll));
			graphics.item(new ItemStack(DeskMenu.scrollItem(scroll)), x + 4, y + 4);
			if (inside(mouseX, mouseY, x, y, NODE, NODE)) {
				graphics.setTooltipForNextFrame(name(scroll), mouseX, mouseY);
			}
		}

		int left = leftPos + PANEL_LEFT;
		graphics.fill(left - 4, topPos + 6, leftPos + WIDTH - 6, topPos + HEIGHT - 6, 0xFFB0B0B0);
		int y = topPos + 12;
		y = wrapped(graphics, name(selected), left, y);
		y = wrapped(graphics, Component.translatable("easy-sort.desk." + scrollId(selected)), left, y + 2);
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
			y = wrapped(graphics, Component.translatable("item.easysort." + core.itemName()), left, y + 2);
			y = line(graphics, Component.translatable("easy-sort.desk.xp", core.xpLevels()), left, y,
					free || minecraft.player.experienceLevel >= core.xpLevels());
			for (ScrollCost.Material material : core.materials()) {
				ItemStack stack = new ItemStack(DeskMenu.item(material.itemId()));
				boolean has = free || minecraft.player.getInventory().countItem(stack.getItem()) >= material.count();
				y = line(graphics, Component.literal(material.count() + " ").append(stack.getHoverName()), left, y, has);
			}
		}
		if (selected < DeskMenu.TALENTS && menu.learned(Talent.values()[selected]) && !menu.active(Talent.values()[selected])
				&& usedSlots() >= slots()) {
			wrapped(graphics, Component.translatable("easy-sort.desk.full"), left, y + 2);
		}
		if (menu.state() == DeskMenu.State.CANNOT_PAY && menu.target() == selected) {
			wrapped(graphics, Component.translatable("easy-sort.desk.cannot_pay"), left, y + 2);
		}

		Component action = action(selected);
		if (action != null) {
			button(graphics, action, left, topPos + BUTTON_TOP, 122, mouseX, mouseY);
		}

		text(graphics, Component.translatable("easy-sort.desk.slots", usedSlots(), slots()), 8, 168);
		text(graphics, Component.translatable("easy-sort.desk.your_xp", minecraft.player.experienceLevel), 8, 180);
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
			for (int scroll = 0; scroll < DeskMenu.SCROLLS; scroll++) {
				if (inside(x, y, nodeX(scroll), nodeY(scroll), NODE, NODE)) {
					selected = scroll;
					return true;
				}
			}
			if (action(selected) != null && inside(x, y, leftPos + PANEL_LEFT, topPos + BUTTON_TOP, 122, 20)) {
				if (core(selected) != null) {
					return press(DeskMenu.CRAFT + selected);
				}
				boolean toggle = selected < DeskMenu.TALENTS && menu.learned(Talent.values()[selected]);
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

	private boolean press(int button) {
		minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
		minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
		return true;
	}

	private boolean canMake(int scroll) {
		if (scroll < DeskMenu.TALENTS) {
			Talent talent = Talent.values()[scroll];
			return !menu.learned(talent) && (talent.parent() == null || menu.learned(talent.parent()));
		}
		Upgrade upgrade = Upgrade.values()[scroll - DeskMenu.TALENTS];
		return menu.level(upgrade) < upgrade.steps() && (upgrade.needs() == null || menu.learned(upgrade.needs()));
	}

	private ScrollCost cost(int scroll) {
		if (scroll < DeskMenu.TALENTS) {
			return ScrollCost.of(Talent.values()[scroll]);
		}
		Upgrade upgrade = Upgrade.values()[scroll - DeskMenu.TALENTS];
		return ScrollCost.of(upgrade, menu.level(upgrade));
	}

	/** The machine part the chosen talent makes, once it is learned. */
	private CoreCost core(int scroll) {
		return scroll < DeskMenu.TALENTS && menu.learned(Talent.values()[scroll]) ? CoreCost.of(Talent.values()[scroll]) : null;
	}

	private Component action(int scroll) {
		if (core(scroll) != null) {
			return Component.translatable("easy-sort.desk.make");
		}
		if (scroll < DeskMenu.TALENTS && menu.learned(Talent.values()[scroll])) {
			return Component.translatable(menu.active(Talent.values()[scroll]) ? "easy-sort.desk.stop" : "easy-sort.desk.use");
		}
		return canMake(scroll) ? Component.translatable("easy-sort.desk.solve") : null;
	}

	private int color(int scroll) {
		if (scroll < DeskMenu.TALENTS && menu.learned(Talent.values()[scroll])) {
			return menu.active(Talent.values()[scroll]) ? ACTIVE : WAITING;
		}
		if (scroll >= DeskMenu.TALENTS) {
			Upgrade upgrade = Upgrade.values()[scroll - DeskMenu.TALENTS];
			if (menu.level(upgrade) >= upgrade.steps()) {
				return ACTIVE;
			}
		}
		return canMake(scroll) ? OPEN : LOCKED;
	}

	private Component status(int scroll) {
		if (scroll >= DeskMenu.TALENTS) {
			Upgrade upgrade = Upgrade.values()[scroll - DeskMenu.TALENTS];
			if (upgrade.needs() != null && !menu.learned(upgrade.needs())) {
				return Component.translatable("easy-sort.scroll.needs", Component.translatable(upgrade.needs().translationKey()));
			}
			return Component.translatable("easy-sort.desk.step", menu.level(upgrade), upgrade.steps());
		}
		Talent talent = Talent.values()[scroll];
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

	private static String scrollId(int scroll) {
		return "about." + (scroll < DeskMenu.TALENTS ? Talent.values()[scroll].id()
				: Upgrade.values()[scroll - DeskMenu.TALENTS].id());
	}

	private static Component name(int scroll) {
		return new ItemStack(DeskMenu.scrollItem(scroll)).getHoverName();
	}

	private int nodeX(int scroll) {
		return leftPos + 10 + PLACES[scroll][0] * 34;
	}

	private int nodeY(int scroll) {
		return topPos + 34 + PLACES[scroll][1] * 36;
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
		return leftPos + (playing() ? WIDTH - 22 : 160);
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
