package com.easysort.platform.fabric;

import com.easysort.core.machine.CableRules;
import com.easysort.core.machine.PowerRules;
import com.easysort.platform.common.machine.CableBlock;
import com.easysort.platform.common.machine.ItemCableBlock;
import com.easysort.platform.common.machine.ItemCableBlockEntity;
import com.easysort.platform.common.machine.ItemCableMenu;
import com.easysort.platform.common.machine.CompactMenu;
import com.easysort.platform.common.machine.Compacting;
import com.easysort.platform.common.machine.ForeignPower;
import com.easysort.platform.common.machine.GeneratorBlock;
import com.easysort.platform.common.machine.GeneratorBlockEntity;
import com.easysort.platform.common.machine.GeneratorMenu;
import com.easysort.platform.common.machine.Linking;
import com.easysort.platform.common.machine.MagicChestBlock;
import com.easysort.platform.common.machine.MagicChestBlockEntity;
import com.easysort.platform.common.machine.MagicChestMenu;
import com.easysort.platform.common.machine.OrganiserBlock;
import com.easysort.platform.common.machine.OrganiserBlockEntity;
import com.easysort.platform.common.machine.OrganiserMenu;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import com.easysort.platform.common.machine.MachineContent;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import team.reborn.energy.api.EnergyStorage;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.UnaryOperator;

/** Registers the machines on Fabric. */
final class FabricMachines {

	private FabricMachines() {
	}

	/** @return the items, for the creative tab */
	static List<Item> register() {
		List<Item> items = new ArrayList<>();
		Block[] generators = new Block[PowerRules.Tier.values().length];
		for (PowerRules.Tier tier : PowerRules.Tier.values()) {
			generators[tier.ordinal()] = block(MachineContent.generator(tier), properties -> new GeneratorBlock(properties, tier),
					properties -> properties.mapColor(MapColor.METAL).strength(3.5F).sound(SoundType.METAL)
							.requiresCorrectToolForDrops().lightLevel(state -> state.getValue(GeneratorBlock.LIT) ? 13 : 0), items);
		}
		for (PowerRules.Tier tier : PowerRules.Tier.values()) {
			block(MachineContent.powerCable(tier), properties -> new CableBlock(properties, tier),
					properties -> properties.mapColor(MapColor.METAL).strength(2.0F).sound(SoundType.METAL).noOcclusion()
							.requiresCorrectToolForDrops(), items);
		}

		Block[] itemCables = new Block[CableRules.Tier.values().length];
		for (CableRules.Tier tier : CableRules.Tier.values()) {
			itemCables[tier.ordinal()] = block(MachineContent.itemCable(tier), properties -> new ItemCableBlock(properties, tier),
					properties -> properties.mapColor(MapColor.METAL).strength(2.0F).sound(SoundType.METAL).noOcclusion()
							.requiresCorrectToolForDrops(), items);
		}
		block(MachineContent.ITEM_PUMP, ItemCableBlock::pump,
				properties -> properties.mapColor(MapColor.METAL).strength(2.5F).sound(SoundType.METAL).noOcclusion()
						.requiresCorrectToolForDrops(), items);
		MachineContent.itemCableType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("item_cable"),
				FabricBlockEntityTypeBuilder.create(ItemCableBlockEntity::new, itemCables).build());

		MachineContent.itemCableMenu = Registry.register(BuiltInRegistries.MENU, id("item_cable"),
				new MenuType<>(ItemCableMenu::new, FeatureFlags.VANILLA_SET));
		MachineContent.compactMenu = Registry.register(BuiltInRegistries.MENU, id("compact"),
				new MenuType<>(CompactMenu::new, FeatureFlags.VANILLA_SET));
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(
				server -> server.getAllLevels().forEach(Compacting::tick));

