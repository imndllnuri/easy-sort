package com.easysort.core.favorite;

import java.util.ArrayList;
import java.util.List;

/** The favorite setups of one world or server. Exactly one of them is in use. */
public final class FavoriteProfiles {

	public static final int COUNT = 5;

	private final List<FavoriteSlots> profiles = new ArrayList<>();
	private int active;

	public FavoriteProfiles() {
		this(0, List.of());
	}

	/** Tolerates anything a hand-edited file may contain: missing, extra or null profiles. */
	FavoriteProfiles(int active, List<FavoriteSlots> saved) {
		for (int i = 0; i < COUNT; i++) {
			FavoriteSlots slots = i < saved.size() ? saved.get(i) : null;
			profiles.add(slots == null ? new FavoriteSlots() : slots);
		}
		this.active = Math.floorMod(active, COUNT);
	}

	/** The one in use by a player who has only the first {@code count} profiles. */
	public FavoriteSlots current(int count) {
		return profiles.get(active < count ? active : 0);
	}

	/** {@link #number()} for a player who has only the first {@code count} profiles. */
	public int number(int count) {
		return active < count ? active + 1 : 1;
	}

	/** Steps through the first {@code count} profiles. */
	public void switchBy(int steps, int count) {
		active = Math.floorMod(number(count) - 1 + steps, count);
	}

	public FavoriteSlots current() {
		return profiles.get(active);
	}

	/** 1 to {@link #COUNT}, as shown to the player. */
	public int number() {
		return active + 1;
	}

	/** Steps through the profiles, starting over at either end. */
	public void switchBy(int steps) {
		active = Math.floorMod(active + steps, COUNT);
	}

	boolean isDefault() {
		return active == 0 && profiles.stream().allMatch(FavoriteSlots::isEmpty);
	}

	List<FavoriteSlots> all() {
		return profiles;
	}
}
