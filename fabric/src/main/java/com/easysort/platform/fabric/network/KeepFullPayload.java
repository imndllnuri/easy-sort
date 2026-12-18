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

/** Fills the kept-full slots from the container that is about to be closed. */
public record KeepFullPayload(int containerId, FavoriteSlots favorites) implements CustomPacketPayload {

	public static final Type<KeepFullPayload> TYPE =
			new Type<>(Identifier.fromNamespaceAndPath(EasySort.MOD_ID, "keep_full"));

	public static final StreamCodec<RegistryFriendlyByteBuf, KeepFullPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.CONTAINER_ID, KeepFullPayload::containerId,
			FavoritesCodec.TAGGED_CODEC, KeepFullPayload::favorites,
			KeepFullPayload::new);

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
