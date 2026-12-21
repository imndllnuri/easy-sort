package com.easysort.platform.neoforge.client;

import com.easysort.platform.common.desk.DeskMenu;
import com.easysort.core.action.AddonAction;
import com.easysort.core.action.EasySortAction;
import com.easysort.core.favorite.FavoriteSlots;
import com.easysort.core.sort.SortKey;
import com.easysort.core.talent.Talent;
import com.easysort.platform.common.ClientTalents;
import com.easysort.platform.common.FavoriteModeScreen;
import com.easysort.platform.common.MenuContainers;
import com.easysort.platform.common.PlayerFavorites;
import com.easysort.platform.common.PlayerInventoryActions;
import com.easysort.platform.neoforge.client.config.EasySortClientConfig;
import com.easysort.platform.neoforge.client.screen.EasySortConfigScreen;
import com.easysort.platform.neoforge.network.KeepFullPayload;
import com.easysort.platform.neoforge.network.QuickStackPayload;
import com.easysort.platform.neoforge.network.QuickStackWithFavoritesPayload;
import com.easysort.platform.neoforge.network.RestockPayload;
import com.easysort.platform.neoforge.network.RestockWithFavoritesPayload;
import com.easysort.platform.neoforge.network.SortContainerPayload;
import com.easysort.platform.neoforge.network.SortPlayerInventoryPayload;
import com.easysort.platform.neoforge.network.SortPlayerInventoryWithFavoritesPayload;
import com.easysort.platform.neoforge.network.TaggedFavoritesPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.inventory.AbstractContainerMenu;

import java.util.Map;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** What each action does on the client. Shared by the buttons and the key bindings. */
public final class ClientActions {

	private ClientActions() {
	}

	public static boolean isAvailable(EasySortAction action, AbstractContainerMenu menu) {
		// The Scribing Desk shows no inventory, so no key does anything on it.
		if (menu instanceof DeskMenu) {
			return false;
		}
		return !action.needsContainer() || MenuContainers.isSupported(menu);
	}

	public static void perform(EasySortAction action, Screen screen, AbstractContainerMenu menu) {
		// Locked buttons cannot be pressed, but keys can.
		if (!ClientTalents.canUse(action)) {
			Minecraft.getInstance().player.sendSystemMessage(ClientTalents.lockReason(action));
			return;
		}
		SortKey sortKey = EasySortClientConfig.getPrimarySortKey();
		FavoriteSlots favorites = ClientFavorites.current();
		switch (action) {
			case SORT_CONTAINER -> ClientPacketDistributor.sendToServer(new SortContainerPayload(menu.containerId, sortKey));
			case QUICK_STACK -> sendWithFavorites(new TaggedFavoritesPayload(action, menu.containerId, sortKey, favorites),
					new QuickStackPayload(menu.containerId),
					new QuickStackWithFavoritesPayload(menu.containerId, favorites), true);
			case RESTOCK -> sendWithFavorites(new TaggedFavoritesPayload(action, menu.containerId, sortKey, favorites),
					new RestockPayload(menu.containerId),
					new RestockWithFavoritesPayload(menu.containerId, favorites), false);
			case TAKE_ALL, DEPOSIT_ALL -> {
				if (Minecraft.getInstance().getConnection().hasChannel(TaggedFavoritesPayload.TYPE)) {
					ClientPacketDistributor.sendToServer(new TaggedFavoritesPayload(action, menu.containerId, sortKey, favorites));
				} else {
					Minecraft.getInstance().player.sendSystemMessage(Component.translatable("easy-sort.transfer.old_server"));
				}
			}
			case SETTINGS -> Minecraft.getInstance().setScreenAndShow(new EasySortConfigScreen(screen));
			case SORT_INVENTORY -> {
				if (screen instanceof CreativeModeInventoryScreen) {
					sortCreativeInventory(sortKey, favorites);
				} else {
					sendWithFavorites(new TaggedFavoritesPayload(action, menu.containerId, sortKey, favorites),
							new SortPlayerInventoryPayload(sortKey),
							new SortPlayerInventoryWithFavoritesPayload(sortKey, favorites), true);
				}
			}
			case FAVORITES -> ((FavoriteModeScreen) screen).easysort$toggleFavoriteMode();
			case NEXT_FAVORITE_PROFILE -> ClientFavorites.switchProfile(1);
		}
	}

	public static boolean isAvailable(AddonAction action, AbstractContainerMenu menu) {
		if (menu instanceof DeskMenu) {
			return false;
		}
		return !action.needsContainer() || MenuContainers.isSupported(menu);
	}

	/** A button or key of an add-on: the server runs it, after checking the talent and the screen again. */
	public static void performAddon(AddonAction action, AbstractContainerMenu menu) {
		if (!ClientTalents.canUse(action)) {
			Minecraft.getInstance().player.sendSystemMessage(ClientTalents.lockReason(action));
			return;
		}
		if (Minecraft.getInstance().getConnection().hasChannel(com.easysort.platform.neoforge.network.AddonActionPayload.TYPE)) {
			ClientPacketDistributor.sendToServer(new com.easysort.platform.neoforge.network.AddonActionPayload(action.id(), menu.containerId));
		}
	}

