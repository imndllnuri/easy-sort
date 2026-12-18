package com.easysort.platform.neoforge.client.screen;

import com.easysort.platform.common.machine.AreaShown;
import com.easysort.platform.common.machine.GeneratorBlockEntity;
import com.easysort.platform.common.machine.GeneratorMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** A fuel slot, a flame for the coal that is burning, and a power bar. */
public final class GeneratorScreen extends AbstractContainerScreen<GeneratorMenu> {

	private Button area;

	public GeneratorScreen(GeneratorMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 176, 166);
	}

	@Override
	protected void init() {
		super.init();
		area = addRenderableWidget(Button.builder(Component.empty(),
				button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, AreaShown.BUTTON))
				.bounds(leftPos + 8, topPos + 52, 52, 16).build());
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
		super.extractBackground(graphics, mouseX, mouseY, partial);
		MachinePanel.draw(graphics, leftPos, topPos, imageWidth, imageHeight);
		for (Slot slot : menu.slots) {
			MachinePanel.slot(graphics, leftPos + slot.x, topPos + slot.y);
		}
		int flame = (menu.burnLeft() * 14 + GeneratorBlockEntity.BURN_TICKS - 1) / GeneratorBlockEntity.BURN_TICKS;
		graphics.fill(leftPos + 62, topPos + 37, leftPos + 72, topPos + 51, 0xFF555555);
		graphics.fill(leftPos + 62, topPos + 51 - flame, leftPos + 72, topPos + 51, 0xFFE8891C);
		area.setMessage(Component.translatable(menu.shown() ? "easy-sort.machine.links_on" : "easy-sort.machine.links_off"));
		MachinePanel.power(graphics, font, leftPos + 108, topPos + 22, menu.power(), GeneratorBlockEntity.CAPACITY,
				mouseX, mouseY);
	}
}
