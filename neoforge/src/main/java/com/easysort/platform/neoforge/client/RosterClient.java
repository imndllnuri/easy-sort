package com.easysort.platform.neoforge.client;

import com.easysort.platform.common.RosterCheck;
import com.easysort.platform.neoforge.network.RosterPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Client only. Leaves the world when the server's add-ons are not the same as ours. */
public final class RosterClient {

	private RosterClient() {
	}

	public static void check(RosterPayload payload) {
		Component problem = RosterCheck.problem(payload.roster());
		if (problem != null) {
			Minecraft.getInstance().disconnect(new net.minecraft.client.gui.screens.DisconnectedScreen(
					new net.minecraft.client.gui.screens.TitleScreen(), Component.translatable("easy-sort.roster.screen"), problem), false);
		}
	}
}
