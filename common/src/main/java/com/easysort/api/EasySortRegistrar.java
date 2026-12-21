package com.easysort.api;

import com.easysort.core.action.AddonAction;
import com.easysort.core.action.CustomIcon;
import com.easysort.core.desk.CoreCost;
import com.easysort.core.desk.ScrollCost;
import com.easysort.platform.common.AddonActions;
import com.easysort.core.talent.DeskLayout;
import com.easysort.core.talent.Talent;
import com.easysort.core.talent.Upgrade;

import java.util.ArrayList;
import java.util.List;

/**
 * What an add-on uses to add things. There is one per add-on, and it only works during
 * {@link EasySortAddon#register}.
 *
 * <p>Every id an add-on makes is {@code modid:name}, with the add-on's own mod id: the registrar adds the
 * mod id, so you only give the name. A talent is learned from a scroll item, which Easy Sort registers
 * for you under your mod id as {@code modid:scroll_name}. You ship its model, texture and name in your
 * own resources. See the wiki page "Writing an add-on".
 */
public final class EasySortRegistrar {

	private final String modId;
	private boolean open = true;

	/** Only Easy Sort makes registrars. Do not call this. */
	public EasySortRegistrar(String modId) {
		this.modId = modId;
	}

	/** The mod id of the add-on this registrar is for. */
	public String modId() {
		return modId;
	}

	/** Called by Easy Sort when the add-on is done. Do not call this. */
	public void close() {
		open = false;
	}

	private void requireOpen() {
		if (!open) {
			throw new IllegalStateException("The registrar of '" + modId + "' only works inside EasySortAddon.register().");
		}
	}

	/**
	 * The handbook of this add-on. <b>Every add-on must call this once</b>: players read how the add-on works in its own
	 * book, an item {@code modid:handbook} that Easy Sort makes for you. In a crafting table, one handbook alone turns
	 * into the next one (Sorter's Handbook, then each add-on's), so players find every add-on's book that way.
	 *
	 * <p>What you write, in your language file:
	 * <ul>
	 *   <li>{@code item.modid.handbook}: the name of the book, for example "Sparkle Handbook";</li>
	 *   <li>for each chapter name you pass here: {@code modid.book.<chapter>.title} and {@code modid.book.<chapter>.text}.
	 *       In the text, a line starting with {@code "# "} is a heading and one starting with {@code "- "} a list point.</li>
	 * </ul>
	 * The book adds a chapter for your talents and one for your upgrades by itself, from their names and prices.
	 *
	 * @param chapters the names of your own chapters, for example {@code "basics", "keys"}; there can be none
	 */
	public void book(String... chapters) {
		requireOpen();
		for (String chapter : chapters) {
			if (chapter == null || !chapter.matches("[a-z0-9_]+")) {
				throw new IllegalArgumentException("The chapter name '" + chapter + "' must use lower case letters, digits and '_'.");
			}
		}
		com.easysort.platform.common.AddonBooks.register(modId, java.util.List.of(chapters));
	}

	/**
	 * Blocks, items, block entity types and menu types, with ids {@code modid:name}. See {@link ContentRegistrar}.
	 */
	public ContentRegistrar content() {
		requireOpen();
		return new ContentRegistrar(modId);
	}

	/**
	 * Like {@link #content()}, but the ids start with {@code easysort:}. Only for add-ons that take over a
	 * part Easy Sort used to have (cables, power, machines), so worlds saved before the part moved out still
	 * load: a saved block is found by its id. Other add-ons get an error.
	 */
	public ContentRegistrar legacyContent() {
		requireOpen();
		if (!com.easysort.core.talent.Ids.mayUseBuiltIn(modId)) {
			throw new IllegalStateException("The add-on '" + modId + "' may not use the 'easysort' namespace. "
					+ "Only the add-ons that took over a part of Easy Sort may; use content() instead.");
		}
		return new ContentRegistrar(com.easysort.core.talent.Ids.BUILT_IN);
	}

