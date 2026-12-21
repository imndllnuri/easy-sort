package com.easysort.platform.client;

import com.easysort.api.client.ClientRegistrar;
import com.easysort.api.client.EasySortClientAddon;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Screens and renderers of add-ons. Client only: only loaded by the client side of a loader.
 * Add-ons queue them; the loader applies them when the game asks (NeoForge: its registration
 * events; Fabric: client start-up).
 */
public final class ClientContent {

	/** What the loader does to register one screen or renderer. */
	public interface Sink {
		<M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void screen(MenuType<M> menu, ClientRegistrar.ScreenFactory<M, U> screen);

		<T extends BlockEntity, S extends BlockEntityRenderState> void renderer(BlockEntityType<T> type, BlockEntityRendererProvider<T, S> provider);
	}

	private static final List<Consumer<Sink>> SCREENS = new ArrayList<>();
	private static final List<Consumer<Sink>> RENDERERS = new ArrayList<>();
	private static final List<EasySortClientAddon> ADDONS = new ArrayList<>();
	private static boolean collected;

	private ClientContent() {
	}

	public static synchronized void add(EasySortClientAddon addon) {
		if (collected) {
			throw new IllegalStateException("Too late to add a client add-on: the client already started registering screens.");
		}
		ADDONS.add(addon);
	}

	public static void addScreen(Consumer<Sink> action) {
		SCREENS.add(action);
	}

	public static void addRenderer(Consumer<Sink> action) {
		RENDERERS.add(action);
	}

	/** Runs every client add-on once, so the queues are full. The loader calls this before it applies them. */
	public static synchronized void collect() {
		if (collected) {
			return;
		}
		collected = true;
		ClientRegistrar registrar = new ClientRegistrar();
		for (EasySortClientAddon addon : ADDONS) {
			addon.registerClient(registrar);
		}
	}

	public static synchronized void applyScreens(Sink sink) {
		collect();
		SCREENS.forEach(action -> action.accept(sink));
	}

	public static synchronized void applyRenderers(Sink sink) {
		collect();
		RENDERERS.forEach(action -> action.accept(sink));
	}
}
