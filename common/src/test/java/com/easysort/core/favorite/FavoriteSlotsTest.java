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
	void profilesAreSeparateAndSwitchingGoesAround() {
		FavoriteProfiles profiles = new FavoriteProfiles();
		profiles.current().toggle(5, SWORD);
		profiles.switchBy(1);
		assertEquals(2, profiles.number());
		assertTrue(profiles.current().isEmpty());

		profiles.switchBy(-2);
		assertEquals(FavoriteProfiles.COUNT, profiles.number());
		profiles.switchBy(1);
		assertEquals(1, profiles.number());
		assertTrue(profiles.current().isProtected(5, SWORD));
	}

	@Test
	void survivesARestartAndKeepsWorldsApart(@TempDir Path dir) {
		Path file = dir.resolve("config/favorites.json");
		FavoriteStore store = new FavoriteStore(file);
		store.forWorld("world:A").current().toggle(5, SWORD);
		store.forWorld("world:A").switchBy(2);
		store.forWorld("world:A").current().toggle(7, DIRT);
		store.forWorld("server:b").current().toggle(0, DIRT);
		store.save();

		FavoriteStore loaded = new FavoriteStore(file);
		FavoriteProfiles worldA = loaded.forWorld("world:A");
		assertEquals(3, worldA.number());
		assertTrue(worldA.current().isProtected(7, DIRT));
		worldA.switchBy(-2);
		assertTrue(worldA.current().isProtected(5, SWORD));
		assertTrue(loaded.forWorld("server:b").current().isProtected(0, DIRT));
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
