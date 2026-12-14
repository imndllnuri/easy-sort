package com.easysort.platform.fabric.network;

import com.easysort.core.sort.SortKey;
import com.easysort.platform.fabric.EasySort;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * {@link SortPlayerInventoryPayload}, but leaves the player's favorite slots alone.
 * Bit i of protectedSlots = inventory slot i. A separate payload instead of a
 * new field, so clients and servers with and without favorites stay compatible.
 */
public record SortPlayerInventoryProtectedPayload(SortKey primarySortKey, long protectedSlots) implements CustomPacketPayload {

	public static final Type<SortPlayerInventoryProtectedPayload> TYPE =
			new Type<>(Identifier.fromNamespaceAndPath(EasySort.MOD_ID, "sort_player_inventory_protected"));

	public static final StreamCodec<RegistryFriendlyByteBuf, SortPlayerInventoryProtectedPayload> CODEC = StreamCodec.composite(
			SortKeyCodec.CODEC, SortPlayerInventoryProtectedPayload::primarySortKey,
			ByteBufCodecs.VAR_LONG, SortPlayerInventoryProtectedPayload::protectedSlots,
			SortPlayerInventoryProtectedPayload::new);

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
