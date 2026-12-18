package com.easysort.platform.common.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Looks like a chest but is not a vanilla one, so chests do not pair with it and
 * machines do not treat it as storage.
 */
public final class MagicChestBlock extends Block implements EntityBlock {

	public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
	/** Steps of the reach upgrade, kept here so a player's own game can show the reach. */
	public static final IntegerProperty REACH = IntegerProperty.create("reach", 0, 3);

	private static final VoxelShape SHAPE = Block.column(14.0, 0.0, 14.0);

	public MagicChestBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(REACH, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, REACH);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	/** The block entity's renderer draws it. */
	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.INVISIBLE;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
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
		return (world, pos, current, entity) -> {
			if (entity instanceof MagicChestBlockEntity chest) {
				if (world.isClientSide()) {
					chest.lidTick();
				} else {
					chest.serverTick();
				}
			}
		};
	}

	/** Passes the lid's open and shut messages on to the block entity, on both sides. */
	@Override
	protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int value) {
		BlockEntity entity = level.getBlockEntity(pos);
		return entity != null && entity.triggerEvent(id, value);
	}

	/** Asked for by the open counter, to notice a player who left without closing. */
	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (level.getBlockEntity(pos) instanceof MagicChestBlockEntity chest) {
			chest.recheckOpen();
		}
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
