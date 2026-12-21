package com.easysort.clienttest;

import com.easysort.gametest.TestAddon;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;


/**
 * The buttons and keys an add-on makes, used like a player: a key bound in Controls, a click on
 * the button, in the inventory and in a chest. The handler counts on the server, so a count that
 * goes up means the whole way worked: key or click, packet, server checks, handler.
 */
public class AddonActionClientTest implements FabricClientGameTest {

	private static final int KEY_J = InputConstants.KEY_J;
	private static final int KEY_K = InputConstants.KEY_K;

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			TestServerContext server = world.getServer();
			// Events from other tests (other worlds) are still in the list: start clean.
			TestAddon.FIRE_EVENTS.clear();

			// A talent key: put one in the hand and right-click with the real mouse. It teaches the talent and is used up.
			server.runCommand("easysort talent grant @a quick_stack");
			server.computeOnServer(minecraft -> {
				ServerPlayer player = minecraft.getPlayerList().getPlayers().get(0);
				player.getInventory().setItem(player.getInventory().getSelectedSlot(), com.easysort.api.EasySortApi.issueKey(TestAddon.QUICK_PLUS));
				return null;
			});
			context.waitTicks(5);
			check(context.computeOnClient(c -> c.player.getMainHandItem().hasFoil()), "the key in the hand should shine");
			context.takeScreenshot("talent-key-in-hand");
			context.getInput().pressMouse(Clicks.RIGHT);
			context.waitTicks(10);
			check(server.computeOnServer(minecraft -> {
				ServerPlayer player = minecraft.getPlayerList().getPlayers().get(0);
				return com.easysort.platform.common.TalentRules.learned(player).of(player.getUUID()).knows(TestAddon.QUICK_PLUS)
						&& player.getMainHandItem().isEmpty();
			}), "right-clicking the key should teach the talent and use the key up");

			// The keys are in the game's list of key mappings and start unbound, like ours.
			KeyMapping pulse = bind(context, "key.easy-sort-test.pulse", KEY_J);
			KeyMapping chestPulse = bind(context, "key.easy-sort-test.chest_pulse", KEY_K);
			check(pulse != null && chestPulse != null, "the add-on's keys should be in the Controls list");

			// 1. Inventory, without the talent: the key must not work (the server would refuse too).
			context.getInput().pressKey(options -> options.keyInventory);
			context.waitTicks(5);
			check(Clicks.screen(context) instanceof AbstractContainerScreen<?>, "the inventory should open");
			int before = TestAddon.PULSES.get();
			context.getInput().pressKey(KEY_J);
			context.waitTicks(5);
			check(TestAddon.PULSES.get() == before, "without the Fire talent the key must do nothing");
			AbstractWidget button = findButton(context, "Test pulse");
			check(button != null, "the add-on's button should be on the inventory screen");
			check(!context.computeOnClient(c -> button.active), "the button should be greyed out without the talent");
			context.takeScreenshot("addon-action-locked");

			// The client stops a locked key by itself. A changed client would not, so send the packet
			// directly: the server must refuse it, because the player does not have the talent.
			int containerId = context.computeOnClient(c -> c.player.containerMenu.containerId);
			context.computeOnClient(c -> {
				net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(
						new com.easysort.platform.fabric.network.AddonActionPayload("easy-sort-test:pulse", containerId));
				return null;
			});
			context.waitTicks(10);
			check(TestAddon.PULSES.get() == before, "the server must refuse a packet for a talent the player does not have");

			check(!TestAddon.FIRE_EVENTS.contains(true) || TestAddon.FIRE_EVENTS.get(TestAddon.FIRE_EVENTS.size() - 1) == false,
					"before learning it, the listener must not say the player can use Fire: " + TestAddon.FIRE_EVENTS);

			// 2. With the talent: key and click both work.
			server.runCommand("easysort talent grant @a easy-sort-test:fire");
			context.waitTicks(10);
			check(context.computeOnClient(c -> button.active), "the button should light up after learning the talent");
			check(!TestAddon.FIRE_EVENTS.isEmpty() && TestAddon.FIRE_EVENTS.get(TestAddon.FIRE_EVENTS.size() - 1), "the listener should say the player can use Fire now: " + TestAddon.FIRE_EVENTS);
			context.getInput().pressKey(KEY_J);
			context.waitTicks(5);
			check(TestAddon.PULSES.get() == before + 1, "the key should run the handler once, got " + (TestAddon.PULSES.get() - before));
			click(context, button);
			context.waitTicks(5);
			check(TestAddon.PULSES.get() == before + 2, "the click should run the handler once more");
			context.takeScreenshot("addon-action-unlocked");

