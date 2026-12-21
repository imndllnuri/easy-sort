package com.easysort.platform.neoforge.network;

import com.easysort.core.talent.Roster;
import com.easysort.platform.neoforge.EasySortNeoForge;
import net.neoforged.neoforge.network.handling.IPayloadHandler;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.List;

/** Server to client, once after joining: the talents, upgrades, tabs and actions of the server, so the game can check it has the same add-ons. */
public record RosterPayload(List<String> talents, List<String> upgrades, List<String> tabs, List<String> actions) implements CustomPacketPayload {

	public static final Type<RosterPayload> TYPE =
			new Type<>(Identifier.fromNamespaceAndPath(EasySortNeoForge.MOD_ID, "roster"));

	public static final StreamCodec<RegistryFriendlyByteBuf, RosterPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.stringUtf8(128).apply(ByteBufCodecs.list(2048)), RosterPayload::talents,
			ByteBufCodecs.stringUtf8(128).apply(ByteBufCodecs.list(2048)), RosterPayload::upgrades,
			ByteBufCodecs.stringUtf8(128).apply(ByteBufCodecs.list(2048)), RosterPayload::tabs,
			ByteBufCodecs.stringUtf8(128).apply(ByteBufCodecs.list(2048)), RosterPayload::actions,
			RosterPayload::new);

	public static RosterPayload current() {
		Roster roster = Roster.current();
		return new RosterPayload(roster.talents(), roster.upgrades(), roster.tabs(), roster.actions());
	}

	public Roster roster() {
		return new Roster(talents, upgrades, tabs, actions);
	}

	public static void register(PayloadRegistrar registrar, IPayloadHandler<RosterPayload> handler) {
		registrar.playToClient(TYPE, CODEC, handler);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
