package com.easysort.platform.common.machine;

import com.easysort.core.energy.EnergyBuffer;
import com.easysort.core.machine.PowerRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Where power can go, and where it can come from: what a block touches and what its cables
 * reach. Each end carries a limit, set by the slowest cable on the best way to it.
 */
final class PowerNetwork {

	static final int MAX_CABLES = PowerRules.MAX_CABLES;

	/** A block that may take power. {@code side} is the side of it the power arrives on. */
	record Target(BlockPos pos, Direction side, int limit) {
	}

	/** A block of another mod that may give power. */
	record Source(BlockPos pos, Direction side, int limit) {
	}

	private PowerNetwork() {
	}

	record Network(List<BlockPos> cables, List<Target> targets, List<Source> sources) {
	}

	static Network walk(Level level, BlockPos start) {
		Map<BlockPos, Integer> found = PowerRules.widest(start, pos -> {
			List<BlockPos> next = new ArrayList<>(6);
			for (Direction direction : Direction.values()) {
				next.add(pos.relative(direction));
			}
			return next;
		}, pos -> limit(level, pos), MAX_CABLES);
		List<BlockPos> cables = new ArrayList<>();
		List<Target> targets = new ArrayList<>();
		List<Source> sources = new ArrayList<>();
		for (Map.Entry<BlockPos, Integer> entry : found.entrySet()) {
			BlockPos pos = entry.getKey();
			if (level.getBlockState(pos).getBlock() instanceof CableBlock) {
				cables.add(pos);
				continue;
			}
			int limit = entry.getValue();
			// The side that touches a cable (or the start) with the same limit.
			for (Direction direction : Direction.values()) {
				BlockPos from = pos.relative(direction);
				boolean touchesStart = from.equals(start);
				Integer reach = found.get(from);
				boolean touchesCable = reach != null && reach == limit && level.getBlockState(from).getBlock() instanceof CableBlock;
				if (!touchesStart && !touchesCable) {
					continue;
				}
				Direction side = direction;
				// A battery can be both: generators fill it, machines draw from it.
				boolean taker = takes(level, pos, side);
				boolean giver = supplies(level, pos, side);
				if (taker) {
					targets.add(new Target(pos, side, limit));
				}
				if (giver) {
					sources.add(new Source(pos, side, limit));
				}
				if (taker || giver) {
					break;
				}
			}
		}
		return new Network(cables, targets, sources);
	}

	/** More than 0 for a cable, 0 for any other block (looked at later), below 0 for air. */
	private static int limit(Level level, BlockPos pos) {
		if (!level.isLoaded(pos)) {
			return -1;
		}
		var state = level.getBlockState(pos);
		if (state.getBlock() instanceof CableBlock cable) {
			return cable.perTick();
		}
		return state.isAir() ? -1 : 0;
	}

	private static boolean takes(Level level, BlockPos pos, Direction side) {
		return level.getBlockEntity(pos) instanceof PowerHolder holder ? holder.takesPower()
				: MachineContent.foreignPower.connects(level, pos, side);
	}

	/** Only other mods' blocks: ours push (generators) or pull (machines) by themselves. */
	private static boolean supplies(Level level, BlockPos pos, Direction side) {
		return !(level.getBlockEntity(pos) instanceof PowerHolder) && MachineContent.foreignPower.supplies(level, pos, side);
	}

	/** Gives up to {@code limit} of the source's power away. No end gets more than its own limit this tick. */
	static void send(Level level, List<Target> targets, EnergyBuffer source, int limit) {
		int left = Math.min(limit, source.amount());
		for (Target target : targets) {
			if (left <= 0) {
				return;
			}
			if (!level.isLoaded(target.pos())) {
				continue;
			}
			int offered = Math.min(left, target.limit());
			BlockEntity entity = level.getBlockEntity(target.pos());
			int sent;
			if (entity instanceof PowerHolder holder) {
				sent = holder.takesPower() ? holder.power().receive(offered) : 0;
				if (sent > 0) {
					entity.setChanged();
				}
			} else {
				sent = MachineContent.foreignPower.insert(level, target.pos(), target.side(), offered);
			}
			source.extract(sent);
			left -= sent;
		}
	}

	/** Takes power from other mods' blocks into {@code into}, as much as it has room for. */
	static void draw(Level level, List<Source> sources, EnergyBuffer into) {
		for (Source source : sources) {
			if (into.space() <= 0) {
				return;
			}
			if (!level.isLoaded(source.pos())) {
				continue;
			}
			int wanted = Math.min(into.space(), source.limit());
			into.receive(MachineContent.foreignPower.extract(level, source.pos(), source.side(), wanted));
		}
	}
}
