package com.easysort.platform.neoforge.server;

import com.easysort.core.favorite.FavoriteSlots;
import com.easysort.core.talent.Talent;
import com.easysort.platform.common.TalentRules;
import com.easysort.platform.common.MenuContainers;
import com.easysort.platform.common.PlayerInventoryActions;
import com.easysort.platform.neoforge.network.RestockPayload;
import com.easysort.platform.neoforge.network.RestockWithFavoritesPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class RestockServerHandler {

	private RestockServerHandler() {
	}

	public static void handle(RestockPayload payload, IPayloadContext context) {
		handle((ServerPlayer) context.player(), payload.containerId(), new FavoriteSlots());
	}

	public static void handle(RestockWithFavoritesPayload payload, IPayloadContext context) {
		handle((ServerPlayer) context.player(), payload.containerId(), payload.favorites());
	}

	static void handle(ServerPlayer player, int containerId, FavoriteSlots favorites) {
		if (!TalentRules.allows(player, Talent.RESTOCK)) {
			return;
		}
		favorites = TalentRules.filter(player, favorites);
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

		PlayerInventoryActions.restock(MenuContainers.extractContainer(menu), player.getInventory(), favorites);
		menu.broadcastFullState();
	}
}
