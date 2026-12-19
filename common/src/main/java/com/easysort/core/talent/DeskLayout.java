package com.easysort.core.talent;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Where each talent and upgrade sits on the Scribing Desk screen. Kept by talent, never by
 * position in the enums, so adding a talent cannot move the others. See TALENTS_PLAN.md,
 * section 11. No Minecraft code, so it can be tested.
 */
public final class DeskLayout {

	/** A page of the tree. A tab with no places is not shown. */
	public enum Tab {
		INVENTORY("inventory"),
		MACHINES("machines"),
		CABLES("cables");

		private final String id;

		Tab(String id) {
			this.id = id;
		}

		public String translationKey() {
			return "easy-sort.desk.tab." + id;
		}
	}

	/** @param branch the heading over the column, for example "packing" */
	public record Place(Tab tab, String branch, int column, int row) {

		public String branchKey() {
			return "easy-sort.desk." + branch;
		}
	}

	private static final Map<Talent, Place> TALENTS = new EnumMap<>(Talent.class);
	private static final Map<Upgrade, Place> UPGRADES = new EnumMap<>(Upgrade.class);

	static {
		TALENTS.put(Talent.QUICK_STACK, new Place(Tab.INVENTORY, "packing", 0, 0));
		TALENTS.put(Talent.RESTOCK, new Place(Tab.INVENTORY, "packing", 0, 1));
		TALENTS.put(Talent.AUTO_SORT, new Place(Tab.INVENTORY, "packing", 0, 2));
		TALENTS.put(Talent.AUTO_COMPACT, new Place(Tab.INVENTORY, "packing", 0, 3));
		TALENTS.put(Talent.FAVORITES, new Place(Tab.INVENTORY, "keeping", 1, 0));
		TALENTS.put(Talent.EXACT_ITEM, new Place(Tab.INVENTORY, "keeping", 1, 1));
		TALENTS.put(Talent.KEEP_FULL, new Place(Tab.INVENTORY, "keeping", 2, 1));
		TALENTS.put(Talent.TAKE_ALL, new Place(Tab.INVENTORY, "hauling", 4, 0));
		TALENTS.put(Talent.PUT_ALL, new Place(Tab.INVENTORY, "hauling", 4, 1));
		TALENTS.put(Talent.ORGANISER, new Place(Tab.MACHINES, "machines", 0, 0));
		TALENTS.put(Talent.MAGIC_TRICKS, new Place(Tab.MACHINES, "machines", 2, 0));
		TALENTS.put(Talent.GOLD_POWER_CABLES, new Place(Tab.MACHINES, "power", 4, 0));
		TALENTS.put(Talent.DIAMOND_POWER_CABLES, new Place(Tab.MACHINES, "power", 4, 1));
		TALENTS.put(Talent.CABLE_PUMP, new Place(Tab.CABLES, "cables", 2, 2));
		TALENTS.put(Talent.ITEM_CABLES, new Place(Tab.CABLES, "cables", 2, 0));
		TALENTS.put(Talent.CABLE_PULL, new Place(Tab.CABLES, "cables", 0, 1));
		TALENTS.put(Talent.CABLE_PUSH, new Place(Tab.CABLES, "cables", 1, 1));
		TALENTS.put(Talent.CABLE_FILTER, new Place(Tab.CABLES, "cables", 2, 1));
		TALENTS.put(Talent.CABLE_SPLIT, new Place(Tab.CABLES, "cables", 0, 2));
		TALENTS.put(Talent.CABLE_PRIORITY, new Place(Tab.CABLES, "cables", 1, 2));

		UPGRADES.put(Upgrade.MORE_STARS, new Place(Tab.INVENTORY, "keeping", 2, 0));
		UPGRADES.put(Upgrade.MORE_PROFILES, new Place(Tab.INVENTORY, "keeping", 3, 1));
		UPGRADES.put(Upgrade.CHEST_SIZE, new Place(Tab.MACHINES, "machines", 1, 1));
		UPGRADES.put(Upgrade.CHEST_REACH, new Place(Tab.MACHINES, "machines", 3, 1));
		UPGRADES.put(Upgrade.CABLE_TIER, new Place(Tab.CABLES, "cables", 3, 1));
		UPGRADES.put(Upgrade.CABLE_SPEED, new Place(Tab.CABLES, "cables", 4, 1));
		UPGRADES.put(Upgrade.CABLE_STACK, new Place(Tab.CABLES, "cables", 5, 1));
		// TALENT_SLOT has no place: it is the "+ Slot" button at the top of the screen.
	}

	private DeskLayout() {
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
		for (Tab tab : Tab.values()) {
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
