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

import java.util.List;

/** The answer of Inventory help: chests found, the junk list, or a chest label. */
public record HelpReplyPayload(int kind, List<BlockPos> positions, List<String> texts) implements CustomPacketPayload {

	public static final Type<HelpReplyPayload> TYPE =
			new Type<>(Identifier.fromNamespaceAndPath(EasySortNeoForge.MOD_ID, "help_reply"));

	public static final StreamCodec<RegistryFriendlyByteBuf, HelpReplyPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, HelpReplyPayload::kind,
			BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(128)), HelpReplyPayload::positions,
			ByteBufCodecs.stringUtf8(256).apply(ByteBufCodecs.list(128)), HelpReplyPayload::texts,
			HelpReplyPayload::new);

	public static void register(PayloadRegistrar registrar, IPayloadHandler<HelpReplyPayload> handler) {
		registrar.playToClient(TYPE, CODEC, handler);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
