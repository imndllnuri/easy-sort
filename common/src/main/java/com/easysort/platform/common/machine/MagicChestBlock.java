package com.easysort.platform.common.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class MagicChestBlock extends Block implements EntityBlock {

	public MagicChestBlock(Properties properties) {
		super(properties);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new MagicChestBlockEntity(pos, state);
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (!level.isClientSide() && placer instanceof Player && level.getBlockEntity(pos) instanceof MagicChestBlockEntity chest) {
			chest.setOwner(placer.getUUID());
		}
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null : (world, pos, current, entity) -> {
			if (entity instanceof MagicChestBlockEntity chest) {
				chest.serverTick();
			}
		};
	}

	/** Sneaking with empty hands opens the second page of a big one. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof MagicChestBlockEntity chest && chest.canOpen(player)) {
			int page = player.isShiftKeyDown() && chest.getContainerSize() > 54 ? 1 : 0;
			Component title = chest.getContainerSize() > 54
					? Component.translatable("easy-sort.magic_chest.page", chest.getDisplayName(), page + 1, 2)
					: chest.getDisplayName();
			player.openMenu(new SimpleMenuProvider((id, inventory, opener) -> chest.openPage(id, inventory, page), title));
		}
		return InteractionResult.SUCCESS;
	}
}
