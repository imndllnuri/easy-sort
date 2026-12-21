package com.easysort.platform.neoforge.network;

import com.easysort.platform.neoforge.EasySortNeoForge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadHandler;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** The player pressed a button or key that an add-on made. The id is the add-on action's id. */
public record AddonActionPayload(String id, int containerId) implements CustomPacketPayload {

	public static final Type<AddonActionPayload> TYPE =
			new Type<>(Identifier.fromNamespaceAndPath(EasySortNeoForge.MOD_ID, "addon_action"));

	public static final StreamCodec<RegistryFriendlyByteBuf, AddonActionPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.stringUtf8(128), AddonActionPayload::id,
			ByteBufCodecs.VAR_INT, AddonActionPayload::containerId,
			AddonActionPayload::new);

	public static void register(PayloadRegistrar registrar, IPayloadHandler<AddonActionPayload> handler) {
		registrar.playToServer(TYPE, CODEC, handler);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
