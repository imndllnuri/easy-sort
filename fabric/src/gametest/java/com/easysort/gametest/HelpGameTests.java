package com.easysort.gametest;

import com.easysort.platform.common.machine.InventoryHelp;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;

import java.util.List;

/** Inventory help: find an item, chest labels, and the junk list that is never picked up. */
public class HelpGameTests {

	@GameTest
	public void findShowsOnlyChestsWithTheItem(GameTestHelper helper) {
		BlockPos withIron = new BlockPos(1, 1, 1);
		BlockPos without = new BlockPos(3, 1, 1);
		helper.setBlock(withIron, Blocks.CHEST);
		helper.setBlock(without, Blocks.BARREL);
		((BaseContainerBlockEntity) helper.getBlockEntity(withIron, BaseContainerBlockEntity.class)).setItem(2, new ItemStack(Items.IRON_INGOT, 3));
		((BaseContainerBlockEntity) helper.getBlockEntity(without, BaseContainerBlockEntity.class)).setItem(0, new ItemStack(Items.DIRT, 3));
		List<BlockPos> found = InventoryHelp.findIn(helper.getLevel(), helper.absolutePos(withIron), "iron ingot");
		helper.assertTrue(found.contains(helper.absolutePos(withIron)) && !found.contains(helper.absolutePos(without)),
				Component.literal("found " + found));
		helper.assertTrue(InventoryHelp.findIn(helper.getLevel(), helper.absolutePos(withIron), "nothing like this").isEmpty(),
				Component.literal("no match, no chest"));
		helper.succeed();
	}

	@GameTest
	public void aLabelIsSavedAndGoesWithTheChest(GameTestHelper helper) {
		BlockPos chest = new BlockPos(1, 1, 1);
		helper.setBlock(chest, Blocks.CHEST);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		BlockPos at = helper.absolutePos(chest);
		player.snapTo(at.getX() + 0.5, at.getY() + 1.0, at.getZ() + 0.5);
		InventoryHelp.Reply reply = InventoryHelp.handle(player, InventoryHelp.LABEL_SET, "  Iron stuff  ", at);
		helper.assertTrue(reply != null && reply.texts().getFirst().equals("Iron stuff"), Component.literal("label " + reply));
		helper.assertTrue(InventoryHelp.handle(player, InventoryHelp.LABEL_ASK, "", at).texts().getFirst().equals("Iron stuff"),
				Component.literal("asked again"));
		helper.setBlock(chest, Blocks.AIR);
		helper.assertTrue(InventoryHelp.labelAt(helper.getLevel(), at).isEmpty(), Component.literal("label of a missing chest"));
		helper.succeed();
	}

	@GameTest
	public void junkIsLeftOnTheGround(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		BlockPos at = helper.absolutePos(new BlockPos(1, 1, 1));
		player.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
		InventoryHelp.handle(player, InventoryHelp.JUNK_ADD, "minecraft:dirt", BlockPos.ZERO);
		InventoryHelp.handle(player, InventoryHelp.JUNK_ADD, "minecraft:not_an_item", BlockPos.ZERO);
		helper.assertTrue(InventoryHelp.handle(player, InventoryHelp.JUNK_ASK, "", BlockPos.ZERO).texts().equals(List.of("minecraft:dirt")),
				Component.literal("only real items are kept"));

		ItemEntity junk = new ItemEntity(helper.getLevel(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, new ItemStack(Items.DIRT, 5));
		ItemEntity good = new ItemEntity(helper.getLevel(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, new ItemStack(Items.IRON_INGOT, 5));
		junk.setNoPickUpDelay();
		good.setNoPickUpDelay();
		helper.getLevel().addFreshEntity(junk);
		helper.getLevel().addFreshEntity(good);
		junk.playerTouch(player);
		good.playerTouch(player);
		helper.assertTrue(!junk.isRemoved() && junk.getItem().getCount() == 5, Component.literal("the junk stays"));
		helper.assertTrue(good.isRemoved() || good.getItem().isEmpty(), Component.literal("other items are still picked up"));

		InventoryHelp.handle(player, InventoryHelp.JUNK_REMOVE, "minecraft:dirt", BlockPos.ZERO);
		junk.playerTouch(player);
		helper.assertTrue(junk.isRemoved() || junk.getItem().isEmpty(), Component.literal("picked up again after removing it from the list"));
		helper.succeed();
	}
}
