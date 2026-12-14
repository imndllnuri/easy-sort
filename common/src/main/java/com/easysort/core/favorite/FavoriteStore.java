package com.easysort.core.favorite;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Every world's and server's {@link FavoriteProfiles}, kept in one client-side
 * JSON file. Separate per world, since the same slot holds different things in
 * each of them.
 */
public final class FavoriteStore {

	private static final Logger LOGGER = LoggerFactory.getLogger("easy-sort");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final int CURRENT_VERSION = 1;

	private final Path file;
	private final Map<String, FavoriteProfiles> worlds = new TreeMap<>();

	public FavoriteStore(Path file) {
		this.file = file;
		load();
	}

	public FavoriteProfiles forWorld(String world) {
		return worlds.computeIfAbsent(world, key -> new FavoriteProfiles());
	}

	private void load() {
		if (!Files.exists(file)) {
			return;
		}
		try (Reader reader = Files.newBufferedReader(file)) {
			Data data = GSON.fromJson(reader, Data.class);
			if (data != null && data.configVersion == CURRENT_VERSION && data.worlds != null) {
				data.worlds.forEach((world, saved) -> worlds.put(world, new FavoriteProfiles(saved.activeProfile,
						saved.profiles == null ? List.of() : saved.profiles.stream()
								.map(slots -> slots == null ? new FavoriteSlots() : new FavoriteSlots(slots)).toList())));
			}
		} catch (IOException | RuntimeException e) {
			LOGGER.warn("Failed to load Easy Sort favorites, starting without any", e);
			worlds.clear();
		}
	}

	public void save() {
		Data data = new Data();
		data.configVersion = CURRENT_VERSION;
		data.worlds = new TreeMap<>();
		worlds.forEach((world, profiles) -> {
			if (!profiles.isDefault()) {
				WorldData saved = new WorldData();
				saved.activeProfile = profiles.number() - 1;
				saved.profiles = profiles.all().stream().map(FavoriteSlots::asMap).toList();
				data.worlds.put(world, saved);
			}
		});
		try {
			Files.createDirectories(file.getParent());
			try (Writer writer = Files.newBufferedWriter(file)) {
				GSON.toJson(data, writer);
			}
		} catch (IOException e) {
			LOGGER.warn("Failed to save Easy Sort favorites", e);
		}
	}

	private static final class Data {
		int configVersion;
		Map<String, WorldData> worlds;
	}

	private static final class WorldData {
		int activeProfile;
		List<Map<Integer, String>> profiles;
	}
}
