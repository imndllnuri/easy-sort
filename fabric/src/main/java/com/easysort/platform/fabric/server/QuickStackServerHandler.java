package com.easysort.platform.fabric.server;

import com.easysort.platform.common.ContainerAdapter;
import com.easysort.platform.common.MenuContainers;
import com.easysort.platform.fabric.network.QuickStackPayload;
import com.easysort.platform.fabric.network.QuickStackProtectedPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

public final class QuickStackServerHandler {

	private QuickStackServerHandler() {
	}

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(QuickStackPayload.TYPE, (payload, context) ->
				context.server().execute(() -> handle(context.player(), payload.containerId(), 0)));
		ServerPlayNetworking.registerGlobalReceiver(QuickStackProtectedPayload.TYPE, (payload, context) ->
				context.server().execute(() -> handle(context.player(), payload.containerId(), payload.protectedSlots())));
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
