package com.easysort.platform.common.machine;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What Inventory help remembers, saved with the world: the labels of chests in this dimension, and
 * each player's list of junk (kept in the overworld's copy, so it is the same in every dimension).
 */
public final class HelpData extends SavedData {

	private record Label(BlockPos pos, String text) {
		static final Codec<Label> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				BlockPos.CODEC.fieldOf("pos").forGetter(Label::pos),
				Codec.STRING.fieldOf("text").forGetter(Label::text)).apply(instance, Label::new));
	}

	public static final Codec<HelpData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Label.CODEC.listOf().optionalFieldOf("labels", List.of()).forGetter(
					data -> data.labels.entrySet().stream().map(label -> new Label(label.getKey(), label.getValue())).toList()),
			Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.STRING.listOf()).optionalFieldOf("junk", Map.of()).forGetter(data -> data.junk))
			.apply(instance, HelpData::new));

	public static final SavedDataType<HelpData> TYPE = new SavedDataType<>(
			Identifier.fromNamespaceAndPath("easysort", "help"), HelpData::new, CODEC, null);

	private final Map<BlockPos, String> labels = new HashMap<>();
	private final Map<UUID, List<String>> junk = new HashMap<>();

	public HelpData() {
	}

	private HelpData(List<Label> labels, Map<UUID, List<String>> junk) {
		labels.forEach(label -> this.labels.put(label.pos(), label.text()));
		junk.forEach((player, items) -> this.junk.put(player, new ArrayList<>(items)));
	}

	public static HelpData of(ServerLevel level) {
		return level.getDataStorage().computeIfAbsent(TYPE);
	}

	/** The copy that holds the junk lists. */
	public static HelpData players(ServerLevel any) {
		return of(any.getServer().overworld());
	}

	public String label(BlockPos pos) {
		return labels.getOrDefault(pos, "");
	}

	public void setLabel(BlockPos pos, String text) {
		if (text.isEmpty()) {
			labels.remove(pos);
		} else {
			labels.put(pos.immutable(), text);
		}
		setDirty();
	}

	public List<String> junk(UUID player) {
		return junk.computeIfAbsent(player, id -> new ArrayList<>());
	}

	public Map<UUID, List<String>> allJunk() {
		return junk;
	}
}
