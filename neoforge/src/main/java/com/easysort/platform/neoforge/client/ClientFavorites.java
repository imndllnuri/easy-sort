package com.easysort.platform.neoforge.client;

import com.easysort.core.favorite.FavoriteMarker;
import com.easysort.core.favorite.FavoriteProfiles;
import com.easysort.core.favorite.FavoriteSlots;
import com.easysort.core.favorite.FavoriteStore;
import com.easysort.core.talent.Talent;
import com.easysort.platform.common.ClientTalents;
import com.easysort.platform.common.PlayerFavorites;
import com.easysort.platform.neoforge.mixin.client.CreativeModeInventoryScreenAccessor;
import com.easysort.platform.neoforge.network.TagFavoritePayload;
import net.minecraft.world.item.ItemStack;
import java.util.UUID;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.fml.loading.FMLPaths;

/** The favorites of the world or server being played, and how they look on screen. */
public final class ClientFavorites {

	private static final int COLOR_STAR = 0xFFFFD83D;
	private static final int COLOR_STAR_MISSING = 0xFFB0B0B0;
	private static final int COLOR_OUTLINE = 0xFF2B2B2B;
	private static final int COLOR_SLOT = 0xFF3F7D46;
	private static final int COLOR_HOLOGRAM_VEIL = 0x783F7D46;
	private static final int COLOR_MODE_FRAME = 0xFF6BFF7A;
	private static final int SLOT_SIZE = 16;

	private static final FavoriteStore STORE = new FavoriteStore(FMLPaths.CONFIGDIR.get().resolve("easy-sort-favorites.json"));

	private ClientFavorites() {
	}

	/** The profile in use, without the parts the player has not learned. For reading. */
	public static FavoriteSlots current() {
		return stored().restrictedTo(ClientTalents.has(Talent.FAVORITES), ClientTalents.has(Talent.EXACT_ITEM),
				ClientTalents.has(Talent.KEEP_FULL), ClientTalents.maxStars());
	}

	/** Everything saved for the profile in use, for changing it. */
	private static FavoriteSlots stored() {
		return profiles().current(ClientTalents.maxProfiles());
	}

	public static int profileNumber() {
		return profiles().number(ClientTalents.maxProfiles());
	}

	public static void switchProfile(int steps) {
		profiles().switchBy(steps, ClientTalents.maxProfiles());
		STORE.save();
	}

	private static FavoriteProfiles profiles() {
		Minecraft minecraft = Minecraft.getInstance();
		ServerData server = minecraft.getCurrentServer();
		return STORE.forWorld(PlayerFavorites.worldKey(minecraft.getSingleplayerServer(), server == null ? null : server.ip));
	}

	/** Whether any inventory slot holds its favorite right now. */
	public static boolean anyInPlace() {
		return PlayerFavorites.protectedSlots(current(), Minecraft.getInstance().player.getInventory()) != 0;
	}

	/** Whether the selected hotbar slot holds its favorite right now. */
	public static boolean isHeldItemProtected(LocalPlayer player) {
		Inventory inventory = player.getInventory();
		int slot = inventory.getSelectedSlot();
		return PlayerFavorites.isProtected(current(), slot, inventory.getItem(slot));
	}

	public static boolean isProtected(Screen screen, Slot slot) {
		int index = inventorySlot(screen, slot);
		return index >= 0 && PlayerFavorites.isProtected(current(), index, slot.getItem());
	}

	public static void toggle(Screen screen, Slot slot) {
		int index = inventorySlot(screen, slot);
		if (index < 0 || !ClientTalents.has(Talent.FAVORITES)) {
			return;
		}
		ItemStack stack = slot.getItem();
		FavoriteSlots favorites = stored();
		String itemId = PlayerFavorites.itemId(stack);
		String tag = PlayerFavorites.tag(stack);
		boolean roomForStar = current().favoriteItemId(index) != null || current().size() < ClientTalents.maxStars();
		if (tag == null && roomForStar && ClientTalents.has(Talent.EXACT_ITEM) && PlayerFavorites.canTag(stack) && !PlayerFavorites.isProtected(favorites, index, stack)) {
			tag = addTag(screen, index);
		}
		// Looked up in what is visible: a paused star must not be removed by an unseen click.
		boolean newStar = itemId != null && current().favoriteItemId(index) == null;
		if (newStar && current().size() >= ClientTalents.maxStars()) {
			Minecraft.getInstance().player.sendSystemMessage(
					Component.translatable("easy-sort.talent.star_limit", ClientTalents.maxStars()));
			return;
		}
		if (favorites.toggle(index, itemId, tag)) {
			STORE.save();
		}
	}

