package com.easysort.core.talent;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The inventory skills a player learns, as a tree: each needs its parent first. See
 * TALENTS_PLAN.md. A parent is always added before its children.
 *
 * <p>This was an enum. It is a class now so that other mods can add talents while the game
 * loads (see API_PLAN.md). The built-in ones keep their constant names.
 */
public final class Talent implements Comparable<Talent> {

	// Must stay above the constants: they add themselves to it.
	private static final Registry<Talent> REGISTRY = new Registry<>("talent");

	public static final Talent QUICK_STACK = skill("quick_stack", null, 1, 5);
	public static final Talent FAVORITES = skill("favorites", null, 1, 5);
	public static final Talent TAKE_ALL = skill("take_all", null, 1, 5);
	public static final Talent RESTOCK = skill("restock", QUICK_STACK, 2, 10);
	public static final Talent EXACT_ITEM = builtIn("exact_item").parent(FAVORITES).tier(2).xpLevels(10).worksWith(FAVORITES).build();
	public static final Talent PUT_ALL = skill("put_all", TAKE_ALL, 2, 10);
	public static final Talent AUTO_SORT = skill("auto_sort", RESTOCK, 3, 20);
	public static final Talent KEEP_FULL = builtIn("keep_full").parent(FAVORITES).tier(4).xpLevels(30).worksWith(FAVORITES).build();
	public static final Talent ORGANISER = machine("organiser", null, 3, 20);
	public static final Talent MAGIC_TRICKS = machine("magic_tricks", null, 3, 15);
	public static final Talent ITEM_CABLES = machine("item_cables", null, 1, 10);
	public static final Talent CABLE_PULL = machine("cable_pull", ITEM_CABLES, 2, 10);
	public static final Talent CABLE_PUSH = machine("cable_push", ITEM_CABLES, 2, 10);
	public static final Talent CABLE_FILTER = machine("cable_filter", ITEM_CABLES, 2, 15);
	public static final Talent CABLE_PRIORITY = machine("cable_priority", CABLE_PUSH, 3, 15);
	public static final Talent CABLE_SPLIT = machine("cable_split", CABLE_PULL, 3, 15);
	public static final Talent GOLD_POWER_CABLES = machine("gold_power_cables", null, 2, 15);
	public static final Talent DIAMOND_POWER_CABLES = machine("diamond_power_cables", GOLD_POWER_CABLES, 3, 25);
	public static final Talent CABLE_PUMP = machine("cable_pump", ITEM_CABLES, 2, 15);
	public static final Talent AUTO_COMPACT = skill("auto_compact", AUTO_SORT, 4, 20);

	private final String id;
	private final Talent parent;
	private final int tier;
	private final int xpLevels;
	private final boolean machine;
	private final Talent worksWith;
	private final int index;
	// Set when the list is frozen. See wireIndex().
	private volatile int wireIndex = -1;

	private Talent(Builder builder) {
		this.id = builder.id;
		this.parent = builder.parent;
		this.tier = builder.tier;
		this.xpLevels = builder.xpLevels;
		this.machine = builder.machine;
		this.worksWith = builder.worksWith;
		this.index = REGISTRY.add(id, this);
	}

	private static Talent skill(String name, Talent parent, int tier, int xpLevels) {
		return builtIn(name).parent(parent).tier(tier).xpLevels(xpLevels).build();
	}

	private static Talent machine(String name, Talent parent, int tier, int xpLevels) {
		return builtIn(name).parent(parent).tier(tier).xpLevels(xpLevels).machine().build();
	}

	private static Builder builtIn(String name) {
		return new Builder(Ids.BUILT_IN + ":" + name);
	}

	/**
	 * Starts a new talent. It is added to the list by {@link Builder#build()}.
	 *
	 * @param id {@code modid:name}, for example {@code myaddon:fire_sort}
	 */
	public static Builder builder(String id) {
		return new Builder(Ids.require("talent", id));
	}

	/** {@code modid:name}. Saved in worlds and sent over the network, so it never changes. */
	public String id() {
		return id;
	}

	/** The mod id part: {@code easysort} for the built-in ones. */
	public String namespace() {
		return Ids.namespace(id);
	}

