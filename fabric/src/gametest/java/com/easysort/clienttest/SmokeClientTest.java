package com.easysort.clienttest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Proves the real client window runs: makes a world, waits for it, takes a screenshot. */
public class SmokeClientTest implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			boolean hasPlayer = context.computeOnClient(client -> client.player != null);
			if (!hasPlayer) {
				throw new AssertionError("No player in the world");
			}
			context.takeScreenshot("smoke");
		}
	}
}
