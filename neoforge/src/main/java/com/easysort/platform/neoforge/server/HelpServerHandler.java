package com.easysort.platform.neoforge.server;

import com.easysort.platform.common.machine.InventoryHelp;
import com.easysort.platform.neoforge.network.HelpReplyPayload;
import com.easysort.platform.neoforge.network.HelpRequestPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Answers Inventory help: finds items, keeps the junk list and chest labels. */
public final class HelpServerHandler {

	private HelpServerHandler() {
	}

	public static void handle(HelpRequestPayload payload, IPayloadContext context) {
		ServerPlayer player = (ServerPlayer) context.player();
		InventoryHelp.Reply reply = InventoryHelp.handle(player, payload.action(), payload.text(), payload.pos());
		if (reply != null) {
			PacketDistributor.sendToPlayer(player, new HelpReplyPayload(reply.kind(), reply.positions(), reply.texts()));
		}
	}
}
