package com.easysort.platform.neoforge.server;

import com.easysort.core.favorite.FavoriteSlots;
import com.easysort.core.sort.SortKey;
import com.easysort.platform.common.TalentRules;
import com.easysort.platform.common.MenuContainers;
import com.easysort.platform.common.PlayerInventoryActions;
import com.easysort.platform.neoforge.network.SortPlayerInventoryPayload;
import com.easysort.platform.neoforge.network.SortPlayerInventoryWithFavoritesPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class SortPlayerInventoryServerHandler {

	private SortPlayerInventoryServerHandler() {
	}

	public static void handle(SortPlayerInventoryPayload payload, IPayloadContext context) {
		handle((ServerPlayer) context.player(), payload.primarySortKey(), new FavoriteSlots());
	}

	public static void handle(SortPlayerInventoryWithFavoritesPayload payload, IPayloadContext context) {
		handle((ServerPlayer) context.player(), payload.primarySortKey(), payload.favorites());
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
