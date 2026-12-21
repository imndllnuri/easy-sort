package com.easysort.core.desk;

import com.easysort.core.talent.Talent;
import com.easysort.core.talent.Upgrade;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What the desk takes for a scroll, and how hard its puzzle is. */
public record ScrollCost(int xpLevels, List<Material> materials, int difficulty) {

	public record Material(String itemId, int count) {
	}

	private static final Material PAPER = new Material("minecraft:paper", 1);

	private static final Map<Talent, List<Material>> MATERIALS = new HashMap<>();

	static {
		Material copper = new Material("minecraft:copper_ingot", 3);
		List<Material> gold = List.of(new Material("minecraft:gold_ingot", 3), new Material("minecraft:lapis_lazuli", 2), PAPER);
		for (Talent talent : List.of(Talent.QUICK_STACK, Talent.FAVORITES, Talent.TAKE_ALL)) {
			MATERIALS.put(talent, List.of(copper, PAPER));
		}
		for (Talent talent : List.of(Talent.RESTOCK, Talent.EXACT_ITEM, Talent.PUT_ALL, Talent.CABLE_PRIORITY, Talent.CABLE_SPLIT)) {
			MATERIALS.put(talent, gold);
		}
		MATERIALS.put(Talent.AUTO_SORT, List.of(new Material("minecraft:ender_pearl", 2), new Material("minecraft:diamond", 1), PAPER));
		MATERIALS.put(Talent.AUTO_COMPACT, List.of(new Material("minecraft:piston", 2), new Material("minecraft:diamond", 1), PAPER));
		MATERIALS.put(Talent.ORGANISER, List.of(new Material("minecraft:iron_ingot", 4), new Material("minecraft:redstone", 4), PAPER));
		MATERIALS.put(Talent.MAGIC_TRICKS, List.of(new Material("minecraft:gold_ingot", 4), new Material("minecraft:amethyst_shard", 2), PAPER));
		MATERIALS.put(Talent.KEEP_FULL, List.of(new Material("minecraft:diamond", 4), new Material("minecraft:echo_shard", 1), PAPER));
		MATERIALS.put(Talent.ITEM_CABLES, List.of(new Material("minecraft:copper_ingot", 4), new Material("minecraft:redstone", 2), PAPER));
		MATERIALS.put(Talent.CABLE_PULL, List.of(copper, new Material("minecraft:hopper", 1), PAPER));
		MATERIALS.put(Talent.CABLE_PUSH, List.of(copper, new Material("minecraft:hopper", 1), PAPER));
		MATERIALS.put(Talent.CABLE_FILTER, List.of(new Material("minecraft:copper_ingot", 2), new Material("minecraft:comparator", 1), PAPER));
		MATERIALS.put(Talent.CABLE_PUMP, List.of(new Material("minecraft:iron_ingot", 4), new Material("minecraft:redstone", 4), PAPER));
		MATERIALS.put(Talent.GOLD_POWER_CABLES, List.of(new Material("minecraft:gold_ingot", 4), new Material("minecraft:redstone", 4), PAPER));
		MATERIALS.put(Talent.DIAMOND_POWER_CABLES, List.of(new Material("minecraft:diamond", 3), new Material("minecraft:redstone", 4), PAPER));
	}

	private static final Map<Upgrade, List<Material>> UPGRADE_MATERIALS = new HashMap<>();
	private static volatile boolean frozen;

	/**
	 * Sets what a talent from a mod costs besides XP. Paper is always added: it is the scroll itself.
	 * Only while loading.
	 */
	public static synchronized void register(Talent talent, List<Material> materials) {
		requireOpen("talent '" + talent.id() + "'");
		MATERIALS.put(talent, withPaper(materials));
	}

	/** Same as {@link #register(Talent, List)}, for the upgrade; each step costs this. */
	public static synchronized void register(Upgrade upgrade, List<Material> materials) {
		requireOpen("upgrade '" + upgrade.id() + "'");
		UPGRADE_MATERIALS.put(upgrade, withPaper(materials));
	}

	/** After this, costs cannot change. Only {@code TalentRegistry.freezeAll()} calls it. */
	public static void freeze() {
		frozen = true;
	}

	private static void requireOpen(String what) {
		if (frozen) {
			throw new IllegalStateException("Cannot set the cost of " + what + ": costs are frozen. Do it while the game is loading.");
		}
	}

	private static List<Material> withPaper(List<Material> materials) {
		List<Material> all = new ArrayList<>(materials);
		if (all.stream().noneMatch(material -> material.itemId().equals(PAPER.itemId()))) {
			all.add(PAPER);
		}
		return List.copyOf(all);
	}

	public static ScrollCost of(Talent talent) {
		// A talent from a mod that gave no materials costs paper, and its XP.
		List<Material> materials = MATERIALS.getOrDefault(talent, List.of(PAPER));
		return withPuzzle(talent.xpLevels(), materials, talent.tier());
	}

	/** @param level steps already done */
	public static ScrollCost of(Upgrade upgrade, int level) {
		List<Material> materials = UPGRADE_MATERIALS.getOrDefault(upgrade, upgrade == Upgrade.TALENT_SLOT
				? List.of(new Material("minecraft:diamond", 2), PAPER)
				: List.of(new Material("minecraft:gold_ingot", 3), new Material("minecraft:lapis_lazuli", 2), PAPER));
		return withPuzzle(upgrade.xpLevels(level), materials, level + 1);
	}

	private static ScrollCost withPuzzle(int xpLevels, List<Material> materials, int tier) {
		return new ScrollCost(xpLevels, materials, Math.min(tier, 3));
	}
}
