package com.easysort.platform.common;

import com.easysort.core.favorite.FavoriteSlots;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.storage.LevelResource;

import java.util.HashMap;
import java.util.Map;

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

	private static final String TAG_KEY = "easysort:favorite";
	private static final int MAX_TAG_LENGTH = 36;

	/** The tag naming this exact item, or null. */
	public static String tag(ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		return data == null ? null : data.copyTag().getStringOr(TAG_KEY, null);
	}

	/**
	 * Only items with durability: swords, tools, armor. A tag would stop torches from
	 * stacking, and a used-up totem or potion could never be refilled by a spare.
	 */
	public static boolean canTag(ItemStack stack) {
		return !stack.isEmpty() && stack.isDamageableItem();
	}

	/**
	 * Writes a tag on the item in a slot. Does nothing for an item that already has one,
	 * since a favorite may be waiting for that. Checks everything, as the server gets
	 * the slot and tag from the client.
	 */
	public static void addTag(Inventory inventory, int slot, String tag) {
		if (slot < 0 || slot >= Inventory.INVENTORY_SIZE || tag.isEmpty() || tag.length() > MAX_TAG_LENGTH) {
			return;
		}
		ItemStack stack = inventory.getItem(slot);
		if (canTag(stack) && tag(stack) == null) {
			CustomData.update(DataComponents.CUSTOM_DATA, stack, data -> data.putString(TAG_KEY, tag));
		}
	}

	/** Whether the stack, sitting in that slot, is the slot's favorite. */
	public static boolean isProtected(FavoriteSlots favorites, int slot, ItemStack stack) {
		return favorites.isProtected(slot, itemId(stack), tag(stack));
	}

	/** How many of each item the player has, including what is on the cursor. */
	public static Map<String, Integer> itemCounts(Inventory inventory, ItemStack carried) {
		Map<String, Integer> counts = new HashMap<>();
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			add(counts, inventory.getItem(i));
		}
		add(counts, carried);
		return counts;
	}

	private static void add(Map<String, Integer> counts, ItemStack stack) {
		if (!stack.isEmpty()) {
			counts.merge(itemId(stack), stack.getCount(), Integer::sum);
		}
	}

	/** The slots that hold their favorite right now, one bit per inventory slot. */
	public static long protectedSlots(FavoriteSlots favorites, Inventory inventory) {
		long slots = 0;
		for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
			if (isProtected(favorites, i, inventory.getItem(i))) {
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
