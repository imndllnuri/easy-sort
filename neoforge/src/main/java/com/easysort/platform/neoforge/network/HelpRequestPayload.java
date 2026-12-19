package com.easysort.platform.neoforge.network;

import com.easysort.platform.neoforge.EasySortNeoForge;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadHandler;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** The player asks Inventory help for something: a search, a junk change or a chest label. */
public record HelpRequestPayload(int action, String text, BlockPos pos) implements CustomPacketPayload {

	public static final Type<HelpRequestPayload> TYPE =
			new Type<>(Identifier.fromNamespaceAndPath(EasySortNeoForge.MOD_ID, "help_request"));

	public static final StreamCodec<RegistryFriendlyByteBuf, HelpRequestPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, HelpRequestPayload::action,
			ByteBufCodecs.stringUtf8(256), HelpRequestPayload::text,
			BlockPos.STREAM_CODEC, HelpRequestPayload::pos,
			HelpRequestPayload::new);

	public static void register(PayloadRegistrar registrar, IPayloadHandler<HelpRequestPayload> handler) {
		registrar.playToServer(TYPE, CODEC, handler);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
