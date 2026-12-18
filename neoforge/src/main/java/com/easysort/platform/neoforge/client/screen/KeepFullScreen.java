package com.easysort.platform.neoforge.client.screen;

import com.easysort.platform.neoforge.client.ClientFavorites;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** Sets one favorite slot's number, and whether closing a container fills it. */
public final class KeepFullScreen extends Screen {

	private final Screen parent;
	private final int slot;
	private final int max;
	private boolean keep;
	private String number;

	public KeepFullScreen(Screen parent, int slot) {
		super(Component.translatable("easy-sort.keep_full.title"));
		this.parent = parent;
		this.slot = slot;
		this.max = ClientFavorites.maxKeepCount(slot);
		int saved = ClientFavorites.current().keepCount(slot);
		this.keep = ClientFavorites.current().autoRefill(slot);
		this.number = Integer.toString(saved > 0 ? Math.min(saved, max) : max);
	}

	@Override
	protected void init() {
		this.addRenderableWidget(Button.builder(keepLabel(), button -> {
					keep = !keep;
					button.setMessage(keepLabel());
				})
				.tooltip(Tooltip.create(Component.translatable("easy-sort.keep_full.tooltip")))
				.bounds(this.width / 2 - 100, this.height / 2 - 34, 200, 20)
				.build());

		EditBox box = new EditBox(this.font, this.width / 2 - 100, this.height / 2 - 10, 200, 20,
				Component.translatable("easy-sort.keep_full.number", max));
		box.setMaxLength(2);
		box.setValue(number);
		box.setResponder(value -> number = value);
		box.setTooltip(Tooltip.create(Component.translatable("easy-sort.keep_full.number", max)));
		this.addRenderableWidget(box);

		this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> {
					ClientFavorites.setKeepFull(slot, parsedNumber(), keep);
					this.onClose();
				})
				.bounds(this.width / 2 - 100, this.height / 2 + 20, 200, 20)
				.build());
	}

	@Override
	public void onClose() {
		this.minecraft.setScreenAndShow(parent);
	}

	/** Anything that is not a number from 1 to the stack size becomes the nearest one. */
	private int parsedNumber() {
		try {
			return Math.clamp(Integer.parseInt(number.trim()), 1, max);
		} catch (NumberFormatException e) {
			return max;
		}
	}

	private Component keepLabel() {
		return CommonComponents.optionStatus(Component.translatable("easy-sort.keep_full.auto"), keep);
	}
}
