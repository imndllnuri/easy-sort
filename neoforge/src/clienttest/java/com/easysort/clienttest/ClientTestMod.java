package com.easysort.clienttest;

import com.easysort.api.EasySortAddon;
import com.easysort.api.EasySortApi;
import com.easysort.api.EasySortRegistrar;
import com.easysort.core.action.AddonAction;
import com.easysort.core.talent.DeskLayout;
import com.easysort.core.talent.Talent;
import com.easysort.platform.common.TalentRules;
import com.easysort.platform.neoforge.network.AddonActionPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * A test add-on, and a driver that plays the real NeoForge game: it makes a world, then presses keys and
 * clicks buttons by sending the same events the window sends (key press, mouse move, mouse button),
 * not by calling the screens. The add-on's handlers count on the server; a count that goes up
 * means key or click, packet, server checks and handler all worked.
 */
@Mod("easysort_clienttest")
public class ClientTestMod implements EasySortAddon {

	static final AtomicInteger PULSES = new AtomicInteger();
	static final AtomicInteger CHEST_PULSES = new AtomicInteger();
	static Talent FIRE;

	public ClientTestMod(IEventBus modBus) {
		EasySortApi.registerAddon("easysort_clienttest", this);
		if (FMLEnvironment.getDist() == Dist.CLIENT && Boolean.getBoolean("easysort.clienttest")) {
			NeoForge.EVENT_BUS.addListener(Driver::tick);
		}
	}

	@Override
	public void register(EasySortRegistrar registrar) {
		DeskLayout.Tab tab = registrar.tab("test");
		registrar.book();
		FIRE = registrar.talent("fire").tier(1).xpLevels(5).place(tab, "test_branch", 0, 0).register();
		registrar.action("pulse").talent(FIRE)
				.icon("........", "...##...", "..####..", ".######.", ".######.", "..####..", "...##...", "........")
				.handler((player, menu) -> PULSES.incrementAndGet()).register();
		registrar.action("chest_pulse").needsContainer()
				.icon("########", "#......#", "#.####.#", "#.#..#.#", "#.#..#.#", "#.####.#", "#......#", "########")
				.handler((player, menu) -> CHEST_PULSES.incrementAndGet()).register();
	}

	/** Plays the game one step per tick. A failed check ends the game with a non-zero exit code. */
	static final class Driver {

		private static final Deque<Step> STEPS = new ArrayDeque<>();
		private static int wait = 120;
		private static boolean started;
		private static int before;
		private static int chestBefore;
		private static AbstractWidget button;

		private record Step(int waitAfter, Runnable action) {
		}

		static void tick(ClientTickEvent.Post event) {
			Minecraft mc = Minecraft.getInstance();
			// No sound while testing: switch the master volume off in the running game.
			if (mc.options.getFinalSoundSourceVolume(net.minecraft.sounds.SoundSource.MASTER) > 0) {
				mc.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER).set(0.0);
			}
			if (!started) {
				// The title screen shows up first. Make a world the way the game's own test code does.
				if (mc.gui.screen() == null || wait-- > 0) {
					return;
				}
				started = true;
				log("creating a world");
				net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.testWorld(mc, () -> { });
				wait = 40;
				return;
			}
			// The "experimental features" question after Create: answer Yes.
			if (started && !planned && mc.player == null && find("Yes") != null && find("No") != null) {
				if (wait-- > 0) {
					return;
				}
				log("answering the experimental-features question");
				click(find("Yes"));
				wait = 300;
				return;
			}
			// The Create World screen: pick Survival (the talents only matter there), then click Create.
			if (mc.gui.screen() instanceof net.minecraft.client.gui.screens.worldselection.CreateWorldScreen && !planned) {
				if (wait-- > 0) {
					return;
				}
				wait = 20;
				try {
					AbstractWidget mode = findStarting("Game Mode:");
					if (mode != null && !mode.getMessage().getString().contains("Survival")) {
						click(mode);
					} else {
						log("creating the world in Survival");
						click(find("Create New World"));
						wait = 300;
					}
				} catch (Throwable error) {
					finish(error);
				}
				return;
			}
			if (STEPS.isEmpty() && !planned) {
				if (mc.player == null || mc.level == null || mc.gui.screen() != null) {
					return;
				}
				if (wait-- > 0) {
					return;
				}
				plan();
				planned = true;
			}
			if (wait > 0) {
				wait--;
				return;
			}
			Step step = STEPS.poll();
			if (step == null) {
				if (planned) {
					finish(null);
				}
				return;
			}
			try {
				step.action.run();
			} catch (Throwable error) {
				finish(error);
				return;
			}
			wait = step.waitAfter;
		}

		private static boolean planned;

