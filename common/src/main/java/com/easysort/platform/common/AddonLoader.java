package com.easysort.platform.common;

import com.easysort.api.EasySortAddon;
import com.easysort.api.EasySortRegistrar;
import com.easysort.core.talent.Talent;
import com.easysort.core.talent.TalentRegistry;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * Runs the add-ons once while the game loads, then locks every list. Each loader finds the add-ons
 * its own way (Fabric: an entrypoint; NeoForge: the add-on calls the API in its constructor), hands
 * them over with {@link #add}, and calls {@link #load()} before it registers any item.
 */
public final class AddonLoader {

	private static final Logger LOGGER = LoggerFactory.getLogger("easy-sort");

	private record Pending(String modId, EasySortAddon addon) {
	}

	private static final List<Pending> PENDING = new ArrayList<>();
	private static boolean loaded;

	private AddonLoader() {
	}

	/** Remembers an add-on until {@link #load()}. */
	public static synchronized void add(String modId, EasySortAddon addon) {
		if (loaded) {
			throw new IllegalStateException("Too late to add the Easy Sort add-on '" + modId + "': the lists of talents are "
					+ "already locked. Register it while the game is loading (in your mod constructor on NeoForge, "
					+ "or with the 'easysort' entrypoint on Fabric).");
		}
		if (modId == null || modId.isEmpty() || addon == null) {
			throw new IllegalArgumentException("An Easy Sort add-on needs a mod id and an add-on.");
		}
		if (PENDING.stream().anyMatch(each -> each.modId.equals(modId))) {
			throw new IllegalStateException("The mod '" + modId + "' registered an Easy Sort add-on twice.");
		}
		PENDING.add(new Pending(modId, addon));
	}

	/**
	 * Runs every add-on, checks the result and locks the lists. Does nothing the second time.
	 * A mistake in an add-on stops the game with a message that names the add-on.
	 */
	public static synchronized void load() {
		if (loaded) {
			return;
		}
		loaded = true;
		for (Pending pending : PENDING) {
			EasySortRegistrar registrar = new EasySortRegistrar(pending.modId);
			try {
				pending.addon.register(registrar);
			} catch (RuntimeException error) {
				throw new IllegalStateException("The Easy Sort add-on '" + pending.modId + "' could not be registered: "
						+ error.getMessage(), error);
			} finally {
				registrar.close();
			}
			if (!AddonBooks.has(pending.modId)) {
				throw new IllegalStateException("The Easy Sort add-on '" + pending.modId + "' has no handbook. Every add-on needs one: "
						+ "call registrar.book(...) in register(). See the wiki page \"Writing an add-on\".");
			}
			// Its book item, made like the add-on's other items: it shows in the Easy Sort tab of the creative inventory.
			// The add-on ships its model: assets/modid/items/handbook.json (it can point at easysort:item/handbook).
			net.minecraft.resources.Identifier book = net.minecraft.resources.Identifier.fromNamespaceAndPath(pending.modId, AddonBooks.ITEM_NAME);
			net.minecraft.resources.ResourceKey<net.minecraft.world.item.Item> bookKey = net.minecraft.resources.ResourceKey.create(
					net.minecraft.core.registries.Registries.ITEM, book);
			AddonContent.queue(AddonContent.Kind.ITEM, book,
					() -> new AddonBookItem(new net.minecraft.world.item.Item.Properties().setId(bookKey), pending.modId), true);
		}
		TalentRegistry.freezeAll();
		LOGGER.info("Easy Sort add-ons: {} loaded {}. Now {} talents, {} upgrades, {} tabs, {} add-on actions.", PENDING.size(),
				addons(), Talent.all().size(), com.easysort.core.talent.Upgrade.all().size(),
				com.easysort.core.talent.DeskLayout.tabs().size(), com.easysort.core.action.AddonAction.all().size());
	}

	/** The mod ids of the add-ons that were found, in the order they ran. */
	public static synchronized List<String> addons() {
		return PENDING.stream().map(Pending::modId).toList();
	}

	/** For logging: how many talents there are now. */
	public static int talentCount() {
		return Talent.all().size();
	}
}
