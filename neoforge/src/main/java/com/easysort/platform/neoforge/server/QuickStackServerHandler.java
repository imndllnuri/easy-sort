package com.easysort.platform.neoforge.server;

import com.easysort.core.favorite.FavoriteSlots;
import com.easysort.core.talent.Talent;
import com.easysort.platform.common.TalentRules;
import com.easysort.platform.common.MenuContainers;
import com.easysort.platform.common.PlayerInventoryActions;
import com.easysort.platform.neoforge.network.QuickStackPayload;
import com.easysort.platform.neoforge.network.QuickStackWithFavoritesPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class QuickStackServerHandler {

	private QuickStackServerHandler() {
	}

	public static void handle(QuickStackPayload payload, IPayloadContext context) {
		handle((ServerPlayer) context.player(), payload.containerId(), new FavoriteSlots());
	}

	public static void handle(QuickStackWithFavoritesPayload payload, IPayloadContext context) {
		handle((ServerPlayer) context.player(), payload.containerId(), payload.favorites());
	}

	static void handle(ServerPlayer player, int containerId, FavoriteSlots favorites) {
		if (!TalentRules.allows(player, Talent.QUICK_STACK)) {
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

		PlayerInventoryActions.quickStack(player.getInventory(), MenuContainers.extractContainer(menu), favorites);
		menu.broadcastFullState();
	}
}
