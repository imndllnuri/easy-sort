package com.easysort.api.client;

import com.easysort.api.Registered;
import com.easysort.platform.client.ClientContent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** What an add-on uses to add client things. See {@link EasySortClientAddon}. */
public final class ClientRegistrar {

	/** Only Easy Sort makes registrars. */
	public ClientRegistrar() {
	}

	/** Makes the screen of a menu. Usually {@code MyScreen::new}, a constructor with (menu, inventory, title). */
	@FunctionalInterface
	public interface ScreenFactory<M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> {
		U create(M menu, Inventory inventory, Component title);
	}

	/** Opens {@code screen} when the server opens the menu of this type. */
	public <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void screen(Registered<MenuType<M>> menu,
			ScreenFactory<M, U> screen) {
		ClientContent.addScreen(sink -> sink.screen(menu.get(), screen));
	}

	/** Draws a block entity of this type with a renderer. */
	public <T extends BlockEntity, S extends BlockEntityRenderState> void blockEntityRenderer(
			Registered<BlockEntityType<T>> type, BlockEntityRendererProvider<T, S> provider) {
		ClientContent.addRenderer(sink -> sink.renderer(type.get(), provider));
	}
}
