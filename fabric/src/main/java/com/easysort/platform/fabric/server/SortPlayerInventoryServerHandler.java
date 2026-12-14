package com.easysort.platform.fabric.server;

import com.easysort.core.sort.SortKey;
import com.easysort.platform.common.ContainerAdapter;
import com.easysort.platform.common.MenuContainers;
import com.easysort.platform.fabric.network.SortPlayerInventoryPayload;
import com.easysort.platform.fabric.network.SortPlayerInventoryProtectedPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public final class SortPlayerInventoryServerHandler {

	private SortPlayerInventoryServerHandler() {
	}

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(SortPlayerInventoryPayload.TYPE, (payload, context) ->
				context.server().execute(() -> handle(context.player(), payload.primarySortKey(), 0)));
		ServerPlayNetworking.registerGlobalReceiver(SortPlayerInventoryProtectedPayload.TYPE, (payload, context) ->
				context.server().execute(() -> handle(context.player(), payload.primarySortKey(), payload.protectedSlots())));
	}

	private static void handle(ServerPlayer player, SortKey primarySortKey, long protectedSlots) {
		if (!MenuContainers.canPlayerInteract(player)) {
			return;
		}
		ContainerAdapter.sortPlayerInventory(player.getInventory(), primarySortKey, protectedSlots);
		player.containerMenu.broadcastFullState();
	}
}
