package com.easysort.api;

import com.easysort.platform.common.AddonContent;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.function.Function;
import java.util.function.UnaryOperator;

/**
 * Adds blocks, items, block entity types and menu types to the game, the same way on Fabric and NeoForge,
 * so the code of your add-on can be shared. Get it from {@link EasySortRegistrar#content()}.
 *
 * <p>You ask now, Easy Sort makes them a bit later (blocks, then items, then block entity types, then
 * menu types) and you get a {@link Registered} ticket back. Their ids are {@code modid:name}.
 *
 * <p>What this does not do, on purpose: energy and item storage of other mods, ticking and events. Those
 * are different on each loader. Do them in the loader part of your add-on with the loader's own API.
 * Screens and renderers are client only: see {@code EasySortClientAddon}.
 */
public final class ContentRegistrar {

	private final String namespace;

	ContentRegistrar(String namespace) {
		this.namespace = namespace;
	}

	private Identifier id(String name) {
		return Identifier.fromNamespaceAndPath(namespace, name);
	}

	/**
	 * A block without an item. For most blocks use {@link #blockWithItem}.
	 *
	 * @param factory usually {@code MyBlock::new}, a constructor that takes the properties
	 * @param properties changes the plain properties, for example {@code p -> p.strength(2).sound(SoundType.METAL)}
	 */
	public <B extends Block> Registered<B> block(String name, Function<BlockBehaviour.Properties, B> factory,
			UnaryOperator<BlockBehaviour.Properties> properties) {
		Identifier id = id(name);
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id);
		return AddonContent.queue(AddonContent.Kind.BLOCK, id,
				() -> factory.apply(properties.apply(BlockBehaviour.Properties.of()).setId(key)), false);
	}

	/** A block and its item (same name). The item shows in the creative tab of Easy Sort. */
	public <B extends Block> Registered<B> blockWithItem(String name, Function<BlockBehaviour.Properties, B> factory,
			UnaryOperator<BlockBehaviour.Properties> properties) {
		Registered<B> block = block(name, factory, properties);
		Identifier id = id(name);
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
		AddonContent.queue(AddonContent.Kind.ITEM, id,
				() -> new BlockItem(block.get(), new Item.Properties().setId(key).useBlockDescriptionPrefix()), true);
		return block;
	}

	/** An item. It shows in the creative tab of Easy Sort. */
	public <I extends Item> Registered<I> item(String name, Function<Item.Properties, I> factory) {
		return item(name, factory, true);
	}

	/** An item; say if it shows in the creative tab of Easy Sort. */
	public <I extends Item> Registered<I> item(String name, Function<Item.Properties, I> factory, boolean inCreativeTab) {
		Identifier id = id(name);
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
		return AddonContent.queue(AddonContent.Kind.ITEM, id, () -> factory.apply(new Item.Properties().setId(key)), inCreativeTab);
	}

	/**
	 * A block entity type: the thing that keeps data for a block (items, numbers). Pass the blocks that use it.
	 *
	 * @param factory usually {@code MyBlockEntity::new}, a constructor taking a position and a block state
	 */
	@SafeVarargs
	public final <T extends BlockEntity> Registered<BlockEntityType<T>> blockEntity(String name,
			BlockEntityType.BlockEntitySupplier<? extends T> factory, Registered<? extends Block>... blocks) {
		return AddonContent.queue(AddonContent.Kind.BLOCK_ENTITY, id(name), () -> {
			Block[] list = new Block[blocks.length];
			for (int i = 0; i < blocks.length; i++) {
				list[i] = blocks[i].get();
			}
			return new BlockEntityType<T>(factory::create, new java.util.HashSet<>(java.util.Arrays.asList(list)));
		}, false);
	}

	/**
	 * A menu type: the link between a server menu (slots, buttons) and the screen on the client.
	 *
	 * @param factory what the client uses to build the menu: usually {@code MyMenu::new} with the arguments
	 *                (window id, player inventory)
	 */
	public <M extends AbstractContainerMenu> Registered<MenuType<M>> menu(String name, MenuFactory<M> factory) {
		return AddonContent.queue(AddonContent.Kind.MENU, id(name), () -> AddonContent.menuMaker.make(factory), false);
	}

	/** Makes a menu on the client: usually {@code MyMenu::new}, a constructor with (window id, player inventory). */
	@FunctionalInterface
	public interface MenuFactory<M extends AbstractContainerMenu> {
		M create(int containerId, net.minecraft.world.entity.player.Inventory inventory);
	}
}
