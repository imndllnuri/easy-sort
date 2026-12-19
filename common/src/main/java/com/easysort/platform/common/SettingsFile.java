package com.easysort.platform.common;

import com.easysort.core.config.Settings;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Reads and writes the gameplay numbers ({@link Settings}) as {@code easy-sort-gameplay.json} in
 * the config folder. A missing or broken file means the defaults. A dedicated server reads its own
 * file, so the server owner decides the rules.
 */
public final class SettingsFile {

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static Path file;

	private SettingsFile() {
	}

	/** Call once at start-up with the loader's config folder. */
	public static void load(Path configDir) {
		file = configDir.resolve("easy-sort-gameplay.json");
		Settings settings = new Settings();
		if (Files.exists(file)) {
			try (Reader reader = Files.newBufferedReader(file)) {
				Settings read = GSON.fromJson(reader, Settings.class);
				if (read != null) {
					settings = read;
				}
			} catch (IOException | RuntimeException e) {
				System.err.println("[Easy Sort] Could not read " + file + ", using the defaults: " + e);
			}
		}
		Settings.set(settings);
		// Writes the file the first time, so players find every option in it.
		save(Settings.get());
	}

	public static void save(Settings settings) {
		if (file == null) {
			return;
		}
		try (Writer writer = Files.newBufferedWriter(file)) {
			GSON.toJson(settings, writer);
		} catch (IOException e) {
			System.err.println("[Easy Sort] Could not write " + file + ": " + e);
		}
	}

	/** A copy to edit, so a screen can be cancelled. */
	public static Settings copy(Settings settings) {
		return GSON.fromJson(GSON.toJson(settings), Settings.class);
	}
}
