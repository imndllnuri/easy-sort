package com.easysort.platform.fabric.server;

import com.easysort.core.favorite.FavoriteSlots;
import com.easysort.core.sort.SortKey;
import com.easysort.platform.common.TalentRules;
import com.easysort.platform.common.MenuContainers;
import com.easysort.platform.common.PlayerInventoryActions;
import com.easysort.platform.fabric.network.SortPlayerInventoryPayload;
import com.easysort.platform.fabric.network.SortPlayerInventoryWithFavoritesPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public final class SortPlayerInventoryServerHandler {

	private SortPlayerInventoryServerHandler() {
	}

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(SortPlayerInventoryPayload.TYPE, (payload, context) ->
				context.server().execute(() -> handle(context.player(), payload.primarySortKey(), new FavoriteSlots())));
		ServerPlayNetworking.registerGlobalReceiver(SortPlayerInventoryWithFavoritesPayload.TYPE, (payload, context) ->
				context.server().execute(() -> handle(context.player(), payload.primarySortKey(), payload.favorites())));
	}

	static void handle(ServerPlayer player, SortKey primarySortKey, FavoriteSlots favorites) {
		favorites = TalentRules.filter(player, favorites);
		if (!MenuContainers.canPlayerInteract(player)) {
			return;
		}
		PlayerInventoryActions.sort(player.getInventory(), primarySortKey, favorites);
		player.containerMenu.broadcastFullState();
	}
}
