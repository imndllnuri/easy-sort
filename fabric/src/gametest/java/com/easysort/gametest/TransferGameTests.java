package com.easysort.gametest;

import com.easysort.platform.common.ContainerAdapter;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

/**
 * Exercises ContainerAdapter.quickStack/restock against a real player and
 * chest, mirroring ContainerAdapterGameTests but for the transfer-between-
 * two-containers operations rather than sorting a single one.
 */
public class TransferGameTests {

	@GameTest
	public void quickStackMovesMatchingItemsFromPlayerIntoChest(GameTestHelper helper) {
		helper.setBlock(1, 1, 1, Blocks.CHEST);
		ChestBlockEntity chest = helper.getBlockEntity(new BlockPos(1, 1, 1), ChestBlockEntity.class);
		chest.setItem(0, new ItemStack(Items.DIRT, 10));

		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory().setItem(0, new ItemStack(Items.DIRT, 20));
		player.getInventory().setItem(1, new ItemStack(Items.GOLD_INGOT, 5));

		int moved = ContainerAdapter.quickStack(player.getInventory(), 0, Inventory.INVENTORY_SIZE, chest);

		helper.assertTrue(moved == 20, Component.literal("expected all 20 dirt to move"));
		helper.assertTrue(chest.getItem(0).is(Items.DIRT) && chest.getItem(0).getCount() == 30,
				Component.literal("chest's existing dirt stack should be topped up"));
		helper.assertTrue(player.getInventory().getItem(0).isEmpty(),
				Component.literal("player's dirt slot should be fully drained"));
		helper.assertTrue(player.getInventory().getItem(1).is(Items.GOLD_INGOT) && player.getInventory().getItem(1).getCount() == 5,
				Component.literal("gold was never in the chest, so it must not move"));

		helper.succeed();
	}

	@GameTest
	public void quickStackNeverTouchesEquippedArmor(GameTestHelper helper) {
		helper.setBlock(1, 1, 1, Blocks.CHEST);
		ChestBlockEntity chest = helper.getBlockEntity(new BlockPos(1, 1, 1), ChestBlockEntity.class);
		chest.setItem(0, new ItemStack(Items.DIRT, 1));

		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
		player.getInventory().setItem(0, new ItemStack(Items.DIRT, 5));

		ContainerAdapter.quickStack(player.getInventory(), 0, Inventory.INVENTORY_SIZE, chest);

		helper.assertTrue(player.getItemBySlot(EquipmentSlot.HEAD).is(Items.DIAMOND_HELMET),
				Component.literal("equipped helmet must not be touched by quick-stack"));

		helper.succeed();
	}

	@GameTest
	public void restockToppedUpFromChestNeverCreatesNewStacks(GameTestHelper helper) {
		helper.setBlock(1, 1, 1, Blocks.CHEST);
		ChestBlockEntity chest = helper.getBlockEntity(new BlockPos(1, 1, 1), ChestBlockEntity.class);
		chest.setItem(0, new ItemStack(Items.ARROW, 64));
		chest.setItem(1, new ItemStack(Items.EMERALD, 10));

		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory().setItem(0, new ItemStack(Items.ARROW, 5));

		int moved = ContainerAdapter.restock(chest, player.getInventory(), 0, Inventory.INVENTORY_SIZE);

		helper.assertTrue(moved == 59, Component.literal("expected the partial arrow stack topped up to 64"));
		helper.assertTrue(player.getInventory().getItem(0).is(Items.ARROW) && player.getInventory().getItem(0).getCount() == 64,
				Component.literal("player's arrow stack should be full"));
		helper.assertTrue(player.getInventory().getItem(1).isEmpty(),
				Component.literal("restock must never place emeralds in an empty slot - player never carried any"));

		helper.succeed();
	}

