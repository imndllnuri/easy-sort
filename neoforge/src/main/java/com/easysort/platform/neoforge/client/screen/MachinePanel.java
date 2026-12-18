package com.easysort.platform.neoforge.client.screen;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** The grey panel, slot squares and power bar the machine screens share. */
final class MachinePanel {

	static final int BAR_WIDTH = 14;
	static final int BAR_HEIGHT = 44;

	private MachinePanel() {
	}

	static void draw(GuiGraphicsExtractor graphics, int left, int top, int width, int height) {
		graphics.fill(left, top, left + width, top + height, 0xFF000000);
		graphics.fill(left + 1, top + 1, left + width - 1, top + height - 1, 0xFFFFFFFF);
		graphics.fill(left + 3, top + 3, left + width - 1, top + height - 1, 0xFF555555);
		graphics.fill(left + 3, top + 3, left + width - 3, top + height - 3, 0xFFC6C6C6);
	}

	/** @param x where the item is drawn; the square is one pixel bigger all round */
	static void slot(GuiGraphicsExtractor graphics, int x, int y) {
		graphics.fill(x - 1, y - 1, x + 17, y + 17, 0xFFFFFFFF);
		graphics.fill(x - 1, y - 1, x + 16, y + 16, 0xFF373737);
		graphics.fill(x, y, x + 16, y + 16, 0xFF8B8B8B);
	}

	static void power(GuiGraphicsExtractor graphics, Font font, int x, int y, int amount, int capacity, int mouseX, int mouseY) {
		graphics.fill(x, y, x + BAR_WIDTH, y + BAR_HEIGHT, 0xFF373737);
		graphics.fill(x + 1, y + 1, x + BAR_WIDTH - 1, y + BAR_HEIGHT - 1, 0xFF3A1010);
		int filled = amount * (BAR_HEIGHT - 2) / capacity;
		graphics.fill(x + 1, y + BAR_HEIGHT - 1 - filled, x + BAR_WIDTH - 1, y + BAR_HEIGHT - 1, 0xFFD33A2C);
		if (mouseX >= x && mouseX < x + BAR_WIDTH && mouseY >= y && mouseY < y + BAR_HEIGHT) {
			graphics.setTooltipForNextFrame(Component.translatable("easy-sort.machine.power", amount, capacity), mouseX, mouseY);
		}
	}
}
