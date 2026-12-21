package com.easysort.platform.neoforge.network;

import com.easysort.core.talent.Limits;
import com.easysort.core.talent.Talent;
import com.easysort.platform.common.ClientTalents;
import com.easysort.platform.neoforge.server.FavoriteServerHandler;
import com.easysort.platform.neoforge.server.QuickStackServerHandler;
import com.easysort.platform.neoforge.server.RestockServerHandler;
import com.easysort.platform.neoforge.server.SortContainerServerHandler;
import com.easysort.platform.neoforge.server.SortPlayerInventoryServerHandler;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class NetworkSetup {

	private NetworkSetup() {
	}

	public static void register(RegisterPayloadHandlersEvent event) {
		PayloadRegistrar registrar = event.registrar("1");
		SortContainerPayload.register(registrar, SortContainerServerHandler::handle);
		SortPlayerInventoryPayload.register(registrar, SortPlayerInventoryServerHandler::handle);
		QuickStackPayload.register(registrar, QuickStackServerHandler::handle);
		RestockPayload.register(registrar, RestockServerHandler::handle);

		// Added in 1.6.0. Optional, because NeoForge refuses the connection when the
		// other side is missing a payload that is not.
		PayloadRegistrar optional = registrar.optional();
		SortPlayerInventoryWithFavoritesPayload.register(optional, SortPlayerInventoryServerHandler::handle);
		QuickStackWithFavoritesPayload.register(optional, QuickStackServerHandler::handle);
		RestockWithFavoritesPayload.register(optional, RestockServerHandler::handle);
		TagFavoritePayload.register(optional, FavoriteServerHandler::handleTag);
		TaggedFavoritesPayload.register(optional, FavoriteServerHandler::handleAction);
		KeepFullPayload.register(optional, FavoriteServerHandler::handleKeepFull);
		AddonActionPayload.register(optional, (payload, context) ->
				com.easysort.platform.common.AddonActions.handle((net.minecraft.server.level.ServerPlayer) context.player(), payload.id(), payload.containerId()));
		HelpRequestPayload.register(optional, com.easysort.platform.neoforge.server.HelpServerHandler::handle);
		HelpReplyPayload.register(optional, (payload, context) -> com.easysort.platform.common.ClientHelp.receive(
				new com.easysort.platform.common.machine.InventoryHelp.Reply(payload.kind(), payload.positions(), payload.texts()),
				context.player().level().getGameTime()));
		RosterPayload.register(optional, (payload, context) -> com.easysort.platform.neoforge.client.RosterClient.check(payload));
		TalentsPayload.register(optional,
				(payload, context) -> ClientTalents.set(new Limits(Talent.fromIds(payload.talents()), payload.stars(), payload.profiles())));
	}
}
