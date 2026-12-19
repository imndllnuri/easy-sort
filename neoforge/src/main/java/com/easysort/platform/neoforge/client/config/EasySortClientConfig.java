package com.easysort.platform.neoforge.client.config;

import com.easysort.core.sort.SortKey;
import com.easysort.platform.neoforge.EasySortNeoForge;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Per-player preferences, persisted client-side. The sort key is sent along
 * with each sort request and auto-sort is triggered by the client, so both
 * follow the player across servers instead of being per-server settings.
 */
public final class EasySortClientConfig {

	private static final Path FILE = FMLPaths.CONFIGDIR.get().resolve("easy-sort.json");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final int CURRENT_VERSION = 1;

	private static SortKey primarySortKey = SortKey.MOD_ID;
	private static boolean autoSortOnClose = false;
	/** Sort the inventory by itself this often while no screen is open; 0 = never. */
	private static int autoSortSeconds = 0;

	private EasySortClientConfig() {
	}

	public static SortKey getPrimarySortKey() {
		return primarySortKey;
	}

	public static boolean isAutoSortOnClose() {
		return autoSortOnClose;
	}

	public static int getAutoSortSeconds() {
		return autoSortSeconds;
	}

	public static void update(SortKey newPrimarySortKey, boolean newAutoSortOnClose, int newAutoSortSeconds) {
		primarySortKey = newPrimarySortKey;
		autoSortOnClose = newAutoSortOnClose;
		autoSortSeconds = newAutoSortSeconds;
		save();
	}

	public static void load() {
		if (!Files.exists(FILE)) {
			return;
		}
		try (Reader reader = Files.newBufferedReader(FILE)) {
			Data data = GSON.fromJson(reader, Data.class);
			if (data != null && data.configVersion == CURRENT_VERSION) {
				// Missing in files written before auto-sort existed, which reads as false.
				autoSortOnClose = data.autoSortOnClose;
				autoSortSeconds = Math.max(0, data.autoSortSeconds);
				if (data.primarySortKey != null) {
					primarySortKey = SortKey.valueOf(data.primarySortKey);
				}
			}
		} catch (IOException | RuntimeException e) {
			EasySortNeoForge.LOGGER.warn("Failed to load Easy Sort config, using defaults", e);
		}
	}

	private static void save() {
		try {
			Files.createDirectories(FILE.getParent());
			Data data = new Data();
			data.configVersion = CURRENT_VERSION;
			data.primarySortKey = primarySortKey.name();
			data.autoSortOnClose = autoSortOnClose;
			data.autoSortSeconds = autoSortSeconds;
			try (Writer writer = Files.newBufferedWriter(FILE)) {
				GSON.toJson(data, writer);
			}
		} catch (IOException e) {
			EasySortNeoForge.LOGGER.warn("Failed to save Easy Sort config", e);
		}
	}

	private static final class Data {
		int configVersion;
		String primarySortKey;
		boolean autoSortOnClose;
		int autoSortSeconds;
	}
}
