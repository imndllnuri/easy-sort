package com.easysort.platform.common.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/** Other mods' item storage, reached through each loader's own item API. */
public interface ForeignItems {

	/** The storage of the block at {@code pos}, seen through that face of it, or null if it has none. */
	ItemEnd open(Level level, BlockPos pos, Direction face);
}