	/** The id of a core item: the add-on's own, or an old Easy Sort id for the add-ons that took a part over. */
	private String coreItem(String itemName) {
		return (com.easysort.core.talent.Ids.mayUseBuiltIn(modId) && !itemName.contains(":") ? com.easysort.core.talent.Ids.BUILT_IN : modId)
				+ ":" + itemName;
	}

	/**
	 * A new page of the desk. Its heading is the language key {@code modid.desk.tab.name}.
	 * Tabs are shown in the order they were added, after the ones of Easy Sort.
	 */
	public DeskLayout.Tab tab(String name) {
		requireOpen();
		return DeskLayout.Tab.of(modId + ":" + name);
	}

	/**
	 * Starts a talent. Finish with {@link TalentBuilder#register()}.
	 *
	 * @param name the part after the mod id, for example {@code fire_sort}
	 */
	public TalentBuilder talent(String name) {
		requireOpen();
		return new TalentBuilder(name);
	}

	/**
	 * Starts an upgrade, which has steps and is bought one step at a time. Finish with
	 * {@link UpgradeBuilder#register()}.
	 */
	public UpgradeBuilder upgrade(String name) {
		requireOpen();
		return new UpgradeBuilder(name);
	}

	/**
	 * Starts a button and key. Finish with {@link ActionBuilder#register()}. The button is drawn on
	 * inventory and chest screens after the buttons of Easy Sort. The key shows in the Controls screen
	 * under Easy Sort.
	 */
	public ActionBuilder action(String name) {
		requireOpen();
		return new ActionBuilder(name);
	}

	private static DeskLayout.Place needPlace(String what, DeskLayout.Place place) {
		if (place == null) {
			throw new IllegalStateException(what + " needs a place on the desk: call place(tab, branch, column, row).");
		}
		return place;
	}

	/** Builds a talent. */
	public final class TalentBuilder {

		private final Talent.Builder builder;
		private final String id;
		private final List<ScrollCost.Material> materials = new ArrayList<>();
		private CoreCost core;
		private DeskLayout.Place place;

		private TalentBuilder(String name) {
			this.id = modId + ":" + name;
			this.builder = Talent.builder(id);
		}

		/** The talent to learn first. Put this one on the same tab, in a lower row. */
		public TalentBuilder parent(Talent parent) {
			builder.parent(parent);
			return this;
		}

		/** Higher tiers are harder puzzles at the desk (1 to 3 matter; more counts as 3). */
		public TalentBuilder tier(int tier) {
			builder.tier(tier);
			return this;
		}

		/** What learning it costs, in XP levels, like Easy Sort's own talents. */
		public TalentBuilder xpLevels(int xpLevels) {
			builder.xpLevels(xpLevels);
			return this;
		}

		/** The talent takes no active slot: it is on as soon as it is learned. */
		public TalentBuilder noSlot() {
			builder.machine();
			return this;
		}

		/** Another talent that must be active for this one to do anything. */
		public TalentBuilder worksWith(Talent other) {
			builder.worksWith(other);
			return this;
		}

		/** Items the desk takes besides XP, for example {@code material("minecraft:diamond", 2)}. Paper is always added. */
		public TalentBuilder material(String itemId, int count) {
			materials.add(new ScrollCost.Material(itemId, count));
			return this;
		}

		/**
		 * Once the talent is learned, the desk can make this item (a "core": a machine part) again and again, for XP and
		 * materials, with no puzzle. Use it with {@link #noSlot()}. The item is yours: register it with
		 * {@link EasySortRegistrar#content()}. Its name in the desk is the language key {@code item.modid.name}.
		 *
		 * @param itemName the name of your item, without the mod id
		 */
		public TalentBuilder core(String itemName, int xpLevels, ScrollCost.Material... materials) {
			this.core = new CoreCost(coreItem(itemName), xpLevels, List.of(materials));
			return this;
		}

		/**
		 * Where it sits on the desk.
		 *
		 * @param branch the heading above the column: the language key {@code modid.desk.<branch>}
		 */
		public TalentBuilder place(DeskLayout.Tab tab, String branch, int column, int row) {
			this.place = new DeskLayout.Place(tab, branch, column, row);
			return this;
		}

