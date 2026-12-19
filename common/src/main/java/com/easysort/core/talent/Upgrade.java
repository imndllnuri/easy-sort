package com.easysort.core.talent;

/** Permanent upgrades, earned one step at a time. Each step is one scroll. */
public enum Upgrade {
	TALENT_SLOT("slot", null, 15, 25, 35),
	MORE_STARS("more_stars", Talent.FAVORITES, 10, 20, 30),
	MORE_PROFILES("more_profiles", Talent.FAVORITES, 10, 15, 20, 25),
	CHEST_SIZE("chest_size", Talent.MAGIC_TRICKS, 10, 20),
	CHEST_REACH("chest_reach", Talent.MAGIC_TRICKS, 10, 20, 30),
	CABLE_TIER("cable_tier", Talent.ITEM_CABLES, 15, 30),
	CABLE_SPEED("cable_speed", Talent.ITEM_CABLES, 10, 20),
	CABLE_STACK("cable_stack", Talent.ITEM_CABLES, 15);

	private final String id;
	private final Talent needs;
	private final int[] xpLevels;

	Upgrade(String id, Talent needs, int... xpLevels) {
		this.id = id;
		this.needs = needs;
		this.xpLevels = xpLevels;
	}

	/** Used in item names, so it never changes. */
	public String id() {
		return id;
	}

	/** The talent to learn first, or null. */
	public Talent needs() {
		return needs;
	}

	public int steps() {
		return xpLevels.length;
	}

	/** What the next step costs for someone who has done {@code level} of them. */
	public int xpLevels(int level) {
		return xpLevels[level];
	}
}
