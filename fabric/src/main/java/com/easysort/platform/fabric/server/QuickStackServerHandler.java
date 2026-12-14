package com.easysort.platform.fabric.server;

import com.easysort.core.favorite.FavoriteSlots;
import com.easysort.platform.common.MenuContainers;
import com.easysort.platform.common.PlayerInventoryActions;
import com.easysort.platform.fabric.network.QuickStackPayload;
import com.easysort.platform.fabric.network.QuickStackWithFavoritesPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;

public final class QuickStackServerHandler {

	private QuickStackServerHandler() {
	}

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(QuickStackPayload.TYPE, (payload, context) ->
				context.server().execute(() -> handle(context.player(), payload.containerId(), new FavoriteSlots())));
		ServerPlayNetworking.registerGlobalReceiver(QuickStackWithFavoritesPayload.TYPE, (payload, context) ->
				context.server().execute(() -> handle(context.player(), payload.containerId(), payload.favorites())));
	}

	private static void handle(ServerPlayer player, int containerId, FavoriteSlots favorites) {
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

		PlayerInventoryActions.quickStack(player.getInventory(), MenuContainers.extractContainer(menu), favorites);
		menu.broadcastFullState();
	}
}
