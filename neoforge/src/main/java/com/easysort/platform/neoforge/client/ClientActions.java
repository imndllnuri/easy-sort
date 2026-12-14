package com.easysort.platform.neoforge.client;

import com.easysort.core.action.EasySortAction;
import com.easysort.platform.common.MenuContainers;
import com.easysort.platform.neoforge.client.config.EasySortClientConfig;
import com.easysort.platform.neoforge.client.screen.EasySortConfigScreen;
import com.easysort.platform.neoforge.network.QuickStackPayload;
import com.easysort.platform.neoforge.network.RestockPayload;
import com.easysort.platform.neoforge.network.SortContainerPayload;
import com.easysort.platform.neoforge.network.SortPlayerInventoryPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** What each action does on the client. Shared by the buttons and the key bindings. */
public final class ClientActions {

	private ClientActions() {
	}

	public static boolean isAvailable(EasySortAction action, AbstractContainerMenu menu) {
		return !action.needsContainer() || MenuContainers.isSupported(menu);
	}

	public static void perform(EasySortAction action, Screen screen, AbstractContainerMenu menu) {
		switch (action) {
			case SORT_CONTAINER -> ClientPacketDistributor.sendToServer(
					new SortContainerPayload(menu.containerId, EasySortClientConfig.getPrimarySortKey()));
			case QUICK_STACK -> ClientPacketDistributor.sendToServer(new QuickStackPayload(menu.containerId));
			case RESTOCK -> ClientPacketDistributor.sendToServer(new RestockPayload(menu.containerId));
			case SETTINGS -> Minecraft.getInstance().setScreen(new EasySortConfigScreen(screen));
			case SORT_INVENTORY -> ClientPacketDistributor.sendToServer(
					new SortPlayerInventoryPayload(EasySortClientConfig.getPrimarySortKey()));
		}
	}

	/**
	 * Called when the player closes a container screen, before the close packet is
	 * sent: the server only sorts a container that is still open. Nothing else
	 * (hoppers, other players, opening a chest) ever gets here.
	 */
	public static void onContainerClosing(Screen screen, AbstractContainerMenu menu) {
		if (EasySortClientConfig.isAutoSortOnClose() && MenuContainers.isSupported(menu)) {
			perform(EasySortAction.SORT_CONTAINER, screen, menu);
		}
	}
}
