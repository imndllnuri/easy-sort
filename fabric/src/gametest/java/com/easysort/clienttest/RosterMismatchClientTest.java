package com.easysort.clienttest;

import com.easysort.core.talent.Roster;
import com.easysort.platform.fabric.network.RosterPayload;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * A server whose add-ons are not the same as the player's game: the game must leave the world and say why,
 * instead of showing a desk with the wrong talents. The server here is real; we make it send a list with
 * an add-on this game does not have. (The joins in all the other client tests are the other half: the same
 * add-ons on both sides must be let in.)
 */
public class RosterMismatchClientTest implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {
		TestSingleplayerContext world = context.worldBuilder().create();
		try {
			world.getConnection().waitForChunksRender();
			check(context.computeOnClient(c -> c.level != null), "the player should be in the world: the same add-ons must be let in");

			world.getServer().computeOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().get(0);
				Roster mine = Roster.current();
				List<String> talents = new ArrayList<>(mine.talents());
				talents.add("ghost_mod:haunt");
				ServerPlayNetworking.send(player, new RosterPayload(talents, mine.upgrades(), mine.tabs(), mine.actions()));
				return null;
			});
			// The game leaves the world and shows the message on a screen of its own.
			context.waitFor(client -> client.level == null, 400);
			context.waitTicks(60);
			context.takeScreenshot("roster-mismatch");
			String screen = context.computeOnClient(c -> String.valueOf(c.gui.screen()));
			check(screen.contains("Disconnected"), "the game should show the message on a Disconnected screen, but the screen is " + screen);
			// Back to the title screen, where a client test must end.
			context.setScreen(net.minecraft.client.gui.screens.TitleScreen::new);
		} finally {
			try {
				world.close();
			} catch (IllegalStateException expected) {
				// We left the world on purpose, so there is nothing to close.
			}
		}
	}

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
