package com.easysort.platform.common;

import com.easysort.core.favorite.FavoriteSlots;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;

/** Connects {@link FavoriteSlots} to a real player inventory and its menu slots. */
public final class PlayerFavorites {

	public static final int NOT_AN_INVENTORY_SLOT = -1;

	private PlayerFavorites() {
	}

	/** Null for an empty stack. */
	public static String itemId(ItemStack stack) {
		return stack.isEmpty() ? null : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
	}

	/** The opposite of {@link #itemId}. Empty when the item no longer exists, e.g. its mod was removed. */
	public static ItemStack itemStack(String itemId) {
		return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.tryParse(itemId)));
	}

	/** The slots that hold their favorite right now, one bit per inventory slot. */
	public static long protectedSlots(FavoriteSlots favorites, Inventory inventory) {
		long slots = 0;
		for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
			if (favorites.isProtected(i, itemId(inventory.getItem(i)))) {
				slots |= 1L << i;
			}
		}
		return slots;
	}

	/**
	 * Which of the 36 hotbar + main inventory slots a menu slot shows, or
	 * {@link #NOT_AN_INVENTORY_SLOT} for anything else (chest, armor, offhand, ...).
	 *
	 * @param wrapsInventoryMenu true for the creative screen's Inventory tab: its
	 *     slots report their position in the survival inventory menu instead of
	 *     their position in the inventory
	 */
	public static int inventorySlot(Slot slot, Player player, boolean wrapsInventoryMenu) {
		if (slot == null || slot.container != player.getInventory()) {
			return NOT_AN_INVENTORY_SLOT;
		}
		int index = slot.getContainerSlot();
		if (wrapsInventoryMenu) {
			index = player.inventoryMenu.slots.get(index).getContainerSlot();
		}
		return index >= 0 && index < Inventory.INVENTORY_SIZE ? index : NOT_AN_INVENTORY_SLOT;
	}

	/**
	 * Name under which a world's favorites are saved.
	 *
	 * @param singleplayerServer null when playing on a server
	 * @param serverAddress null in singleplayer, or when unknown
	 */
	public static String worldKey(MinecraftServer singleplayerServer, String serverAddress) {
		if (singleplayerServer != null) {
			return "world:" + singleplayerServer.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName();
		}
		return "server:" + (serverAddress == null ? "unknown" : serverAddress);
	}
}
