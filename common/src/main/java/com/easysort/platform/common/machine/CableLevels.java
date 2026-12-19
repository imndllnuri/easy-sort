package com.easysort.platform.common.machine;

import com.easysort.core.talent.PlayerTalents;
import com.easysort.core.talent.Upgrade;
import com.easysort.platform.common.LearnedTalents;
import net.minecraft.server.level.ServerLevel;

import java.util.UUID;

/** What a cable's owner has learned: how fast it moves and whether it moves double. */
record CableLevels(int speed, boolean stack) {

	/**
	 * Speed and Stack are the owner's learned steps, also in creative or with scrolls not required:
	 * those switch off the locks on modes, not the speed of a cable. A cable with no owner is slowest.
	 */
	static CableLevels of(ServerLevel server, UUID owner) {
		if (owner == null) {
			return new CableLevels(0, false);
		}
		PlayerTalents talents = server.getServer().getDataStorage().computeIfAbsent(LearnedTalents.TYPE).of(owner);
		return new CableLevels(talents.level(Upgrade.CABLE_SPEED), talents.level(Upgrade.CABLE_STACK) > 0);
	}
}
