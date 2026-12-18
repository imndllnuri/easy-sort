package com.easysort.platform.common.desk;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Where talents are chosen and scrolls are written. */
public final class ScribingDeskBlock extends Block {

	public ScribingDeskBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!level.isClientSide()) {
			player.openMenu(new SimpleMenuProvider(
					(id, inventory, opener) -> new DeskMenu(id, inventory, ContainerLevelAccess.create(level, pos)),
					Component.translatable("block.easysort.scribing_desk")));
		}
		return InteractionResult.SUCCESS;
	}
}
