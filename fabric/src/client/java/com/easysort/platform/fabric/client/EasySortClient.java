package com.easysort.platform.fabric.client;

import com.easysort.platform.fabric.client.screen.CompactScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import com.easysort.platform.fabric.client.screen.MagicChestScreen;
import com.easysort.platform.fabric.client.screen.HandbookScreen;
import com.easysort.platform.common.HandbookItem;
import net.minecraft.client.gui.screens.MenuScreens;
import com.easysort.platform.fabric.client.screen.DeskScreen;
import com.easysort.platform.common.desk.DeskContent;
import com.easysort.platform.common.machine.MachineContent;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import com.easysort.platform.fabric.client.screen.GeneratorScreen;
import com.easysort.platform.common.EasySortTooltips;
import com.easysort.platform.fabric.client.screen.ItemCableScreen;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import com.easysort.platform.fabric.client.screen.OrganiserScreen;
import com.easysort.core.action.AddonAction;
import com.easysort.core.action.EasySortAction;
import com.easysort.platform.fabric.EasySort;
import com.easysort.platform.fabric.client.config.EasySortClientConfig;
import com.easysort.core.talent.Limits;
import com.easysort.core.talent.Talent;
import com.easysort.platform.common.ClientTalents;
import com.easysort.platform.fabric.network.TalentsPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.EnumMap;
import java.util.Map;

public final class EasySortClient implements ClientModInitializer {

	private static final KeyMapping.Category CATEGORY =
			KeyMapping.Category.register(Identifier.fromNamespaceAndPath(EasySort.MOD_ID, "easy_sort"));

	// All unbound by default, so the mod never takes a key the player already
	// uses. Players pick their own under Controls > Key Binds > Easy Sort.
	private static final Map<EasySortAction, KeyMapping> KEYS = new EnumMap<>(EasySortAction.class);
	private static final Map<AddonAction, KeyMapping> ADDON_KEYS = new java.util.LinkedHashMap<>();

	@Override
	public void onInitializeClient() {
		EasySortClientConfig.load();
		MenuScreens.register(DeskContent.menu, DeskScreen::new);
		MenuScreens.register(MachineContent.generatorMenu, GeneratorScreen::new);
		MenuScreens.register(MachineContent.organiserMenu, OrganiserScreen::new);
		MenuScreens.register(MachineContent.itemCableMenu, ItemCableScreen::new);
		MenuScreens.register(MachineContent.compactMenu, CompactScreen::new);
		MenuScreens.register(MachineContent.magicChestSmallMenu, MagicChestScreen::new);
		MenuScreens.register(MachineContent.magicChestMenu, MagicChestScreen::new);
		BlockEntityRenderers.register(MachineContent.magicChestType, MagicChestRenderer::new);
		// The screens and renderers of add-ons ("easysort-client" entrypoint).
		for (var addon : net.fabricmc.loader.api.FabricLoader.getInstance().getEntrypointContainers("easysort-client",
				com.easysort.api.client.EasySortClientAddon.class)) {
			com.easysort.platform.client.ClientContent.add(addon.getEntrypoint());
		}
		com.easysort.platform.client.ClientContent.Sink sink = new com.easysort.platform.client.ClientContent.Sink() {
			@Override
			public <M extends net.minecraft.world.inventory.AbstractContainerMenu, U extends Screen & net.minecraft.client.gui.screens.inventory.MenuAccess<M>> void screen(
					net.minecraft.world.inventory.MenuType<M> menu, com.easysort.api.client.ClientRegistrar.ScreenFactory<M, U> screen) {
				MenuScreens.register(menu, screen::create);
			}

			@Override
			public <T extends net.minecraft.world.level.block.entity.BlockEntity, S extends net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState> void renderer(
					net.minecraft.world.level.block.entity.BlockEntityType<T> type,
					net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<T, S> provider) {
				BlockEntityRenderers.register(type, provider);
			}
		};
		com.easysort.platform.client.ClientContent.applyScreens(sink);
		com.easysort.platform.client.ClientContent.applyRenderers(sink);
		ClientTickEvents.END_CLIENT_TICK.register(minecraft -> MachineOutlines.tick());
		// Under the name of every Easy Sort item: "Hold Shift for details", and the details on Shift.
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> EasySortTooltips.add(stack, Minecraft.getInstance().hasShiftDown(), lines));
		HandbookItem.opener = () -> Minecraft.getInstance().setScreenAndShow(new HandbookScreen(null, HandbookScreen.CONTENTS));
		com.easysort.platform.common.AddonBookItem.opener = modId -> Minecraft.getInstance().setScreenAndShow(new HandbookScreen(null, modId, HandbookScreen.CONTENTS));

