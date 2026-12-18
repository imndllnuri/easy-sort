package com.easysort.platform.common;

import com.google.common.collect.ImmutableSet;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.trading.TradeSet;

/**
 * The villager whose job block is the Scribing Desk. Each loader registers the job
 * site and the profession; the trades are data files.
 */
public final class Scribe {

	public static final String NAME = "scribe";

	public static final ResourceKey<PoiType> JOB_SITE = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, id(NAME));

	private Scribe() {
	}

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath("easysort", path);
	}

	public static VillagerProfession profession() {
		Int2ObjectMap<ResourceKey<TradeSet>> trades = new Int2ObjectOpenHashMap<>();
		for (int level = 1; level <= 5; level++) {
			trades.put(level, ResourceKey.create(Registries.TRADE_SET, id(NAME + "/level_" + level)));
		}
		return new VillagerProfession(Component.translatable("entity.easysort.villager." + NAME), site -> site.is(JOB_SITE),
				site -> site.is(JOB_SITE), ImmutableSet.of(), ImmutableSet.of(), SoundEvents.VILLAGER_WORK_LIBRARIAN, trades);
	}
}
