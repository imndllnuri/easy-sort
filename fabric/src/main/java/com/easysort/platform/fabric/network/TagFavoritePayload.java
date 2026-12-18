package com.easysort.platform.fabric.network;

import com.easysort.platform.fabric.EasySort;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Asks the server to tag the item in an inventory slot, so that exact item can be a favorite. */
public record TagFavoritePayload(int slot, String tag) implements CustomPacketPayload {

	public static final Type<TagFavoritePayload> TYPE =
			new Type<>(Identifier.fromNamespaceAndPath(EasySort.MOD_ID, "tag_favorite"));

	public static final StreamCodec<RegistryFriendlyByteBuf, TagFavoritePayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, TagFavoritePayload::slot,
			ByteBufCodecs.STRING_UTF8, TagFavoritePayload::tag,
			TagFavoritePayload::new);

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
