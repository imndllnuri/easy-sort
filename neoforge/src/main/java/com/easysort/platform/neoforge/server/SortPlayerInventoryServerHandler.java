package com.easysort.platform.neoforge.server;

import com.easysort.core.config.SortConfig;
import com.easysort.core.sort.SortKey;
import com.easysort.platform.common.ContainerAdapter;
import com.easysort.platform.common.MenuContainers;
import com.easysort.platform.neoforge.network.SortPlayerInventoryPayload;
import com.easysort.platform.neoforge.network.SortPlayerInventoryProtectedPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class SortPlayerInventoryServerHandler {

	private SortPlayerInventoryServerHandler() {
	}

	public static void handle(SortPlayerInventoryPayload payload, IPayloadContext context) {
		handle((ServerPlayer) context.player(), payload.primarySortKey(), 0);
	}

	public static void handle(SortPlayerInventoryProtectedPayload payload, IPayloadContext context) {
		handle((ServerPlayer) context.player(), payload.primarySortKey(), payload.protectedSlots());
	}

	private static void handle(ServerPlayer player, SortKey primarySortKey, long protectedSlots) {
		if (!MenuContainers.canPlayerInteract(player)) {
			return;
		}
		// Sorts only the 27 main storage slots - never the hotbar (reordering
		// it mid-use would be jarring/dangerous, e.g. moving your held tool)
		// and never armor/offhand, which sit past index INVENTORY_SIZE.
		ContainerAdapter.sort(player.getInventory(), Inventory.SELECTION_SIZE, Inventory.INVENTORY_SIZE,
				protectedSlots, SortConfig.withPrimary(primarySortKey));
		player.containerMenu.broadcastFullState();
	}
}
