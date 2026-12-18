package com.easysort.platform.fabric.server;

import com.easysort.core.action.EasySortAction;
import com.easysort.core.favorite.FavoriteSlots;
import com.easysort.core.talent.Talent;
import com.easysort.platform.common.TalentRules;
import com.easysort.platform.common.MenuContainers;
import com.easysort.platform.common.PlayerFavorites;
import com.easysort.platform.common.PlayerInventoryActions;
import com.easysort.platform.fabric.network.KeepFullPayload;
import com.easysort.platform.fabric.network.TagFavoritePayload;
import com.easysort.platform.fabric.network.TaggedFavoritesPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.AbstractContainerMenu;

public final class FavoriteServerHandler {

	private FavoriteServerHandler() {
	}

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(TagFavoritePayload.TYPE, (payload, context) ->
				context.server().execute(() -> tag(context.player(), payload)));
		ServerPlayNetworking.registerGlobalReceiver(TaggedFavoritesPayload.TYPE, (payload, context) ->
				context.server().execute(() -> perform(context.player(), payload)));
		ServerPlayNetworking.registerGlobalReceiver(KeepFullPayload.TYPE, (payload, context) ->
				context.server().execute(() -> keepFull(context.player(), payload)));
	}

	private static void tag(ServerPlayer player, TagFavoritePayload payload) {
		if (!MenuContainers.canPlayerInteract(player)) {
			return;
		}
		if (!TalentRules.allows(player, Talent.EXACT_ITEM)) {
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
			case TAKE_ALL, DEPOSIT_ALL -> transferAll(player, payload);
			default -> {
			}
		}
	}

	private static void transferAll(ServerPlayer player, TaggedFavoritesPayload payload) {
		AbstractContainerMenu menu = player.containerMenu;
		if (!MenuContainers.canPlayerInteract(player) || menu.containerId != payload.containerId()
				|| !MenuContainers.isSupported(menu)) {
			return;
		}
		boolean takeAll = payload.action() == EasySortAction.TAKE_ALL;
		if (!TalentRules.allows(player, takeAll ? Talent.TAKE_ALL : Talent.PUT_ALL)) {
			return;
		}
		FavoriteSlots favorites = TalentRules.filter(player, payload.favorites());
		Container container = MenuContainers.extractContainer(menu);
		if (takeAll) {
			PlayerInventoryActions.takeAll(container, player.getInventory(), favorites);
		} else {
			PlayerInventoryActions.depositAll(player.getInventory(), container, favorites, menu.slots.get(0)::mayPlace);
		}
		menu.broadcastFullState();
	}

	private static void keepFull(ServerPlayer player, KeepFullPayload payload) {
		AbstractContainerMenu menu = player.containerMenu;
		if (!MenuContainers.canPlayerInteract(player) || menu.containerId != payload.containerId()
				|| !MenuContainers.canRefillFrom(menu)) {
			return;
		}
		if (!TalentRules.allows(player, Talent.KEEP_FULL)) {
			return;
		}
		PlayerInventoryActions.keepFull(MenuContainers.extractContainer(menu), player.getInventory(),
				TalentRules.filter(player, payload.favorites()));
		// Not the container's menu: the client has closed that screen by now and
		// ignores updates for it. Its own inventory menu always listens.
		player.inventoryMenu.broadcastFullState();
	}
}
