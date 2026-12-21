package com.easysort.core.talent;

import com.easysort.core.action.AddonAction;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Everything add-ons added that the server and the player's game must agree on: the ids of talents, upgrades,
 * desk tabs and actions, sorted. The numbers that stand for talents between the two are made from these lists,
 * so if the lists differ, the desk and the buttons would show the wrong things. No Minecraft code, so it
 * can be tested.
 */
public record Roster(List<String> talents, List<String> upgrades, List<String> tabs, List<String> actions) {

	/** What this game has now. Call it after the lists are frozen. */
	public static Roster current() {
		return new Roster(
				Talent.all().stream().map(Talent::id).sorted().toList(),
				Upgrade.all().stream().map(Upgrade::id).sorted().toList(),
				DeskLayout.tabs().stream().map(DeskLayout.Tab::id).sorted().toList(),
				AddonAction.all().stream().map(AddonAction::id).sorted().toList());
	}

	/**
	 * What is different, as short lines for a player, naming the mods (the part before the colon):
	 * "needs" is in the other side's list but not here, "extra" is here but not in the other side's.
	 * Empty when both agree.
	 *
	 * @param mine   this side's lists
	 * @param theirs the other side's lists
	 */
	public static List<String> differences(Roster mine, Roster theirs) {
		Set<String> needs = new TreeSet<>();
		Set<String> extra = new TreeSet<>();
		compare(mine.talents, theirs.talents, needs, extra);
		compare(mine.upgrades, theirs.upgrades, needs, extra);
		compare(mine.tabs, theirs.tabs, needs, extra);
		compare(mine.actions, theirs.actions, needs, extra);
		List<String> lines = new ArrayList<>();
		if (!needs.isEmpty()) {
			lines.add("Missing here: " + String.join(", ", needs));
		}
		if (!extra.isEmpty()) {
			lines.add("Not on the other side: " + String.join(", ", extra));
		}
		return lines;
	}

	private static void compare(List<String> mine, List<String> theirs, Set<String> needs, Set<String> extra) {
		for (String id : theirs) {
			if (!mine.contains(id)) {
				needs.add(Ids.namespace(id));
			}
		}
		for (String id : mine) {
			if (!theirs.contains(id)) {
				extra.add(Ids.namespace(id));
			}
		}
	}
}
