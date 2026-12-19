package com.easysort.core.desk;

import com.easysort.core.talent.Talent;
import com.easysort.core.talent.Upgrade;

import java.util.List;

/** What the desk takes for a scroll, and how hard its puzzle is. */
public record ScrollCost(int xpLevels, List<Material> materials, int difficulty) {

	public record Material(String itemId, int count) {
	}

	private static final Material PAPER = new Material("minecraft:paper", 1);

	public static ScrollCost of(Talent talent) {
		List<Material> materials = switch (talent) {
			case QUICK_STACK, FAVORITES, TAKE_ALL -> List.of(new Material("minecraft:copper_ingot", 3), PAPER);
			case RESTOCK, EXACT_ITEM, PUT_ALL -> List.of(new Material("minecraft:gold_ingot", 3),
					new Material("minecraft:lapis_lazuli", 2), PAPER);
			case AUTO_SORT -> List.of(new Material("minecraft:ender_pearl", 2), new Material("minecraft:diamond", 1), PAPER);
			case AUTO_COMPACT -> List.of(new Material("minecraft:piston", 2), new Material("minecraft:diamond", 1), PAPER);
			case ORGANISER -> List.of(new Material("minecraft:iron_ingot", 4), new Material("minecraft:redstone", 4), PAPER);
			case MAGIC_TRICKS -> List.of(new Material("minecraft:gold_ingot", 4), new Material("minecraft:amethyst_shard", 2), PAPER);
			case KEEP_FULL -> List.of(new Material("minecraft:diamond", 4), new Material("minecraft:echo_shard", 1), PAPER);
			case ITEM_CABLES -> List.of(new Material("minecraft:copper_ingot", 4), new Material("minecraft:redstone", 2), PAPER);
			case CABLE_PULL, CABLE_PUSH -> List.of(new Material("minecraft:copper_ingot", 3), new Material("minecraft:hopper", 1), PAPER);
			case CABLE_FILTER -> List.of(new Material("minecraft:copper_ingot", 2), new Material("minecraft:comparator", 1), PAPER);
			case CABLE_PUMP -> List.of(new Material("minecraft:iron_ingot", 4), new Material("minecraft:redstone", 4), PAPER);
			case GOLD_POWER_CABLES -> List.of(new Material("minecraft:gold_ingot", 4), new Material("minecraft:redstone", 4), PAPER);
			case DIAMOND_POWER_CABLES -> List.of(new Material("minecraft:diamond", 3), new Material("minecraft:redstone", 4), PAPER);
			case CABLE_PRIORITY, CABLE_SPLIT -> List.of(new Material("minecraft:gold_ingot", 3),
					new Material("minecraft:lapis_lazuli", 2), PAPER);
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
		return new ScrollCost(xpLevels, materials, Math.min(tier, 3));
	}
}
