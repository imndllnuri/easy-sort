package com.easysort.platform.common.machine;

import com.easysort.core.machine.CompactRules;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.List;

/**
 * What one chest does with loose items.
 *
 * @param small 2x2 crafts are on
 * @param big   3x3 crafts are on (tried first)
 * @param min   a pass makes nothing below this (0 = none)
 * @param max   the chest keeps at most this many compacted items (0 = no limit)
 * @param items item ids to compact; empty means nothing (4 planks would become a crafting table)
 */
public record CompactSetting(boolean small, boolean big, int min, int max, List<String> items) {

	public static final CompactSetting OFF = new CompactSetting(false, false, 0, 0, List.of());

	public static final Codec<CompactSetting> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.BOOL.optionalFieldOf("small", false).forGetter(CompactSetting::small),
			Codec.BOOL.optionalFieldOf("big", false).forGetter(CompactSetting::big),
			Codec.INT.optionalFieldOf("min", 0).forGetter(CompactSetting::min),
			Codec.INT.optionalFieldOf("max", 0).forGetter(CompactSetting::max),
			Codec.STRING.listOf().optionalFieldOf("items", List.of()).forGetter(CompactSetting::items))
			.apply(instance, CompactSetting::new));

	public CompactSetting {
		min = CompactRules.limit(min);
		max = CompactRules.limit(max);
		items = List.copyOf(new ArrayList<>(items.stream().limit(CompactRules.FILTER_BOXES).toList()));
	}

	public boolean active() {
		return small || big;
	}

	public CompactSetting withSmall(boolean value) {
		return new CompactSetting(value, big, min, max, items);
	}

	public CompactSetting withBig(boolean value) {
		return new CompactSetting(small, value, min, max, items);
	}

	public CompactSetting withMin(int value) {
		return new CompactSetting(small, big, value, max, items);
	}

	public CompactSetting withMax(int value) {
		return new CompactSetting(small, big, min, value, items);
	}

	public CompactSetting withItems(List<String> value) {
		return new CompactSetting(small, big, min, max, value);
	}
}
