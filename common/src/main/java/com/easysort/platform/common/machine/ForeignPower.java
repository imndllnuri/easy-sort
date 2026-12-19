package com.easysort.platform.common.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/** Other mods' machines, reached through each loader's own power system. */
public interface ForeignPower {

	/** Whether that block has a power connection on that side. */
	boolean connects(Level level, BlockPos pos, Direction side);

	/** @return how much it took */
	int insert(Level level, BlockPos pos, Direction side, int offered);

	/** Whether that block can give power out on that side (a generator or battery). */
	default boolean supplies(Level level, BlockPos pos, Direction side) {
		return false;
	}

	/** @return how much it gave */
	default int extract(Level level, BlockPos pos, Direction side, int wanted) {
		return 0;
	}
}
