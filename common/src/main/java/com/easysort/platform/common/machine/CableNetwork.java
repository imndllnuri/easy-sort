package com.easysort.platform.common.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The Push ends a Pull end can reach through cables. */
final class CableNetwork {

	/** One Push end: the cable it is on, the side, and how many cables away it is. */
	record End(BlockPos cable, Direction side, int distance) {

		BlockPos target() {
			return cable.relative(side);
		}
	}

	private CableNetwork() {
	}

	/** @param maxCables the longest line, counted from the first cable (which counts as 1) */
	static List<End> pushEnds(Level level, BlockPos start, int maxCables) {
		List<End> ends = new ArrayList<>();
		Map<BlockPos, Integer> seen = new HashMap<>();
		Deque<BlockPos> open = new ArrayDeque<>();
		seen.put(start, 1);
		open.add(start);
		while (!open.isEmpty()) {
			BlockPos from = open.remove();
			int distance = seen.get(from);
			BlockState state = level.getBlockState(from);
			if (!(state.getBlock() instanceof ItemCableBlock)) {
				continue;
			}
			for (Direction direction : Direction.values()) {
				ItemCableBlock.Side side = state.getValue(ItemCableBlock.side(direction));
				if (side == ItemCableBlock.Side.PUSH) {
					ends.add(new End(from, direction, distance));
				} else if (side == ItemCableBlock.Side.ARM && distance < maxCables) {
					BlockPos next = from.relative(direction);
					if (level.isLoaded(next) && level.getBlockState(next).getBlock() instanceof ItemCableBlock && !seen.containsKey(next)) {
						seen.put(next, distance + 1);
						open.add(next);
					}
				}
			}
		}
		return ends;
	}
}