		// The server's add-ons must be the same as ours, or the desk and the buttons would show the wrong things.
		ClientPlayNetworking.registerGlobalReceiver(com.easysort.platform.fabric.network.RosterPayload.TYPE, (payload, context) -> {
			Component problem = com.easysort.platform.common.RosterCheck.problem(payload.roster());
			if (problem != null) {
				context.client().disconnect(new net.minecraft.client.gui.screens.DisconnectedScreen(
						new net.minecraft.client.gui.screens.TitleScreen(), Component.translatable("easy-sort.roster.screen"), problem), false);
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(TalentsPayload.TYPE,
				(payload, context) -> ClientTalents.set(new Limits(Talent.fromIds(payload.talents()), payload.stars(), payload.profiles())));
		ClientTickEvents.END_CLIENT_TICK.register(client -> ClientFavorites.tick());
		ClientTickEvents.END_CLIENT_TICK.register(client -> ClientActions.autoSortTick());
		ClientTickEvents.END_CLIENT_TICK.register(client -> ClientActions.addonKeysInGame(ADDON_KEYS));
		HelpClient.key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.easy-sort.help", 72 /* H */, CATEGORY));
		ClientTickEvents.END_CLIENT_TICK.register(client -> HelpClient.tick());
		ClientPlayNetworking.registerGlobalReceiver(com.easysort.platform.fabric.network.HelpReplyPayload.TYPE,
				(payload, context) -> com.easysort.platform.common.ClientHelp.receive(new com.easysort.platform.common.machine.InventoryHelp.Reply(
						payload.kind(), payload.positions(), payload.texts()), context.client().level == null ? 0 : context.client().level.getGameTime()));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			ClientTalents.reset();
			com.easysort.platform.common.ClientHelp.reset();
		});

		for (EasySortAction action : EasySortAction.values()) {
			KEYS.put(action, KeyMappingHelper.registerKeyMapping(
					new KeyMapping(action.keyTranslationKey(), InputConstants.UNKNOWN.getValue(), CATEGORY)));
		}

		// Add-ons were loaded in the main entrypoint, which runs before this one.
		for (AddonAction action : AddonAction.all()) {
			ADDON_KEYS.put(action, KeyMappingHelper.registerKeyMapping(
					new KeyMapping(action.keyTranslationKey(), InputConstants.UNKNOWN.getValue(), CATEGORY)));
		}

		// These only fire while a container-type screen is open, matching where
		// the in-screen sort buttons live - not a fully global hotkey (yet).
		//
		// KeyMapping.consumeClick() (the previous approach here) is backed by
		// KeyMapping.click(), which vanilla only calls when Minecraft.screen
		// == null - it never fires while any Screen is open, so it could
		// never work for these. Hooking the per-screen keyboard event instead
		// and matching key presses directly against the KeyMapping actually
		// works while a container screen is open.
		ScreenEvents.BEFORE_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			if (!(screen instanceof AbstractContainerScreen<?> containerScreen)) {
				return;
			}
			ScreenKeyboardEvents.afterKeyPress(screen).register((s, keyEvent) -> {
				// Fabric's afterKeyPress fires even when the screen already used the
				// key (NeoForge's ScreenEvent.KeyPressed.Post does not). Without this,
				// typing a bound letter in the anvil rename box or the creative search
				// box would also trigger its action. Does not cover the recipe book's
				// search box: vanilla keeps it private inside its own component.
				if (isTypingInTextBox(s)) {
					return;
				}
				KEYS.forEach((action, key) -> {
					if (key.matches(keyEvent) && ClientActions.isAvailable(action, containerScreen.getMenu())) {
						ClientActions.perform(action, containerScreen, containerScreen.getMenu());
					}
				});
				ADDON_KEYS.forEach((action, key) -> {
					if (key.matches(keyEvent) && ClientActions.isAvailable(action, containerScreen.getMenu())) {
						ClientActions.performAddon(action, containerScreen.getMenu());
					}
				});
			});
		});
	}

	// Asks the text boxes themselves instead of the screen's focus: the creative
	// search box is focused without the screen knowing about it.
	private static boolean isTypingInTextBox(Screen screen) {
		return screen.children().stream().anyMatch(child -> child instanceof EditBox box && box.canConsumeInput());
	}
}
