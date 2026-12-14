package com.easysort.platform.neoforge.network;

import com.easysort.core.favorite.FavoriteSlots;
import com.easysort.core.sort.SortKey;
import com.easysort.platform.common.FavoritesCodec;
import com.easysort.platform.neoforge.EasySortNeoForge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadHandler;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * {@link SortPlayerInventoryPayload} for players who have favorites. A separate payload instead
 * of a new field, so clients and servers with and without favorites stay compatible.
 */
public record SortPlayerInventoryWithFavoritesPayload(SortKey primarySortKey, FavoriteSlots favorites) implements CustomPacketPayload {

	public static final Type<SortPlayerInventoryWithFavoritesPayload> TYPE =
			new Type<>(Identifier.fromNamespaceAndPath(EasySortNeoForge.MOD_ID, "sort_player_inventory_with_favorites"));

	public static final StreamCodec<RegistryFriendlyByteBuf, SortPlayerInventoryWithFavoritesPayload> CODEC = StreamCodec.composite(
			SortKeyCodec.CODEC, SortPlayerInventoryWithFavoritesPayload::primarySortKey,
			FavoritesCodec.CODEC, SortPlayerInventoryWithFavoritesPayload::favorites,
			SortPlayerInventoryWithFavoritesPayload::new);

	public static void register(PayloadRegistrar registrar, IPayloadHandler<SortPlayerInventoryWithFavoritesPayload> handler) {
		registrar.playToServer(TYPE, CODEC, handler);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
