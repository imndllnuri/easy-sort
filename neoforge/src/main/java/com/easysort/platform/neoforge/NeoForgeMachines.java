package com.easysort.platform.neoforge;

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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import com.easysort.platform.common.machine.MachineContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.ArrayList;
import java.util.List;

/** Registers the machines on NeoForge. */
final class NeoForgeMachines {

	private NeoForgeMachines() {
	}

	/** @return the items, for the creative tab */
	static List<DeferredItem<?>> register(IEventBus modEventBus, DeferredRegister.Blocks blocks, DeferredRegister.Items items) {
		List<DeferredItem<?>> added = new ArrayList<>();
		List<DeferredBlock<GeneratorBlock>> generators = new ArrayList<>();
		for (PowerRules.Tier tier : PowerRules.Tier.values()) {
			DeferredBlock<GeneratorBlock> generator = blocks.registerBlock(MachineContent.generator(tier),
					properties -> new GeneratorBlock(properties, tier),
					properties -> properties.mapColor(MapColor.METAL).strength(3.5F).sound(SoundType.METAL)
							.requiresCorrectToolForDrops().lightLevel(state -> state.getValue(GeneratorBlock.LIT) ? 13 : 0));
			generators.add(generator);
			added.add(items.registerSimpleBlockItem(generator));
		}
		for (PowerRules.Tier tier : PowerRules.Tier.values()) {
			DeferredBlock<CableBlock> cable = blocks.registerBlock(MachineContent.powerCable(tier),
					properties -> new CableBlock(properties, tier),
					properties -> properties.mapColor(MapColor.METAL).strength(2.0F).sound(SoundType.METAL).noOcclusion()
							.requiresCorrectToolForDrops());
			added.add(items.registerSimpleBlockItem(cable));
		}

		List<DeferredBlock<ItemCableBlock>> itemCables = new ArrayList<>();
		for (CableRules.Tier tier : CableRules.Tier.values()) {
			DeferredBlock<ItemCableBlock> itemCable = blocks.registerBlock(MachineContent.itemCable(tier),
					properties -> new ItemCableBlock(properties, tier),
					properties -> properties.mapColor(MapColor.METAL).strength(2.0F).sound(SoundType.METAL).noOcclusion()
							.requiresCorrectToolForDrops());
			itemCables.add(itemCable);
			added.add(items.registerSimpleBlockItem(itemCable));
		}

		DeferredBlock<ItemCableBlock> pump = blocks.registerBlock(MachineContent.ITEM_PUMP, ItemCableBlock::pump,
				properties -> properties.mapColor(MapColor.METAL).strength(2.5F).sound(SoundType.METAL).noOcclusion()
						.requiresCorrectToolForDrops());
		added.add(items.registerSimpleBlockItem(pump));

		DeferredBlock<OrganiserBlock> organiser = blocks.registerBlock(MachineContent.ORGANISER, OrganiserBlock::new,
				properties -> properties.mapColor(MapColor.METAL).strength(3.5F).sound(SoundType.METAL).requiresCorrectToolForDrops());
		added.add(items.registerSimpleBlockItem(organiser));
		added.add(items.registerItem(MachineContent.ORGANISER_CORE, Item::new));
		added.add(items.registerItem(MachineContent.COPPER_CABLE_CORE, Item::new));
		added.add(items.registerItem(MachineContent.GOLD_CABLE_CORE, Item::new));
		added.add(items.registerItem(MachineContent.DIAMOND_CABLE_CORE, Item::new));

		DeferredBlock<MagicChestBlock> magicChest = blocks.registerBlock(MachineContent.MAGIC_CHEST, MagicChestBlock::new,
				properties -> properties.mapColor(MapColor.COLOR_PURPLE).strength(2.5F).sound(SoundType.WOOD).noOcclusion());
		added.add(items.registerSimpleBlockItem(magicChest));
		added.add(items.registerItem(MachineContent.MAGIC_CORE, Item::new));

		DeferredRegister<BlockEntityType<?>> entities = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, "easysort");
		entities.register(MachineContent.GENERATOR,
				() -> MachineContent.generatorType = new BlockEntityType<>(GeneratorBlockEntity::new,
						generators.stream().map(DeferredBlock::get).toArray(net.minecraft.world.level.block.Block[]::new)));
		entities.register("item_cable", () -> MachineContent.itemCableType = new BlockEntityType<>(ItemCableBlockEntity::new,
				itemCables.stream().map(DeferredBlock::get).toArray(net.minecraft.world.level.block.Block[]::new)));
		entities.register(MachineContent.ORGANISER,
				() -> MachineContent.organiserType = new BlockEntityType<>(OrganiserBlockEntity::new, organiser.get()));
		entities.register(MachineContent.MAGIC_CHEST,
				() -> MachineContent.magicChestType = new BlockEntityType<>(MagicChestBlockEntity::new, magicChest.get()));
		entities.register(modEventBus);
		DeferredRegister<MenuType<?>> menus = DeferredRegister.create(Registries.MENU, "easysort");
		menus.register(MachineContent.GENERATOR,
				() -> MachineContent.generatorMenu = new MenuType<>(GeneratorMenu::new, FeatureFlags.VANILLA_SET));
		menus.register("item_cable",
				() -> MachineContent.itemCableMenu = new MenuType<>(ItemCableMenu::new, FeatureFlags.VANILLA_SET));
		menus.register("compact",
				() -> MachineContent.compactMenu = new MenuType<>(CompactMenu::new, FeatureFlags.VANILLA_SET));
		NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.LevelTickEvent.Post event) -> {
			if (event.getLevel() instanceof net.minecraft.server.level.ServerLevel level) {
				Compacting.tick(level);
			}
		});
		menus.register(MachineContent.ORGANISER,
				() -> MachineContent.organiserMenu = new MenuType<>(OrganiserMenu::new, FeatureFlags.VANILLA_SET));
		menus.register(MachineContent.MAGIC_CHEST + "_small", () -> MachineContent.magicChestSmallMenu =
				new MenuType<>((menu, inventory) -> MagicChestMenu.client(menu, inventory, 3), FeatureFlags.VANILLA_SET));
		menus.register(MachineContent.MAGIC_CHEST, () -> MachineContent.magicChestMenu =
				new MenuType<>((menu, inventory) -> MagicChestMenu.client(menu, inventory, 6), FeatureFlags.VANILLA_SET));
		menus.register(modEventBus);

		modEventBus.addListener((RegisterCapabilitiesEvent event) -> event.registerBlockEntity(Capabilities.Energy.BLOCK,
				MachineContent.generatorType, (entity, side) -> new BufferHandler(entity, entity.power(), false)));
		modEventBus.addListener((RegisterCapabilitiesEvent event) -> event.registerBlockEntity(Capabilities.Energy.BLOCK,
				MachineContent.organiserType, (entity, side) -> new BufferHandler(entity, entity.power(), true)));
		// Low priority, so a claim or protection mod can refuse the click first.
		NeoForge.EVENT_BUS.addListener(EventPriority.LOW, (PlayerInteractEvent.RightClickBlock event) -> {
			if (!event.getUseBlock().isFalse() && event.getEntity() instanceof ServerPlayer user && event.getHand() == InteractionHand.MAIN_HAND
					&& (Linking.onUseBlock(user, event.getPos()) || Compacting.onUseBlock(user, event.getHand(), event.getPos()))) {
				event.setCancellationResult(InteractionResult.SUCCESS);
				event.setCanceled(true);
			}
		});
		MachineContent.foreignItems = (level, pos, face) -> {
			ResourceHandler<ItemResource> handler = level.getCapability(Capabilities.Item.BLOCK, pos, face);
			return handler == null ? null : new HandlerEnd(handler);
		};
		MachineContent.foreignPower = new ForeignPower() {
			@Override
			public boolean connects(Level level, BlockPos pos, Direction side) {
				return level.getCapability(Capabilities.Energy.BLOCK, pos, side) != null;
			}

			@Override
			public boolean supplies(Level level, BlockPos pos, Direction side) {
				EnergyHandler handler = level.getCapability(Capabilities.Energy.BLOCK, pos, side);
				if (handler == null) {
					return false;
				}
				// Asks for one unit and gives it back, to see if it lets power out.
				try (Transaction transaction = Transaction.openRoot()) {
					return handler.extract(1, transaction) > 0;
				}
			}

			@Override
			public int extract(Level level, BlockPos pos, Direction side, int wanted) {
				EnergyHandler handler = level.getCapability(Capabilities.Energy.BLOCK, pos, side);
				if (handler == null) {
					return 0;
				}
				try (Transaction transaction = Transaction.openRoot()) {
					int given = handler.extract(wanted, transaction);
					transaction.commit();
					return given;
				}
			}

			@Override
			public int insert(Level level, BlockPos pos, Direction side, int offered) {
				EnergyHandler handler = level.getCapability(Capabilities.Energy.BLOCK, pos, side);
				if (handler == null) {
					return 0;
				}
				try (Transaction transaction = Transaction.openRoot()) {
					int taken = handler.insert(offered, transaction);
					transaction.commit();
					return taken;
				}
			}
		};
		return added;
	}
}
