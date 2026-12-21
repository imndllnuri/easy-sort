package com.easysort.platform.common;

import com.easysort.core.talent.Roster;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Compares the add-ons of the server with the ones of this game. */
public final class RosterCheck {

	private RosterCheck() {
	}

	/** The message to show when the lists differ, or null when they agree. */
	public static Component problem(Roster server) {
		List<String> lines = Roster.differences(Roster.current(), server);
		if (lines.isEmpty()) {
			return null;
		}
		// From the player's side: "Missing here" is missing in their game.
		Component text = Component.translatable("easy-sort.roster.title");
		for (String line : lines) {
			text = Component.empty().append(text).append("\n").append(line
					.replace("Missing here", Component.translatable("easy-sort.roster.missing").getString())
					.replace("Not on the other side", Component.translatable("easy-sort.roster.extra").getString()));
		}
		return Component.empty().append(text).append("\n").append(Component.translatable("easy-sort.roster.fix"));
	}
}
