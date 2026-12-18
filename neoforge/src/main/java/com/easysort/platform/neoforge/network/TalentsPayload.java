package com.easysort.platform.neoforge.network;

import com.easysort.platform.neoforge.EasySortNeoForge;
import net.neoforged.neoforge.network.handling.IPayloadHandler;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.List;

/** Server to client: what this player can use right now. */
public record TalentsPayload(List<String> talents, int stars, int profiles) implements CustomPacketPayload {

	public static final Type<TalentsPayload> TYPE =
			new Type<>(Identifier.fromNamespaceAndPath(EasySortNeoForge.MOD_ID, "talents"));

	public static final StreamCodec<RegistryFriendlyByteBuf, TalentsPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.stringUtf8(64).apply(ByteBufCodecs.list(64)), TalentsPayload::talents,
			ByteBufCodecs.VAR_INT, TalentsPayload::stars,
			ByteBufCodecs.VAR_INT, TalentsPayload::profiles,
			TalentsPayload::new);

	public static void register(PayloadRegistrar registrar, IPayloadHandler<TalentsPayload> handler) {
		registrar.playToClient(TYPE, CODEC, handler);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
