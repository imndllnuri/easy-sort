package com.easysort.core.machine;

import com.easysort.core.config.Settings;

/** The machines' numbers, in one place. See MACHINES_PLAN.md. */
public final class MachineRules {

	public static int organiserCapacity() {
		return Settings.get().organiserCapacity;
	}

	public static int powerPerStack() {
		return Settings.get().powerPerStack;
	}

	/** How many stacks the organiser moves at most, once a second. */
	public static int stacksPerRun() {
		return Settings.get().stacksPerRun;
	}

	public static int maxLinks() {
		return Settings.get().maxLinks;
	}

	public static int linkRange() {
		return Settings.get().linkRange;
	}

	public static final int IGNORE_SLOTS = 5;

	/** A magic chest never holds more than this. */
	public static final int CHEST_MAX_SLOTS = 108;

	/** @param level steps of the Chest Size upgrade */
	public static int chestSlots(int level) {
		return level <= 0 ? 27 : level == 1 ? 54 : CHEST_MAX_SLOTS;
	}

	/** @param level steps of the Chest Reach upgrade */
	public static int chestReach(int level) {
		return 4 * (1 + Math.clamp(level, 0, 3));
	}

	private MachineRules() {
	}
}
