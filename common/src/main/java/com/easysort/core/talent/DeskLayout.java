package com.easysort.core.talent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Where each talent and upgrade sits on the Scribing Desk screen. Kept by talent, never by
 * position in the enums, so adding a talent cannot move the others. See TALENTS_PLAN.md,
 * section 11. No Minecraft code, so it can be tested.
 */
public final class DeskLayout {

	/**
	 * A page of the tree. A tab with no places is not shown. A class and not an enum, so that
	 * other mods can add a tab while the game loads.
	 */
	public static final class Tab implements Comparable<Tab> {

		// Must stay above the constants: they add themselves to it.
		private static final Registry<Tab> REGISTRY = new Registry<>("tab");

		public static final Tab INVENTORY = builtIn("inventory");
		public static final Tab MACHINES = builtIn("machines");
		public static final Tab CABLES = builtIn("cables");

		private final String id;
		private final int index;

		private Tab(String id) {
			this.id = id;
			this.index = REGISTRY.add(id, this);
		}

		private static Tab builtIn(String name) {
			return new Tab(Ids.BUILT_IN + ":" + name);
		}

		/**
		 * Adds a tab. It is shown after the ones added before it.
		 *
		 * @param id {@code modid:name}
		 */
		public static Tab of(String id) {
			return new Tab(Ids.require("tab", id));
		}

		/** {@code modid:name}. */
		public String id() {
			return id;
		}

		public String namespace() {
			return Ids.namespace(id);
		}

		public String path() {
			return Ids.path(id);
		}

		/** Place in the list of tabs; only good for this running game. */
		public int index() {
			return index;
		}

		public String translationKey() {
			return Ids.langPrefix(namespace()) + ".desk.tab." + path();
		}

		/** Null for an id that is not here. An id without a mod id is read as {@code easysort:...}. */
		public static Tab byId(String id) {
			return REGISTRY.get(Ids.full(id));
		}

		public static List<Tab> all() {
			return REGISTRY.all();
		}

		/** After this, no tab can be added. Only {@link TalentRegistry#freezeAll()} calls it. */
		static void freeze() {
			REGISTRY.freeze();
		}

		@Override
		public int compareTo(Tab other) {
			return Integer.compare(index, other.index);
		}

		@Override
		public String toString() {
			return id;
		}
	}

	/** @param branch the heading over the column, for example "packing" */
	public record Place(Tab tab, String branch, int column, int row) {

		public String branchKey() {
			return Ids.langPrefix(tab.namespace()) + ".desk." + branch;
		}
	}

	private static final Map<Talent, Place> TALENTS = new LinkedHashMap<>();
	private static final Map<Upgrade, Place> UPGRADES = new LinkedHashMap<>();
	// Who sits in each cell, for the error message when two things want the same one.
	private static final Map<String, String> TAKEN = new LinkedHashMap<>();

	static {
		place(Talent.QUICK_STACK, new Place(Tab.INVENTORY, "packing", 0, 0));
		place(Talent.RESTOCK, new Place(Tab.INVENTORY, "packing", 0, 1));
		place(Talent.AUTO_SORT, new Place(Tab.INVENTORY, "packing", 0, 2));
		place(Talent.AUTO_COMPACT, new Place(Tab.INVENTORY, "packing", 0, 3));
		place(Talent.FAVORITES, new Place(Tab.INVENTORY, "keeping", 1, 0));
		place(Talent.EXACT_ITEM, new Place(Tab.INVENTORY, "keeping", 1, 1));
		place(Talent.KEEP_FULL, new Place(Tab.INVENTORY, "keeping", 2, 1));
		place(Talent.TAKE_ALL, new Place(Tab.INVENTORY, "hauling", 4, 0));
		place(Talent.PUT_ALL, new Place(Tab.INVENTORY, "hauling", 4, 1));
		place(Talent.ORGANISER, new Place(Tab.MACHINES, "machines", 0, 0));
		place(Talent.MAGIC_TRICKS, new Place(Tab.MACHINES, "machines", 2, 0));
		place(Talent.GOLD_POWER_CABLES, new Place(Tab.MACHINES, "power", 4, 0));
		place(Talent.DIAMOND_POWER_CABLES, new Place(Tab.MACHINES, "power", 4, 1));
		place(Talent.CABLE_PUMP, new Place(Tab.CABLES, "cables", 2, 2));
		place(Talent.ITEM_CABLES, new Place(Tab.CABLES, "cables", 2, 0));
		place(Talent.CABLE_PULL, new Place(Tab.CABLES, "cables", 0, 1));
		place(Talent.CABLE_PUSH, new Place(Tab.CABLES, "cables", 1, 1));
		place(Talent.CABLE_FILTER, new Place(Tab.CABLES, "cables", 2, 1));
		place(Talent.CABLE_SPLIT, new Place(Tab.CABLES, "cables", 0, 2));
		place(Talent.CABLE_PRIORITY, new Place(Tab.CABLES, "cables", 1, 2));

		place(Upgrade.MORE_STARS, new Place(Tab.INVENTORY, "keeping", 2, 0));
		place(Upgrade.MORE_PROFILES, new Place(Tab.INVENTORY, "keeping", 3, 1));
		place(Upgrade.CHEST_SIZE, new Place(Tab.MACHINES, "machines", 1, 1));
		place(Upgrade.CHEST_REACH, new Place(Tab.MACHINES, "machines", 3, 1));
		place(Upgrade.CABLE_TIER, new Place(Tab.CABLES, "cables", 3, 1));
		place(Upgrade.CABLE_SPEED, new Place(Tab.CABLES, "cables", 4, 1));
		place(Upgrade.CABLE_STACK, new Place(Tab.CABLES, "cables", 5, 1));
		// TALENT_SLOT has no place: it is the "+ Slot" button at the top of the screen.
	}

