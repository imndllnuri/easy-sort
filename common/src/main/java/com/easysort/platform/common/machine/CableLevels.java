package com.easysort.platform.common.machine;

import com.easysort.core.talent.PlayerTalents;
import com.easysort.core.talent.Upgrade;
import com.easysort.platform.common.LearnedTalents;
import com.easysort.platform.common.TalentRules;
import com.easysort.core.machine.CableRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/** What a cable's owner has learned: how fast it moves and whether it moves double. */
record CableLevels(int speed, boolean stack) {

	/** With scrolls not required, and for an owner in creative, everything is unlocked. */
	static CableLevels of(ServerLevel server, UUID owner) {
		ServerPlayer online = owner == null ? null : server.getServer().getPlayerList().getPlayer(owner);
		if (!server.getServer().getGameRules().get(TalentRules.REQUIRE_SCROLLS) || online != null && online.isCreative()) {
			return new CableLevels(CableRules.MAX_SPEED_STEPS, true);
		}
		if (owner == null) {
			return new CableLevels(0, false);
		}
		PlayerTalents talents = server.getServer().getDataStorage().computeIfAbsent(LearnedTalents.TYPE).of(owner);
		return new CableLevels(talents.level(Upgrade.CABLE_SPEED), talents.level(Upgrade.CABLE_STACK) > 0);
	}
}