		Block organiser = block(MachineContent.ORGANISER, OrganiserBlock::new,
				properties -> properties.mapColor(MapColor.METAL).strength(3.5F).sound(SoundType.METAL).requiresCorrectToolForDrops(), items);
		item(MachineContent.ORGANISER_CORE, items);
		item(MachineContent.COPPER_CABLE_CORE, items);
		item(MachineContent.GOLD_CABLE_CORE, items);
		item(MachineContent.DIAMOND_CABLE_CORE, items);
		MachineContent.organiserType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(MachineContent.ORGANISER),
				FabricBlockEntityTypeBuilder.create(OrganiserBlockEntity::new, organiser).build());
		MachineContent.organiserMenu = Registry.register(BuiltInRegistries.MENU, id(MachineContent.ORGANISER),
				new MenuType<>(OrganiserMenu::new, FeatureFlags.VANILLA_SET));
		EnergyStorage.SIDED.registerForBlockEntity((entity, side) -> new BufferStorage(entity, entity.power(), true),
				MachineContent.organiserType);
		// After the default phase, so a claim or protection mod can refuse the click first.
		Identifier linking = id("linking");
		UseBlockCallback.EVENT.addPhaseOrdering(Event.DEFAULT_PHASE, linking);
		UseBlockCallback.EVENT.register(linking, (player, level, hand, hit) -> player instanceof ServerPlayer user
				&& (hand == InteractionHand.MAIN_HAND && Linking.onUseBlock(user, hit.getBlockPos())
						|| Compacting.onUseBlock(user, hand, hit.getBlockPos()))
						? InteractionResult.SUCCESS : InteractionResult.PASS);

		Block magicChest = block(MachineContent.MAGIC_CHEST, MagicChestBlock::new,
				properties -> properties.mapColor(MapColor.COLOR_PURPLE).strength(2.5F).sound(SoundType.WOOD).noOcclusion(), items);
		item(MachineContent.MAGIC_CORE, items);
		MachineContent.magicChestSmallMenu = Registry.register(BuiltInRegistries.MENU, id(MachineContent.MAGIC_CHEST + "_small"),
				new MenuType<>((menu, inventory) -> MagicChestMenu.client(menu, inventory, 3), FeatureFlags.VANILLA_SET));
		MachineContent.magicChestMenu = Registry.register(BuiltInRegistries.MENU, id(MachineContent.MAGIC_CHEST),
				new MenuType<>((menu, inventory) -> MagicChestMenu.client(menu, inventory, 6), FeatureFlags.VANILLA_SET));
		MachineContent.magicChestType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(MachineContent.MAGIC_CHEST),
				FabricBlockEntityTypeBuilder.create(MagicChestBlockEntity::new, magicChest).build());

		MachineContent.generatorType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(MachineContent.GENERATOR),
				FabricBlockEntityTypeBuilder.create(GeneratorBlockEntity::new, generators).build());
		MachineContent.generatorMenu = Registry.register(BuiltInRegistries.MENU, id(MachineContent.GENERATOR),
				new MenuType<>(GeneratorMenu::new, FeatureFlags.VANILLA_SET));

		EnergyStorage.SIDED.registerForBlockEntity((entity, side) -> new BufferStorage(entity, entity.power(), false),
				MachineContent.generatorType);
		MachineContent.foreignItems = (level, pos, face) -> {
			Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, pos, face);
			return storage == null ? null : new StorageEnd(storage);
		};
		MachineContent.foreignPower = new ForeignPower() {
			@Override
			public boolean connects(Level level, BlockPos pos, Direction side) {
				return EnergyStorage.SIDED.find(level, pos, side) != null;
			}

			@Override
			public boolean supplies(Level level, BlockPos pos, Direction side) {
				EnergyStorage storage = EnergyStorage.SIDED.find(level, pos, side);
				return storage != null && storage.supportsExtraction();
			}

			@Override
			public int extract(Level level, BlockPos pos, Direction side, int wanted) {
				EnergyStorage storage = EnergyStorage.SIDED.find(level, pos, side);
				if (storage == null || !storage.supportsExtraction()) {
					return 0;
				}
				try (Transaction transaction = Transaction.openOuter()) {
					int given = (int) storage.extract(wanted, transaction);
					transaction.commit();
					return given;
				}
			}

			@Override
			public int insert(Level level, BlockPos pos, Direction side, int offered) {
				EnergyStorage storage = EnergyStorage.SIDED.find(level, pos, side);
				if (storage == null || !storage.supportsInsertion()) {
					return 0;
				}
				try (Transaction transaction = Transaction.openOuter()) {
					int taken = (int) storage.insert(offered, transaction);
					transaction.commit();
					return taken;
				}
			}
		};
		return items;
	}

	private static void item(String name, List<Item> items) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
		items.add(Registry.register(BuiltInRegistries.ITEM, key, new Item(new Item.Properties().setId(key))));
	}

	private static Identifier id(String name) {
		return Identifier.fromNamespaceAndPath("easysort", name);
	}

	private static Block block(String name, Function<BlockBehaviour.Properties, Block> factory,
			UnaryOperator<BlockBehaviour.Properties> properties, List<Item> items) {
		ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id(name));
		Block block = Registry.register(BuiltInRegistries.BLOCK, blockKey,
				factory.apply(properties.apply(BlockBehaviour.Properties.of()).setId(blockKey)));
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id(name));
		items.add(Registry.register(BuiltInRegistries.ITEM, itemKey,
				new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix())));
		return block;
	}
}