			// 3. A chest action does nothing outside a chest.
			int chestBefore = TestAddon.CHEST_PULSES.get();
			context.getInput().pressKey(KEY_K);
			context.waitTicks(5);
			check(TestAddon.CHEST_PULSES.get() == chestBefore, "a chest action must not run on the inventory screen");
			check(findButton(context, "Test chest pulse") == null, "the chest button should not show on the inventory screen");
			context.getInput().pressKey(options -> options.keyInventory);
			context.waitTicks(5);

			// 4. Open a real chest.
			BlockPos chest = server.computeOnServer(minecraft -> {
				ServerPlayer player = minecraft.getPlayerList().getPlayers().get(0);
				BlockPos pos = player.blockPosition().offset(2, 0, 0);
				player.level().setBlockAndUpdate(pos, Blocks.CHEST.defaultBlockState());
				return pos;
			});
			context.waitTicks(5);
			context.getInput().lookAt(chest);
			context.waitTick();
			context.getInput().pressMouse(Clicks.RIGHT);
			context.waitTicks(10);
			check(Clicks.screen(context) instanceof AbstractContainerScreen<?>, "the chest should open");
			AbstractWidget chestButton = findButton(context, "Test chest pulse");
			check(chestButton != null, "the chest button should be on the chest screen");
			check(findButton(context, "Test pulse") != null, "the other button should be there too");
			context.takeScreenshot("addon-action-chest");
			context.getInput().pressKey(KEY_K);
			context.waitTicks(5);
			check(TestAddon.CHEST_PULSES.get() == chestBefore + 1, "the key should run the chest handler in a chest");
			click(context, chestButton);
			context.waitTicks(5);
			check(TestAddon.CHEST_PULSES.get() == chestBefore + 2, "the click should run the chest handler");

			// 5. No screen open, just playing: an in-game key works, a chest-only key does not.
			context.getInput().pressKey(options -> options.keyInventory);
			context.waitTicks(5);
			check(Clicks.screen(context) == null, "the screen should be closed");
			int playing = TestAddon.PULSES.get();
			int chestPlaying = TestAddon.CHEST_PULSES.get();
			context.getInput().pressKey(KEY_J);
			context.waitTicks(5);
			check(TestAddon.PULSES.get() == playing + 1, "the in-game key should run the handler with no screen open, got " + (TestAddon.PULSES.get() - playing));
			context.getInput().pressKey(KEY_K);
			context.waitTicks(5);
			check(TestAddon.CHEST_PULSES.get() == chestPlaying, "a chest-only key must do nothing while playing");
		}
	}

	private static KeyMapping bind(ClientGameTestContext context, String name, int glfwKey) {
		return context.computeOnClient(client -> {
			for (KeyMapping mapping : client.options.keyMappings) {
				if (mapping.getName().equals(name)) {
					check(mapping.isUnbound(), name + " should start unbound");
					mapping.setKey(InputConstants.Type.KEYBOARD.getOrCreate(glfwKey));
					KeyMapping.resetMapping();
					return mapping;
				}
			}
			return null;
		});
	}

	/** The widget on the current screen whose text is exactly this. */
	private static AbstractWidget findButton(ClientGameTestContext context, String text) {
		return context.computeOnClient(client -> {
			Screen screen = client.gui.screen();
			if (screen == null) {
				return null;
			}
			for (var child : screen.children()) {
				if (child instanceof AbstractWidget widget && widget.getMessage().getString().equals(text)) {
					return widget;
				}
			}
			return null;
		});
	}

	private static void click(ClientGameTestContext context, AbstractWidget widget) {
		Clicks.clickGui(context, widget.getX() + widget.getWidth() / 2.0, widget.getY() + widget.getHeight() / 2.0, Clicks.LEFT);
	}

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
