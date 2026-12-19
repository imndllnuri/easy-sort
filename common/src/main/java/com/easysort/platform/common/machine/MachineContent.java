package com.easysort.platform.common.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * What both loaders register for the machines. The types are created by each loader,
 * whose way of making them differs.
 */
public final class MachineContent {

	public static final String GENERATOR = "generator";
	public static final String CABLE = "cable";

	/** The registered name of a generator. The copper one keeps the first name, "generator", for old worlds. */
	public static String generator(com.easysort.core.machine.PowerRules.Tier tier) {
		return tier == com.easysort.core.machine.PowerRules.Tier.COPPER ? GENERATOR : GENERATOR + "_" + tier.id();
	}

	public static final String ORGANISER = "organiser";
	public static final String MAGIC_CHEST = "magic_chest";
	public static final String MAGIC_CORE = "magic_core";
	public static final String ORGANISER_CORE = "organiser_core";
	public static final String COPPER_CABLE_CORE = "copper_cable_core";
	public static final String GOLD_CABLE_CORE = "gold_cable_core";
	public static final String DIAMOND_CABLE_CORE = "diamond_cable_core";
	public static final String ITEM_PUMP = "item_pump";
	public static final String COPPER_ITEM_CABLE = "item_cable_copper";
	public static final String GOLD_ITEM_CABLE = "item_cable_gold";
	public static final String DIAMOND_ITEM_CABLE = "item_cable_diamond";

	public static BlockEntityType<GeneratorBlockEntity> generatorType;
	public static MenuType<GeneratorMenu> generatorMenu;

	/** One type for the three item cable blocks. */
	public static BlockEntityType<ItemCableBlockEntity> itemCableType;
	public static MenuType<ItemCableMenu> itemCableMenu;
	public static MenuType<CompactMenu> compactMenu;

	public static BlockEntityType<OrganiserBlockEntity> organiserType;
	public static MenuType<OrganiserMenu> organiserMenu;

	public static BlockEntityType<MagicChestBlockEntity> magicChestType;
	// Typed as ChestMenu so the vanilla chest screen can be built on them.
	public static MenuType<ChestMenu> magicChestSmallMenu;
	public static MenuType<ChestMenu> magicChestMenu;

	/** Replaced by each loader. */
	public static ForeignPower foreignPower = new ForeignPower() {
		@Override
		public boolean connects(Level level, BlockPos pos, Direction side) {
			return false;
		}

		@Override
		public int insert(Level level, BlockPos pos, Direction side, int offered) {
			return 0;
		}
	};

	/** Replaced by each loader: other mods' item storage. */
	public static ForeignItems foreignItems = (level, pos, face) -> null;

	/** The registered name of a power cable block. Copper keeps the first name, "cable", for old worlds. */
	public static String powerCable(com.easysort.core.machine.PowerRules.Tier tier) {
		return tier == com.easysort.core.machine.PowerRules.Tier.COPPER ? CABLE : CABLE + "_" + tier.id();
	}

	/** The registered name of an item cable block. */
	public static String itemCable(com.easysort.core.machine.CableRules.Tier tier) {
		return "item_cable_" + tier.id();
	}

	private MachineContent() {
	}
}
