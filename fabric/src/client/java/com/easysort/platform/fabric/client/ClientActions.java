package com.easysort.platform.fabric.client;

import com.easysort.core.action.EasySortAction;
import com.easysort.platform.common.MenuContainers;
import com.easysort.platform.fabric.client.config.EasySortClientConfig;
import com.easysort.platform.fabric.client.screen.EasySortConfigScreen;
import com.easysort.platform.fabric.network.QuickStackPayload;
import com.easysort.platform.fabric.network.RestockPayload;
import com.easysort.platform.fabric.network.SortContainerPayload;
import com.easysort.platform.fabric.network.SortPlayerInventoryPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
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
			case QUICK_STACK -> ClientPlayNetworking.send(new QuickStackPayload(menu.containerId));
			case RESTOCK -> ClientPlayNetworking.send(new RestockPayload(menu.containerId));
			case SETTINGS -> Minecraft.getInstance().setScreenAndShow(new EasySortConfigScreen(screen));
			case SORT_INVENTORY -> ClientPlayNetworking.send(
					new SortPlayerInventoryPayload(EasySortClientConfig.getPrimarySortKey()));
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
