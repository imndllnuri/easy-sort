package com.easysort.api;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;

/**
 * What an add-on button or key does. It runs on the server, after Easy Sort checked that the player
 * may use it (has the talent, and has the right screen open).
 */
@FunctionalInterface
public interface ActionHandler {

	/**
	 * @param player the player who pressed the button or key
	 * @param menu   the screen the player has open (the player's own inventory screen if no chest is open)
	 */
	void run(ServerPlayer player, AbstractContainerMenu menu);
}
