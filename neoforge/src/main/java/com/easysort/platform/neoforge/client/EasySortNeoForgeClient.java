package com.easysort.platform.neoforge.client;

import com.easysort.platform.neoforge.client.screen.CompactScreen;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.minecraft.client.Minecraft;
import com.easysort.platform.neoforge.client.screen.MagicChestScreen;
import com.easysort.platform.neoforge.client.screen.HandbookScreen;
import com.easysort.platform.common.HandbookItem;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import com.easysort.platform.neoforge.client.screen.DeskScreen;
import com.easysort.platform.common.desk.DeskContent;
import com.easysort.platform.common.machine.MachineContent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import com.easysort.platform.neoforge.client.screen.GeneratorScreen;
import com.easysort.platform.common.EasySortTooltips;
import com.easysort.platform.neoforge.client.screen.ItemCableScreen;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import com.easysort.platform.neoforge.client.screen.OrganiserScreen;
import com.easysort.core.action.EasySortAction;
import com.easysort.platform.common.ClientTalents;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import com.easysort.platform.neoforge.EasySortNeoForge;
import com.easysort.platform.neoforge.client.config.EasySortClientConfig;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.EnumMap;
import java.util.Map;

/**
 * Client-only setup. Only ever touched from a Dist.CLIENT-gated branch in
 * EasySortNeoForge's constructor, so this class (and the client-only
 * NeoForge/vanilla classes it references) never loads on a dedicated server.
 */
public final class EasySortNeoForgeClient {

	private static final KeyMapping.Category CATEGORY =
			new KeyMapping.Category(Identifier.fromNamespaceAndPath(EasySortNeoForge.MOD_ID, "easy_sort"));

	// All unbound by default, so the mod never takes a key the player already
	// uses. Players pick their own under Controls > Key Binds > Easy Sort.
	public static void registerConfigScreen(net.neoforged.fml.ModContainer modContainer) {
		modContainer.registerExtensionPoint(net.neoforged.neoforge.client.gui.IConfigScreenFactory.class,
				(container, parent) -> new com.easysort.platform.neoforge.client.screen.EasySortConfigScreen(parent));
	}

	private static final Map<EasySortAction, KeyMapping> KEYS = new EnumMap<>(EasySortAction.class);
	private static final Map<com.easysort.core.action.AddonAction, KeyMapping> ADDON_KEYS = new java.util.LinkedHashMap<>();

	private EasySortNeoForgeClient() {
	}

