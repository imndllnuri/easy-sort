package com.easysort.platform.common;

import com.easysort.api.ActionHandler;
import com.easysort.core.action.AddonAction;
import com.easysort.core.talent.Talent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Runs the buttons and keys that add-ons made. Both loaders call {@link #handle} when the
 * player's game says "I pressed this action". The server never trusts that message: it checks
 * the screen and the talent itself, like for the built-in actions.
 */
public final class AddonActions {

	private static final Map<String, ActionHandler> HANDLERS = new ConcurrentHashMap<>();

	private AddonActions() {
	}

	/** Called by the registrar. */
	public static void setHandler(AddonAction action, ActionHandler handler) {
		HANDLERS.put(action.id(), handler);
	}

	/**
	 * @param id          the action id from the packet (can be anything: it comes from the network)
	 * @param containerId the screen the player says is open
	 * @return true if the handler ran
	 */
	public static boolean handle(ServerPlayer player, String id, int containerId) {
		if (!Talent.isFrozen()) {
			return false;
		}
		AddonAction action = AddonAction.byId(id);
		ActionHandler handler = action == null ? null : HANDLERS.get(id);
		if (handler == null) {
			return false;
		}
		AbstractContainerMenu menu = player.containerMenu;
		if (!MenuContainers.canPlayerInteract(player) || menu.containerId != containerId) {
			return false;
		}
		if (action.needsContainer() && !MenuContainers.isSupported(menu)) {
			return false;
		}
		if (action.talent() != null && !TalentRules.allows(player, action.talent())) {
			return false;
		}
		handler.run(player, menu);
		return true;
	}
}
