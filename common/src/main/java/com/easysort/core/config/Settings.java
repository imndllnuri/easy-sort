package com.easysort.core.config;

/**
 * The numbers a player or server owner may change. Every field has a default; {@link #sanitize()}
 * puts any value back in a safe range, so a wrong number in the file cannot break the game.
 * Arrays are in the order copper, gold, diamond. No Minecraft code.
 */
public final class Settings {

	private static volatile Settings current = new Settings();

	// Item cables
	public int[] cableItems = {4, 16, 64};
	public int[] cableInterval = {20, 10, 5};
	public int[] cableLength = {8, 16, 32};

	// Power cables and generators
	public int[] powerCableLimit = {200, 800, 3200};
	public int generatorBaseRf = 20;
	public int[] generatorSpeed = {1, 4, 16};
	public int[] generatorCapacity = {10_000, 40_000, 60_000};

	// Organiser
	public int organiserCapacity = 10_000;
	public int powerPerStack = 100;
	public int stacksPerRun = 8;
	public int maxLinks = 16;
	public int linkRange = 16;

	// Inventory help and Auto-compact
	public int findRadius = 24;
	public int findGlowSeconds = 15;
	public int maxCraftsPerPass = 64;

	public static Settings get() {
		return current;
	}

	public static void set(Settings settings) {
		settings.sanitize();
		current = settings;
	}

	/** Puts every value in a safe range. Short arrays are filled from the defaults. */
	public void sanitize() {
		Settings defaults = new Settings();
		cableItems = fix(cableItems, defaults.cableItems, 1, 640);
		cableInterval = fix(cableInterval, defaults.cableInterval, 1, 1200);
		cableLength = fix(cableLength, defaults.cableLength, 1, 256);
		powerCableLimit = fix(powerCableLimit, defaults.powerCableLimit, 1, 10_000_000);
		generatorSpeed = fix(generatorSpeed, defaults.generatorSpeed, 1, 1000);
		// The window sends this in 16 bits.
		generatorCapacity = fix(generatorCapacity, defaults.generatorCapacity, 1000, 65_535);
		generatorBaseRf = Math.clamp(generatorBaseRf, 1, 100_000);
		organiserCapacity = Math.clamp(organiserCapacity, 100, 10_000_000);
		powerPerStack = Math.clamp(powerPerStack, 0, 100_000);
		stacksPerRun = Math.clamp(stacksPerRun, 1, 256);
		maxLinks = Math.clamp(maxLinks, 1, 64);
		linkRange = Math.clamp(linkRange, 1, 64);
		findRadius = Math.clamp(findRadius, 4, 64);
		findGlowSeconds = Math.clamp(findGlowSeconds, 1, 120);
		maxCraftsPerPass = Math.clamp(maxCraftsPerPass, 1, 1024);
	}

	private static int[] fix(int[] value, int[] fallback, int min, int max) {
		int[] out = new int[fallback.length];
		for (int i = 0; i < out.length; i++) {
			int v = value != null && i < value.length ? value[i] : fallback[i];
			out[i] = Math.clamp(v, min, max);
		}
		return out;
	}
}
