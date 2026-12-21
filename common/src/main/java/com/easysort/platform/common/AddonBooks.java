package com.easysort.platform.common;

import com.easysort.core.talent.Ids;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The handbooks of the add-ons. Every add-on must have one (the registrar's {@code book(...)}), so players can
 * always read how it works. A crafting table turns any handbook into the next one, in the order the add-ons loaded:
 * Sorter's Handbook, then each add-on's, then back to the first.
 */
public final class AddonBooks {

	/** The name of every handbook item: {@code modid:handbook}. */
	public static final String ITEM_NAME = "handbook";

	private static final Map<String, List<String>> BOOKS = new LinkedHashMap<>();

	private AddonBooks() {
	}

	public static synchronized void register(String modId, List<String> chapters) {
		if (BOOKS.containsKey(modId)) {
			throw new IllegalStateException("The add-on '" + modId + "' already has a handbook.");
		}
		BOOKS.put(modId, List.copyOf(chapters));
	}

	public static synchronized boolean has(String modId) {
		return BOOKS.containsKey(modId);
	}

	/** The chapters the add-on named (its talents and upgrades are added by the book itself). */
	public static synchronized List<String> chapters(String modId) {
		return BOOKS.getOrDefault(modId, List.of());
	}

	/**
	 * The mod ids of all handbooks in the order of the crafting cycle: Easy Sort first, then the add-ons in the order
	 * they loaded.
	 */
	public static synchronized List<String> cycle() {
		List<String> all = new ArrayList<>();
		all.add(Ids.BUILT_IN);
		all.addAll(BOOKS.keySet());
		return all;
	}

	/** The book after this one in the cycle (the first again after the last). */
	public static String next(String modId) {
		List<String> all = cycle();
		int at = all.indexOf(modId);
		return all.get((at + 1) % all.size());
	}
}
