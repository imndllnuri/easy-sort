package com.easysort.platform.neoforge.mixin.client;

import com.easysort.platform.common.desk.DeskMenu;
import com.easysort.core.action.AddonAction;
import com.easysort.core.action.ButtonIcon;
import com.easysort.core.action.EasySortAction;
import com.easysort.platform.common.FavoriteModeScreen;
import com.easysort.platform.common.MenuContainers;
import com.easysort.platform.common.PlayerFavorites;
import com.easysort.platform.neoforge.client.screen.KeepFullScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import com.easysort.platform.neoforge.client.ClientActions;
import com.easysort.platform.neoforge.client.ClientFavorites;
import com.easysort.platform.neoforge.client.widget.MiniButton;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Adds the sort/settings/restock/quick-stack button row to any screen backed
 * by a supported storage menu (see MenuContainers) - chest, double chest,
 * barrel, ender chest, minecart with chest, and shulker box today. No clean
 * NeoForge event exists for adding a widget to an existing vanilla screen, so
 * this is one of the few mixins the project needs - see ARCHITECTURE.md.
 *
 * Mirrors the Fabric platform's AbstractContainerScreenMixin exactly in
 * intent; the sort-inventory button's Creative-tab visibility is re-checked via a
 * second inject at extractRenderState() HEAD (scoped to this screen instance,
 * no global listener/leak) instead of Fabric API's per-screen
 * ScreenEvents.beforeExtract, since AbstractWidget.extractRenderState()
 * itself is final and can't be overridden to self-recompute visibility.
 */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin extends Screen implements FavoriteModeScreen {

	private static final int BUTTON_SIZE = 10;
	private static final int BUTTON_GAP = 1;
	private static final int RIGHT_MARGIN = 7;

	@Shadow
	@Final
	protected AbstractContainerMenu menu;

	@Shadow
	protected int leftPos;

	@Shadow
	protected int topPos;

	@Shadow
	protected int imageWidth;

	@Shadow
	protected int imageHeight;

	@Shadow
	protected int titleLabelY;

	@Shadow
	private boolean skipNextRelease;

	@Shadow
	private boolean doubleclick;

	@Unique
	private MiniButton easysort$favoritesButton;

	@Unique
	private MiniButton easysort$profileButton;

	@Unique
	private final List<MiniButton> easysort$addonButtons = new ArrayList<>();

	@Unique
	private boolean easysort$favoriteMode;

	// Kept when init runs again, e.g. after a window resize or a trip to another screen.
	@Unique
	private Map<String, Integer> easysort$countsAtOpen;

	@Shadow
	private Slot getHoveredSlot(double x, double y) {
		throw new AssertionError("Mixin shadow failed");
	}

	@Unique
	private MiniButton easysort$inventoryButton;

	private AbstractContainerScreenMixin(Component title) {
		super(title);
	}

	@Inject(method = "init", at = @At("TAIL"))
	private void easysort$addSortButton(CallbackInfo ci) {
		// Player-inventory sort is available on every container screen, since
		// the player's own inventory grid is always shown somewhere in one.
		// Derived from imageHeight ourselves rather than trusting the vanilla
		// inventoryLabelY field directly: ShulkerBoxScreen bumps imageHeight
		// by 1 in its own constructor (after the base AbstractContainerScreen
		// constructor already computed inventoryLabelY from the un-bumped
		// value) without recomputing it, unlike ContainerScreen (chest) which
		// does - so on shulker boxes that field is stale by a pixel.
		if (easysort$countsAtOpen == null) {
			easysort$countsAtOpen = PlayerFavorites.itemCounts(Minecraft.getInstance().player.getInventory(), ItemStack.EMPTY);
		}

		// The Scribing Desk shows no inventory, so nothing here belongs on it.
		if (this.menu instanceof DeskMenu) {
			return;
		}

		int inventoryLabelY = this.imageHeight - 94;
		int inventoryButtonY = this.topPos + inventoryLabelY - (BUTTON_SIZE - 8) / 2 - 1;
		easysort$inventoryButton = easysort$button(EasySortAction.SORT_INVENTORY, 0, inventoryButtonY);
		this.addRenderableWidget(easysort$inventoryButton);
		easysort$favoritesButton = easysort$button(EasySortAction.FAVORITES, 1, inventoryButtonY);
		easysort$favoritesButton.highlightWhile(this::easysort$isFavoriteMode);
		this.addRenderableWidget(easysort$favoritesButton);
		easysort$profileButton = easysort$button(EasySortAction.NEXT_FAVORITE_PROFILE, 2, inventoryButtonY);
		easysort$profileButton.showIcon(() -> ButtonIcon.digit(ClientFavorites.profileNumber()));
		easysort$profileButton.onRightClick(() -> ClientFavorites.switchProfile(-1));
		this.addRenderableWidget(easysort$profileButton);

		// Buttons of add-ons that work anywhere sit on the inventory row, after ours.
		easysort$addonButtons.clear();
		int addonIndex = MenuContainers.isSupported(this.menu) ? 5 : 3;
		for (AddonAction addon : AddonAction.all()) {
			if (!addon.needsContainer()) {
				MiniButton button = easysort$addonButton(addon, addonIndex++, inventoryButtonY);
				easysort$addonButtons.add(button);
				this.addRenderableWidget(button);
			}
		}

		if (!MenuContainers.isSupported(this.menu)) {
			return;
		}

		// On the "Inventory" row, between the container and the inventory they move
		// items across. The title row has no room left for long container names.
		this.addRenderableWidget(easysort$button(EasySortAction.DEPOSIT_ALL, 3, inventoryButtonY));
		this.addRenderableWidget(easysort$button(EasySortAction.TAKE_ALL, 4, inventoryButtonY));

		// Vertically centered on the title row rather than a separate row,
		// matching the compact inline-with-title reference style.
		int buttonY = this.topPos + this.titleLabelY - (BUTTON_SIZE - 8) / 2 - 1;

		// Left-to-right reading order: sort, quick stack, restock, settings
		// (indexFromRight counts from the right edge, so settings is index 0).
		this.addRenderableWidget(easysort$button(EasySortAction.SETTINGS, 0, buttonY));
		this.addRenderableWidget(easysort$button(EasySortAction.RESTOCK, 1, buttonY));
		this.addRenderableWidget(easysort$button(EasySortAction.QUICK_STACK, 2, buttonY));
		this.addRenderableWidget(easysort$button(EasySortAction.SORT_CONTAINER, 3, buttonY));

		// Buttons of add-ons that need a chest go on the title row, left of ours.
		int addonTitleIndex = 4;
		for (AddonAction addon : AddonAction.all()) {
			if (addon.needsContainer()) {
				this.addRenderableWidget(easysort$addonButton(addon, addonTitleIndex++, buttonY));
			}
		}
	}

	// CreativeModeInventoryScreen reuses this same screen/widgets across all
	// of its item-browsing tabs (switching tabs doesn't call init() again),
	// so only the one "Inventory" tab that shows real player items should
	// keep these buttons visible - re-checked every frame since tab changes
	// don't fire any event we can hook once.
	@Inject(method = "extractRenderState", at = @At("HEAD"))
	private void easysort$updateInventoryButtonVisibility(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
			float partialTick, CallbackInfo ci) {
		// The Scribing Desk gets none of these buttons.
		if (easysort$inventoryButton == null) {
			return;
		}
		easysort$inventoryButton.visible = !((Object) this instanceof CreativeModeInventoryScreen)
				|| CreativeModeInventoryScreenAccessor.easysort$getSelectedTab().getType() == CreativeModeTab.Type.INVENTORY;
		easysort$favoritesButton.visible = easysort$inventoryButton.visible;
		easysort$profileButton.visible = easysort$inventoryButton.visible;
		easysort$addonButtons.forEach(button -> button.visible = easysort$inventoryButton.visible);
	}

	// Only runs when the player closes the screen (Esc or the inventory key). The
	// settings screen replacing this one, or the server closing it, do not call it.
	@Inject(method = "onClose", at = @At("HEAD"))
	private void easysort$autoSortOnClose(CallbackInfo ci) {
		ClientActions.onContainerClosing(this, this.menu, easysort$countsAtOpen);
	}

	@Override
	public void easysort$toggleFavoriteMode() {
		easysort$favoriteMode = !easysort$isFavoriteMode()
				&& easysort$favoritesButton != null && easysort$favoritesButton.visible;
	}

	// Switching to a creative tab without the button also leaves the mode, so
	// there is always a visible way out of it.
	@Unique
	private boolean easysort$isFavoriteMode() {
		return easysort$favoriteMode && easysort$favoritesButton != null && easysort$favoritesButton.visible;
	}

	// Right after the buttons had their chance to use the click. With an item on
	// the cursor, clicks work as usual: it has to go somewhere first.
	@Inject(method = "mouseClicked", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;getHoveredSlot(DD)Lnet/minecraft/world/inventory/Slot;"),
			cancellable = true)
	private void easysort$markFavorite(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
		if (!easysort$isFavoriteMode() || !this.menu.getCarried().isEmpty()) {
			return;
		}
		Slot slot = this.getHoveredSlot(event.x(), event.y());
		if (slot == null) {
			return;
		}
		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			ClientFavorites.toggle(this, slot);
		} else if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
			int index = ClientFavorites.keepFullSlot(this, slot);
			if (index >= 0) {
				Minecraft.getInstance().setScreenAndShow(new KeepFullScreen(this, index));
			}
		}
		// The matching mouse release must not do anything with the slot either.
		this.doubleclick = false;
		this.skipNextRelease = true;
		cir.setReturnValue(true);
	}

	// Full descriptor, because there are two methods with this name since 26.3. The
	// other one only converts the mouse button and calls this one.
	@Inject(method = "slotClicked(Lnet/minecraft/world/inventory/Slot;IILnet/minecraft/world/inventory/ContainerInput;)V",
			at = @At("HEAD"), cancellable = true)
	private void easysort$protectFavorite(Slot slot, int slotId, int button, ContainerInput input, CallbackInfo ci) {
		// The drop key (Q, or Ctrl+Q for the stack). Dropping by hand still works:
		// picking the item up and clicking outside is not a THROW on this slot.
		if (input == ContainerInput.THROW && ClientFavorites.isProtected(this, slot)) {
			ci.cancel();
		}
		if (input == ContainerInput.QUICK_MOVE && !ClientFavorites.isProtected(this, slot)
				&& ClientFavorites.shiftToFavorite((Screen) (Object) this, this.menu, slot)) {
			ci.cancel();
			return;
		}
		if (input == ContainerInput.QUICK_MOVE && MenuContainers.isSupported(this.menu) && ClientFavorites.isProtected(this, slot)) {
			ci.cancel();
		}
	}

	@Inject(method = "extractSlots", at = @At("HEAD"))
	private void easysort$extractFavoriteBackgrounds(GuiGraphicsExtractor graphics, int mouseX, int mouseY, CallbackInfo ci) {
		ClientFavorites.extractBackgrounds(graphics, this, this.menu, easysort$isFavoriteMode());
	}

	@Inject(method = "extractSlots", at = @At("TAIL"))
	private void easysort$extractFavoriteStars(GuiGraphicsExtractor graphics, int mouseX, int mouseY, CallbackInfo ci) {
		ClientFavorites.extractStars(graphics, this, this.menu, easysort$isFavoriteMode());
	}

	private MiniButton easysort$button(EasySortAction action, int indexFromRight, int buttonY) {
		Component label = Component.translatable(action.buttonTranslationKey());
		MiniButton button = new MiniButton(easysort$buttonX(indexFromRight), buttonY, BUTTON_SIZE, action.icon(), label,
				() -> ClientActions.perform(action, this, this.menu));
		button.lockedBy(action);
		return button;
	}

	private MiniButton easysort$addonButton(AddonAction action, int indexFromRight, int buttonY) {
		MiniButton button = new MiniButton(easysort$buttonX(indexFromRight), buttonY, BUTTON_SIZE, action.icon(),
				Component.translatable(action.buttonTranslationKey()), () -> ClientActions.performAddon(action, this.menu));
		button.lockedBy(action);
		return button;
	}

	// indexFromRight 0 is the rightmost button; higher indices sit further left,
	// so additional buttons can be prepended without touching this one's position.
	private int easysort$buttonX(int indexFromRight) {
		return this.leftPos + this.imageWidth - RIGHT_MARGIN - (indexFromRight + 1) * (BUTTON_SIZE + BUTTON_GAP);
	}
}
