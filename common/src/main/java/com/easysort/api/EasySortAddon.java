package com.easysort.api;

/**
 * An add-on for Easy Sort: a mod that adds talents, upgrades, desk tabs and buttons to it.
 *
 * <p>Easy Sort calls {@link #register} once, while the game loads, before any item is registered.
 * Anything an add-on adds has to be added in this call; the lists are locked right after.
 *
 * <p>How Easy Sort finds an add-on:
 * <ul>
 *   <li><b>Fabric:</b> list the class under the entrypoint {@code easysort} in {@code fabric.mod.json}.</li>
 *   <li><b>NeoForge:</b> call {@link EasySortApi#registerAddon(String, EasySortAddon)} in your mod constructor.</li>
 * </ul>
 */
public interface EasySortAddon {

	/** Adds everything the add-on brings. Do not keep the registrar: it only works during this call. */
	void register(EasySortRegistrar registrar);
}
