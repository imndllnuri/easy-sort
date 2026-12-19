package com.easysort.platform.fabric.network;

import com.easysort.platform.fabric.EasySort;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

/** The player asks Inventory help for something: a search, a junk change or a chest label. */
public record HelpRequestPayload(int action, String text, BlockPos pos) implements CustomPacketPayload {

	public static final Type<HelpRequestPayload> TYPE =
			new Type<>(Identifier.fromNamespaceAndPath(EasySort.MOD_ID, "help_request"));

	public static final StreamCodec<RegistryFriendlyByteBuf, HelpRequestPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, HelpRequestPayload::action,
			ByteBufCodecs.stringUtf8(256), HelpRequestPayload::text,
			BlockPos.STREAM_CODEC, HelpRequestPayload::pos,
			HelpRequestPayload::new);

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