	private static volatile boolean frozen;

	private DeskLayout() {
	}

	/** After this, nothing can be placed. Called once when loading ends, with the lists of talents. */
	static void freeze() {
		frozen = true;
	}

	/**
	 * What is wrong with the layout, one sentence each: a talent or upgrade nobody placed would just
	 * never show up on the desk, and a mod author would not know why. Empty when all is well.
	 */
	public static synchronized List<String> problems() {
		List<String> problems = new ArrayList<>();
		for (Talent talent : Talent.all()) {
			Place place = TALENTS.get(talent);
			if (place == null) {
				problems.add("Talent '" + talent.id() + "' has no place on the desk. Place it when you add it.");
				continue;
			}
			if (talent.parent() != null) {
				Place parent = TALENTS.get(talent.parent());
				if (parent == null || parent.tab() != place.tab() || place.row() <= parent.row()) {
					problems.add("Talent '" + talent.id() + "' must sit on the same tab as its parent '" + talent.parent().id()
							+ "', in a lower row.");
				}
			}
		}
		for (Upgrade upgrade : Upgrade.all()) {
			// The slot upgrade is the "+ Slot" button, not a place in the tree.
			if (upgrade != Upgrade.TALENT_SLOT && !UPGRADES.containsKey(upgrade)) {
				problems.add("Upgrade '" + upgrade.id() + "' has no place on the desk. Place it when you add it.");
			}
		}
		return problems;
	}

	/**
	 * Puts a talent on the tree. Fails if the cell is taken, or the talent already has a place.
	 * The message names both.
	 */
	public static synchronized void place(Talent talent, Place place) {
		requireOpen();
		if (TALENTS.containsKey(talent)) {
			throw new IllegalStateException("Talent '" + talent.id() + "' already has a place.");
		}
		claim(place, "talent '" + talent.id() + "'");
		TALENTS.put(talent, place);
	}

	/** Same as {@link #place(Talent, Place)}, for an upgrade. */
	public static synchronized void place(Upgrade upgrade, Place place) {
		requireOpen();
		if (UPGRADES.containsKey(upgrade)) {
			throw new IllegalStateException("Upgrade '" + upgrade.id() + "' already has a place.");
		}
		claim(place, "upgrade '" + upgrade.id() + "'");
		UPGRADES.put(upgrade, place);
	}

	private static void requireOpen() {
		if (frozen) {
			throw new IllegalStateException("The desk layout is frozen. Place talents while the game is loading.");
		}
	}

	private static void claim(Place place, String who) {
		String cell = place.tab().id() + ":" + place.column() + ":" + place.row();
		String other = TAKEN.get(cell);
		if (other != null) {
			throw new IllegalStateException("The " + who + " wants column " + place.column() + ", row " + place.row()
					+ " on tab '" + place.tab().id() + "', but the " + other + " is already there.");
		}
		TAKEN.put(cell, who);
	}

	/** Null for the slot upgrade, which is not in the tree. */
	public static Place of(Talent talent) {
		return TALENTS.get(talent);
	}

	/** Null for the slot upgrade, which is not in the tree. */
	public static Place of(Upgrade upgrade) {
		return UPGRADES.get(upgrade);
	}

	/** The tabs that have something in them, in order. */
	public static List<Tab> tabs() {
		List<Tab> tabs = new ArrayList<>();
		for (Tab tab : Tab.all()) {
			if (TALENTS.values().stream().anyMatch(place -> place.tab() == tab)
					|| UPGRADES.values().stream().anyMatch(place -> place.tab() == tab)) {
				tabs.add(tab);
			}
		}
		return tabs;
	}

	/** The widest column used on a tab, plus one. */
	public static int columns(Tab tab) {
		int columns = 0;
		for (Place place : all()) {
			if (place.tab() == tab) {
				columns = Math.max(columns, place.column() + 1);
			}
		}
		return columns;
	}

	public static int rows(Tab tab) {
		int rows = 0;
		for (Place place : all()) {
			if (place.tab() == tab) {
				rows = Math.max(rows, place.row() + 1);
			}
		}
		return rows;
	}

	private static List<Place> all() {
		List<Place> places = new ArrayList<>(TALENTS.values());
		places.addAll(UPGRADES.values());
		return places;
	}
}
