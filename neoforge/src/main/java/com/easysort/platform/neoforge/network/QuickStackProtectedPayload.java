package com.easysort.platform.neoforge.network;

import com.easysort.platform.neoforge.EasySortNeoForge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadHandler;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * {@link QuickStackPayload}, but takes nothing from the player's favorite slots.
 * Bit i of protectedSlots = inventory slot i. A separate payload instead of a
 * new field, so clients and servers with and without favorites stay compatible.
 */
public record QuickStackProtectedPayload(int containerId, long protectedSlots) implements CustomPacketPayload {

	public static final Type<QuickStackProtectedPayload> TYPE =
			new Type<>(Identifier.fromNamespaceAndPath(EasySortNeoForge.MOD_ID, "quick_stack_protected"));

	public static final StreamCodec<RegistryFriendlyByteBuf, QuickStackProtectedPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.CONTAINER_ID, QuickStackProtectedPayload::containerId,
			ByteBufCodecs.VAR_LONG, QuickStackProtectedPayload::protectedSlots,
			QuickStackProtectedPayload::new);

	public static void register(PayloadRegistrar registrar, IPayloadHandler<QuickStackProtectedPayload> handler) {
		registrar.playToServer(TYPE, CODEC, handler);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
