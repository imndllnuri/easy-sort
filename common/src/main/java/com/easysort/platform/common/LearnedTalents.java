package com.easysort.platform.common;

import com.easysort.core.talent.Ids;
import com.easysort.core.talent.PlayerTalents;
import com.easysort.core.talent.Upgrade;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Everyone's talents, saved with the world. Call {@link #setDirty()} after a change. */
public final class LearnedTalents extends SavedData {

	private static final Codec<PlayerTalents> PLAYER = RecordCodecBuilder.create(instance -> instance.group(
			Codec.STRING.listOf().optionalFieldOf("learned", List.of()).forGetter(player -> player.learnedIds().stream().map(Ids::forSave).toList()),
			Codec.STRING.listOf().optionalFieldOf("active", List.of()).forGetter(player -> player.activeIds().stream().map(Ids::forSave).toList()),
			Codec.INT.optionalFieldOf("slots", 0).forGetter(player -> player.level(Upgrade.TALENT_SLOT)),
			Codec.INT.optionalFieldOf("stars", 0).forGetter(player -> player.level(Upgrade.MORE_STARS)),
			Codec.INT.optionalFieldOf("profiles", 0).forGetter(player -> player.level(Upgrade.MORE_PROFILES)),
			Codec.INT.optionalFieldOf("chest_size", 0).forGetter(player -> player.level(Upgrade.CHEST_SIZE)),
			Codec.INT.optionalFieldOf("chest_reach", 0).forGetter(player -> player.level(Upgrade.CHEST_REACH)),
			// Every upgrade by id. The five numbers above are the old format: still written, and our own ids
			// are still written without the mod id (see Ids.forSave), so an older version can read the world.
			// Both are still read, so a world from before the API loads.
			Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("upgrades", Map.of()).forGetter(PlayerTalents::upgradeLevels),
			Codec.BOOL.optionalFieldOf("handbook", false).forGetter(PlayerTalents::gotHandbook))
			.apply(instance, (learned, active, slots, stars, profiles, size, reach, upgrades, handbook) -> {
				PlayerTalents player = new PlayerTalents(learned, active, upgrades, slots, stars, profiles, size, reach);
				player.setGotHandbook(handbook);
				return player;
			}));

	public static final Codec<LearnedTalents> CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, PLAYER)
			.xmap(LearnedTalents::new, data -> data.players);

	public static final SavedDataType<LearnedTalents> TYPE = new SavedDataType<>(
			Identifier.fromNamespaceAndPath("easysort", "talents"), LearnedTalents::new, CODEC, null);

	private final Map<UUID, PlayerTalents> players;

	public LearnedTalents() {
		this(Map.of());
	}

	private LearnedTalents(Map<UUID, PlayerTalents> players) {
		this.players = new HashMap<>(players);
	}

	public PlayerTalents of(UUID player) {
		return players.computeIfAbsent(player, id -> new PlayerTalents());
	}
}
