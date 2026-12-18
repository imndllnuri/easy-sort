package com.easysort.platform.neoforge.client.screen;

import com.easysort.core.talent.PlayerTalents;
import com.easysort.core.desk.ScrollCost;
import com.easysort.core.talent.Talent;
import com.easysort.core.talent.Upgrade;
import com.easysort.platform.common.desk.DeskMenu;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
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

	private static final int INK = 0xFF222222;
	private static final int ACTIVE = 0xFF4F8A3D;
	private static final int WAITING = 0xFF3E6FA8;
	private static final int OPEN = 0xFFE0A81C;
	private static final int LOCKED = 0xFF6F6F6F;

	// Column and row of every scroll number, in the order of the two enums.
	private static final int[][] PLACES = {
			{0, 0}, {1, 0}, {3, 0}, {0, 1}, {1, 1}, {3, 1}, {0, 2}, {2, 1},
			{4, 0}, {4, 1}, {4, 2}};

	private int selected;

	public DeskScreen(DeskMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	private boolean playing() {
		return menu.cards() > 0;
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
			used += menu.active(talent) ? 1 : 0;
		}
		return used;
	}

	private int slots() {
		return PlayerTalents.FIRST_SLOTS + menu.level(Upgrade.TALENT_SLOT);
	}

	private void extractPuzzle(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		text(graphics, Component.translatable("easy-sort.desk.puzzle", name(menu.target())), 8, 7);
		Component status = switch (menu.state()) {
			case WON -> Component.translatable("easy-sort.desk.won");
			case LOST -> Component.translatable("easy-sort.desk.lost");
			case CANNOT_PAY -> Component.translatable("easy-sort.desk.cannot_pay");
			default -> Component.translatable("easy-sort.desk.misses", menu.missesLeft());
		};
		text(graphics, status, 8, 20);
		for (int card = 0; card < menu.cards(); card++) {
			int x = cardX(card);
			int y = cardY(card);
			int face = menu.face(card);
			graphics.fill(x, y, x + CARD, y + CARD, 0xFF222222);
			int color = face < 0 ? 0xFF7A5530 : menu.found(card) ? ACTIVE : 0xFFE6D39C;
			graphics.fill(x + 2, y + 2, x + CARD - 2, y + CARD - 2, color);
			if (face >= 0) {
				graphics.item(new ItemStack(DeskMenu.scrollItem(face)), x + 7, y + 7);
			}
		}
		button(graphics, Component.translatable("gui.back"), leftPos + 8, topPos + BUTTON_TOP, 80, mouseX, mouseY);
		if (menu.state() == DeskMenu.State.LOST) {
			button(graphics, Component.translatable("easy-sort.desk.again"), leftPos + 232, topPos + BUTTON_TOP, 80, mouseX, mouseY);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
			return super.mouseClicked(event, doubleClick);
		}
		double x = event.x();
		double y = event.y();
		if (playing()) {
			for (int card = 0; card < menu.cards(); card++) {
				if (inside(x, y, cardX(card), cardY(card), CARD, CARD)) {
					return press(DeskMenu.TURN + card);
				}
			}
			if (inside(x, y, leftPos + 8, topPos + BUTTON_TOP, 80, 20)) {
				return press(DeskMenu.LEAVE);
			}
			if (menu.state() == DeskMenu.State.LOST && inside(x, y, leftPos + 232, topPos + BUTTON_TOP, 80, 20)) {
				return press(DeskMenu.SOLVE + menu.target());
			}
		} else {
			for (int scroll = 0; scroll < DeskMenu.SCROLLS; scroll++) {
				if (inside(x, y, nodeX(scroll), nodeY(scroll), NODE, NODE)) {
					selected = scroll;
					return true;
				}
			}
			if (action(selected) != null && inside(x, y, leftPos + PANEL_LEFT, topPos + BUTTON_TOP, 122, 20)) {
				boolean toggle = selected < DeskMenu.TALENTS && menu.learned(Talent.values()[selected]);
				return press((toggle ? DeskMenu.TOGGLE : DeskMenu.SOLVE) + selected);
			}
		}
		return super.mouseClicked(event, doubleClick);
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

	private Component action(int scroll) {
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
		return menu.cards() == DeskMenu.MAX_CARDS ? 5 : 4;
	}

	private int cardX(int card) {
		int width = columns() * (CARD + 4) - 4;
		return leftPos + (WIDTH - width) / 2 + card % columns() * (CARD + 4);
	}

	private int cardY(int card) {
		return topPos + 32 + card / columns() * (CARD + 4);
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
		graphics.fill(x, y, x + width, y + 20, 0xFF000000);
		graphics.fill(x + 1, y + 1, x + width - 1, y + 19, inside(mouseX, mouseY, x, y, width, 20) ? 0xFF8F9BD0 : 0xFF6F6F6F);
		graphics.centeredText(font, label, x + width / 2, y + 6, 0xFFFFFFFF);
	}

	private static boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
		return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
	}
}
