package com.easysort.core.desk;

import com.easysort.core.talent.Talent;
import com.easysort.core.talent.Upgrade;

import java.util.List;

/**
 * The crafting part a machine talent lets the desk make, again and again, with no puzzle.
 *
 * @param itemName the item: a bare name is an item of Easy Sort ({@code organiser_core}); {@code modid:name} is an add-on's
 */
public record CoreCost(String itemName, int xpLevels, List<ScrollCost.Material> materials) {

	private static final java.util.Map<Talent, CoreCost> TALENT_CORES = new java.util.concurrent.ConcurrentHashMap<>();
	private static final java.util.Map<Upgrade, java.util.Map<Integer, CoreCost>> UPGRADE_CORES = new java.util.concurrent.ConcurrentHashMap<>();

	/** The full item id, as in {@code easysort:organiser_core}. */
	public String itemId() {
		return com.easysort.core.talent.Ids.full(itemName);
	}

	/** The key of the item's name in the language file: {@code item.modid.name}. */
	public String langKey() {
		String id = itemId();
		return "item." + com.easysort.core.talent.Ids.namespace(id) + "." + com.easysort.core.talent.Ids.path(id);
	}

	/** An add-on says its talent lets the desk make this part. Called by the registrar. */
	public static void register(Talent talent, CoreCost cost) {
		TALENT_CORES.put(talent, cost);
	}

	/** An add-on says this step of its upgrade lets the desk make this part (steps count from 1). */
	public static void register(Upgrade upgrade, int level, CoreCost cost) {
		UPGRADE_CORES.computeIfAbsent(upgrade, key -> new java.util.concurrent.ConcurrentHashMap<>()).put(level, cost);
	}


	/** Null for a talent that makes no part. */
	public static CoreCost of(Talent talent) {
		if (TALENT_CORES.containsKey(talent)) {
			return TALENT_CORES.get(talent);
		}
		if (talent == Talent.ORGANISER) {
			return new CoreCost("organiser_core", 5, List.of(new ScrollCost.Material("minecraft:iron_ingot", 4),
					new ScrollCost.Material("minecraft:redstone", 2), new ScrollCost.Material("minecraft:comparator", 1)));
		}
		if (talent == Talent.MAGIC_TRICKS) {
			return new CoreCost("magic_core", 5, List.of(new ScrollCost.Material("minecraft:ender_pearl", 1),
					new ScrollCost.Material("minecraft:lapis_lazuli", 4)));
		}
		if (talent == Talent.ITEM_CABLES) {
			return new CoreCost("copper_cable_core", 5, List.of(new ScrollCost.Material("minecraft:copper_ingot", 4),
					new ScrollCost.Material("minecraft:redstone", 2)));
		}
		return null;
	}

	/**
	 * The part an upgrade lets the desk make once a step is learned. Cable Tier makes the core of
	 * the best cable the player has unlocked. Null for the other upgrades.
	 *
	 * @param level steps learned
	 */
	public static CoreCost of(Upgrade upgrade, int level) {
		java.util.Map<Integer, CoreCost> own = UPGRADE_CORES.get(upgrade);
		if (own != null) {
			// The best part the player has unlocked, like Cable Tier.
			for (int step = Math.min(level, 1000); step >= 1; step--) {
				if (own.containsKey(step)) {
					return own.get(step);
				}
			}
			return null;
		}
		if (upgrade != Upgrade.CABLE_TIER || level < 1) {
			return null;
		}
		return level == 1
				? new CoreCost("gold_cable_core", 5, List.of(new ScrollCost.Material("minecraft:gold_ingot", 4),
						new ScrollCost.Material("minecraft:redstone", 2)))
				: new CoreCost("diamond_cable_core", 5, List.of(new ScrollCost.Material("minecraft:diamond", 2),
						new ScrollCost.Material("minecraft:redstone", 2)));
	}
}
