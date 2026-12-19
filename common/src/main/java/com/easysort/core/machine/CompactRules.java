package com.easysort.core.machine;

import com.easysort.core.config.Settings;

/** The counting for Auto-compact: how many crafts a chest may do. No Minecraft here, so it is unit tested. */
public final class CompactRules {

	public static final int FILTER_BOXES = 9;
	/** Crafts per chest per pass, so a huge chest cannot stall the server. */
	public static int maxCraftsPerPass() {
		return Settings.get().maxCraftsPerPass;
	}

	public static final int MAX_LIMIT = 3456;

	private CompactRules() {
	}

	/**
	 * @param loose  loose items of one kind in the chest
	 * @param cells  items one craft eats (4 for 2x2, 9 for 3x3)
	 * @param per    items one craft gives
	 * @param have   compacted items already in the chest
	 * @param min    a pass makes nothing unless it makes at least this many (0 = no minimum)
	 * @param max    the chest never holds more than this many compacted items (0 = no limit)
	 * @return the number of crafts to do now
	 */
	public static int crafts(int loose, int cells, int per, int have, int min, int max) {
		if (cells <= 0 || per <= 0 || loose < cells) {
			return 0;
		}
		int crafts = Math.min(loose / cells, maxCraftsPerPass());
		if (max > 0) {
			int room = max - have;
			if (room < per) {
				return 0;
			}
			crafts = Math.min(crafts, room / per);
		}
		return crafts * per < min ? 0 : crafts;
	}

	/** Keeps a typed number in range. */
	public static int limit(int value) {
		return Math.max(0, Math.min(MAX_LIMIT, value));
	}
}
