package com.easysort.platform.fabric.client;

import com.easysort.core.favorite.FavoriteMarker;
import com.easysort.core.favorite.FavoriteSlots;
import com.easysort.core.favorite.FavoriteStore;
import com.easysort.platform.common.PlayerFavorites;
import com.easysort.platform.fabric.mixin.client.CreativeModeInventoryScreenAccessor;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;

/** The favorites of the world or server being played, and how they look on screen. */
public final class ClientFavorites {

	private static final int COLOR_STAR = 0xFFFFD83D;
	private static final int COLOR_STAR_MISSING = 0xFFB0B0B0;
	private static final int COLOR_OUTLINE = 0xFF2B2B2B;
	private static final int COLOR_SLOT = 0x60FFD83D;
	private static final int COLOR_SLOT_MISSING = 0x50FFFFFF;
	private static final int SLOT_SIZE = 16;

	private static final FavoriteStore STORE = new FavoriteStore(FabricLoader.getInstance().getConfigDir().resolve("easy-sort-favorites.json"));

	private ClientFavorites() {
	}

	private static FavoriteSlots current() {
		Minecraft minecraft = Minecraft.getInstance();
		ServerData server = minecraft.getCurrentServer();
		return STORE.forWorld(PlayerFavorites.worldKey(minecraft.getSingleplayerServer(), server == null ? null : server.ip));
	}

	/** One bit per inventory slot that holds its favorite right now. */
	public static long protectedSlots() {
		return PlayerFavorites.protectedSlots(current(), Minecraft.getInstance().player.getInventory());
	}

	public static boolean isProtected(Screen screen, Slot slot) {
		int index = inventorySlot(screen, slot);
		return index >= 0 && current().isProtected(index, PlayerFavorites.itemId(slot.getItem()));
	}

	public static void toggle(Screen screen, Slot slot) {
		int index = inventorySlot(screen, slot);
		if (index >= 0 && current().toggle(index, PlayerFavorites.itemId(slot.getItem()))) {
			STORE.save();
		}
	}

	private static int inventorySlot(Screen screen, Slot slot) {
		boolean creativeInventoryTab = screen instanceof CreativeModeInventoryScreen
				&& CreativeModeInventoryScreenAccessor.easysort$getSelectedTab().getType() == CreativeModeTab.Type.INVENTORY;
		return PlayerFavorites.inventorySlot(slot, Minecraft.getInstance().player, creativeInventoryTab);
	}

	/**
	 * Marks every favorite slot with a star. Favorite mode also tints them, and
	 * shows the ones whose item is somewhere else in gray.
	 */
	public static void extractMarkers(GuiGraphicsExtractor graphics, Screen screen, AbstractContainerMenu menu,
			boolean favoriteMode) {
		FavoriteSlots favorites = current();
		if (favorites.isEmpty()) {
			return;
		}
		for (Slot slot : menu.slots) {
			int index = slot.isActive() ? inventorySlot(screen, slot) : PlayerFavorites.NOT_AN_INVENTORY_SLOT;
			if (index < 0 || !favorites.hasFavorite(index)) {
				continue;
			}
			boolean present = favorites.isProtected(index, PlayerFavorites.itemId(slot.getItem()));
			if (favoriteMode) {
				graphics.fill(slot.x, slot.y, slot.x + SLOT_SIZE, slot.y + SLOT_SIZE, present ? COLOR_SLOT : COLOR_SLOT_MISSING);
			}
			if (present || favoriteMode) {
				extractStar(graphics, slot.x, slot.y, 1, COLOR_OUTLINE);
				extractStar(graphics, slot.x, slot.y, 0, present ? COLOR_STAR : COLOR_STAR_MISSING);
			}
		}
	}

	private static void extractStar(GuiGraphicsExtractor graphics, int left, int top, int grow, int color) {
		for (int y = 0; y < FavoriteMarker.SIZE; y++) {
			for (int x = 0; x < FavoriteMarker.SIZE; x++) {
				if (FavoriteMarker.isFilled(x, y)) {
					graphics.fill(left + x - grow, top + y - grow, left + x + 1 + grow, top + y + 1 + grow, color);
				}
			}
		}
	}
}
