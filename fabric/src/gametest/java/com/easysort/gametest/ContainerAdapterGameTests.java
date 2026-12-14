package com.easysort.gametest;

import com.easysort.core.config.SortConfig;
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
 * Exercises ContainerAdapter against real block entities/registries, not the
 * hand-built SortableItem test doubles core.sort's own unit tests use - this
 * is what would have caught the equipment-slot bug from manual testing
 * automatically, instead of relying on a human noticing it in-game.
 */
public class ContainerAdapterGameTests {

	@GameTest
	public void sortsAndMergesChestContents(GameTestHelper helper) {
		helper.setBlock(1, 1, 1, Blocks.CHEST);
		ChestBlockEntity chest = helper.getBlockEntity(new BlockPos(1, 1, 1), ChestBlockEntity.class);

		chest.setItem(0, new ItemStack(Items.DIRT, 10));
		chest.setItem(1, new ItemStack(Items.STONE, 5));
		chest.setItem(2, new ItemStack(Items.DIRT, 20));

		ContainerAdapter.sort(chest, SortConfig.defaultConfig());

		helper.assertTrue(chest.getItem(0).is(Items.DIRT) && chest.getItem(0).getCount() == 30,
				Component.literal("expected a single merged 30-dirt stack first (dirt < stone alphabetically)"));
		helper.assertTrue(chest.getItem(1).is(Items.STONE) && chest.getItem(1).getCount() == 5,
				Component.literal("expected the stone stack second"));
		helper.assertTrue(chest.getItem(2).isEmpty(), Component.literal("expected the freed slot to be empty"));

		helper.succeed();
	}

	@GameTest
	public void mergeRespectsMaxStackSizeInARealChest(GameTestHelper helper) {
		helper.setBlock(1, 1, 1, Blocks.CHEST);
		ChestBlockEntity chest = helper.getBlockEntity(new BlockPos(1, 1, 1), ChestBlockEntity.class);

		chest.setItem(0, new ItemStack(Items.DIRT, 40));
		chest.setItem(1, new ItemStack(Items.DIRT, 40));

		ContainerAdapter.sort(chest, SortConfig.defaultConfig());

		int total = chest.getItem(0).getCount() + chest.getItem(1).getCount();
		helper.assertTrue(chest.getItem(0).getCount() <= 64 && chest.getItem(1).getCount() <= 64,
				Component.literal("no resulting stack should exceed the item's max stack size"));
		helper.assertTrue(total == 80, Component.literal("total item count must be conserved across the merge"));

		helper.succeed();
	}

	@GameTest
	public void sortingPlayerInventoryNeverTouchesEquippedArmor(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));

		player.getInventory().setItem(5, new ItemStack(Items.DIRT, 3));
		player.getInventory().setItem(2, new ItemStack(Items.DIRT, 10));

		ContainerAdapter.sort(player.getInventory(), 0, Inventory.INVENTORY_SIZE, SortConfig.defaultConfig());

		helper.assertTrue(player.getItemBySlot(EquipmentSlot.HEAD).is(Items.DIAMOND_HELMET),
				Component.literal("equipped helmet must not be touched by an inventory sort"));
		helper.assertTrue(player.getInventory().getItem(0).is(Items.DIRT) && player.getInventory().getItem(0).getCount() == 13,
				Component.literal("expected the merged 13-dirt stack in the main inventory grid"));

		helper.succeed();
	}

	@GameTest
	public void sortingPlayerInventoryNeverTouchesHotbar(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);

		// Hotbar (slots 0-8) - deliberately unsorted, must stay untouched.
		player.getInventory().setItem(0, new ItemStack(Items.STONE, 1));
		player.getInventory().setItem(1, new ItemStack(Items.DIRT, 1));

		// Main storage (slots 9-35) - out of order, should get sorted.
		player.getInventory().setItem(15, new ItemStack(Items.STONE, 1));
		player.getInventory().setItem(9, new ItemStack(Items.DIRT, 1));

		ContainerAdapter.sort(player.getInventory(), Inventory.SELECTION_SIZE, Inventory.INVENTORY_SIZE,
				SortConfig.defaultConfig());

		helper.assertTrue(player.getInventory().getItem(0).is(Items.STONE),
				Component.literal("hotbar slot 0 must be untouched by an inventory sort"));
		helper.assertTrue(player.getInventory().getItem(1).is(Items.DIRT),
				Component.literal("hotbar slot 1 must be untouched by an inventory sort"));
		helper.assertTrue(player.getInventory().getItem(9).is(Items.DIRT),
				Component.literal("expected dirt sorted first in the main storage grid"));

		helper.succeed();
	}

	@GameTest
	public void sortKeepsUnstackableItemsWithCollidingComponentHashes(GameTestHelper helper) {
		assertSortKeepsBothNames(helper, Items.DIAMOND_SWORD, 1);
	}

	@GameTest
	public void sortKeepsStackableItemsWithCollidingComponentHashes(GameTestHelper helper) {
		assertSortKeepsBothNames(helper, Items.DIRT, 10);
	}

	private static void assertSortKeepsBothNames(GameTestHelper helper, Item item, int count) {
		helper.setBlock(1, 1, 1, Blocks.CHEST);
		ChestBlockEntity chest = helper.getBlockEntity(new BlockPos(1, 1, 1), ChestBlockEntity.class);
		ItemStack first = named(item, count, "Aa");
		ItemStack second = named(item, count, "BB");
		assertHashesCollide(helper, first, second);
		chest.setItem(0, first);
		chest.setItem(1, second);

		ContainerAdapter.sort(chest, SortConfig.defaultConfig());

		int aa = countNamed(chest, "Aa");
		int bb = countNamed(chest, "BB");
		helper.assertTrue(aa == count && bb == count,
				Component.literal("expected " + count + " of each name, got Aa=" + aa + " BB=" + bb));

		helper.succeed();
	}

	@GameTest
	public void sortLeavesProtectedSlotsExactlyAsTheyAre(GameTestHelper helper) {
		Inventory inventory = helper.makeMockPlayer(GameType.SURVIVAL).getInventory();
		inventory.setItem(9, new ItemStack(Items.STONE, 5));
		inventory.setItem(11, new ItemStack(Items.DIRT, 10));
		inventory.setItem(20, new ItemStack(Items.DIRT, 20));
		inventory.setItem(21, new ItemStack(Items.DIAMOND_SWORD));
		long protectedSlots = 1L << 11 | 1L << 21;

		ContainerAdapter.sort(inventory, Inventory.SELECTION_SIZE, Inventory.INVENTORY_SIZE, protectedSlots,
				SortConfig.defaultConfig());

		helper.assertTrue(inventory.getItem(11).is(Items.DIRT) && inventory.getItem(11).getCount() == 10,
				Component.literal("a protected stack must not be moved, merged away or filled"));
		helper.assertTrue(inventory.getItem(21).is(Items.DIAMOND_SWORD), Component.literal("a protected item must not move"));
		helper.assertTrue(inventory.getItem(9).is(Items.DIRT) && inventory.getItem(9).getCount() == 20
						&& inventory.getItem(10).is(Items.STONE) && inventory.getItem(10).getCount() == 5
						&& inventory.getItem(20).isEmpty(),
				Component.literal("everything else must be sorted around the protected slots"));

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
