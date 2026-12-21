package com.easysort.clienttest;

import com.easysort.api.EasySortApi;
import com.easysort.core.talent.DeskLayout;
import com.easysort.gametest.TestAddon;
import com.easysort.core.talent.Talent;
import com.easysort.core.talent.Upgrade;
import com.easysort.platform.common.TalentRules;
import com.easysort.platform.common.desk.DeskMenu;
import com.easysort.platform.fabric.client.screen.DeskScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/**
 * Opens the Scribing Desk in the real window and uses it with real clicks: tabs, a talent node,
 * and the Use / Stop button. The client and the server must agree after each click.
 */
public class DeskClientTest implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			TestServerContext server = world.getServer();
			server.runCommand("easysort talent grant @a restock");

			// A talent of the test add-on is granted with its full id (it has a dash and a colon).
			server.runCommand("easysort talent grant @a easy-sort-test:fire");
			check(serverKnows(server, TestAddon.FIRE), "granting 'easy-sort-test:fire' should learn the add-on's talent");
			// A real survival player: the add-on's talent counts only once learned and active.
			check(serverHas(server, TestAddon.FIRE), "the learned add-on talent should work for a survival player");
			check(!serverHas(server, TestAddon.QUICK_PLUS), "a talent that is not learned must not work in survival");
			check(!serverHas(server, TestAddon.FIRE_TWO), "a talent whose parent is not learned must not work in survival");

			// The command takes an old id with no mod id, a full id (it has a colon), and upgrades.
			server.runCommand("easysort talent grant @a more_stars");
			server.runCommand("easysort talent grant @a easysort:cable_speed");
			check(serverLevel(server, Upgrade.MORE_STARS) == 1, "granting 'more_stars' should give one step");
			check(serverLevel(server, Upgrade.CABLE_SPEED) == 1, "granting 'easysort:cable_speed' should give one step");
			check(serverKnows(server, Talent.FAVORITES) && serverKnows(server, Talent.ITEM_CABLES), "an upgrade's talent should be learned too");
			server.runCommand("easysort talent grant @a easysort:take_all");
			check(serverKnows(server, Talent.TAKE_ALL), "granting 'easysort:take_all' should learn it");
			server.runCommand("easysort talent revoke @a take_all");
			check(!serverKnows(server, Talent.TAKE_ALL), "revoking 'take_all' should forget it");

			BlockPos desk = server.computeOnServer(minecraft -> {
				ServerPlayer player = minecraft.getPlayerList().getPlayers().get(0);
				BlockPos pos = player.blockPosition().offset(2, 0, 0);
				player.level().setBlockAndUpdate(pos, BuiltInRegistries.BLOCK
						.getValue(Identifier.fromNamespaceAndPath("easysort", "scribing_desk")).defaultBlockState());
				return pos;
			});
			context.waitTicks(5);
			context.getInput().lookAt(desk);
			context.waitTick();
			context.getInput().pressMouse(Clicks.RIGHT);
			context.waitTicks(5);
			context.waitForScreen(DeskScreen.class);
			context.takeScreenshot("desk-open");

			DeskScreen screen = (DeskScreen) Clicks.screen(context);
			DeskMenu menu = screen.getMenu();

			// The server gave quick stack (the parent of restock) and restock, both active.
			check(context.computeOnClient(c -> menu.learned(Talent.QUICK_STACK) && menu.active(Talent.QUICK_STACK)),
					"quick stack should be learned and active at the start");
			check(context.computeOnClient(c -> menu.learned(Talent.RESTOCK) && menu.active(Talent.RESTOCK)),
					"restock should be learned and active at the start");

			// The desk opens on the first talent that was added, as it always did.
			check(((Integer) Clicks.field(screen, "selected")) == Talent.QUICK_STACK.wireIndex(), "the desk should open with quick stack selected");
			check(Clicks.field(screen, "tab") == DeskLayout.Tab.INVENTORY, "the desk should open on the inventory tab");

			// Tabs: click each one with the mouse.
			for (DeskLayout.Tab tab : DeskLayout.tabs()) {
				int x = Clicks.intCall(screen, "tabX", tab) + 5;
				int y = (Integer) Clicks.field(screen, "topPos") + 22 + 8;
				Clicks.clickGui(context, x, y, Clicks.LEFT);
				context.waitTicks(2);
				context.takeScreenshot("desk-tab-" + tab.path());
				check(Clicks.field(screen, "tab") == tab, "clicking the " + tab.id() + " tab should show it");
				DeskLayout.Place first = DeskLayout.of(Talent.byWire((Integer) Clicks.field(screen, "selected")));
				check(first != null && first.tab() == tab, "the first node of the " + tab.id() + " tab should be selected");
			}
			// The add-on's own tab: its talent is learned and active, and the real mouse can stop and use it.
			check(context.computeOnClient(c -> menu.learned(TestAddon.FIRE) && menu.active(TestAddon.FIRE)), "the add-on's talent should show as learned and active");
			clickTab(context, screen, TestAddon.TAB);
			clickNode(context, screen, TestAddon.FIRE);
			check(((Integer) Clicks.field(screen, "selected")) == TestAddon.FIRE.wireIndex(), "the node click should select the add-on's talent");
			context.takeScreenshot("desk-addon-tab");
			clickActionButton(context, screen);
			context.waitFor(client -> !menu.active(TestAddon.FIRE), 100);
			check(!serverActive(server, TestAddon.FIRE) && !serverHas(server, TestAddon.FIRE), "stopping the add-on's talent should switch it off on the server");
			clickActionButton(context, screen);
			context.waitFor(client -> menu.active(TestAddon.FIRE), 100);
			check(serverActive(server, TestAddon.FIRE) && serverHas(server, TestAddon.FIRE), "using the add-on's talent should switch it on again");
			// The add-on put a talent under Quick Stack on our own tab.
			clickTab(context, screen, DeskLayout.Tab.INVENTORY);
			clickNode(context, screen, TestAddon.QUICK_PLUS);
			check(((Integer) Clicks.field(screen, "selected")) == TestAddon.QUICK_PLUS.wireIndex(), "the add-on's talent on our tab should be selectable");
			context.takeScreenshot("desk-addon-on-our-tab");

			// Back to inventory, where the two talents are.
			clickTab(context, screen, DeskLayout.Tab.INVENTORY);

			// Select Quick Stack by clicking its node, then press Stop.
			clickNode(context, screen, Talent.QUICK_STACK);
			check(((Integer) Clicks.field(screen, "selected")) == Talent.QUICK_STACK.wireIndex(), "the node click should select quick stack");
			clickActionButton(context, screen);
			context.waitFor(client -> !menu.active(Talent.QUICK_STACK), 100);
			check(!serverActive(server, Talent.QUICK_STACK), "server should say quick stack is stopped");
			context.takeScreenshot("desk-stopped");

			// Press again: Use.
			clickActionButton(context, screen);
			context.waitFor(client -> menu.active(Talent.QUICK_STACK), 100);
			check(serverActive(server, Talent.QUICK_STACK), "server should say quick stack is active again");
			context.takeScreenshot("desk-used");

			// A talent with no slot (Organiser) is on as soon as it is learned: the desk must not offer Stop or Use for it,
			// because the server would refuse. (This is what happened to talents learned from a scroll.)
			server.runCommand("easysort talent grant @a organiser");
			context.waitTicks(10);
			clickNode(context, screen, Talent.ORGANISER);
			check(context.computeOnClient(c -> menu.learned(Talent.ORGANISER)), "Organiser should be learned");
			Object offered = Clicks.call(screen, "action", Talent.ORGANISER.wireIndex());
			String offeredText = String.valueOf(offered);
			check(!offeredText.contains("desk.stop") && !offeredText.contains("desk.use"), "no Stop/Use button for a talent that takes no slot, but got: " + offered);
			context.takeScreenshot("desk-no-slot-talent");
		}
	}

	private static void clickTab(ClientGameTestContext context, DeskScreen screen, DeskLayout.Tab tab) {
		int x = Clicks.intCall(screen, "tabX", tab) + 5;
		int y = (Integer) Clicks.field(screen, "topPos") + 22 + 8;
		Clicks.clickGui(context, x, y, Clicks.LEFT);
	}

	private static void clickNode(ClientGameTestContext context, DeskScreen screen, Talent talent) {
		int scroll = talent.wireIndex();
		Clicks.clickGui(context, Clicks.intCall(screen, "nodeX", scroll) + 14, Clicks.intCall(screen, "nodeY", scroll) + 14, Clicks.LEFT);
	}

	/** The big button at the bottom of the right-hand panel. */
	private static void clickActionButton(ClientGameTestContext context, DeskScreen screen) {
		int x = Clicks.intCall(screen, "panelLeft") + 4 + 60;
		int y = Clicks.intCall(screen, "actionY") + 10;
		Clicks.clickGui(context, x, y, Clicks.LEFT);
	}

	private static int serverLevel(TestServerContext server, Upgrade upgrade) {
		return server.computeOnServer(minecraft -> {
			ServerPlayer player = minecraft.getPlayerList().getPlayers().get(0);
			return TalentRules.learned(player).of(player.getUUID()).level(upgrade);
		});
	}

	private static boolean serverKnows(TestServerContext server, Talent talent) {
		return server.computeOnServer(minecraft -> {
			ServerPlayer player = minecraft.getPlayerList().getPlayers().get(0);
			return TalentRules.learned(player).of(player.getUUID()).knows(talent);
		});
	}

	private static boolean serverHas(TestServerContext server, Talent talent) {
		return server.computeOnServer(minecraft -> EasySortApi.hasTalent(minecraft.getPlayerList().getPlayers().get(0), talent));
	}

	private static boolean serverActive(TestServerContext server, Talent talent) {
		return server.computeOnServer(minecraft -> {
			ServerPlayer player = minecraft.getPlayerList().getPlayers().get(0);
			return TalentRules.learned(player).of(player.getUUID()).activeIds().contains(talent.id());
		});
	}

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