	/** The name part: {@code quick_stack}. */
	public String path() {
		return Ids.path(id);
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

	/**
	 * Place in the list of all talents. It depends on which mods are loaded, so it is only
	 * good for this running game: never save it or send it to another machine.
	 */
	public int index() {
		return index;
	}

	/** The language key of its name. Easy Sort's own keep {@code easy-sort.talent.quick_stack}; a mod's is {@code modid.talent.name}. */
	public String translationKey() {
		return Ids.langPrefix(namespace()) + ".talent." + path();
	}

	/** The language key of its long description, shown in the desk and the handbook. */
	public String aboutKey() {
		return Ids.langPrefix(namespace()) + ".desk.about." + path();
	}

	/** The name of its scroll item, in the talent's own namespace: {@code scroll_quick_stack}. */
	public String scrollName() {
		return "scroll_" + path();
	}

	/** Null for an id this version does not know. An id without a mod id is read as {@code easysort:...}. */
	public static Talent byId(String id) {
		return REGISTRY.get(Ids.full(id));
	}

	/** Every talent, in order. The list never changes; a talent added later gives a new list. */
	public static List<Talent> all() {
		return REGISTRY.all();
	}

	/** A copy of {@link #all()} as an array. Kept for the code that still counts by position. */
	public static Talent[] values() {
		return REGISTRY.all().toArray(new Talent[0]);
	}

	// Every talent sorted by id: the same on every machine that has the same talents.
	private static volatile List<Talent> wireOrder = List.of();

	/**
	 * After this, no talent can be added. Called once when loading ends. It also fixes the
	 * {@link #wireIndex() wire positions}. Calling it again does nothing.
	 */
	static synchronized void freeze() {
		if (REGISTRY.isFrozen()) {
			return;
		}
		REGISTRY.freeze();
		List<Talent> sorted = REGISTRY.all().stream().sorted(java.util.Comparator.comparing(Talent::id)).toList();
		for (int i = 0; i < sorted.size(); i++) {
			sorted.get(i).wireIndex = i;
		}
		wireOrder = sorted;
	}

	public static boolean isFrozen() {
		return REGISTRY.isFrozen();
	}

	/**
	 * The number that stands for this talent between the server and a player's game (menu data and
	 * button numbers): its place when all talents are sorted by id. Both sides get the same number
	 * as long as they have the same talents, whatever order the mods loaded in. It is only good for
	 * one running game, never saved. The first call freezes the list if that is not done yet.
	 */
	public int wireIndex() {
		TalentRegistry.freezeAll();
		return wireIndex;
	}

	/** The talent with that {@link #wireIndex()}. */
	public static Talent byWire(int wireIndex) {
		TalentRegistry.freezeAll();
		return wireOrder.get(wireIndex);
	}

	/** How many talents there are, once frozen. */
	public static int wireCount() {
		TalentRegistry.freezeAll();
		return wireOrder.size();
	}

	/** Unknown ids are skipped. */
	public static Set<Talent> fromIds(Collection<String> ids) {
		Set<Talent> talents = new LinkedHashSet<>();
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
		return machine;
	}

	/** Another talent that must be active for this one to do anything, or null. */
	public Talent worksWith() {
		return worksWith;
	}

	/** This talent and every one that must be learned before it. */
	public Set<Talent> withParents() {
		Set<Talent> talents = new LinkedHashSet<>();
		talents.add(this);
		for (Talent talent = parent; talent != null; talent = talent.parent) {
			talents.add(talent);
		}
		return talents;
	}

	/** This talent and every one that needs it. */
	public Set<Talent> withChildren() {
		Set<Talent> talents = new LinkedHashSet<>();
		for (Talent talent : all()) {
			if (talent.withParents().contains(this)) {
				talents.add(talent);
			}
		}
		return talents;
	}

	/** The order they were added in, which puts a parent before its children. */
	@Override
	public int compareTo(Talent other) {
		return Integer.compare(index, other.index);
	}

	@Override
	public String toString() {
		return id;
	}

	/** Builds one talent. */
	public static final class Builder {

		private final String id;
		private Talent parent;
		private int tier = 1;
		private int xpLevels;
		private boolean machine;
		private Talent worksWith;

		private Builder(String id) {
			this.id = id;
		}

		/** The talent to learn first. It must already be added. */
		public Builder parent(Talent parent) {
			this.parent = parent;
			return this;
		}

		public Builder tier(int tier) {
			this.tier = tier;
			return this;
		}

		/** What learning it costs, in XP levels. */
		public Builder xpLevels(int xpLevels) {
			this.xpLevels = xpLevels;
			return this;
		}

		/** The talent takes no active slot. See {@link Talent#needsSlot()}. */
		public Builder machine() {
			this.machine = true;
			return this;
		}

		/** Another talent that must be active for this one to do anything. It must already be added. */
		public Builder worksWith(Talent other) {
			this.worksWith = other;
			return this;
		}

		/** Checks it, adds it to the list and returns it. */
		public Talent build() {
			if (tier < 1) {
				throw new IllegalArgumentException("Talent '" + id + "': tier must be 1 or more.");
			}
			if (xpLevels < 0) {
				throw new IllegalArgumentException("Talent '" + id + "': xpLevels cannot be negative.");
			}
			// A parent is added first, so a loop cannot be made.
			for (Talent other : new Talent[] {parent, worksWith}) {
				if (other != null && REGISTRY.get(other.id) != other) {
					throw new IllegalArgumentException("Talent '" + id + "': '" + other.id + "' is not added yet.");
				}
			}
			return new Talent(this);
		}
	}
}
