package com.easysort.core.desk;

import com.easysort.core.talent.Talent;
import com.easysort.core.talent.Upgrade;

import java.util.List;

/** The crafting part a machine talent lets the desk make, again and again, with no puzzle. */
public record CoreCost(String itemName, int xpLevels, List<ScrollCost.Material> materials) {

	/** Null for a talent that makes no part. */
	public static CoreCost of(Talent talent) {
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
