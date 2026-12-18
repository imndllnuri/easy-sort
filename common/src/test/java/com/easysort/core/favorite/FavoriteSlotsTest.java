package com.easysort.core.favorite;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FavoriteSlotsTest {

	private static final String SWORD = "minecraft:diamond_sword";
	private static final String DIRT = "minecraft:dirt";

	@Test
	void keepCountIsSavedAndClearedWithItsFavorite(@TempDir Path directory) {
		Path file = directory.resolve("favorites.json");
		FavoriteStore store = new FavoriteStore(file);
		FavoriteSlots favorites = store.forWorld("world:a").current();
		favorites.setKeepCount(5, 32);
		assertEquals(0, favorites.keepCount(5));

		favorites.toggle(5, DIRT, null);
		favorites.setKeepCount(5, 32);
		store.save();
		assertFalse(new FavoriteStore(file).forWorld("world:a").current().autoRefill(5));
		favorites.setAutoRefill(5, true);
		store.save();
		assertEquals(32, new FavoriteStore(file).forWorld("world:a").current().keepCount(5));
		assertTrue(new FavoriteStore(file).forWorld("world:a").current().autoRefill(5));

		favorites.toggle(5, SWORD, null);
		assertEquals(0, favorites.keepCount(5));
		favorites.setKeepCount(5, 1);
		favorites.toggle(5, SWORD, null);
		assertEquals(0, favorites.keepCount(5));
	}

	@Test
	void aTagNamesOneExactItem() {
		FavoriteSlots favorites = new FavoriteSlots();
		favorites.toggle(5, SWORD, "mine");

		assertTrue(favorites.isProtected(5, SWORD, "mine"));
		assertTrue(favorites.isProtected(5, "minecraft:netherite_sword", "mine"));
		assertFalse(favorites.isProtected(5, SWORD, null));
		assertFalse(favorites.isProtected(5, SWORD, "other"));

		// Another sword replaces the favorite, the same one removes it.
		favorites.toggle(5, SWORD, "other");
		assertTrue(favorites.isProtected(5, SWORD, "other"));
		favorites.toggle(5, SWORD, "other");
		assertTrue(favorites.isEmpty());
		assertFalse(favorites.hasTags());
	}

	@Test
	void tagsAreSavedAndLoaded(@TempDir Path directory) {
		Path file = directory.resolve("favorites.json");
		FavoriteStore store = new FavoriteStore(file);
		store.forWorld("world:a").current().toggle(5, SWORD, "mine");
		store.save();

		FavoriteSlots loaded = new FavoriteStore(file).forWorld("world:a").current();
		assertTrue(loaded.isProtected(5, SWORD, "mine"));
		assertFalse(loaded.isProtected(5, SWORD, null));
	}

	@Test
	void onlyProtectsTheSlotWhileItHoldsItsFavorite() {
		FavoriteSlots favorites = new FavoriteSlots();
		favorites.toggle(5, SWORD, null);

		assertTrue(favorites.isProtected(5, SWORD, null));
		assertFalse(favorites.isProtected(5, DIRT, null));
		assertFalse(favorites.isProtected(5, null, null));
		assertFalse(favorites.isProtected(6, SWORD, null));
		assertEquals(SWORD, favorites.favoriteItemId(5));
	}

	@Test
	void clickingAgainRemovesAndClickingAnotherItemReplaces() {
		FavoriteSlots favorites = new FavoriteSlots();
		favorites.toggle(5, SWORD, null);
		favorites.toggle(5, DIRT, null);
		assertTrue(favorites.isProtected(5, DIRT, null));

		favorites.toggle(5, DIRT, null);
		assertTrue(favorites.isEmpty());
	}

	@Test
	void clickingAnEmptySlotOnlyRemoves() {
		FavoriteSlots favorites = new FavoriteSlots();
		assertFalse(favorites.toggle(5, null, null));

		favorites.toggle(5, SWORD, null);
		assertTrue(favorites.toggle(5, null, null));
		assertTrue(favorites.isEmpty());
	}

	@Test
	void profilesAreSeparateAndSwitchingGoesAround() {
		FavoriteProfiles profiles = new FavoriteProfiles();
		profiles.current().toggle(5, SWORD, null);
		profiles.switchBy(1);
		assertEquals(2, profiles.number());
		assertTrue(profiles.current().isEmpty());

		profiles.switchBy(-2);
		assertEquals(FavoriteProfiles.COUNT, profiles.number());
		profiles.switchBy(1);
		assertEquals(1, profiles.number());
		assertTrue(profiles.current().isProtected(5, SWORD, null));
	}

	@Test
	void survivesARestartAndKeepsWorldsApart(@TempDir Path dir) {
		Path file = dir.resolve("config/favorites.json");
		FavoriteStore store = new FavoriteStore(file);
		store.forWorld("world:A").current().toggle(5, SWORD, null);
		store.forWorld("world:A").switchBy(2);
		store.forWorld("world:A").current().toggle(7, DIRT, null);
		store.forWorld("server:b").current().toggle(0, DIRT, null);
		store.save();

		FavoriteStore loaded = new FavoriteStore(file);
		FavoriteProfiles worldA = loaded.forWorld("world:A");
		assertEquals(3, worldA.number());
		assertTrue(worldA.current().isProtected(7, DIRT, null));
		worldA.switchBy(-2);
		assertTrue(worldA.current().isProtected(5, SWORD, null));
		assertTrue(loaded.forWorld("server:b").current().isProtected(0, DIRT, null));
		assertTrue(loaded.forWorld("world:C").current().isEmpty());
	}

	@Test
	void brokenFileMeansNoFavoritesInsteadOfACrash(@TempDir Path dir) throws IOException {
		Path file = dir.resolve("favorites.json");
		Files.writeString(file, "{ \"configVersion\": 1, \"worlds\": { \"a\": { \"x\": 1 } ");
		assertTrue(new FavoriteStore(file).forWorld("a").current().isEmpty());

		Files.writeString(file, "{\"configVersion\":1,\"worlds\":{\"a\":{\"activeProfile\":99,\"profiles\":[null,{\"3\":\"minecraft:dirt\"}]}}}");
		FavoriteProfiles profiles = new FavoriteStore(file).forWorld("a");
		assertEquals(99 % FavoriteProfiles.COUNT + 1, profiles.number());
		assertTrue(profiles.current().isEmpty());
	}
}