	public static void init(IEventBus modEventBus) {
		EasySortClientConfig.load();
		HandbookItem.opener = () -> Minecraft.getInstance().setScreenAndShow(new HandbookScreen(null, HandbookScreen.CONTENTS));
		com.easysort.platform.common.AddonBookItem.opener = modId -> Minecraft.getInstance().setScreenAndShow(new HandbookScreen(null, modId, HandbookScreen.CONTENTS));
		modEventBus.addListener(EasySortNeoForgeClient::registerKeyMappings);
		modEventBus.addListener((RegisterMenuScreensEvent event) -> {
			event.register(DeskContent.menu, DeskScreen::new);
			event.register(MachineContent.generatorMenu, GeneratorScreen::new);
			event.register(MachineContent.organiserMenu, OrganiserScreen::new);
			event.register(MachineContent.itemCableMenu, ItemCableScreen::new);
			event.register(MachineContent.compactMenu, CompactScreen::new);
			event.register(MachineContent.magicChestSmallMenu, MagicChestScreen::new);
			event.register(MachineContent.magicChestMenu, MagicChestScreen::new);
			com.easysort.platform.client.ClientContent.applyScreens(new com.easysort.platform.client.ClientContent.Sink() {
				@Override
				public <M extends net.minecraft.world.inventory.AbstractContainerMenu, U extends net.minecraft.client.gui.screens.Screen & net.minecraft.client.gui.screens.inventory.MenuAccess<M>> void screen(
						net.minecraft.world.inventory.MenuType<M> menu, com.easysort.api.client.ClientRegistrar.ScreenFactory<M, U> screen) {
					event.register(menu, screen::create);
				}

				@Override
				public <T extends net.minecraft.world.level.block.entity.BlockEntity, S extends net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState> void renderer(
						net.minecraft.world.level.block.entity.BlockEntityType<T> type,
						net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<T, S> provider) {
				}
			});
		});
		NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> ClientFavorites.tick());
		NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> ClientActions.autoSortTick());
		NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> HelpClient.tick());
		NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> ClientActions.addonKeysInGame(ADDON_KEYS));
		NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> MachineOutlines.tick());
		// Under the name of every Easy Sort item: "Hold Shift for details", and the details on Shift.
		NeoForge.EVENT_BUS.addListener((ItemTooltipEvent event) ->
				EasySortTooltips.add(event.getItemStack(), net.minecraft.client.Minecraft.getInstance().hasShiftDown(), event.getToolTip()));
		modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
			event.registerBlockEntityRenderer(MachineContent.magicChestType, MagicChestRenderer::new);
			com.easysort.platform.client.ClientContent.applyRenderers(new com.easysort.platform.client.ClientContent.Sink() {
				@Override
				public <M extends net.minecraft.world.inventory.AbstractContainerMenu, U extends net.minecraft.client.gui.screens.Screen & net.minecraft.client.gui.screens.inventory.MenuAccess<M>> void screen(
						net.minecraft.world.inventory.MenuType<M> menu, com.easysort.api.client.ClientRegistrar.ScreenFactory<M, U> screen) {
				}

				@Override
				public <T extends net.minecraft.world.level.block.entity.BlockEntity, S extends net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState> void renderer(
						net.minecraft.world.level.block.entity.BlockEntityType<T> type,
						net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<T, S> provider) {
					event.registerBlockEntityRenderer(type, provider);
				}
			});
		});
		NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
			ClientTalents.reset();
			com.easysort.platform.common.ClientHelp.reset();
		});
		NeoForge.EVENT_BUS.addListener(EasySortNeoForgeClient::onScreenKeyPressed);
	}

	private static void registerKeyMappings(RegisterKeyMappingsEvent event) {
		HelpClient.key = new KeyMapping("key.easy-sort.help", 72 /* H */, CATEGORY);
		event.register(HelpClient.key);
		for (EasySortAction action : EasySortAction.values()) {
			KeyMapping key = new KeyMapping(action.keyTranslationKey(), InputConstants.UNKNOWN.getValue(), CATEGORY);
			KEYS.put(action, key);
			event.register(key);
		}
		// Loads the add-ons now if nothing did yet; it does nothing the second time.
		com.easysort.platform.common.AddonLoader.load();
		for (com.easysort.core.action.AddonAction action : com.easysort.core.action.AddonAction.all()) {
			KeyMapping key = new KeyMapping(action.keyTranslationKey(), InputConstants.UNKNOWN.getValue(), CATEGORY);
			ADDON_KEYS.put(action, key);
			event.register(key);
		}
	}

	// These only fire while a container-type screen is open, matching where the
	// in-screen sort buttons live - not a fully global hotkey (yet).
	//
	// KeyMapping.consumeClick() (the previous approach here) is backed by
	// KeyMapping.click(), which vanilla only calls when Minecraft.screen ==
	// null - it never fires while any Screen is open, so it could never work
	// for these. Hooking the screen keyboard event instead and matching key
	// presses directly against the KeyMapping actually works while a
	// container screen is open.
	private static void onScreenKeyPressed(ScreenEvent.KeyPressed.Post event) {
		if (!(event.getScreen() instanceof AbstractContainerScreen<?> containerScreen)) {
			return;
		}
		// isActiveAndMatches, not matches: NeoForge lets players bind Ctrl/Shift/Alt
		// combinations, and matches() ignores that part.
		InputConstants.Key pressed = InputConstants.getKey(event.getKeyEvent());
		KEYS.forEach((action, key) -> {
			if (key.isActiveAndMatches(pressed) && ClientActions.isAvailable(action, containerScreen.getMenu())) {
				ClientActions.perform(action, containerScreen, containerScreen.getMenu());
			}
		});
		ADDON_KEYS.forEach((action, key) -> {
			if (key.isActiveAndMatches(pressed) && ClientActions.isAvailable(action, containerScreen.getMenu())) {
				ClientActions.performAddon(action, containerScreen.getMenu());
			}
		});
	}
}
