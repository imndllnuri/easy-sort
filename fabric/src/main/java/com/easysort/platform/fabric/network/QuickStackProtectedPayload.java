package com.easysort.platform.fabric.network;

import com.easysort.platform.fabric.EasySort;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * {@link QuickStackPayload}, but takes nothing from the player's favorite slots.
 * Bit i of protectedSlots = inventory slot i. A separate payload instead of a
 * new field, so clients and servers with and without favorites stay compatible.
 */
public record QuickStackProtectedPayload(int containerId, long protectedSlots) implements CustomPacketPayload {

	public static final Type<QuickStackProtectedPayload> TYPE =
			new Type<>(Identifier.fromNamespaceAndPath(EasySort.MOD_ID, "quick_stack_protected"));

	public static final StreamCodec<RegistryFriendlyByteBuf, QuickStackProtectedPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.CONTAINER_ID, QuickStackProtectedPayload::containerId,
			ByteBufCodecs.VAR_LONG, QuickStackProtectedPayload::protectedSlots,
			QuickStackProtectedPayload::new);

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
