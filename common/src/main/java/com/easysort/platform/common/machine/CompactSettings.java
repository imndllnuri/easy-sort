package com.easysort.platform.common.machine;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Every Auto-compact chest of one dimension, saved with the world. A double chest is stored once, at its first half. */
public final class CompactSettings extends SavedData {

	private record Entry(BlockPos pos, CompactSetting setting) {
		static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				BlockPos.CODEC.fieldOf("pos").forGetter(Entry::pos),
				CompactSetting.CODEC.fieldOf("setting").forGetter(Entry::setting))
				.apply(instance, Entry::new));
	}

	public static final Codec<CompactSettings> CODEC = Entry.CODEC.listOf().xmap(CompactSettings::new,
			data -> data.chests.entrySet().stream().map(chest -> new Entry(chest.getKey(), chest.getValue())).toList());

	public static final SavedDataType<CompactSettings> TYPE = new SavedDataType<>(
			Identifier.fromNamespaceAndPath("easysort", "compact"), CompactSettings::new, CODEC, null);

	private final Map<BlockPos, CompactSetting> chests = new HashMap<>();

	public CompactSettings() {
	}

	private CompactSettings(List<Entry> entries) {
		entries.forEach(entry -> chests.put(entry.pos(), entry.setting()));
	}

	public static CompactSettings of(ServerLevel level) {
		return level.getDataStorage().computeIfAbsent(TYPE);
	}

	public CompactSetting get(BlockPos pos) {
		return chests.getOrDefault(pos, CompactSetting.OFF);
	}

	public void set(BlockPos pos, CompactSetting setting) {
		if (setting.active() || !setting.items().isEmpty()) {
			chests.put(pos.immutable(), setting);
		} else {
			chests.remove(pos);
		}
		setDirty();
	}

	public void remove(BlockPos pos) {
		if (chests.remove(pos) != null) {
			setDirty();
		}
	}

	public List<BlockPos> positions() {
		return new ArrayList<>(chests.keySet());
	}
}
