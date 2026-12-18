package com.easysort.platform.neoforge.client.screen;

import com.easysort.platform.common.machine.AreaShown;
import com.easysort.platform.common.machine.MagicChestMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;

/** A chest window with a button that shows the magic chest's area in the world. */
public final class MagicChestScreen extends ContainerScreen {

	private Button area;

	public MagicChestScreen(ChestMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
	}

	@Override
	protected void init() {
		super.init();
		area = addRenderableWidget(Button.builder(Component.empty(),
				button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, AreaShown.BUTTON))
				.bounds(leftPos + imageWidth - 62, topPos - 16, 62, 14).build());
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
		super.extractBackground(graphics, mouseX, mouseY, partial);
		boolean shown = menu instanceof MagicChestMenu chest && chest.shown();
		area.setMessage(Component.translatable(shown ? "easy-sort.machine.area_on" : "easy-sort.machine.area_off"));
	}
}
