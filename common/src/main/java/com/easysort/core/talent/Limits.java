package com.easysort.core.talent;

import java.util.Set;

/** What one player can use right now. */
public record Limits(Set<Talent> talents, int stars, int profiles) {

	public static final int ALL_STARS = 36;
	public static final int ALL_PROFILES = 5;

	/** For creative mode, scrolls not being required, and servers that do not say. */
	public static final Limits NONE = new Limits(Set.of(Talent.values()), ALL_STARS, ALL_PROFILES);

	public Limits {
		talents = Set.copyOf(talents);
	}
}
