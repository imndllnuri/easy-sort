package com.easysort.platform.common.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/** Carries power from a generator. It draws an arm to everything it touches that uses power. */
public final class CableBlock extends PipeBlock {

	public CableBlock(Properties properties) {
		super(6.0F, properties);
		BlockState state = stateDefinition.any();
		for (Direction direction : Direction.values()) {
			state = state.setValue(PROPERTY_BY_DIRECTION.get(direction), false);
		}
		registerDefaultState(state);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN);
	}

	private static boolean connects(LevelReader level, BlockPos neighbour, Direction towards) {
		Block block = level.getBlockState(neighbour).getBlock();
		return block instanceof CableBlock || block instanceof GeneratorBlock || block instanceof OrganiserBlock
				|| level instanceof Level world && MachineContent.foreignPower.connects(world, neighbour, towards.getOpposite());
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = defaultBlockState();
		for (Direction direction : Direction.values()) {
			state = state.setValue(PROPERTY_BY_DIRECTION.get(direction),
					connects(context.getLevel(), context.getClickedPos().relative(direction), direction));
		}
		return state;
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
			Direction direction, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
		return state.setValue(PROPERTY_BY_DIRECTION.get(direction), connects(level, neighbourPos, direction));
	}
}
