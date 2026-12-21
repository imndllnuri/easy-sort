package com.easysort.api;

import com.easysort.core.talent.Talent;
import net.minecraft.server.level.ServerPlayer;

/**
 * Called on the server when a player can start or stop using a talent. "Can use" is the same as
 * {@link EasySortApi#hasTalent}: learned and active, or the world does not need scrolls, or creative mode.
 * So it also changes when a command, the game rule or the game mode changes it.
 *
 * <p>It is called once for every talent the player can use when they join and after they respawn
 * (a new player object), so an add-on that puts a temporary effect on the player can set it up
 * again. Use transient effects (for example {@code addTransientModifier}) and remove them when
 * {@code usable} is false.
 */
@FunctionalInterface
public interface TalentListener {

	/**
	 * @param usable true when the player just got the talent, false when they just lost it
	 */
	void changed(ServerPlayer player, Talent talent, boolean usable);
}
