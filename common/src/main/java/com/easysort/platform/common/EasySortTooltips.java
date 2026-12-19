package com.easysort.platform.common;

import com.easysort.core.machine.CableRules;
import com.easysort.core.machine.PowerRules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The tooltip of every Easy Sort item: a grey "Hold Shift for details" under the name, and the
 * details while Shift is held. Both loaders call {@link #add}. The numbers come from the same
 * rules the game plays by, so a tooltip cannot disagree with how a cable works.
 */
public final class EasySortTooltips {

	private static final String NAMESPACE = "easysort";
	private static final DecimalFormat NUMBER = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT));

	private EasySortTooltips() {
	}

	/** Puts the lines under the name (index 1). Items that are not Easy Sort's are left alone. */
	public static void add(ItemStack stack, boolean shift, List<Component> lines) {
		var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
		if (!NAMESPACE.equals(id.getNamespace())) {
			return;
		}
		List<Component> details = details(id.getPath());
		if (details.isEmpty()) {
			return;
		}
		int at = Math.min(1, lines.size());
		if (shift) {
			lines.addAll(at, details);
		} else {
			lines.add(at, Component.translatable("easy-sort.tip.hint").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
		}
	}

	/** The lines shown on Shift for one item, by its registry name. Empty when it has none. */
	public static List<Component> details(String path) {
		List<Component> lines = new ArrayList<>();
		PowerRules.Tier power = powerTier(path);
		CableRules.Tier items = itemTier(path);
		if (power != null) {
			power(lines, power);
		} else if (items != null) {
			items(lines, items);
		} else {
			for (String key : staticKeys(path)) {
				for (String line : Component.translatable(key).getString().split("\n")) {
					lines.add(Component.literal(line).withStyle(ChatFormatting.GRAY));
				}
			}
		}
		return lines;
	}

	/** The language keys a static page of text uses. Used by a test that every item has all of them. */
	public static List<String> staticKeys(String path) {
		if (path.startsWith("scroll_")) {
			return List.of("easy-sort.desk.about." + path.substring("scroll_".length()), "easy-sort.tip.scroll_use");
		}
		if (powerTier(path) != null) {
			return List.of("easy-sort.tip.power.about", "easy-sort.tip.power.slowest", "easy-sort.tip.power.other",
					"easy-sort.tip.power.row", "easy-sort.tip.tier.copper", "easy-sort.tip.tier.gold", "easy-sort.tip.tier.diamond");
		}
		if (itemTier(path) != null) {
			return List.of("easy-sort.tip.items.about", "easy-sort.tip.items.row", "easy-sort.tip.items.length",
					"easy-sort.tip.items.upgrades", "easy-sort.tip.tier.copper", "easy-sort.tip.tier.gold", "easy-sort.tip.tier.diamond");
		}
		return List.of("easy-sort.tip." + path);
	}

	private static PowerRules.Tier powerTier(String path) {
		return switch (path) {
			case "cable" -> PowerRules.Tier.COPPER;
			case "cable_gold" -> PowerRules.Tier.GOLD;
			case "cable_diamond" -> PowerRules.Tier.DIAMOND;
			default -> null;
		};
	}

	private static CableRules.Tier itemTier(String path) {
		return switch (path) {
			case "item_cable_copper" -> CableRules.Tier.COPPER;
			case "item_cable_gold" -> CableRules.Tier.GOLD;
			case "item_cable_diamond" -> CableRules.Tier.DIAMOND;
			default -> null;
		};
	}

	private static Component tierName(String id) {
		return Component.translatable("easy-sort.tip.tier." + id);
	}

	/** A table row: the cable in your hand is white, the others grey. */
	private static MutableComponent row(boolean mine, MutableComponent text) {
		return (mine ? Component.literal("> ").append(text).withStyle(ChatFormatting.WHITE) : Component.literal("  ").append(text).withStyle(ChatFormatting.GRAY));
	}

	private static void power(List<Component> lines, PowerRules.Tier mine) {
		lines.add(Component.translatable("easy-sort.tip.power.about").withStyle(ChatFormatting.GRAY));
		for (PowerRules.Tier tier : PowerRules.Tier.values()) {
			int times = tier.perTick() / PowerRules.Tier.COPPER.perTick();
			lines.add(row(tier == mine, Component.translatable("easy-sort.tip.power.row", tierName(tier.id()),
					String.format(Locale.ROOT, "%,d", tier.perTick()), times)));
		}
		lines.add(Component.translatable("easy-sort.tip.power.slowest").withStyle(ChatFormatting.GRAY));
		lines.add(Component.translatable("easy-sort.tip.power.other").withStyle(ChatFormatting.GRAY));
	}

	private static void items(List<Component> lines, CableRules.Tier mine) {
		lines.add(Component.translatable("easy-sort.tip.items.about").withStyle(ChatFormatting.GRAY));
		for (CableRules.Tier tier : CableRules.Tier.values()) {
			int perSecond = CableRules.itemsPerMove(tier, false) * 20 / tier.interval();
			int times = perSecond / (CableRules.itemsPerMove(CableRules.Tier.COPPER, false) * 20 / CableRules.Tier.COPPER.interval());
			lines.add(row(tier == mine, Component.translatable("easy-sort.tip.items.row", tierName(tier.id()), tier.items(),
					NUMBER.format(tier.interval() / 20.0), perSecond, times)));
		}
		lines.add(Component.translatable("easy-sort.tip.items.length", CableRules.Tier.COPPER.length(), CableRules.Tier.GOLD.length(),
				CableRules.Tier.DIAMOND.length()).withStyle(ChatFormatting.GRAY));
		lines.add(Component.translatable("easy-sort.tip.items.upgrades").withStyle(ChatFormatting.GRAY));
	}
}
