package com.easysort.core.talent;

/** Permanent upgrades, earned one step at a time. Each step is one scroll. */
public enum Upgrade {
	TALENT_SLOT("slot", null, 3),
	MORE_STARS("more_stars", Talent.FAVORITES, 3),
	MORE_PROFILES("more_profiles", Talent.FAVORITES, 4);

	private final String id;
	private final Talent needs;
	private final int steps;

	Upgrade(String id, Talent needs, int steps) {
		this.id = id;
		this.needs = needs;
		this.steps = steps;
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
		return steps;
	}
}
