package com.easysort.core.talent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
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

	/**
	 * The first five upgrades, in the order the old save format kept them as plain numbers.
	 * Fixed on purpose: adding upgrades must never change what a saved number means.
	 */
	private static final List<Upgrade> LEGACY_ORDER = List.of(Upgrade.TALENT_SLOT, Upgrade.MORE_STARS, Upgrade.MORE_PROFILES,
			Upgrade.CHEST_SIZE, Upgrade.CHEST_REACH);

	// Ids, not talents: a talent from a mod that is gone, or from a newer version, must survive
	// being loaded here, and comes back when the mod does.
	private final List<String> learned;
	private final List<String> active;
	// Steps done of each upgrade, by id, for the same reason.
	private final Map<String, Integer> upgrades = new LinkedHashMap<>();
	private boolean gotHandbook;

	public PlayerTalents() {
		this(List.of(), List.of());
	}

	/**
	 * @param learned ids, with or without the mod id (the old format had none)
	 * @param levels steps done of the first five upgrades, in the old order; missing ones are none
	 */
	public PlayerTalents(List<String> learned, List<String> active, int... levels) {
		this(learned, active, Map.of(), levels);
	}

	/**
	 * @param levelsById steps done by upgrade id; wins over {@code levels} where both have the upgrade
	 */
	public PlayerTalents(List<String> learned, List<String> active, Map<String, Integer> levelsById, int... levels) {
		this.learned = normalised(learned);
		this.active = normalised(active);
		for (int i = 0; i < levels.length && i < LEGACY_ORDER.size(); i++) {
			setLevel(LEGACY_ORDER.get(i).id(), levels[i]);
		}
		levelsById.forEach((id, level) -> setLevel(Ids.full(id), level));
		trimActive();
	}

	/**
	 * Talents from a mod that was away do not count against the slots, so when the mod is back there can
	 * be more active ones than slots. The ones that come last wait, as if there had been no free slot.
	 */
	private void trimActive() {
		int used = 0;
		for (java.util.Iterator<String> each = active.iterator(); each.hasNext();) {
			Talent talent = Talent.byId(each.next());
			if (talent != null && talent.needsSlot() && ++used > slots()) {
				each.remove();
			}
		}
	}

	private static List<String> normalised(List<String> ids) {
		return new ArrayList<>(new LinkedHashSet<>(ids.stream().map(Ids::full).toList()));
	}

	private void setLevel(String id, int level) {
		Upgrade upgrade = Upgrade.byId(id);
		// An upgrade this game does not know keeps its number, for when it is back.
		int value = Math.max(0, upgrade == null ? level : Math.min(level, upgrade.steps()));
		if (value > 0) {
			upgrades.put(id, value);
		}
	}

	/** Steps done of every upgrade that has one, by id, including upgrades this game does not know. */
	public Map<String, Integer> upgradeLevels() {
		return Map.copyOf(upgrades);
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
		return upgrades.getOrDefault(upgrade.id(), 0);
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
		upgrades.merge(upgrade.id(), 1, Integer::sum);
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
		upgrades.clear();
	}

	private Set<Talent> active() {
		return Talent.fromIds(active);
	}

	public Limits limits() {
		Set<Talent> usable = new LinkedHashSet<>();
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
