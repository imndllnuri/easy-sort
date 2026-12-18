package com.easysort.core.desk;

import com.easysort.core.talent.Talent;

import java.util.List;

/** The crafting part a machine talent lets the desk make, again and again, with no puzzle. */
public record CoreCost(String itemName, int xpLevels, List<ScrollCost.Material> materials) {

	/** Null for a talent that makes no part. */
	public static CoreCost of(Talent talent) {
		return switch (talent) {
			case ORGANISER -> new CoreCost("organiser_core", 5, List.of(new ScrollCost.Material("minecraft:iron_ingot", 4),
					new ScrollCost.Material("minecraft:redstone", 2), new ScrollCost.Material("minecraft:comparator", 1)));
			case MAGIC_TRICKS -> new CoreCost("magic_core", 5, List.of(new ScrollCost.Material("minecraft:ender_pearl", 1),
					new ScrollCost.Material("minecraft:lapis_lazuli", 4)));
			default -> null;
		};
	}
}
