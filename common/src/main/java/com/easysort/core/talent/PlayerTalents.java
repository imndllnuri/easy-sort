package com.easysort.core.talent;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * One player's progress. Learning is forever, but a talent only works while it is
 * active, and there are fewer active slots than talents.
 */
public final class PlayerTalents {

	public static final int FIRST_SLOTS = 3;
	private static final int[] STARS = {3, 9, 18, Limits.ALL_STARS};

	public enum Result {
		LEARNED, ACTIVATED, ALREADY_KNOWN, NEEDS_OTHER, NO_FREE_SLOT, EARLIER_STEP
	}

	// Ids, not talents: one from a newer version must survive being loaded here.
	private final List<String> learned;
	private final List<String> active;
	private final int[] upgrades = new int[Upgrade.values().length];
	private boolean gotHandbook;

	public PlayerTalents() {
		this(List.of(), List.of());
	}

	/** @param levels steps done of each upgrade, in their order; missing ones are none */
	public PlayerTalents(List<String> learned, List<String> active, int... levels) {
		this.learned = new ArrayList<>(learned);
		this.active = new ArrayList<>(active);
		for (Upgrade upgrade : Upgrade.values()) {
			upgrades[upgrade.ordinal()] = upgrade.ordinal() < levels.length ? Math.clamp(levels[upgrade.ordinal()], 0, upgrade.steps()) : 0;
		}
	}

	public boolean gotHandbook() {
		return gotHandbook;
	}

	public void setGotHandbook(boolean got) {
		gotHandbook = got;
	}

	public List<String> learnedIds() {
		return List.copyOf(learned);
	}

	public List<String> activeIds() {
		return List.copyOf(active);
	}

	public int level(Upgrade upgrade) {
		return upgrades[upgrade.ordinal()];
	}

	public boolean knows(Talent talent) {
		return learned.contains(talent.id());
	}

	public int slots() {
		return FIRST_SLOTS + level(Upgrade.TALENT_SLOT);
	}

	/**
	 * Learns a talent from its scroll. It becomes active at once while a slot is free.
	 * Reading about a talent that is waiting for a slot activates it, if there is one.
	 */
	public Result learn(Talent talent) {
		if (knows(talent)) {
			return activate(talent) == Result.LEARNED ? Result.ACTIVATED : Result.ALREADY_KNOWN;
		}
		if (talent.parent() != null && !knows(talent.parent())) {
			return Result.NEEDS_OTHER;
		}
		learned.add(talent.id());
		activate(talent);
		return Result.LEARNED;
	}

	/** One step of an upgrade, from its scroll. */
	public Result upgrade(Upgrade upgrade) {
		if (level(upgrade) >= upgrade.steps()) {
			return Result.ALREADY_KNOWN;
		}
		if (upgrade.needs() != null && !knows(upgrade.needs())) {
			return Result.NEEDS_OTHER;
		}
		upgrades[upgrade.ordinal()]++;
		if (upgrade == Upgrade.TALENT_SLOT) {
			fillFreeSlot();
		}
		return Result.LEARNED;
	}

	/**
	 * A scroll written for one particular step, so that the price of a later step cannot
	 * be skipped by writing several scrolls before reading any.
	 *
	 * @param step 1 for the first one, or 0 for a scroll that is for whichever comes next
	 */
	public Result upgrade(Upgrade upgrade, int step) {
		if (step > 0 && level(upgrade) >= step) {
			return Result.ALREADY_KNOWN;
		}
		if (step > level(upgrade) + 1) {
			return Result.EARLIER_STEP;
		}
		return upgrade(upgrade);
	}

	/** Whether the desk lets this player make that scroll. */
	public boolean canMake(Talent talent) {
		return !knows(talent) && (talent.parent() == null || knows(talent.parent()));
	}

	public boolean canMake(Upgrade upgrade) {
		return level(upgrade) < upgrade.steps() && (upgrade.needs() == null || knows(upgrade.needs()));
	}

	/** Gives a free slot to the talent that has waited longest. */
	private void fillFreeSlot() {
		for (String id : learned) {
			Talent waiting = Talent.byId(id);
			if (waiting != null && activate(waiting) == Result.LEARNED) {
				return;
			}
		}
	}

	/** Puts a learned talent in a slot. */
	public Result activate(Talent talent) {
		if (!knows(talent)) {
			return Result.NEEDS_OTHER;
		}
		if (!talent.needsSlot() || active.contains(talent.id())) {
			return Result.ALREADY_KNOWN;
		}
		if (active().size() >= slots()) {
			return Result.NO_FREE_SLOT;
		}
		active.add(talent.id());
		return Result.LEARNED;
	}

	public void deactivate(Talent talent) {
		active.remove(talent.id());
	}

	/** Also forgets what needs it. */
	public void forget(Talent talent) {
		talent.withChildren().forEach(lost -> {
			learned.remove(lost.id());
			active.remove(lost.id());
		});
	}

	public void forgetAll() {
		learned.clear();
		active.clear();
		java.util.Arrays.fill(upgrades, 0);
	}

	private Set<Talent> active() {
		return Talent.fromIds(active);
	}

	public Limits limits() {
		Set<Talent> usable = EnumSet.noneOf(Talent.class);
		Set<Talent> chosen = active();
		for (Talent talent : Talent.fromIds(learned)) {
			if (!talent.needsSlot()) {
				usable.add(talent);
			}
		}
		for (Talent talent : chosen) {
			if (talent.worksWith() == null || chosen.contains(talent.worksWith())) {
				usable.add(talent);
			}
		}
		return new Limits(usable, STARS[level(Upgrade.MORE_STARS)], 1 + level(Upgrade.MORE_PROFILES));
	}
}
