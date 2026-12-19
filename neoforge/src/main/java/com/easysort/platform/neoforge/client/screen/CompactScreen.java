package com.easysort.platform.neoforge.client.screen;

import com.easysort.core.talent.Talent;
import com.easysort.platform.common.ClientTalents;
import com.easysort.platform.common.machine.CompactMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** The Auto-compact window of a chest. Grey buttons mean the talent is not learned. */
public final class CompactScreen extends AbstractContainerScreen<CompactMenu> {

	private Button small;
	private Button big;

	public CompactScreen(CompactMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 176, 222);
		this.inventoryLabelY = 129;
	}

	private Button button(Component label, int id, int x, int y, int width) {
		Button button = addRenderableWidget(Button.builder(label, pressed -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id))
				.bounds(leftPos + x, topPos + y, width, 16).build());
		if (!ClientTalents.has(Talent.AUTO_COMPACT)) {
			button.active = false;
			button.setTooltip(Tooltip.create(Component.translatable("easy-sort.cable.locked", Component.translatable(Talent.AUTO_COMPACT.translationKey()))));
		}
		return button;
	}

	@Override
	protected void init() {
		super.init();
		small = button(Component.empty(), CompactMenu.SMALL, 8, 18, 76);
		big = button(Component.empty(), CompactMenu.BIG, 92, 18, 76);
		small.setTooltip(Tooltip.create(Component.translatable("easy-sort.compact.tip.small")));
		big.setTooltip(Tooltip.create(Component.translatable("easy-sort.compact.tip.big")));
		button(Component.literal("-10"), CompactMenu.MIN_DOWN_10, 80, 94, 22);
		button(Component.literal("-"), CompactMenu.MIN_DOWN, 104, 94, 16);
		button(Component.literal("+"), CompactMenu.MIN_UP, 122, 94, 16);
		button(Component.literal("+10"), CompactMenu.MIN_UP_10, 140, 94, 28);
		button(Component.literal("-10"), CompactMenu.MAX_DOWN_10, 80, 114, 22);
		button(Component.literal("-"), CompactMenu.MAX_DOWN, 104, 114, 16);
		button(Component.literal("+"), CompactMenu.MAX_UP, 122, 114, 16);
		button(Component.literal("+10"), CompactMenu.MAX_UP_10, 140, 114, 28);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
		super.extractBackground(graphics, mouseX, mouseY, partial);
		MachinePanel.draw(graphics, leftPos, topPos, imageWidth, imageHeight);
		for (Slot slot : menu.slots) {
			MachinePanel.slot(graphics, leftPos + slot.x, topPos + slot.y);
		}
		small.setMessage(Component.translatable(menu.small() ? "easy-sort.compact.small_on" : "easy-sort.compact.small_off"));
		big.setMessage(Component.translatable(menu.big() ? "easy-sort.compact.big_on" : "easy-sort.compact.big_off"));
		graphics.text(font, Component.translatable("easy-sort.compact.items"), leftPos + 8, topPos + 36, 0xFF222222, false);
		graphics.text(font, Component.translatable("easy-sort.compact.becomes"), leftPos + 8, topPos + 66, 0xFF222222, false);
		graphics.text(font, Component.translatable("easy-sort.compact.min", menu.min() == 0 ? Component.translatable("easy-sort.compact.none") : Component.literal("" + menu.min())),
				leftPos + 8, topPos + 98, 0xFF222222, false);
		graphics.text(font, Component.translatable("easy-sort.compact.max", menu.max() == 0 ? Component.translatable("easy-sort.compact.none") : Component.literal("" + menu.max())),
				leftPos + 8, topPos + 118, 0xFF222222, false);
	}
}
