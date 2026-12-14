package com.easysort.platform.fabric.client;

import com.easysort.core.action.EasySortAction;
import com.easysort.core.sort.SortKey;
import com.easysort.platform.common.ContainerAdapter;
import com.easysort.platform.common.FavoriteModeScreen;
import com.easysort.platform.common.MenuContainers;
import com.easysort.platform.fabric.client.config.EasySortClientConfig;
import com.easysort.platform.fabric.client.screen.EasySortConfigScreen;
import com.easysort.platform.fabric.network.QuickStackPayload;
import com.easysort.platform.fabric.network.QuickStackProtectedPayload;
import com.easysort.platform.fabric.network.RestockPayload;
import com.easysort.platform.fabric.network.SortContainerPayload;
import com.easysort.platform.fabric.network.SortPlayerInventoryPayload;
import com.easysort.platform.fabric.network.SortPlayerInventoryProtectedPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** What each action does on the client. Shared by the buttons and the key bindings. */
public final class ClientActions {

	private ClientActions() {
	}

	public static boolean isAvailable(EasySortAction action, AbstractContainerMenu menu) {
		return !action.needsContainer() || MenuContainers.isSupported(menu);
	}

	public static void perform(EasySortAction action, Screen screen, AbstractContainerMenu menu) {
		switch (action) {
			case SORT_CONTAINER -> ClientPlayNetworking.send(
					new SortContainerPayload(menu.containerId, EasySortClientConfig.getPrimarySortKey()));
			case QUICK_STACK -> {
				long protectedSlots = ClientFavorites.protectedSlots();
				sendKeepingFavorites(protectedSlots, new QuickStackPayload(menu.containerId),
						new QuickStackProtectedPayload(menu.containerId, protectedSlots));
			}
			case RESTOCK -> ClientPlayNetworking.send(new RestockPayload(menu.containerId));
			case SETTINGS -> Minecraft.getInstance().setScreenAndShow(new EasySortConfigScreen(screen));
			case SORT_INVENTORY -> {
				long protectedSlots = ClientFavorites.protectedSlots();
				SortKey sortKey = EasySortClientConfig.getPrimarySortKey();
				if (screen instanceof CreativeModeInventoryScreen) {
					sortCreativeInventory(sortKey, protectedSlots);
					return;
				}
				sendKeepingFavorites(protectedSlots, new SortPlayerInventoryPayload(sortKey),
						new SortPlayerInventoryProtectedPayload(sortKey, protectedSlots));
			}
			case FAVORITES -> ((FavoriteModeScreen) screen).easysort$toggleFavoriteMode();
		}
	}

	/**
	 * The creative inventory is controlled by the client: it tells the server what is
	 * in a slot, but only for slots that changed since the last time it did. A sort by
	 * the server goes unnoticed there, so taking an item from its new slot left a copy
	 * behind on the server, and the item on the cursor, which the server does not know
	 * about, was deleted. So sort here and report it like any other creative click.
	 */
	private static void sortCreativeInventory(SortKey sortKey, long protectedSlots) {
		LocalPlayer player = Minecraft.getInstance().player;
		ContainerAdapter.sortPlayerInventory(player.getInventory(), sortKey, protectedSlots);
		player.inventoryMenu.broadcastChanges();
	}

	/**
	 * Servers older than 1.6.0 only know the plain request, which is fine as long as
	 * there is nothing to protect. Otherwise do nothing rather than move a favorite.
	 */
	private static void sendKeepingFavorites(long protectedSlots, CustomPacketPayload plain, CustomPacketPayload payload) {
		if (protectedSlots == 0) {
			ClientPlayNetworking.send(plain);
		} else if (ClientPlayNetworking.canSend(payload.type())) {
			ClientPlayNetworking.send(payload);
		} else {
			Minecraft.getInstance().player.sendSystemMessage(Component.translatable("easy-sort.favorites.old_server"));
		}
	}

	/**
	 * Called when the player closes a container screen, before the close packet is
	 * sent: the server only sorts a container that is still open. Nothing else
	 * (hoppers, other players, opening a chest) ever gets here.
	 * Skipped on servers without Easy Sort, since nobody asked for this by
	 * pressing something.
	 */
	public static void onContainerClosing(Screen screen, AbstractContainerMenu menu) {
		if (EasySortClientConfig.isAutoSortOnClose() && MenuContainers.isSupported(menu)
				&& ClientPlayNetworking.canSend(SortContainerPayload.TYPE)) {
			perform(EasySortAction.SORT_CONTAINER, screen, menu);
		}
	}
}