	/**
	 * Tags the item in an inventory slot. The creative inventory is controlled by the
	 * client (see ClientActions), so there the client writes it. Elsewhere the server does.
	 *
	 * @return the new tag, or null when the server cannot write one
	 */
	private static String addTag(Screen screen, int index) {
		String tag = UUID.randomUUID().toString();
		if (screen instanceof CreativeModeInventoryScreen) {
			LocalPlayer player = Minecraft.getInstance().player;
			PlayerFavorites.addTag(player.getInventory(), index, tag);
			player.inventoryMenu.broadcastChanges();
		} else if (Minecraft.getInstance().getConnection().hasChannel(TagFavoritePayload.TYPE)) {
			ClientPacketDistributor.sendToServer(new TagFavoritePayload(index, tag));
		} else {
			return null;
		}
		return tag;
	}

	/** The inventory slot shown by this menu slot, if it can be kept full. Otherwise -1. */
	public static int keepFullSlot(Screen screen, Slot slot) {
		int index = inventorySlot(screen, slot);
		return index >= 0 && ClientTalents.has(Talent.KEEP_FULL) && maxKeepCount(index) > 1 ? index : -1;
	}

	/** The stack size of the slot's favorite, or 0 without one. */
	public static int maxKeepCount(int index) {
		String itemId = current().favoriteItemId(index);
		return itemId == null ? 0 : PlayerFavorites.itemStack(itemId).getMaxStackSize();
	}

	/** A full stack without auto refill is the normal behavior, so no number is saved. */
	public static void setKeepFull(int index, int count, boolean autoRefill) {
		stored().setKeepCount(index, autoRefill || count < maxKeepCount(index) ? count : 0);
		stored().setAutoRefill(index, autoRefill);
		STORE.save();
	}

	private static int inventorySlot(Screen screen, Slot slot) {
		boolean creativeInventoryTab = screen instanceof CreativeModeInventoryScreen
				&& CreativeModeInventoryScreenAccessor.easysort$getSelectedTab().getType() == CreativeModeTab.Type.INVENTORY;
		return PlayerFavorites.inventorySlot(slot, Minecraft.getInstance().player, creativeInventoryTab);
	}

	/**
	 * Drawn before the items, so they keep their own colors and counts: green behind
	 * each favorite, and a faded hologram of the missing item in an empty slot. A slot
	 * in use by something else looks normal, except in favorite mode, which frames
	 * every favorite.
	 */
	public static void extractBackgrounds(GuiGraphicsExtractor graphics, Screen screen, AbstractContainerMenu menu,
			boolean favoriteMode) {
		forEachFavorite(screen, menu, (slot, favorite, present) -> {
			int right = slot.x + SLOT_SIZE;
			int bottom = slot.y + SLOT_SIZE;
			if (present || !slot.hasItem()) {
				graphics.fill(slot.x, slot.y, right, bottom, COLOR_SLOT);
			}
			if (!slot.hasItem()) {
				graphics.fakeItem(PlayerFavorites.itemStack(favorite), slot.x, slot.y);
				graphics.fill(slot.x, slot.y, right, bottom, COLOR_HOLOGRAM_VEIL);
			}
			if (favoriteMode) {
				graphics.outline(slot.x, slot.y, SLOT_SIZE, SLOT_SIZE, COLOR_MODE_FRAME);
			}
		});
	}

	/** Drawn after the items: a gold star on each favorite, gray while its item is missing. */
	public static void extractStars(GuiGraphicsExtractor graphics, Screen screen, AbstractContainerMenu menu,
			boolean favoriteMode) {
		forEachFavorite(screen, menu, (slot, favorite, present) -> {
			if (present || favoriteMode || !slot.hasItem()) {
				extractStar(graphics, slot.x, slot.y, 1, COLOR_OUTLINE);
				extractStar(graphics, slot.x, slot.y, 0, present ? COLOR_STAR : COLOR_STAR_MISSING);
			}
		});
	}

	private static void forEachFavorite(Screen screen, AbstractContainerMenu menu, FavoriteSlotConsumer consumer) {
		FavoriteSlots favorites = current();
		if (favorites.isEmpty()) {
			return;
		}
		for (Slot slot : menu.slots) {
			int index = slot.isActive() ? inventorySlot(screen, slot) : PlayerFavorites.NOT_AN_INVENTORY_SLOT;
			String favorite = index < 0 ? null : favorites.favoriteItemId(index);
			if (favorite != null) {
				consumer.accept(slot, favorite, PlayerFavorites.isProtected(favorites, index, slot.getItem()));
			}
		}
	}

	@FunctionalInterface
	private interface FavoriteSlotConsumer {
		void accept(Slot slot, String favoriteItemId, boolean present);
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
