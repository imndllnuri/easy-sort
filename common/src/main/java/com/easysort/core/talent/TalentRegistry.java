package com.easysort.core.talent;

import com.easysort.core.action.AddonAction;
import com.easysort.core.desk.ScrollCost;

import java.util.List;

/**
 * The one place where the lists of talents, upgrades, tabs, desk places and costs are checked and
 * frozen together. No Minecraft code, so it can be tested.
 */
public final class TalentRegistry {

	private TalentRegistry() {
	}

	/** Everything wrong with what was registered, one sentence each. Empty when all is well. */
	public static List<String> problems() {
		return DeskLayout.problems();
	}

	/**
	 * Checks everything, then freezes it all at once: after this nothing can be added, and the
	 * numbers that stand for talents between the server and the player's game are fixed. Calling it
	 * again does nothing.
	 *
	 * @throws IllegalStateException with every problem found, so that a mod author sees them all
	 */
	public static synchronized void freezeAll() {
		if (Talent.isFrozen()) {
			return;
		}
		List<String> problems = problems();
		if (!problems.isEmpty()) {
			throw new IllegalStateException("Easy Sort cannot start, because of what add-ons registered:\n - "
					+ String.join("\n - ", problems));
		}
		DeskLayout.freeze();
		DeskLayout.Tab.freeze();
		ScrollCost.freeze();
		Upgrade.freeze();
		AddonAction.freeze();
		Talent.freeze();
	}
}
