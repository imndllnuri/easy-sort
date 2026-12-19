package com.easysort.gametest;

import com.easysort.core.machine.CableRules;
import com.easysort.platform.common.machine.ItemCableBlock;
import com.easysort.platform.common.machine.ItemCableBlock.Side;
import com.easysort.platform.common.machine.ItemCableBlockEntity;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Item cables really move items, and never make or lose any. */
public class CableGameTests {

	/** A copper cable with the given sides. Sides not named are joined only if a neighbour needs them. */
	private static BlockState cable(Object... sides) {
		BlockState state = MachineGameTests.block("item_cable_copper").defaultBlockState();
		for (int i = 0; i < sides.length; i += 2) {
			state = state.setValue(ItemCableBlock.side((Direction) sides[i]), (Side) sides[i + 1]);
		}
		return state;
	}

	private static Container container(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, net.minecraft.world.level.block.entity.BlockEntity.class) instanceof Container container
				? container : null;
	}

	private static int count(GameTestHelper helper, BlockPos pos, Item item) {
		Container container = container(helper, pos);
		int total = 0;
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			if (container.getItem(slot).is(item)) {
				total += container.getItem(slot).getCount();
			}
		}
		return total;
	}

	private static void put(GameTestHelper helper, BlockPos pos, ItemStack... stacks) {
		Container container = container(helper, pos);
		for (int i = 0; i < stacks.length; i++) {
			container.setItem(i, stacks[i]);
		}
	}

	/** Chest, Pull cable, Push cable, chest, in a row. */
	private static void line(GameTestHelper helper) {
		helper.setBlock(new BlockPos(0, 1, 1), Blocks.BARREL);
		helper.setBlock(new BlockPos(3, 1, 1), Blocks.BARREL);
		helper.setBlock(new BlockPos(1, 1, 1), cable(Direction.WEST, Side.PULL, Direction.EAST, Side.ARM));
		helper.setBlock(new BlockPos(2, 1, 1), cable(Direction.WEST, Side.ARM, Direction.EAST, Side.PUSH));
	}

	@GameTest(maxTicks = 120)
	public void aCableMovesItemsAndTheTotalStaysTheSame(GameTestHelper helper) {
		line(helper);
		BlockPos from = new BlockPos(0, 1, 1);
		BlockPos to = new BlockPos(3, 1, 1);
		put(helper, from, new ItemStack(Items.IRON_INGOT, 10), new ItemStack(Items.DIRT, 5));
		helper.runAfterDelay(45, () -> {
			int moved = count(helper, to, Items.IRON_INGOT);
			helper.assertTrue(moved >= 4 && moved % 4 == 0, Component.literal("moves are 4 items each, got " + moved));
			helper.assertTrue(count(helper, from, Items.IRON_INGOT) + moved == 10, Component.literal("iron was lost or made"));
			helper.assertTrue(count(helper, to, Items.DIRT) == 0, Component.literal("the iron slot goes first"));
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 120)
	public void aFullTargetKeepsTheItemsAtTheSource(GameTestHelper helper) {
		line(helper);
		BlockPos from = new BlockPos(0, 1, 1);
		BlockPos to = new BlockPos(3, 1, 1);
		put(helper, from, new ItemStack(Items.IRON_INGOT, 10));
		Container target = container(helper, to);
		for (int slot = 0; slot < target.getContainerSize(); slot++) {
			target.setItem(slot, new ItemStack(Items.STONE, 64));
		}
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(count(helper, from, Items.IRON_INGOT) == 10, Component.literal("nothing should leave a full line"));
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 120)
	public void aFilterLetsOnlyTheChosenItemsThrough(GameTestHelper helper) {
		line(helper);
		BlockPos from = new BlockPos(0, 1, 1);
		BlockPos to = new BlockPos(3, 1, 1);
		put(helper, from, new ItemStack(Items.IRON_INGOT, 10), new ItemStack(Items.DIRT, 10));
		ItemCableBlockEntity pull = helper.getBlockEntity(new BlockPos(1, 1, 1), ItemCableBlockEntity.class);
		// All but iron: the dirt moves.
		pull.setFilterBox(Direction.WEST, 0, new ItemStack(Items.IRON_INGOT));
		pull.setOnlyThese(Direction.WEST, false);
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(count(helper, to, Items.IRON_INGOT) == 0, Component.literal("iron should be kept back"));
			helper.assertTrue(count(helper, to, Items.DIRT) == 4, Component.literal("dirt should pass"));
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 120)
	public void aCableFeedsAFurnaceThroughItsTop(GameTestHelper helper) {
		BlockPos chest = new BlockPos(0, 2, 1);
		BlockPos furnace = new BlockPos(1, 1, 1);
		helper.setBlock(chest, Blocks.BARREL);
		helper.setBlock(furnace, Blocks.FURNACE);
		helper.setBlock(new BlockPos(1, 2, 1), cable(Direction.WEST, Side.PULL, Direction.DOWN, Side.PUSH));
		put(helper, chest, new ItemStack(Items.RAW_IRON, 10));
		helper.runAfterDelay(30, () -> {
			Container oven = container(helper, furnace);
			helper.assertTrue(oven.getItem(0).is(Items.RAW_IRON) && oven.getItem(0).getCount() == 4,
					Component.literal("the top is the input slot, got " + oven.getItem(0)));
			helper.assertTrue(oven.getItem(1).isEmpty() && oven.getItem(2).isEmpty(), Component.literal("fuel and output slots stay empty"));
			helper.succeed();
		});
	}

	/** A Pull cable, then a cable with a Push end up, then a cable with a Push end east. */
	private static void twoTargets(GameTestHelper helper) {
		helper.setBlock(new BlockPos(0, 1, 1), Blocks.BARREL);
		helper.setBlock(new BlockPos(2, 2, 1), Blocks.BARREL);
		helper.setBlock(new BlockPos(4, 1, 1), Blocks.BARREL);
		helper.setBlock(new BlockPos(1, 1, 1), cable(Direction.WEST, Side.PULL, Direction.EAST, Side.ARM));
		helper.setBlock(new BlockPos(2, 1, 1), cable(Direction.WEST, Side.ARM, Direction.EAST, Side.ARM, Direction.UP, Side.PUSH));
		helper.setBlock(new BlockPos(3, 1, 1), cable(Direction.WEST, Side.ARM, Direction.EAST, Side.PUSH));
	}

	@GameTest(maxTicks = 120)
	public void theNearestPushEndIsFilledFirst(GameTestHelper helper) {
		twoTargets(helper);
		put(helper, new BlockPos(0, 1, 1), new ItemStack(Items.IRON_INGOT, 10));
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(count(helper, new BlockPos(2, 2, 1), Items.IRON_INGOT) == 4, Component.literal("the near end takes all"));
			helper.assertTrue(count(helper, new BlockPos(4, 1, 1), Items.IRON_INGOT) == 0, Component.literal("the far end waits"));
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 120)
	public void aHigherPriorityIsFilledFirst(GameTestHelper helper) {
		twoTargets(helper);
		put(helper, new BlockPos(0, 1, 1), new ItemStack(Items.IRON_INGOT, 10));
		helper.getBlockEntity(new BlockPos(3, 1, 1), ItemCableBlockEntity.class).setPriority(Direction.EAST, 5);
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(count(helper, new BlockPos(4, 1, 1), Items.IRON_INGOT) == 4, Component.literal("the far end has priority"));
			helper.assertTrue(count(helper, new BlockPos(2, 2, 1), Items.IRON_INGOT) == 0, Component.literal("the near end waits"));
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 120)
	public void splitSharesBetweenPushEnds(GameTestHelper helper) {
		twoTargets(helper);
		put(helper, new BlockPos(0, 1, 1), new ItemStack(Items.IRON_INGOT, 10));
		helper.getBlockEntity(new BlockPos(1, 1, 1), ItemCableBlockEntity.class).setSplit(Direction.WEST, true);
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(count(helper, new BlockPos(2, 2, 1), Items.IRON_INGOT) == 2, Component.literal("half to the near end"));
			helper.assertTrue(count(helper, new BlockPos(4, 1, 1), Items.IRON_INGOT) == 2, Component.literal("half to the far end"));
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 120)
	public void anOffEndMovesNothing(GameTestHelper helper) {
		line(helper);
		put(helper, new BlockPos(0, 1, 1), new ItemStack(Items.IRON_INGOT, 10));
		helper.getBlockEntity(new BlockPos(1, 1, 1), ItemCableBlockEntity.class).setMode(Direction.WEST, CableRules.Mode.OFF);
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(count(helper, new BlockPos(0, 1, 1), Items.IRON_INGOT) == 10, Component.literal("Off must not pull"));
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 120)
	public void aCableDoesNotJoinAPowerCable(GameTestHelper helper) {
		helper.setBlock(new BlockPos(1, 1, 1), MachineGameTests.block("cable"));
		helper.setBlock(new BlockPos(2, 1, 1), cable());
		BlockState item = helper.getBlockState(new BlockPos(2, 1, 1));
		helper.assertTrue(item.getValue(ItemCableBlock.side(Direction.WEST)) == Side.NONE, Component.literal("an item cable joined a power cable"));
		helper.succeed();
	}
}
