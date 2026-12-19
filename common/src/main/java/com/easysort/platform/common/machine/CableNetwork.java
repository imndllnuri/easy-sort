package com.easysort.platform.common.machine;

import com.easysort.core.machine.CableWalk;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The Push ends a Pull end can reach through cables and pumps. */
final class CableNetwork {

	/** One Push end: the cable it is on, the side, and how many cables away it is. */
	record End(BlockPos cable, Direction side, int distance) {

		BlockPos target() {
			return cable.relative(side);
		}
	}

	private CableNetwork() {
	}

	/** The cables and pumps joined to this one. */
	private static List<BlockPos> joined(Level level, BlockPos from) {
		List<BlockPos> next = new ArrayList<>(6);
		BlockState state = level.getBlockState(from);
		if (!(state.getBlock() instanceof ItemCableBlock)) {
			return next;
		}
		for (Direction direction : Direction.values()) {
			BlockPos pos = from.relative(direction);
			if (state.getValue(ItemCableBlock.side(direction)) == ItemCableBlock.Side.ARM
					&& level.isLoaded(pos) && level.getBlockState(pos).getBlock() instanceof ItemCableBlock) {
				next.add(pos);
			}
		}
		return next;
	}

	/** @param maxSegment the longest run of cables, counted from the first cable (which counts as 1); a pump starts a new run */
	static List<End> pushEnds(Level level, BlockPos start, int maxSegment) {
		Map<BlockPos, CableWalk.Reach> reach = CableWalk.reach(start, pos -> joined(level, pos),
				pos -> level.getBlockState(pos).getBlock() instanceof ItemCableBlock block && block.isPump(), maxSegment);
		List<End> ends = new ArrayList<>();
		for (Map.Entry<BlockPos, CableWalk.Reach> entry : reach.entrySet()) {
			BlockState state = level.getBlockState(entry.getKey());
			if (!(state.getBlock() instanceof ItemCableBlock)) {
				continue;
			}
			for (Direction direction : Direction.values()) {
				if (state.getValue(ItemCableBlock.side(direction)) == ItemCableBlock.Side.PUSH) {
					ends.add(new End(entry.getKey(), direction, entry.getValue().total()));
				}
			}
		}
		return ends;
	}
}