	/** Keys of add-on actions that also work while playing, with no screen open. */
	public static void addonKeysInGame(java.util.Map<AddonAction, net.minecraft.client.KeyMapping> keys) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.gui.screen() != null) {
			return;
		}
		keys.forEach((action, key) -> {
			while (action.inGame() && key.consumeClick()) {
				performAddon(action, mc.player.inventoryMenu);
			}
		});
	}

	/**
	 * The creative inventory is controlled by the client: it tells the server what is
	 * in a slot, but only for slots that changed since the last time it did. A sort by
	 * the server goes unnoticed there, so taking an item from its new slot left a copy
	 * behind on the server, and the item on the cursor, which the server does not know
	 * about, was deleted. So sort here and report it like any other creative click.
	 */
	private static void sortCreativeInventory(SortKey sortKey, FavoriteSlots favorites) {
		LocalPlayer player = Minecraft.getInstance().player;
		PlayerInventoryActions.sort(player.getInventory(), sortKey, favorites);
		player.inventoryMenu.broadcastChanges();
	}

	/**
	 * Servers older than 1.6.0 only know the plain request.
	 *
	 * @param movesFavorites whether the plain request could move a favorite out of its
	 *     slot. If so, do nothing on such a server while there is one to protect.
	 */
	private static void sendWithFavorites(TaggedFavoritesPayload tagged, CustomPacketPayload plain,
			CustomPacketPayload payload, boolean movesFavorites) {
		// A server that does not know tags and numbers gets item ids only.
		boolean needsNewFormat = ClientFavorites.current().hasTags() || !ClientFavorites.current().keepCounts().isEmpty();
		if (needsNewFormat && Minecraft.getInstance().getConnection().hasChannel(TaggedFavoritesPayload.TYPE)) {
			ClientPacketDistributor.sendToServer(tagged);
			return;
		}
		if (!ClientFavorites.current().isEmpty() && Minecraft.getInstance().getConnection().hasChannel(payload)) {
			ClientPacketDistributor.sendToServer(payload);
		} else if (movesFavorites && ClientFavorites.anyInPlace()) {
			Minecraft.getInstance().player.sendSystemMessage(Component.translatable("easy-sort.favorites.old_server"));
		} else {
			ClientPacketDistributor.sendToServer(plain);
		}
	}

	/**
	 * Called when the player closes a container screen, before the close packet is
	 * sent: the server only sorts a container that is still open. Nothing else
	 * (hoppers, other players, opening a chest) ever gets here.
	 */
	public static void onContainerClosing(Screen screen, AbstractContainerMenu menu, Map<String, Integer> countsAtOpen) {
		// Before auto-sort, so what it takes is gone before the container is sorted.
		refillKeptSlots(menu, countsAtOpen);
		if (ClientTalents.has(Talent.AUTO_SORT) && EasySortClientConfig.isAutoSortOnClose() && MenuContainers.isSupported(menu)) {
			perform(EasySortAction.SORT_CONTAINER, screen, menu);
		}
	}

	private static int sinceAutoSort;

	/**
	 * Sorts the inventory now and then when the player asked for it: only with no screen open, so
	 * nothing moves under the player's hand, and never faster than the chosen time.
	 */
	public static void autoSortTick() {
		Minecraft minecraft = Minecraft.getInstance();
		int seconds = EasySortClientConfig.getAutoSortSeconds();
		if (seconds <= 0 || minecraft.player == null || minecraft.gui.screen() != null || !ClientTalents.has(Talent.AUTO_SORT)) {
			sinceAutoSort = 0;
			return;
		}
		if (minecraft.getConnection() == null || !minecraft.getConnection().hasChannel(SortPlayerInventoryPayload.TYPE)) {
			return;
		}
		if (++sinceAutoSort >= seconds * 20) {
			sinceAutoSort = 0;
			perform(EasySortAction.SORT_INVENTORY, null, minecraft.player.inventoryMenu);
		}
	}

	/** An item the player has more of than when the container was opened was taken by hand. */
	private static void refillKeptSlots(AbstractContainerMenu menu, Map<String, Integer> countsAtOpen) {
		if (!MenuContainers.canRefillFrom(menu) || countsAtOpen == null) {
			return;
		}
		Map<String, Integer> counts = PlayerFavorites.itemCounts(Minecraft.getInstance().player.getInventory(), menu.getCarried());
		FavoriteSlots wanted = ClientFavorites.current()
				.autoRefillOnly(itemId -> counts.getOrDefault(itemId, 0) <= countsAtOpen.getOrDefault(itemId, 0));
		if (!wanted.isEmpty() && Minecraft.getInstance().getConnection().hasChannel(KeepFullPayload.TYPE)) {
			ClientPacketDistributor.sendToServer(new KeepFullPayload(menu.containerId, wanted));
		}
	}
}
