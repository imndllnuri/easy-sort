package com.easysort.platform.common.machine;

import com.easysort.core.energy.EnergyBuffer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Where one generator's power can go: what it touches and what its cables reach. */
final class PowerNetwork {

	static final int MAX_CABLES = 256;

	/** A block that may take power, and the side of it the power arrives on. */
	record Target(BlockPos pos, Direction side) {
	}

	private PowerNetwork() {
	}

	record Network(List<BlockPos> cables, List<Target> targets) {
	}

	static Network walk(Level level, BlockPos source) {
		List<BlockPos> found = new ArrayList<>();
		List<Target> targets = new ArrayList<>();
		Set<BlockPos> seen = new HashSet<>();
		Deque<BlockPos> open = new ArrayDeque<>();
		open.add(source);
		seen.add(source);
		int cables = 0;
		while (!open.isEmpty()) {
			BlockPos from = open.remove();
			for (Direction direction : Direction.values()) {
				BlockPos next = from.relative(direction);
				if (!level.isLoaded(next)) {
					continue;
				}
				if (level.getBlockState(next).getBlock() instanceof CableBlock) {
					if (cables < MAX_CABLES && seen.add(next)) {
						cables++;
						open.add(next);
						found.add(next);
					}
				} else if (seen.add(next) && takes(level, next, direction.getOpposite())) {
					targets.add(new Target(next, direction.getOpposite()));
				}
			}
		}
		return new Network(found, targets);
	}

	private static boolean takes(Level level, BlockPos pos, Direction side) {
		return level.getBlockEntity(pos) instanceof PowerHolder holder ? holder.takesPower()
				: MachineContent.foreignPower.connects(level, pos, side);
	}

	/** Gives up to {@code limit} of the source's power away. */
	static void send(Level level, List<Target> targets, EnergyBuffer source, int limit) {
		int left = Math.min(limit, source.amount());
		for (Target target : targets) {
			if (left <= 0) {
				return;
			}
			if (!level.isLoaded(target.pos())) {
				continue;
			}
			BlockEntity entity = level.getBlockEntity(target.pos());
			int sent;
			if (entity instanceof PowerHolder holder) {
				sent = holder.takesPower() ? holder.power().receive(left) : 0;
				if (sent > 0) {
					entity.setChanged();
				}
			} else {
				sent = MachineContent.foreignPower.insert(level, target.pos(), target.side(), left);
			}
			source.extract(sent);
			left -= sent;
		}
	}
}
