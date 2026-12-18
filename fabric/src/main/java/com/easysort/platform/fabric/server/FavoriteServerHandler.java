package com.easysort.platform.fabric.server;

import com.easysort.platform.common.MenuContainers;
import com.easysort.platform.common.PlayerFavorites;
import com.easysort.platform.fabric.network.TagFavoritePayload;
import com.easysort.platform.fabric.network.TaggedFavoritesPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public final class FavoriteServerHandler {

	private FavoriteServerHandler() {
	}

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(TagFavoritePayload.TYPE, (payload, context) ->
				context.server().execute(() -> tag(context.player(), payload)));
		ServerPlayNetworking.registerGlobalReceiver(TaggedFavoritesPayload.TYPE, (payload, context) ->
				context.server().execute(() -> perform(context.player(), payload)));
	}

	private static void tag(ServerPlayer player, TagFavoritePayload payload) {
		if (!MenuContainers.canPlayerInteract(player)) {
			return;
		}
		PlayerFavorites.addTag(player.getInventory(), payload.slot(), payload.tag());
		player.containerMenu.broadcastChanges();
	}

	private static void perform(ServerPlayer player, TaggedFavoritesPayload payload) {
		switch (payload.action()) {
			case SORT_INVENTORY -> SortPlayerInventoryServerHandler.handle(player, payload.primarySortKey(), payload.favorites());
			case QUICK_STACK -> QuickStackServerHandler.handle(player, payload.containerId(), payload.favorites());
			case RESTOCK -> RestockServerHandler.handle(player, payload.containerId(), payload.favorites());
			default -> {
			}
		}
	}
}
