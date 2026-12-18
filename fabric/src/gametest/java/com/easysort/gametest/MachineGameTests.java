package com.easysort.gametest;

import com.easysort.platform.common.machine.GeneratorBlockEntity;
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
}
