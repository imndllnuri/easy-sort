package com.easysort.platform.neoforge.client.widget;

import com.easysort.core.action.ButtonIcon;
import com.easysort.core.action.EasySortAction;
import com.easysort.platform.common.ClientTalents;
import net.minecraft.client.gui.components.Tooltip;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * A flat, text-height icon button meant to sit inline with a screen's title row.
 * Vanilla's Button uses a beveled 3-slice texture that reads as too heavy at
 * that size/position, so this draws a plain filled rectangle instead.
 */
public final class MiniButton extends AbstractButton {

	private static final int COLOR_BORDER = 0xFF373737;
	private static final int COLOR_BACKGROUND = 0xFF8B8B8B;
	private static final int COLOR_BACKGROUND_HOVERED = 0xFFA0A0A0;
	private static final int COLOR_BACKGROUND_SELECTED = 0xFFC79A1E;
	private static final int COLOR_ICON = 0xFFFFFFFF;
	private static final int COLOR_ICON_DISABLED = 0xFF707070;

	private Supplier<ButtonIcon> icon;
	private Runnable onRightClick;
	private final Runnable onPress;
	private BooleanSupplier selected = () -> false;
	private EasySortAction action;
	private Tooltip unlockedTooltip;

	public MiniButton(int x, int y, int size, ButtonIcon icon, Component message, Runnable onPress) {
		super(x, y, size, size, message);
		this.icon = () -> icon;
		this.onPress = onPress;
	}

	/** Draws the button highlighted while the given condition holds, for buttons that switch a mode. */
	public void highlightWhile(BooleanSupplier condition) {
		this.selected = condition;
	}

	/** For buttons whose icon shows a value that can change. */
	public void showIcon(Supplier<ButtonIcon> currentIcon) {
		this.icon = currentIcon;
	}

	/**
	 * Sets the tooltip and, for a button that needs a talent, greys it out while the
	 * player does not have it.
	 */
	public void lockedBy(EasySortAction lockedAction) {
		this.action = lockedAction;
		this.unlockedTooltip = Tooltip.create(getMessage());
		updateLock();
	}

	// Checked while drawing, so learning a talent shows at once.
	private void updateLock() {
		this.active = ClientTalents.canUse(this.action);
		setTooltip(this.active ? this.unlockedTooltip : Tooltip.create(ClientTalents.lockReason(this.action)));
	}

	public void onRightClick(Runnable action) {
		this.onRightClick = action;
	}

	@Override
	protected boolean isValidClickButton(MouseButtonInfo button) {
		return super.isValidClickButton(button) || isRightClick(button.button());
	}

	@Override
	public void onPress(InputWithModifiers input) {
		if (input instanceof MouseButtonEvent event && isRightClick(event.button())) {
			this.onRightClick.run();
		} else {
			this.onPress.run();
		}
	}

	private boolean isRightClick(int button) {
		return this.onRightClick != null && button == InputConstants.MOUSE_BUTTON_RIGHT;
	}

	@Override
	protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		if (this.unlockedTooltip != null && this.active != ClientTalents.canUse(this.action)) {
			updateLock();
		}
		int background = COLOR_BACKGROUND;
		if (this.selected.getAsBoolean()) {
			background = COLOR_BACKGROUND_SELECTED;
		} else if (this.active && this.isHovered()) {
			background = COLOR_BACKGROUND_HOVERED;
		}
		graphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), COLOR_BORDER);
		graphics.fill(getX() + 1, getY() + 1, getX() + getWidth() - 1, getY() + getHeight() - 1, background);

		ButtonIcon currentIcon = this.icon.get();
		int color = this.active ? COLOR_ICON : COLOR_ICON_DISABLED;
		int left = getX() + (getWidth() - ButtonIcon.SIZE) / 2;
		int top = getY() + (getHeight() - ButtonIcon.SIZE) / 2;
		for (int y = 0; y < ButtonIcon.SIZE; y++) {
			for (int x = 0; x < ButtonIcon.SIZE; x++) {
				if (currentIcon.isFilled(x, y)) {
					graphics.fill(left + x, top + y, left + x + 1, top + y + 1, color);
				}
			}
		}
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		this.defaultButtonNarrationText(output);
	}
}
