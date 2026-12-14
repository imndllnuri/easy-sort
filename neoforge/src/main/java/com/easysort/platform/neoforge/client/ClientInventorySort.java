package com.easysort.platform.neoforge.client;

import com.easysort.core.config.SortConfig;
import com.easysort.core.sort.SortKey;
import com.easysort.platform.common.ContainerAdapter;
import com.easysort.platform.neoforge.client.config.EasySortClientConfig;
import com.easysort.platform.neoforge.network.SortPlayerInventoryPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** "Sort my own inventory", shared by the button and the key binding. */
public final class ClientInventorySort {

	private ClientInventorySort() {
	}

	/**
	 * The creative inventory is controlled by the client: it tells the server what is
	 * in a slot, but only for slots that changed since the last time it did. A sort by
	 * the server goes unnoticed there, so taking an item from its new slot left a copy
	 * behind on the server, and the item on the cursor, which the server does not know
	 * about, was deleted. So sort here and report it like any other creative click.
	 */
	public static void perform(Screen screen) {
		SortKey sortKey = EasySortClientConfig.getPrimarySortKey();
		if (screen instanceof CreativeModeInventoryScreen) {
			LocalPlayer player = Minecraft.getInstance().player;
			// Main storage only, like the server: never the hotbar, armor or offhand.
			ContainerAdapter.sort(player.getInventory(), Inventory.SELECTION_SIZE, Inventory.INVENTORY_SIZE,
					SortConfig.withPrimary(sortKey));
			player.inventoryMenu.broadcastChanges();
		} else {
			ClientPacketDistributor.sendToServer(new SortPlayerInventoryPayload(sortKey));
		}
	}
}
