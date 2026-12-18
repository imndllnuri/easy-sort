package com.easysort.platform.common.machine;

import com.easysort.core.machine.MachineRules;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/** What to outline in the world when a player sneaks and looks at a machine. */
public final class Outlines {

	public static final int REACH = 0xFFB76BFF;
	public static final int CHEST = 0xFF55E05A;
	public static final int CABLE = 0xFFFF9A3C;
	public static final int MACHINE = 0xFFFF4D3D;

	public record Mark(AABB box, int color) {
	}

	private Outlines() {
	}

	/** Empty for any other block. */
	public static List<Mark> of(Level level, BlockPos pos) {
		var state = level.getBlockState(pos);
		List<Mark> marks = new ArrayList<>();
		if (state.getBlock() instanceof MagicChestBlock) {
			int reach = MachineRules.chestReach(state.getValue(MagicChestBlock.REACH));
			marks.add(new Mark(new AABB(pos).inflate(reach), REACH));
			for (int x = pos.getX() - reach >> 4; x <= pos.getX() + reach >> 4; x++) {
				for (int z = pos.getZ() - reach >> 4; z <= pos.getZ() + reach >> 4; z++) {
					LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
					if (chunk == null) {
						continue;
					}
					for (BlockPos found : chunk.getBlockEntities().keySet()) {
						if (found.distChessboard(pos) <= reach && Stores.isStore(level, found)) {
							marks.add(new Mark(new AABB(found), CHEST));
						}
					}
				}
			}
		} else if (state.getBlock() instanceof GeneratorBlock) {
			PowerNetwork.Network network = PowerNetwork.walk(level, pos);
			network.cables().forEach(cable -> marks.add(new Mark(new AABB(cable).deflate(0.3), CABLE)));
			network.targets().forEach(target -> marks.add(new Mark(new AABB(target.pos()), MACHINE)));
		}
		return marks;
	}
}
