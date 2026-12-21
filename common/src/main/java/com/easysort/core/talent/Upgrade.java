package com.easysort.core.talent;

import java.util.List;

/**
 * Permanent upgrades, earned one step at a time. Each step is one scroll.
 * A class and not an enum, so that other mods can add upgrades while the game loads.
 */
public final class Upgrade implements Comparable<Upgrade> {

	// Must stay above the constants: they add themselves to it.
	private static final Registry<Upgrade> REGISTRY = new Registry<>("upgrade");

	public static final Upgrade TALENT_SLOT = builtIn("slot", null, 15, 25, 35);
	public static final Upgrade MORE_STARS = builtIn("more_stars", Talent.FAVORITES, 10, 20, 30);
	public static final Upgrade MORE_PROFILES = builtIn("more_profiles", Talent.FAVORITES, 10, 15, 20, 25);
	public static final Upgrade CHEST_SIZE = builtIn("chest_size", Talent.MAGIC_TRICKS, 10, 20);
	public static final Upgrade CHEST_REACH = builtIn("chest_reach", Talent.MAGIC_TRICKS, 10, 20, 30);
	public static final Upgrade CABLE_TIER = builtIn("cable_tier", Talent.ITEM_CABLES, 15, 30);
	public static final Upgrade CABLE_SPEED = builtIn("cable_speed", Talent.ITEM_CABLES, 10, 20);
	public static final Upgrade CABLE_STACK = builtIn("cable_stack", Talent.ITEM_CABLES, 15);

	private final String id;
	private final Talent needs;
	private final int[] xpLevels;
	private final int index;
	// Set when the list is frozen. See wireIndex().
	private volatile int wireIndex = -1;

	private Upgrade(String id, Talent needs, int... xpLevels) {
		if (xpLevels.length == 0) {
			throw new IllegalArgumentException("Upgrade '" + id + "' needs at least one step.");
		}
		this.id = id;
		this.needs = needs;
		this.xpLevels = xpLevels.clone();
		this.index = REGISTRY.add(id, this);
	}

	private static Upgrade builtIn(String name, Talent needs, int... xpLevels) {
		return new Upgrade(Ids.BUILT_IN + ":" + name, needs, xpLevels);
	}

	/**
	 * Adds an upgrade.
	 *
	 * @param id {@code modid:name}
	 * @param needs the talent to learn first, or null
	 * @param xpLevels what each step costs, in XP levels; the number of values is the number of steps
	 */
	public static Upgrade of(String id, Talent needs, int... xpLevels) {
		return new Upgrade(Ids.require("upgrade", id), needs, xpLevels);
	}

	/** {@code modid:name}. Saved in worlds, so it never changes. */
	public String id() {
		return id;
	}

	public String namespace() {
		return Ids.namespace(id);
	}

	public String path() {
		return Ids.path(id);
	}

	/** The name of its scroll item, in the upgrade's own namespace: {@code scroll_more_stars}. */
	public String scrollName() {
		return "scroll_" + path();
	}

	/** The language key of its long description. */
	public String aboutKey() {
		return Ids.langPrefix(namespace()) + ".desk.about." + path();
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

	/**
	 * Place in the list of all upgrades. It depends on which mods are loaded, so it is only
	 * good for this running game: never save it or send it to another machine.
	 */
	public int index() {
		return index;
	}

	/** Null for an id this version does not know. An id without a mod id is read as {@code easysort:...}. */
	public static Upgrade byId(String id) {
		return REGISTRY.get(Ids.full(id));
	}

	/** Every upgrade, in order. The list never changes; an upgrade added later gives a new list. */
	public static List<Upgrade> all() {
		return REGISTRY.all();
	}

	/** A copy of {@link #all()} as an array. Kept for the code that still counts by position. */
	public static Upgrade[] values() {
		return REGISTRY.all().toArray(new Upgrade[0]);
	}

	// Every upgrade sorted by id: the same on every machine that has the same upgrades.
	private static volatile List<Upgrade> wireOrder = List.of();

	/** After this, no upgrade can be added. Called once when loading ends. Calling it again does nothing. */
	static synchronized void freeze() {
		if (REGISTRY.isFrozen()) {
			return;
		}
		REGISTRY.freeze();
		List<Upgrade> sorted = REGISTRY.all().stream().sorted(java.util.Comparator.comparing(Upgrade::id)).toList();
		for (int i = 0; i < sorted.size(); i++) {
			sorted.get(i).wireIndex = i;
		}
		wireOrder = sorted;
	}

	public static boolean isFrozen() {
		return REGISTRY.isFrozen();
	}

	/** The number that stands for this upgrade between the server and a player's game. See {@link Talent#wireIndex()}. */
	public int wireIndex() {
		TalentRegistry.freezeAll();
		return wireIndex;
	}

	/** The upgrade with that {@link #wireIndex()}. */
	public static Upgrade byWire(int wireIndex) {
		TalentRegistry.freezeAll();
		return wireOrder.get(wireIndex);
	}

	/** How many upgrades there are, once frozen. */
	public static int wireCount() {
		TalentRegistry.freezeAll();
		return wireOrder.size();
	}

	@Override
	public int compareTo(Upgrade other) {
		return Integer.compare(index, other.index);
	}

	@Override
	public String toString() {
		return id;
	}
}