		private static void plan() {
			Minecraft mc = Minecraft.getInstance();
			add(5, () -> {
				bind(mc, "key.easysort_clienttest.pulse", InputConstants.KEY_J);
				bind(mc, "key.easysort_clienttest.chest_pulse", InputConstants.KEY_K);
				press(InputConstants.KEY_E);
			});
			add(10, () -> {
				check(mc.gui.screen() instanceof AbstractContainerScreen<?>, "the inventory should open with the E key");
				before = PULSES.get();
				chestBefore = CHEST_PULSES.get();
				press(InputConstants.KEY_J);
			});
			add(10, () -> {
				check(PULSES.get() == before, "the key must do nothing without the talent");
				button = find("Test pulse");
				check(button != null, "the add-on's button should be on the inventory screen");
				check(!button.active, "the button should be grey without the talent");
				// A changed client would send the packet anyway: the server must refuse it.
				ClientPacketDistributor.sendToServer(new AddonActionPayload("easysort_clienttest:pulse", mc.player.containerMenu.containerId));
			});
			add(10, () -> {
				check(PULSES.get() == before, "the server must refuse a packet for a talent the player does not have");
				command("easysort talent grant @a easysort_clienttest:fire");
			});
			add(15, () -> {
				check(button.active, "the button should light up after learning the talent");
				press(InputConstants.KEY_J);
			});
			add(10, () -> {
				check(PULSES.get() == before + 1, "the key should run the handler once, got " + (PULSES.get() - before));
				click(button);
			});
			add(10, () -> {
				check(PULSES.get() == before + 2, "the click should run the handler once more");
				press(InputConstants.KEY_K);
			});
			add(10, () -> {
				check(CHEST_PULSES.get() == chestBefore, "a chest action must not run on the inventory screen");
				check(find("Test chest pulse") == null, "the chest button must not show on the inventory screen");
				press(InputConstants.KEY_E);
			});
			add(10, () -> {
				// Open a real chest screen from the server, like a right click on a chest would.
				var server = mc.getSingleplayerServer();
				server.execute(() -> {
					ServerPlayer player = server.getPlayerList().getPlayers().get(0);
					player.openMenu(new SimpleMenuProvider((id, inventory, p) -> ChestMenu.threeRows(id, inventory), Component.literal("Chest")));
				});
			});
			add(20, () -> {
				check(mc.gui.screen() instanceof AbstractContainerScreen<?>, "the chest should open");
				button = find("Test chest pulse");
				check(button != null, "the chest button should be on the chest screen");
				press(InputConstants.KEY_K);
			});
			add(10, () -> {
				check(CHEST_PULSES.get() == chestBefore + 1, "the key should run the chest handler in a chest");
				click(button);
			});
			add(10, () -> check(CHEST_PULSES.get() == chestBefore + 2, "the click should run the chest handler"));
		}

		private static void add(int waitAfter, Runnable action) {
			STEPS.add(new Step(waitAfter, action));
		}

		private static void bind(Minecraft mc, String name, int key) {
			for (KeyMapping mapping : mc.options.keyMappings) {
				if (mapping.getName().equals(name)) {
					check(mapping.isUnbound(), name + " should start unbound");
					mapping.setKey(InputConstants.Type.KEYBOARD.getOrCreate(key));
					KeyMapping.resetMapping();
					return;
				}
			}
			throw new AssertionError("the key '" + name + "' is not in the Controls list");
		}

		/** A key press and release, sent the way the window sends them. */
		private static void press(int key) {
			Minecraft mc = Minecraft.getInstance();
			long window = mc.getWindow().handle();
			mc.keyboardHandler.keyPress(window, 1, new KeyEvent(key, 0, 0));
			mc.keyboardHandler.keyPress(window, 0, new KeyEvent(key, 0, 0));
		}

		/** Moves the cursor onto the middle of the widget and presses the left button. */
		private static void click(AbstractWidget widget) {
			Minecraft mc = Minecraft.getInstance();
			long window = mc.getWindow().handle();
			double scale = mc.getWindow().getGuiScale();
			double x = (widget.getX() + widget.getWidth() / 2.0) * scale;
			double y = (widget.getY() + widget.getHeight() / 2.0) * scale;
			mc.mouseHandler.onMove(window, x, y, 0, 0);
			MouseButtonInfo left = new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0);
			mc.mouseHandler.onButton(window, left, 1);
			mc.mouseHandler.onButton(window, left, 0);
		}

		private static AbstractWidget find(String text) {
			Screen screen = Minecraft.getInstance().gui.screen();
			if (screen == null) {
				return null;
			}
			for (var child : screen.children()) {
				if (child instanceof AbstractWidget widget && widget.getMessage().getString().equals(text)) {
					return widget;
				}
			}
			return null;
		}

		private static AbstractWidget findStarting(String text) {
			Screen screen = Minecraft.getInstance().gui.screen();
			for (var child : screen.children()) {
				if (child instanceof AbstractWidget widget && widget.getMessage().getString().startsWith(text)) {
					return widget;
				}
			}
			return null;
		}

		private static void command(String command) {
			var server = Minecraft.getInstance().getSingleplayerServer();
			server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command));
		}

		private static void check(boolean condition, String message) {
			if (!condition) {
				throw new AssertionError(message);
			}
		}

		private static void log(String text) {
			System.out.println("[easysort-clienttest] " + text);
		}

		private static void finish(Throwable error) {
			Path result = Minecraft.getInstance().gameDirectory.toPath().resolve("clienttest-result.txt");
			try {
				Files.writeString(result, error == null ? "PASSED\n" : "FAILED: " + error + "\n");
			} catch (IOException ignored) {
			}
			if (error == null) {
				log("PASSED");
			} else {
				log("FAILED: " + error);
				error.printStackTrace();
			}
			Minecraft.getInstance().stop();
			new Thread(() -> {
				try {
					Thread.sleep(8000);
				} catch (InterruptedException ignored) {
				}
				Runtime.getRuntime().halt(error == null ? 0 : 1);
			}).start();
		}
	}
}
