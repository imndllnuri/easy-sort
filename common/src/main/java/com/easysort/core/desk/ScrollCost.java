package com.easysort.core.desk;

import com.easysort.core.talent.Talent;
import com.easysort.core.talent.Upgrade;

import java.util.List;

/** What the desk takes for a scroll, and how hard its puzzle is. */
public record ScrollCost(int xpLevels, List<Material> materials, int pairs, int misses) {

	public record Material(String itemId, int count) {
	}

	private static final Material PAPER = new Material("minecraft:paper", 1);

	public static ScrollCost of(Talent talent) {
		List<Material> materials = switch (talent) {
			case QUICK_STACK, FAVORITES, TAKE_ALL -> List.of(new Material("minecraft:copper_ingot", 3), PAPER);
			case RESTOCK, EXACT_ITEM, PUT_ALL -> List.of(new Material("minecraft:gold_ingot", 3),
					new Material("minecraft:lapis_lazuli", 2), PAPER);
			case AUTO_SORT -> List.of(new Material("minecraft:ender_pearl", 2), new Material("minecraft:diamond", 1), PAPER);
			case KEEP_FULL -> List.of(new Material("minecraft:diamond", 4), new Material("minecraft:echo_shard", 1), PAPER);
		};
		return withPuzzle(talent.xpLevels(), materials, talent.tier());
	}

	/** @param level steps already done */
	public static ScrollCost of(Upgrade upgrade, int level) {
		List<Material> materials = upgrade == Upgrade.TALENT_SLOT
				? List.of(new Material("minecraft:diamond", 2), PAPER)
				: List.of(new Material("minecraft:gold_ingot", 3), new Material("minecraft:lapis_lazuli", 2), PAPER);
		return withPuzzle(upgrade.xpLevels(level), materials, level + 1);
	}

	private static ScrollCost withPuzzle(int xpLevels, List<Material> materials, int tier) {
		return switch (Math.min(tier, 3)) {
			case 1 -> new ScrollCost(xpLevels, materials, 6, 8);
			case 2 -> new ScrollCost(xpLevels, materials, 8, 9);
			default -> new ScrollCost(xpLevels, materials, 10, 10);
		};
	}
}
