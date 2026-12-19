package com.easysort.core.talent;

import java.util.Collection;
import java.util.EnumSet;
import java.util.Set;

/**
 * The inventory skills a player learns, as a tree: each needs its parent first. See
 * TALENTS_PLAN.md. Parents are declared before their children.
 */
public enum Talent {
	QUICK_STACK("quick_stack", null, 1, 5),
	FAVORITES("favorites", null, 1, 5),
	TAKE_ALL("take_all", null, 1, 5),
	RESTOCK("restock", QUICK_STACK, 2, 10),
	EXACT_ITEM("exact_item", FAVORITES, 2, 10),
	PUT_ALL("put_all", TAKE_ALL, 2, 10),
	AUTO_SORT("auto_sort", RESTOCK, 3, 20),
	KEEP_FULL("keep_full", FAVORITES, 4, 30),
	ORGANISER("organiser", null, 3, 20),
	MAGIC_TRICKS("magic_tricks", null, 3, 15),
	ITEM_CABLES("item_cables", null, 1, 10),
	CABLE_PULL("cable_pull", ITEM_CABLES, 2, 10),
	CABLE_PUSH("cable_push", ITEM_CABLES, 2, 10),
	CABLE_FILTER("cable_filter", ITEM_CABLES, 2, 15),
	CABLE_PRIORITY("cable_priority", CABLE_PUSH, 3, 15),
	CABLE_SPLIT("cable_split", CABLE_PULL, 3, 15),
	GOLD_POWER_CABLES("gold_power_cables", null, 2, 15),
	DIAMOND_POWER_CABLES("diamond_power_cables", GOLD_POWER_CABLES, 3, 25),
	CABLE_PUMP("cable_pump", ITEM_CABLES, 2, 15),
	AUTO_COMPACT("auto_compact", AUTO_SORT, 4, 20);

	private final String id;
	private final Talent parent;
	private final int tier;
	private final int xpLevels;

	Talent(String id, Talent parent, int tier, int xpLevels) {
		this.id = id;
		this.parent = parent;
		this.tier = tier;
		this.xpLevels = xpLevels;
	}

	/** Saved in worlds and sent over the network, so it never changes. */
	public String id() {
		return id;
	}

	/** Null for the first talent of a branch. */
	public Talent parent() {
		return parent;
	}

	public int tier() {
		return tier;
	}

	public int xpLevels() {
		return xpLevels;
	}

	public String translationKey() {
		return "easy-sort.talent." + id;
	}

	/** Null for an id this version does not know. */
	public static Talent byId(String id) {
		for (Talent talent : values()) {
			if (talent.id.equals(id)) {
				return talent;
			}
		}
		return null;
	}

	/** Unknown ids are skipped. */
	public static Set<Talent> fromIds(Collection<String> ids) {
		Set<Talent> talents = EnumSet.noneOf(Talent.class);
		for (String id : ids) {
			Talent talent = byId(id);
			if (talent != null) {
				talents.add(talent);
			}
		}
		return talents;
	}

	/** Machine and cable talents let the desk make a part or unlock a setting; they never take an active slot. */
	public boolean needsSlot() {
		return !isMachine();
	}

	/** True for the talents of the Machines and Cables tabs. */
	public boolean isMachine() {
		return switch (this) {
			case ORGANISER, MAGIC_TRICKS, ITEM_CABLES, CABLE_PULL, CABLE_PUSH, CABLE_FILTER, CABLE_PRIORITY, CABLE_SPLIT,
					GOLD_POWER_CABLES, DIAMOND_POWER_CABLES, CABLE_PUMP -> true;
			default -> false;
		};
	}

	/** Another talent that must be active for this one to do anything, or null. */
	public Talent worksWith() {
		return this == EXACT_ITEM || this == KEEP_FULL ? FAVORITES : null;
	}

	/** This talent and every one that must be learned before it. */
	public Set<Talent> withParents() {
		Set<Talent> talents = EnumSet.of(this);
		for (Talent talent = parent; talent != null; talent = talent.parent) {
			talents.add(talent);
		}
		return talents;
	}

	/** This talent and every one that needs it. */
	public Set<Talent> withChildren() {
		Set<Talent> talents = EnumSet.noneOf(Talent.class);
		for (Talent talent : values()) {
			if (talent.withParents().contains(this)) {
				talents.add(talent);
			}
		}
		return talents;
	}
}