	@GameTest
	public void quickStackDoesNotMatchDifferentItemsWithCollidingComponentHashes(GameTestHelper helper) {
		helper.setBlock(1, 1, 1, Blocks.CHEST);
		ChestBlockEntity chest = helper.getBlockEntity(new BlockPos(1, 1, 1), ChestBlockEntity.class);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack carried = named(Items.DIAMOND_SWORD, 1, "Aa");
		ItemStack stored = named(Items.DIAMOND_SWORD, 1, "BB");
		assertHashesCollide(helper, carried, stored);
		player.getInventory().setItem(0, carried);
		chest.setItem(0, stored);

		int moved = ContainerAdapter.quickStack(player.getInventory(), 0, Inventory.INVENTORY_SIZE, chest);

		helper.assertTrue(countNamed(chest, "BB") == 1 && countNamed(chest, "Aa") == 0,
				Component.literal("the chest's own sword must not be replaced by a copy of the player's"));
		helper.assertTrue(moved == 0 && countNamed(player.getInventory(), "Aa") == 1,
				Component.literal("the chest has no matching sword, so the player's must not move"));

		helper.succeed();
	}

	@GameTest
	public void restockDoesNotMatchDifferentItemsWithCollidingComponentHashes(GameTestHelper helper) {
		helper.setBlock(1, 1, 1, Blocks.CHEST);
		ChestBlockEntity chest = helper.getBlockEntity(new BlockPos(1, 1, 1), ChestBlockEntity.class);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack stored = named(Items.DIRT, 10, "Aa");
		ItemStack carried = named(Items.DIRT, 5, "BB");
		assertHashesCollide(helper, stored, carried);
		chest.setItem(0, stored);
		player.getInventory().setItem(0, carried);

		int moved = ContainerAdapter.restock(chest, player.getInventory(), 0, Inventory.INVENTORY_SIZE);

		helper.assertTrue(moved == 0 && countNamed(chest, "Aa") == 10 && countNamed(player.getInventory(), "BB") == 5,
				Component.literal("differently named dirt must neither move nor change name"));

		helper.succeed();
	}

	@GameTest
	public void quickStackTakesNothingFromProtectedSlots(GameTestHelper helper) {
		helper.setBlock(1, 1, 1, Blocks.CHEST);
		ChestBlockEntity chest = helper.getBlockEntity(new BlockPos(1, 1, 1), ChestBlockEntity.class);
		chest.setItem(0, new ItemStack(Items.DIRT, 1));
		Inventory inventory = helper.makeMockPlayer(GameType.SURVIVAL).getInventory();
		inventory.setItem(0, new ItemStack(Items.DIRT, 5));
		inventory.setItem(35, new ItemStack(Items.DIRT, 7));

		int moved = ContainerAdapter.quickStack(inventory, 0, Inventory.INVENTORY_SIZE, 1L << 35, chest);

		helper.assertTrue(moved == 5 && inventory.getItem(0).isEmpty() && chest.getItem(0).getCount() == 6,
				Component.literal("the unprotected stack must move"));
		helper.assertTrue(inventory.getItem(35).getCount() == 7, Component.literal("the protected stack must stay"));

		helper.succeed();
	}

	private static ItemStack named(Item item, int count, String name) {
		ItemStack stack = new ItemStack(item, count);
		stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
		return stack;
	}

	// "Aa" and "BB" have the same String.hashCode(), so these stacks' component
	// hashes collide too. Checked explicitly so these tests can't silently stop
	// covering the collision if Minecraft ever changes how it hashes components.
	private static void assertHashesCollide(GameTestHelper helper, ItemStack a, ItemStack b) {
		helper.assertTrue(a.getComponents().hashCode() == b.getComponents().hashCode(),
				Component.literal("test setup: expected both stacks' component hashes to collide"));
	}

	private static int countNamed(Container container, String name) {
		int total = 0;
		for (int i = 0; i < container.getContainerSize(); i++) {
			ItemStack stack = container.getItem(i);
			if (!stack.isEmpty() && stack.getHoverName().getString().equals(name)) {
				total += stack.getCount();
			}
		}
		return total;
	}
}
