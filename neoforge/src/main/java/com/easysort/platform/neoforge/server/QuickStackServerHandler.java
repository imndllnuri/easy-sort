package com.easysort.platform.neoforge.server;

import com.easysort.platform.common.ContainerAdapter;
import com.easysort.platform.common.MenuContainers;
import com.easysort.platform.neoforge.network.QuickStackPayload;
import com.easysort.platform.neoforge.network.QuickStackProtectedPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class QuickStackServerHandler {

	private QuickStackServerHandler() {
	}

	public static void handle(QuickStackPayload payload, IPayloadContext context) {
		handle((ServerPlayer) context.player(), payload.containerId(), 0);
	}

	public static void handle(QuickStackProtectedPayload payload, IPayloadContext context) {
		handle((ServerPlayer) context.player(), payload.containerId(), payload.protectedSlots());
	}

	private static void handle(ServerPlayer player, int containerId, long protectedSlots) {
		if (!MenuContainers.canPlayerInteract(player)) {
			return;
		}
		AbstractContainerMenu menu = player.containerMenu;
		if (menu.containerId != containerId) {
			return;
		}
		if (!MenuContainers.isSupported(menu)) {
			return;
		}

		ContainerAdapter.quickStack(player.getInventory(), 0, Inventory.INVENTORY_SIZE, protectedSlots,
				MenuContainers.extractContainer(menu));
		menu.broadcastFullState();
	}
}
