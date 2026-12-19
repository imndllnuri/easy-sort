package com.easysort.platform.neoforge.client.screen;

import com.easysort.core.machine.CableRules;
import com.easysort.core.talent.Talent;
import com.easysort.platform.common.ClientTalents;
import com.easysort.platform.common.machine.ItemCableMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * One cable end: Off, Pull or Push, priority and split. The Filter button opens the filter panel
 * in the same window, and closes it when pressed again. Options not learned are grey.
 */
public final class ItemCableScreen extends AbstractContainerScreen<ItemCableMenu> {

	private Button off;
	private Button pull;
	private Button push;
	private Button filter;
	private Button only;
	private Button exact;
	private Button clear;
	private Button up;
	private Button down;
	private Button split;

	public ItemCableScreen(ItemCableMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 176, 214);
		this.inventoryLabelY = 121;
	}

	private Button button(Component label, int id, int x, int y, int width, Talent needed, String hint) {
		Button button = addRenderableWidget(Button.builder(label, pressed -> {
			if (id >= 0) {
				minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
			}
		}).bounds(leftPos + x, topPos + y, width, 16).build());
		if (hint != null && (needed == null || ClientTalents.has(needed))) {
			button.setTooltip(Tooltip.create(Component.translatable(hint)));
		}
		if (needed != null && !ClientTalents.has(needed)) {
			button.active = false;
			button.setTooltip(Tooltip.create(Component.translatable("easy-sort.cable.locked", Component.translatable(needed.translationKey()))));
		}
		return button;
	}

	@Override
	protected void init() {
		super.init();
		off = button(Component.translatable("easy-sort.cable.mode.off"), ItemCableMenu.OFF, 8, 30, 52, null, null);
		pull = button(Component.translatable("easy-sort.cable.mode.pull"), ItemCableMenu.PULL, 62, 30, 52, Talent.CABLE_PULL, "easy-sort.cable.tip.pull");
		push = button(Component.translatable("easy-sort.cable.mode.push"), ItemCableMenu.PUSH, 116, 30, 52, Talent.CABLE_PUSH, "easy-sort.cable.tip.push");
		// Opens and closes the filter panel. It is the same on every press and never sent to the server.
		filter = addRenderableWidget(Button.builder(Component.empty(), pressed -> menu.filterOpen = !menu.filterOpen)
				.bounds(leftPos + 104, topPos + 13, 64, 14).build());
		if (!ClientTalents.has(Talent.CABLE_FILTER)) {
			filter.active = false;
			filter.setTooltip(Tooltip.create(Component.translatable("easy-sort.cable.locked", Component.translatable(Talent.CABLE_FILTER.translationKey()))));
			menu.filterOpen = false;
		}
		only = button(Component.empty(), ItemCableMenu.ONLY, 8, 86, 100, Talent.CABLE_FILTER, null);
		clear = button(Component.translatable("easy-sort.cable.clear"), ItemCableMenu.CLEAR, 110, 86, 58, Talent.CABLE_FILTER, null);
		exact = button(Component.empty(), ItemCableMenu.EXACT, 8, 102, 160, Talent.CABLE_FILTER, "easy-sort.cable.tip.exact");
		down = button(Component.literal("-"), ItemCableMenu.PRIORITY_DOWN, 76, 88, 16, Talent.CABLE_PRIORITY, null);
		up = button(Component.literal("+"), ItemCableMenu.PRIORITY_UP, 94, 88, 16, Talent.CABLE_PRIORITY, null);
		split = button(Component.empty(), ItemCableMenu.SPLIT, 114, 88, 54, Talent.CABLE_SPLIT, null);
		for (Button b : new Button[] {only, clear, exact}) {
			b.setHeight(14);
		}
	}

	private int listed() {
		int count = 0;
		for (int box = 0; box < CableRules.FILTER_BOXES; box++) {
			if (!menu.slots.get(box).getItem().isEmpty()) {
				count++;
			}
		}
		return count;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
		super.extractBackground(graphics, mouseX, mouseY, partial);
		MachinePanel.draw(graphics, leftPos, topPos, imageWidth, imageHeight);
		boolean open = menu.filterOpen;
		for (Slot slot : menu.slots) {
			if (slot.isActive()) {
				MachinePanel.slot(graphics, leftPos + slot.x, topPos + slot.y);
			}
		}
		CableRules.Mode mode = menu.mode();
		graphics.text(font, Component.translatable("easy-sort.cable.end", Component.translatable("easy-sort.cable.dir." + menu.side().getSerializedName())),
				leftPos + 8, topPos + 17, 0xFF222222, false);
		// The chosen mode cannot be pressed again.
		off.active = mode != CableRules.Mode.OFF;
		pull.active = mode != CableRules.Mode.PULL && ClientTalents.has(Talent.CABLE_PULL);
		push.active = mode != CableRules.Mode.PUSH && ClientTalents.has(Talent.CABLE_PUSH);
		filter.setMessage(Component.translatable(open ? "easy-sort.cable.filter_close" : "easy-sort.cable.filter_open"));

		// The panel and the main page share the space under the mode buttons.
		only.visible = open;
		clear.visible = open;
		exact.visible = open;
		up.visible = !open;
		down.visible = !open;
		split.visible = !open;
		if (open) {
			graphics.text(font, Component.translatable("easy-sort.cable.filter_heading"), leftPos + 8, topPos + 53, 0xFF222222, false);
			only.setMessage(Component.translatable(menu.onlyThese() ? "easy-sort.cable.only" : "easy-sort.cable.except"));
			exact.setMessage(Component.translatable(menu.exact() ? "easy-sort.cable.exact_on" : "easy-sort.cable.exact_off"));
			return;
		}
		graphics.text(font, Component.translatable("easy-sort.cable.hint." + mode.name().toLowerCase(java.util.Locale.ROOT)),
				leftPos + 8, topPos + 49, 0xFF555555, false);
		// What the end reaches; red when the line is too long and needs a pump.
		com.easysort.platform.common.machine.CableStatus status = menu.status();
		if (status.kind() != com.easysort.platform.common.machine.CableStatus.Kind.OFF) {
			int y = topPos + 60;
			for (net.minecraft.util.FormattedCharSequence line : font.split(Component.translatable("easy-sort.cable.status."
					+ status.kind().name().toLowerCase(java.util.Locale.ROOT), status.near(), status.far()), imageWidth - 16)) {
				graphics.text(font, line, leftPos + 8, y, status.kind().needsPump() ? 0xFFCC2222 : 0xFF2F7A2F, false);
				y += 9;
			}
		}
		int listed = listed();
		graphics.text(font, listed == 0 ? Component.translatable("easy-sort.cable.filter_none")
				: Component.translatable(menu.onlyThese() ? "easy-sort.cable.filter_only" : "easy-sort.cable.filter_except", listed),
				leftPos + 8, topPos + 80, 0xFF222222, false);
		graphics.text(font, Component.translatable("easy-sort.cable.priority", menu.priority()), leftPos + 8, topPos + 94, 0xFF222222, false);
		down.active = mode == CableRules.Mode.PUSH && menu.priority() > 0 && ClientTalents.has(Talent.CABLE_PRIORITY);
		up.active = mode == CableRules.Mode.PUSH && menu.priority() < CableRules.MAX_PRIORITY && ClientTalents.has(Talent.CABLE_PRIORITY);
		split.setMessage(Component.translatable(menu.split() ? "easy-sort.cable.split_on" : "easy-sort.cable.split_off"));
		split.active = mode == CableRules.Mode.PULL && ClientTalents.has(Talent.CABLE_SPLIT);
	}
}
