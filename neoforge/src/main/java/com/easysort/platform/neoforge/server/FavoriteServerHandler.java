package com.easysort.platform.neoforge.server;

import com.easysort.platform.common.MenuContainers;
import com.easysort.platform.common.PlayerFavorites;
import com.easysort.platform.neoforge.network.TagFavoritePayload;
import com.easysort.platform.neoforge.network.TaggedFavoritesPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class FavoriteServerHandler {

	private FavoriteServerHandler() {
	}

	public static void handleTag(TagFavoritePayload payload, IPayloadContext context) {
		tag((ServerPlayer) context.player(), payload);
	}

	public static void handleAction(TaggedFavoritesPayload payload, IPayloadContext context) {
		perform((ServerPlayer) context.player(), payload);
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
