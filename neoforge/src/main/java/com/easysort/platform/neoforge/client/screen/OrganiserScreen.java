package com.easysort.platform.neoforge.client.screen;

import com.easysort.platform.common.machine.AreaShown;
import com.easysort.core.machine.MachineRules;
import com.easysort.platform.common.machine.OrganiserMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Power, on and off, the linked chests and the items to leave alone. */
public final class OrganiserScreen extends AbstractContainerScreen<OrganiserMenu> {

	private Button working;
	private Button area;

	public OrganiserScreen(OrganiserMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 176, 190);
		this.inventoryLabelY = 97;
	}

	@Override
	protected void init() {
		super.init();
		working = addRenderableWidget(Button.builder(Component.empty(), button -> press(OrganiserMenu.TOGGLE))
				.bounds(leftPos + 8, topPos + 18, 72, 16).build());
		addRenderableWidget(Button.builder(Component.translatable("easy-sort.organiser.add"), button -> press(OrganiserMenu.ADD))
				.bounds(leftPos + 82, topPos + 18, 40, 16).build());
		addRenderableWidget(Button.builder(Component.translatable("easy-sort.organiser.clear"), button -> press(OrganiserMenu.CLEAR))
				.bounds(leftPos + 124, topPos + 18, 28, 16).build());
		area = addRenderableWidget(Button.builder(Component.empty(),
				button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, AreaShown.BUTTON))
				.bounds(leftPos + 8, topPos + 78, 80, 16).build());
	}

	private void press(int button) {
		minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
		super.extractBackground(graphics, mouseX, mouseY, partial);
		MachinePanel.draw(graphics, leftPos, topPos, imageWidth, imageHeight);
		for (Slot slot : menu.slots) {
			MachinePanel.slot(graphics, leftPos + slot.x, topPos + slot.y);
		}
		working.setMessage(Component.translatable(menu.working() ? "easy-sort.organiser.on" : "easy-sort.organiser.off"));
		graphics.text(font, Component.translatable("easy-sort.organiser.linked", menu.links(), MachineRules.maxLinks()),
				leftPos + 8, topPos + 37, 0xFF222222, false);
		graphics.text(font, Component.translatable("easy-sort.organiser.ignore"), leftPos + 8, topPos + 47, 0xFF222222, false);
		area.setMessage(Component.translatable(menu.shown() ? "easy-sort.machine.chests_on" : "easy-sort.machine.chests_off"));
		MachinePanel.power(graphics, font, leftPos + 156, topPos + 18, menu.power(), MachineRules.organiserCapacity(),
				mouseX, mouseY);
	}
}
