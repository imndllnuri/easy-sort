package com.easysort.gametest;

import com.easysort.platform.common.machine.GeneratorBlockEntity;
import com.easysort.platform.common.machine.OrganiserBlockEntity;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

public class MachineGameTests {

	static Block block(String name) {
		return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("easysort", name));
	}

	@GameTest
	public void theGeneratorBurnsCoalIntoPower(GameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 1, 1);
		helper.setBlock(pos, block("generator"));
		GeneratorBlockEntity generator = helper.getBlockEntity(pos, GeneratorBlockEntity.class);
		generator.setItem(0, new ItemStack(Items.COAL, 2));
		helper.runAfterDelay(10, () -> {
			helper.assertTrue(generator.power().amount() >= 9 * GeneratorBlockEntity.PER_TICK,
					Component.literal("power " + generator.power().amount()));
			helper.assertTrue(generator.getItem(0).getCount() == 1, Component.literal("one coal is burning"));
			helper.succeed();
		});
	}

	@GameTest
	public void theOrganiserBringsEqualItemsTogetherForPower(GameTestHelper helper) {
		BlockPos organiserPos = new BlockPos(1, 1, 1);
		helper.setBlock(organiserPos, block("organiser"));
		BlockPos[] chests = {new BlockPos(3, 1, 1), new BlockPos(1, 1, 3), new BlockPos(3, 1, 3)};
		for (BlockPos chest : chests) {
			helper.setBlock(chest, Blocks.BARREL);
		}
		fill(helper, chests[0], new ItemStack(Items.IRON_INGOT, 10), new ItemStack(Items.DIRT, 5));
		fill(helper, chests[1], new ItemStack(Items.IRON_INGOT, 40));
		fill(helper, chests[2], new ItemStack(Items.IRON_INGOT, 20), new ItemStack(Items.DIRT, 30));
		OrganiserBlockEntity organiser = helper.getBlockEntity(organiserPos, OrganiserBlockEntity.class);
		for (BlockPos chest : chests) {
			helper.assertTrue(organiser.link(helper.absolutePos(chest)) == OrganiserBlockEntity.Linked.ADDED,
					Component.literal("not linked"));
		}
		organiser.organise();
		helper.assertTrue(count(helper, chests[1], Items.IRON_INGOT) == 40, Component.literal("moved without power"));
		organiser.power().set(1000);
		organiser.organise();
		helper.assertTrue(count(helper, chests[1], Items.IRON_INGOT) == 70, Component.literal("iron did not gather"));
		helper.assertTrue(count(helper, chests[2], Items.DIRT) == 35, Component.literal("dirt did not gather"));
		helper.assertTrue(organiser.power().amount() == 700, Component.literal("power " + organiser.power().amount()));
		helper.succeed();
	}

	@GameTest
	public void powerTravelsFromTheGeneratorThroughCables(GameTestHelper helper) {
		helper.setBlock(new BlockPos(1, 1, 1), block("generator"));
		helper.setBlock(new BlockPos(2, 1, 1), block("cable"));
		helper.setBlock(new BlockPos(3, 1, 1), block("cable"));
		helper.setBlock(new BlockPos(4, 1, 1), block("organiser"));
		helper.getBlockEntity(new BlockPos(1, 1, 1), GeneratorBlockEntity.class).setItem(0, new ItemStack(Items.COAL));
		OrganiserBlockEntity organiser = helper.getBlockEntity(new BlockPos(4, 1, 1), OrganiserBlockEntity.class);
		helper.runAfterDelay(15, () -> {
			helper.assertTrue(organiser.power().amount() > 0, Component.literal("no power arrived"));
			helper.succeed();
		});
	}

	private static void fill(GameTestHelper helper, BlockPos pos, ItemStack... stacks) {
		Container chest = helper.getBlockEntity(pos, BarrelBlockEntity.class);
		for (int slot = 0; slot < stacks.length; slot++) {
			chest.setItem(slot, stacks[slot]);
		}
	}

	private static int count(GameTestHelper helper, BlockPos pos, Item item) {
		return helper.getBlockEntity(pos, BarrelBlockEntity.class).countItem(item);
	}
}
