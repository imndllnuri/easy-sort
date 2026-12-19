package com.easysort.core.help;

import com.easysort.core.config.Settings;

import java.util.Locale;

/** The small rules of Inventory help: no Minecraft here, so they are unit tested. */
public final class HelpRules {

	public static final int MAX_LABEL = 32;
	public static final int MAX_JUNK = 64;
	/** How far "Find item" looks, in blocks, in every direction. */
	public static int findRadius() {
		return Settings.get().findRadius;
	}

	public static final int MAX_FOUND = 64;
	/** Ticks a player must wait between two searches. */
	public static final int FIND_COOLDOWN = 20;
	/** Ticks the marks of a search stay. */
	public static int markTicks() {
		return Settings.get().findGlowSeconds * 20;
	}

	private HelpRules() {
	}

	/** A label as saved: no control characters, no spaces at the ends, at most {@link #MAX_LABEL} characters. */
	public static String cleanLabel(String text) {
		if (text == null) {
			return "";
		}
		StringBuilder clean = new StringBuilder();
		for (char letter : text.toCharArray()) {
			if (letter >= ' ' && letter != 127 && letter != '§') {
				clean.append(letter);
			}
		}
		String trimmed = clean.toString().strip();
		return trimmed.length() > MAX_LABEL ? trimmed.substring(0, MAX_LABEL).strip() : trimmed;
	}

	/**
	 * Whether an item is what the player typed. It matches part of the shown name or of the item id,
	 * and capitals do not matter. Spaces count like underscores ("iron ingot" finds iron_ingot).
	 */
	public static boolean matches(String query, String displayName, String itemPath) {
		String wanted = query == null ? "" : query.strip().toLowerCase(Locale.ROOT);
		if (wanted.isEmpty()) {
			return false;
		}
		String name = displayName == null ? "" : displayName.toLowerCase(Locale.ROOT);
		String path = itemPath == null ? "" : itemPath.toLowerCase(Locale.ROOT);
		return name.contains(wanted) || path.contains(wanted) || path.contains(wanted.replace(' ', '_'));
	}
}
