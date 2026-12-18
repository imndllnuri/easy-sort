package com.easysort.platform.neoforge;

import com.easysort.platform.common.machine.CableBlock;
import com.easysort.platform.common.machine.ForeignPower;
import com.easysort.platform.common.machine.GeneratorBlock;
import com.easysort.platform.common.machine.GeneratorBlockEntity;
import com.easysort.platform.common.machine.GeneratorMenu;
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
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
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
		DeferredBlock<GeneratorBlock> generator = blocks.registerBlock(MachineContent.GENERATOR, GeneratorBlock::new,
				properties -> properties.mapColor(MapColor.METAL).strength(3.5F).sound(SoundType.METAL));
		added.add(items.registerSimpleBlockItem(generator));
		DeferredBlock<CableBlock> cable = blocks.registerBlock(MachineContent.CABLE, CableBlock::new,
				properties -> properties.mapColor(MapColor.METAL).strength(0.5F).sound(SoundType.METAL).noOcclusion());
		added.add(items.registerSimpleBlockItem(cable));

		DeferredRegister<BlockEntityType<?>> entities = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, "easysort");
		entities.register(MachineContent.GENERATOR,
				() -> MachineContent.generatorType = new BlockEntityType<>(GeneratorBlockEntity::new, generator.get()));
		entities.register(modEventBus);
		DeferredRegister<MenuType<?>> menus = DeferredRegister.create(Registries.MENU, "easysort");
		menus.register(MachineContent.GENERATOR,
				() -> MachineContent.generatorMenu = new MenuType<>(GeneratorMenu::new, FeatureFlags.VANILLA_SET));
		menus.register(modEventBus);

		modEventBus.addListener((RegisterCapabilitiesEvent event) -> event.registerBlockEntity(Capabilities.Energy.BLOCK,
				MachineContent.generatorType, (entity, side) -> new BufferHandler(entity, entity.power(), false)));
		MachineContent.foreignPower = new ForeignPower() {
			@Override
			public boolean connects(Level level, BlockPos pos, Direction side) {
				return level.getCapability(Capabilities.Energy.BLOCK, pos, side) != null;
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
