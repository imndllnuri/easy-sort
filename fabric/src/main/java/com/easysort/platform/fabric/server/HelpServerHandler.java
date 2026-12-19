package com.easysort.platform.fabric.server;

import com.easysort.platform.common.machine.InventoryHelp;
import com.easysort.platform.fabric.network.HelpReplyPayload;
import com.easysort.platform.fabric.network.HelpRequestPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

/** Answers Inventory help: finds items, keeps the junk list and chest labels. */
public final class HelpServerHandler {

	private HelpServerHandler() {
	}

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(HelpRequestPayload.TYPE, (payload, context) -> context.server().execute(() -> {
			InventoryHelp.Reply reply = InventoryHelp.handle(context.player(), payload.action(), payload.text(), payload.pos());
			if (reply != null) {
				ServerPlayNetworking.send(context.player(), new HelpReplyPayload(reply.kind(), reply.positions(), reply.texts()));
			}
		}));
	}
}
