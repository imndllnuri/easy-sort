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

/** One cable end: Off, Pull or Push, the filter, priority and split. Options not learned are grey. */
public final class ItemCableScreen extends AbstractContainerScreen<ItemCableMenu> {

	private Button off;
	private Button pull;
	private Button push;
	private Button only;
	private Button clear;
	private Button up;
	private Button down;
	private Button split;

	public ItemCableScreen(ItemCableMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 176, 214);
		this.inventoryLabelY = 121;
	}

	private Button button(Component label, int id, int x, int y, int width, Talent needed) {
		return button(label, id, x, y, width, needed, null);
	}

	private Button button(Component label, int id, int x, int y, int width, Talent needed, String hint) {
		Button button = addRenderableWidget(Button.builder(label,
				pressed -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id))
				.bounds(leftPos + x, topPos + y, width, 16).build());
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
		off = button(Component.translatable("easy-sort.cable.mode.off"), ItemCableMenu.OFF, 8, 30, 52, null);
		pull = button(Component.translatable("easy-sort.cable.mode.pull"), ItemCableMenu.PULL, 62, 30, 52, Talent.CABLE_PULL, "easy-sort.cable.tip.pull");
		push = button(Component.translatable("easy-sort.cable.mode.push"), ItemCableMenu.PUSH, 116, 30, 52, Talent.CABLE_PUSH, "easy-sort.cable.tip.push");
		only = button(Component.empty(), ItemCableMenu.ONLY, 8, 82, 100, Talent.CABLE_FILTER);
		clear = button(Component.translatable("easy-sort.cable.clear"), ItemCableMenu.CLEAR, 110, 82, 58, Talent.CABLE_FILTER);
		down = button(Component.literal("-"), ItemCableMenu.PRIORITY_DOWN, 76, 102, 16, Talent.CABLE_PRIORITY);
		up = button(Component.literal("+"), ItemCableMenu.PRIORITY_UP, 94, 102, 16, Talent.CABLE_PRIORITY);
		split = button(Component.empty(), ItemCableMenu.SPLIT, 114, 102, 54, Talent.CABLE_SPLIT);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
		super.extractBackground(graphics, mouseX, mouseY, partial);
		MachinePanel.draw(graphics, leftPos, topPos, imageWidth, imageHeight);
		for (Slot slot : menu.slots) {
			MachinePanel.slot(graphics, leftPos + slot.x, topPos + slot.y);
		}
		CableRules.Mode mode = menu.mode();
		graphics.text(font, Component.translatable("easy-sort.cable.end", Component.translatable("easy-sort.cable.dir." + menu.side().getSerializedName())),
				leftPos + 8, topPos + 19, 0xFF222222, false);
		graphics.text(font, Component.translatable("easy-sort.cable.hint." + mode.name().toLowerCase(java.util.Locale.ROOT)),
				leftPos + 8, topPos + 50, 0xFF555555, false);
		// The chosen mode cannot be pressed again.
		off.active = mode != CableRules.Mode.OFF;
		pull.active = mode != CableRules.Mode.PULL && ClientTalents.has(Talent.CABLE_PULL);
		push.active = mode != CableRules.Mode.PUSH && ClientTalents.has(Talent.CABLE_PUSH);
		only.setMessage(Component.translatable(menu.onlyThese() ? "easy-sort.cable.only" : "easy-sort.cable.except"));
		graphics.text(font, Component.translatable("easy-sort.cable.filter"), leftPos + 8, topPos + 65, 0xFF222222, false);
		graphics.text(font, Component.translatable("easy-sort.cable.priority", menu.priority()), leftPos + 8, topPos + 106, 0xFF222222, false);
		down.active = mode == CableRules.Mode.PUSH && menu.priority() > 0 && ClientTalents.has(Talent.CABLE_PRIORITY);
		up.active = mode == CableRules.Mode.PUSH && menu.priority() < CableRules.MAX_PRIORITY && ClientTalents.has(Talent.CABLE_PRIORITY);
		split.setMessage(Component.translatable(menu.split() ? "easy-sort.cable.split_on" : "easy-sort.cable.split_off"));
		split.active = mode == CableRules.Mode.PULL && ClientTalents.has(Talent.CABLE_SPLIT);
	}
}
