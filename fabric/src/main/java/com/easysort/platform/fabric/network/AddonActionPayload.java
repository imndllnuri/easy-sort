package com.easysort.platform.fabric.network;

import com.easysort.platform.fabric.EasySort;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** The player pressed a button or key that an add-on made. The id is the add-on action's id. */
public record AddonActionPayload(String id, int containerId) implements CustomPacketPayload {

	public static final Type<AddonActionPayload> TYPE =
			new Type<>(Identifier.fromNamespaceAndPath(EasySort.MOD_ID, "addon_action"));

	public static final StreamCodec<RegistryFriendlyByteBuf, AddonActionPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.stringUtf8(128), AddonActionPayload::id,
			ByteBufCodecs.VAR_INT, AddonActionPayload::containerId,
			AddonActionPayload::new);

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
