package com.easysort.core.favorite;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FavoriteSlotsTest {

	private static final String SWORD = "minecraft:diamond_sword";
	private static final String DIRT = "minecraft:dirt";

	@Test
	void onlyProtectsTheSlotWhileItHoldsItsFavorite() {
		FavoriteSlots favorites = new FavoriteSlots();
		favorites.toggle(5, SWORD);

		assertTrue(favorites.isProtected(5, SWORD));
		assertFalse(favorites.isProtected(5, DIRT));
		assertFalse(favorites.isProtected(5, null));
		assertFalse(favorites.isProtected(6, SWORD));
		assertEquals(SWORD, favorites.favoriteItemId(5));
	}

	@Test
	void clickingAgainRemovesAndClickingAnotherItemReplaces() {
		FavoriteSlots favorites = new FavoriteSlots();
		favorites.toggle(5, SWORD);
		favorites.toggle(5, DIRT);
		assertTrue(favorites.isProtected(5, DIRT));

		favorites.toggle(5, DIRT);
		assertTrue(favorites.isEmpty());
	}

	@Test
	void clickingAnEmptySlotOnlyRemoves() {
		FavoriteSlots favorites = new FavoriteSlots();
		assertFalse(favorites.toggle(5, null));

		favorites.toggle(5, SWORD);
		assertTrue(favorites.toggle(5, null));
		assertTrue(favorites.isEmpty());
	}

	@Test
	void survivesARestartAndKeepsWorldsApart(@TempDir Path dir) {
		Path file = dir.resolve("config/favorites.json");
		FavoriteStore store = new FavoriteStore(file);
		store.forWorld("world:A").toggle(5, SWORD);
		store.forWorld("server:b").toggle(0, DIRT);
		store.save();

		FavoriteStore loaded = new FavoriteStore(file);
		assertTrue(loaded.forWorld("world:A").isProtected(5, SWORD));
		assertTrue(loaded.forWorld("server:b").isProtected(0, DIRT));
		assertNull(loaded.forWorld("world:A").favoriteItemId(0));
		assertTrue(loaded.forWorld("world:C").isEmpty());
	}

	@Test
	void brokenFileMeansNoFavoritesInsteadOfACrash(@TempDir Path dir) throws IOException {
		Path file = dir.resolve("favorites.json");
		Files.writeString(file, "{ \"configVersion\": 1, \"worlds\": { \"a\": { \"x\": 1 } ");

		assertTrue(new FavoriteStore(file).forWorld("a").isEmpty());
	}
}
