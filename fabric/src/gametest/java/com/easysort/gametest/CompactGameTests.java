package com.easysort.gametest;

import com.easysort.platform.common.machine.CompactSetting;
import com.easysort.platform.common.machine.Compacting;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

import java.util.List;

/** Auto-compact: a chest turns loose items into blocks, within its minimum and maximum. */
public class CompactGameTests {

	private static final BlockPos CHEST = new BlockPos(1, 1, 1);

	private static Container chest(GameTestHelper helper, ItemStack... stacks) {
		helper.setBlock(CHEST, Blocks.CHEST);
		ChestBlockEntity entity = (ChestBlockEntity) helper.getBlockEntity(CHEST, ChestBlockEntity.class);
		for (int slot = 0; slot < stacks.length; slot++) {
			entity.setItem(slot, stacks[slot]);
		}
		return entity;
	}

	private static int count(Container container, Item item) {
		int total = 0;
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			if (container.getItem(slot).is(item)) {
				total += container.getItem(slot).getCount();
			}
		}
		return total;
	}

	private static CompactSetting setting(boolean small, boolean big, int min, int max, Item item) {
		return new CompactSetting(small, big, min, max,
				List.of(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString()));
	}

	@GameTest
	public void ingotsBecomeBlocksAndTheRestStays(GameTestHelper helper) {
		Container chest = chest(helper, new ItemStack(Items.IRON_INGOT, 29));
		Compacting.pass(helper.getLevel(), chest, setting(false, true, 0, 0, Items.IRON_INGOT));
		helper.assertTrue(count(chest, Items.IRON_BLOCK) == 3, net.minecraft.network.chat.Component.literal("3 blocks"));
		helper.assertTrue(count(chest, Items.IRON_INGOT) == 2, net.minecraft.network.chat.Component.literal("2 ingots left"));
		helper.succeed();
	}

	@GameTest
	public void belowTheMinimumNothingHappens(GameTestHelper helper) {
		Container chest = chest(helper, new ItemStack(Items.IRON_INGOT, 15));
		Compacting.pass(helper.getLevel(), chest, setting(false, true, 2, 0, Items.IRON_INGOT));
		helper.assertTrue(count(chest, Items.IRON_BLOCK) == 0 && count(chest, Items.IRON_INGOT) == 15,
				net.minecraft.network.chat.Component.literal("untouched"));
		helper.succeed();
	}

	@GameTest
	public void theMaximumStopsIt(GameTestHelper helper) {
		Container chest = chest(helper, new ItemStack(Items.IRON_BLOCK, 60), new ItemStack(Items.IRON_INGOT, 64),
				new ItemStack(Items.IRON_INGOT, 26));
		Compacting.pass(helper.getLevel(), chest, setting(false, true, 0, 64, Items.IRON_INGOT));
		helper.assertTrue(count(chest, Items.IRON_BLOCK) == 64, net.minecraft.network.chat.Component.literal("64 blocks, not more"));
		helper.assertTrue(count(chest, Items.IRON_INGOT) == 90 - 36, net.minecraft.network.chat.Component.literal("54 ingots left"));
		helper.succeed();
	}

	@GameTest
	public void smallRecipeWorksAndAnUnlistedItemIsLeftAlone(GameTestHelper helper) {
		Container chest = chest(helper, new ItemStack(Items.SNOWBALL, 0), new ItemStack(Items.CLAY_BALL, 8), new ItemStack(Items.GOLD_INGOT, 18));
		Compacting.pass(helper.getLevel(), chest, setting(true, false, 0, 0, Items.CLAY_BALL));
		helper.assertTrue(count(chest, Items.CLAY) == 2 && count(chest, Items.CLAY_BALL) == 0,
				net.minecraft.network.chat.Component.literal("2 clay blocks"));
		helper.assertTrue(count(chest, Items.GOLD_INGOT) == 18, net.minecraft.network.chat.Component.literal("gold not listed"));
		helper.succeed();
	}

	@GameTest
	public void aFullChestKeepsEverything(GameTestHelper helper) {
		ItemStack[] full = new ItemStack[27];
		for (int slot = 0; slot < 27; slot++) {
			full[slot] = slot == 0 ? new ItemStack(Items.IRON_INGOT, 9) : new ItemStack(Items.DIRT, 64);
		}
		// Nine ingots leave one empty slot to put the block in: it must fit.
		Container chest = chest(helper, full);
		Compacting.pass(helper.getLevel(), chest, setting(false, true, 0, 0, Items.IRON_INGOT));
		helper.assertTrue(count(chest, Items.IRON_BLOCK) == 1, net.minecraft.network.chat.Component.literal("block fits in freed slot"));
		helper.succeed();
	}

	@GameTest
	public void sortingAlsoSortsInsideBundles(GameTestHelper helper) {
		ItemStack bundle = new ItemStack(Items.BUNDLE);
		bundle.set(net.minecraft.core.component.DataComponents.BUNDLE_CONTENTS, new net.minecraft.world.item.component.BundleContents(
				List.of(new net.minecraft.world.item.ItemStackTemplate(Items.STICK, 1), new net.minecraft.world.item.ItemStackTemplate(Items.APPLE, 1),
						new net.minecraft.world.item.ItemStackTemplate(Items.STICK, 2), new net.minecraft.world.item.ItemStackTemplate(Items.APPLE, 1))));
		net.minecraft.world.SimpleContainer container = new net.minecraft.world.SimpleContainer(9);
		container.setItem(0, bundle);
		com.easysort.platform.common.ContainerAdapter.sort(container, com.easysort.core.config.SortConfig.withPrimary(com.easysort.core.sort.SortKey.DISPLAY_NAME));
		List<ItemStack> inside = container.getItem(0).get(net.minecraft.core.component.DataComponents.BUNDLE_CONTENTS).itemCopies().toList();
		helper.assertTrue(inside.size() == 2, net.minecraft.network.chat.Component.literal("merged to 2 stacks, got " + inside.size()));
		helper.assertTrue(inside.get(0).is(Items.APPLE) && inside.get(0).getCount() == 2
				&& inside.get(1).is(Items.STICK) && inside.get(1).getCount() == 3, net.minecraft.network.chat.Component.literal("apples first, then sticks: " + inside));
		helper.succeed();
	}
}
