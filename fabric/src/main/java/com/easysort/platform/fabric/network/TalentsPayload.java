package com.easysort.platform.fabric.network;

import com.easysort.platform.fabric.EasySort;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.List;

/** Server to client: what this player can use right now. */
public record TalentsPayload(List<String> talents, int stars, int profiles) implements CustomPacketPayload {

	public static final Type<TalentsPayload> TYPE =
			new Type<>(Identifier.fromNamespaceAndPath(EasySort.MOD_ID, "talents"));

	public static final StreamCodec<RegistryFriendlyByteBuf, TalentsPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.stringUtf8(64).apply(ByteBufCodecs.list(64)), TalentsPayload::talents,
			ByteBufCodecs.VAR_INT, TalentsPayload::stars,
			ByteBufCodecs.VAR_INT, TalentsPayload::profiles,
			TalentsPayload::new);

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
