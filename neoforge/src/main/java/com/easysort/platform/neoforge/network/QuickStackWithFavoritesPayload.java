package com.easysort.platform.neoforge.network;

import com.easysort.core.favorite.FavoriteSlots;
import com.easysort.platform.common.FavoritesCodec;
import com.easysort.platform.neoforge.EasySortNeoForge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadHandler;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * {@link QuickStackPayload} for players who have favorites. A separate payload instead
 * of a new field, so clients and servers with and without favorites stay compatible.
 */
public record QuickStackWithFavoritesPayload(int containerId, FavoriteSlots favorites) implements CustomPacketPayload {

	public static final Type<QuickStackWithFavoritesPayload> TYPE =
			new Type<>(Identifier.fromNamespaceAndPath(EasySortNeoForge.MOD_ID, "quick_stack_with_favorites"));

	public static final StreamCodec<RegistryFriendlyByteBuf, QuickStackWithFavoritesPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.CONTAINER_ID, QuickStackWithFavoritesPayload::containerId,
			FavoritesCodec.CODEC, QuickStackWithFavoritesPayload::favorites,
			QuickStackWithFavoritesPayload::new);

	public static void register(PayloadRegistrar registrar, IPayloadHandler<QuickStackWithFavoritesPayload> handler) {
		registrar.playToServer(TYPE, CODEC, handler);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
