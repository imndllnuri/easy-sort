package com.easysort.platform.fabric.network;

import com.easysort.core.favorite.FavoriteSlots;
import com.easysort.platform.common.FavoritesCodec;
import com.easysort.platform.fabric.EasySort;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * {@link QuickStackPayload} for players who have favorites. A separate payload instead
 * of a new field, so clients and servers with and without favorites stay compatible.
 */
public record QuickStackWithFavoritesPayload(int containerId, FavoriteSlots favorites) implements CustomPacketPayload {

	public static final Type<QuickStackWithFavoritesPayload> TYPE =
			new Type<>(Identifier.fromNamespaceAndPath(EasySort.MOD_ID, "quick_stack_with_favorites"));

	public static final StreamCodec<RegistryFriendlyByteBuf, QuickStackWithFavoritesPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.CONTAINER_ID, QuickStackWithFavoritesPayload::containerId,
			FavoritesCodec.CODEC, QuickStackWithFavoritesPayload::favorites,
			QuickStackWithFavoritesPayload::new);

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