		/** Adds it. Fails with a clear message if the id, the place or the parent is wrong. */
		public Talent register() {
			requireOpen();
			needPlace("The talent '" + id + "'", place);
			Talent talent = builder.build();
			DeskLayout.place(talent, place);
			ScrollCost.register(talent, materials);
			if (core != null) {
				CoreCost.register(talent, core);
			}
			return talent;
		}
	}

	/** Builds an upgrade. */
	public final class UpgradeBuilder {

		private final String id;
		private final List<ScrollCost.Material> materials = new ArrayList<>();
		private Talent needs;
		private int[] xpLevels = new int[0];
		private final java.util.Map<Integer, CoreCost> cores = new java.util.TreeMap<>();
		private DeskLayout.Place place;

		private UpgradeBuilder(String name) {
			this.id = modId + ":" + name;
		}

		/** The talent to learn first. */
		public UpgradeBuilder needs(Talent talent) {
			this.needs = talent;
			return this;
		}

		/** What each step costs in XP levels. The number of values is the number of steps. */
		public UpgradeBuilder steps(int... xpLevelsPerStep) {
			this.xpLevels = xpLevelsPerStep.clone();
			return this;
		}

		/** Items the desk takes for each step, besides XP. Paper is always added. */
		public UpgradeBuilder material(String itemId, int count) {
			materials.add(new ScrollCost.Material(itemId, count));
			return this;
		}

		/**
		 * Once this step is learned, the desk can make this item (see {@link TalentBuilder#core}). Call it for the
		 * steps that unlock a part; a step with none keeps the part of the step before. Steps count from 1.
		 */
		public UpgradeBuilder core(int step, String itemName, int xpLevels, ScrollCost.Material... materials) {
			cores.put(step, new CoreCost(coreItem(itemName), xpLevels, List.of(materials)));
			return this;
		}

		public UpgradeBuilder place(DeskLayout.Tab tab, String branch, int column, int row) {
			this.place = new DeskLayout.Place(tab, branch, column, row);
			return this;
		}

		public Upgrade register() {
			requireOpen();
			needPlace("The upgrade '" + id + "'", place);
			Upgrade upgrade = Upgrade.of(id, needs, xpLevels);
			DeskLayout.place(upgrade, place);
			ScrollCost.register(upgrade, materials);
			cores.forEach((step, core) -> CoreCost.register(upgrade, step, core));
			return upgrade;
		}
	}

	/** Builds a button with a key. */
	public final class ActionBuilder {

		private final String id;
		private CustomIcon icon;
		private Talent talent;
		private boolean needsContainer;
		private boolean inGame;
		private ActionHandler handler;

		private ActionBuilder(String name) {
			this.id = modId + ":" + name;
		}

		/** The picture: 8 rows of 8 characters, '#' is painted. */
		public ActionBuilder icon(String... rows) {
			this.icon = CustomIcon.of(rows);
			return this;
		}

		/** The talent the player needs. Without it, everyone can use the action. */
		public ActionBuilder talent(Talent talent) {
			this.talent = talent;
			return this;
		}

		/** Only on screens of chests, shulker boxes and similar. */
		public ActionBuilder needsContainer() {
			this.needsContainer = true;
			return this;
		}

		/**
		 * The key also works while playing, with no screen open (the handler gets the player's own
		 * inventory menu). The button on inventory screens stays. Not together with needsContainer().
		 */
		public ActionBuilder inGame() {
			this.inGame = true;
			return this;
		}

		/** What happens, on the server. */
		public ActionBuilder handler(ActionHandler handler) {
			this.handler = handler;
			return this;
		}

		public AddonAction register() {
			requireOpen();
			if (handler == null) {
				throw new IllegalStateException("The action '" + id + "' needs a handler: call handler(...).");
			}
			AddonAction action = AddonAction.of(id, icon, talent, needsContainer, inGame);
			AddonActions.setHandler(action, handler);
			return action;
		}
	}
}
