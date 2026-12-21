package com.easysort.core.talent;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Set;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TalentTest {

	@Test
	void savedIdsNeverChange() {
		// Each one is "easysort:" and the name the world saves have always used.
		assertEquals(List.of("quick_stack", "favorites", "take_all", "restock", "exact_item", "put_all",
				"auto_sort", "keep_full", "organiser", "magic_tricks", "item_cables", "cable_pull", "cable_push", "cable_filter",
				"cable_priority", "cable_split", "gold_power_cables", "diamond_power_cables", "cable_pump", "auto_compact").stream()
				.map(name -> "easysort:" + name).toList(), Arrays.stream(Talent.values()).map(Talent::id).toList());
		assertEquals(List.of("slot", "more_stars", "more_profiles", "chest_size", "chest_reach", "cable_tier", "cable_speed",
				"cable_stack").stream().map(name -> "easysort:" + name).toList(), Arrays.stream(Upgrade.values()).map(Upgrade::id).toList());
	}

	@Test
	void oldIdsWithoutAModIdStillFindTheTalent() {
		assertEquals(Talent.QUICK_STACK, Talent.byId("quick_stack"));
		assertEquals(Talent.QUICK_STACK, Talent.byId("easysort:quick_stack"));
		assertEquals(Upgrade.MORE_STARS, Upgrade.byId("more_stars"));
		assertNull(Talent.byId("otheraddon:quick_stack"));
	}

	@Test
	void builtInLanguageKeysDidNotChange() {
		assertEquals("easy-sort.talent.quick_stack", Talent.QUICK_STACK.translationKey());
		assertEquals("easy-sort.desk.about.quick_stack", Talent.QUICK_STACK.aboutKey());
		assertEquals("easy-sort.desk.about.more_stars", Upgrade.MORE_STARS.aboutKey());
		assertEquals("easy-sort.desk.tab.cables", DeskLayout.Tab.CABLES.translationKey());
		assertEquals("scroll_quick_stack", Talent.QUICK_STACK.scrollName());
		assertEquals("easysort", Talent.QUICK_STACK.namespace());
	}

	@Test
	void oldSavedIdsAreReadAndWrittenWithTheModId() {
		PlayerTalents player = new PlayerTalents(List.of("quick_stack", "restock"), List.of("quick_stack"));
		assertEquals(List.of("easysort:quick_stack", "easysort:restock"), player.learnedIds());
		assertEquals(List.of("easysort:quick_stack"), player.activeIds());
		assertTrue(player.knows(Talent.RESTOCK));
		assertEquals(Set.of(Talent.QUICK_STACK), player.limits().talents());
	}

	@Test
	void idsOfTalentsThisGameDoesNotKnowAreKept() {
		// A talent from a mod that was removed: kept in the save, does nothing, comes back with the mod.
		PlayerTalents player = new PlayerTalents(List.of("quick_stack", "gone_addon:fire"), List.of("gone_addon:fire", "quick_stack"));
		assertEquals(List.of("easysort:quick_stack", "gone_addon:fire"), player.learnedIds());
		assertEquals(List.of("gone_addon:fire", "easysort:quick_stack"), player.activeIds());
		assertEquals(Set.of(Talent.QUICK_STACK), player.limits().talents());
		// Learning and forgetting other talents leaves it alone.
		player.learn(Talent.FAVORITES);
		player.forget(Talent.QUICK_STACK);
		assertTrue(player.learnedIds().contains("gone_addon:fire"));
	}

	@Test
	void upgradeLevelsAreKeptById() {
		PlayerTalents player = new PlayerTalents();
		player.learn(Talent.ITEM_CABLES);
		player.upgrade(Upgrade.CABLE_SPEED);
		player.upgrade(Upgrade.CABLE_SPEED);
		player.upgrade(Upgrade.CABLE_STACK);
		player.upgrade(Upgrade.TALENT_SLOT);
		assertEquals(Map.of("easysort:cable_speed", 2, "easysort:cable_stack", 1, "easysort:slot", 1), player.upgradeLevels());

		PlayerTalents loaded = new PlayerTalents(player.learnedIds(), player.activeIds(), player.upgradeLevels());
		assertEquals(2, loaded.level(Upgrade.CABLE_SPEED));
		assertEquals(1, loaded.level(Upgrade.CABLE_STACK));
		assertEquals(4, loaded.slots());
	}

	@Test
	void theFiveOldUpgradeNumbersKeepTheirMeaning() {
		// slots, stars, profiles, chest size, chest reach: the order the old save used. It must never move.
		PlayerTalents player = new PlayerTalents(List.of(), List.of(), 1, 2, 3, 1, 2);
		assertEquals(1, player.level(Upgrade.TALENT_SLOT));
		assertEquals(2, player.level(Upgrade.MORE_STARS));
		assertEquals(3, player.level(Upgrade.MORE_PROFILES));
		assertEquals(1, player.level(Upgrade.CHEST_SIZE));
		assertEquals(2, player.level(Upgrade.CHEST_REACH));
		assertEquals(0, player.level(Upgrade.CABLE_TIER));
	}

	@Test
	void anUpgradeLevelIsNeverMoreThanItsSteps() {
		PlayerTalents player = new PlayerTalents(List.of(), List.of(), Map.of("easysort:cable_stack", 99, "easysort:slot", -4));
		assertEquals(Upgrade.CABLE_STACK.steps(), player.level(Upgrade.CABLE_STACK));
		assertEquals(0, player.level(Upgrade.TALENT_SLOT));
	}

	@Test
	void anUpgradeThisGameDoesNotKnowKeepsItsLevel() {
		PlayerTalents player = new PlayerTalents(List.of(), List.of(), Map.of("gone_addon:power", 3));
		assertEquals(Map.of("gone_addon:power", 3), player.upgradeLevels());
	}

	@Test
	void idsFromModsMustHaveAModId() {
		assertThrows(IllegalArgumentException.class, () -> Talent.builder("fire_sort").build());
		assertThrows(IllegalArgumentException.class, () -> Talent.builder(":fire_sort").build());
		assertThrows(IllegalArgumentException.class, () -> Talent.builder("myaddon:").build());
		assertThrows(IllegalArgumentException.class, () -> Talent.builder("MyAddon:Fire").build());
		assertThrows(IllegalArgumentException.class, () -> Upgrade.of("power", null, 5));
		assertThrows(IllegalArgumentException.class, () -> DeskLayout.Tab.of("fire"));
		assertEquals("myaddon:fire_sort", Ids.require("talent", "myaddon:fire_sort"));
		assertEquals("myaddon:a/b.c-d", Ids.require("talent", "myaddon:a/b.c-d"));
	}

	@Test
	void ourOwnIdsAreSavedWithoutTheModIdSoOlderVersionsCanRead() {
		assertEquals("quick_stack", Ids.forSave("easysort:quick_stack"));
		assertEquals("myaddon:fire", Ids.forSave("myaddon:fire"));
	}

	@Test
	void aModCannotUseTheEasySortNamespace() {
		IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> Talent.builder("easysort:sneaky").build());
		assertTrue(error.getMessage().contains("belongs to Easy Sort"), error.getMessage());
		assertThrows(IllegalArgumentException.class, () -> Upgrade.of("easysort:sneaky", null, 5));
		assertThrows(IllegalArgumentException.class, () -> DeskLayout.Tab.of("easysort:sneaky"));
		assertNull(Talent.byId("sneaky"));
	}

	@Test
	void moreActiveTalentsThanSlotsAreTrimmedWhenLoading() {
		// Three slots at first. An addon talent that was away counted for nothing; now it is back, and there are four.
		PlayerTalents player = new PlayerTalents(List.of("quick_stack", "favorites", "take_all", "restock"),
				List.of("quick_stack", "favorites", "take_all", "restock"));
		assertEquals(List.of("easysort:quick_stack", "easysort:favorites", "easysort:take_all"), player.activeIds());
		assertEquals(Set.of(Talent.QUICK_STACK, Talent.FAVORITES, Talent.TAKE_ALL), player.limits().talents());
	}

	@Test
	void aModsLanguageKeysUseItsOwnModId() {
		assertEquals("myaddon", Ids.langPrefix("myaddon"));
		assertEquals("easy-sort", Ids.langPrefix("easysort"));
		assertEquals("myaddon", Ids.namespace("myaddon:fire"));
		assertEquals("fire", Ids.path("myaddon:fire"));
	}

	@Test
	void parentsComeFirstSoThereAreNoLoops() {
		for (Talent talent : Talent.values()) {
			assertTrue(talent.parent() == null || talent.parent().index() < talent.index(), talent.id());
		}
	}

	@Test
	void treeHasParentsAndChildren() {
		assertEquals(Set.of(Talent.FAVORITES, Talent.EXACT_ITEM), Talent.EXACT_ITEM.withParents());
		assertEquals(Set.of(Talent.QUICK_STACK, Talent.RESTOCK, Talent.AUTO_SORT, Talent.AUTO_COMPACT), Talent.QUICK_STACK.withChildren());
	}

	@Test
	void threeSlotsAtFirstAndSixAtMost() {
		PlayerTalents player = new PlayerTalents();
		assertEquals(PlayerTalents.Result.NEEDS_OTHER, player.learn(Talent.RESTOCK));
		for (Talent talent : List.of(Talent.QUICK_STACK, Talent.FAVORITES, Talent.TAKE_ALL, Talent.RESTOCK)) {
			assertEquals(PlayerTalents.Result.LEARNED, player.learn(talent));
		}
		assertEquals(Set.of(Talent.QUICK_STACK, Talent.FAVORITES, Talent.TAKE_ALL), player.limits().talents());
		assertEquals(PlayerTalents.Result.NO_FREE_SLOT, player.activate(Talent.RESTOCK));

		for (int i = 0; i < 3; i++) {
			assertEquals(PlayerTalents.Result.LEARNED, player.upgrade(Upgrade.TALENT_SLOT));
		}
		assertEquals(PlayerTalents.Result.ALREADY_KNOWN, player.upgrade(Upgrade.TALENT_SLOT));
		assertEquals(6, player.slots());
		// The first new slot went to the talent that was waiting.
		assertTrue(player.limits().talents().contains(Talent.RESTOCK));
	}

	@Test
	void starsAndProfilesGrowStepByStepAfterFavSlots() {
		PlayerTalents player = new PlayerTalents();
		assertEquals(PlayerTalents.Result.NEEDS_OTHER, player.upgrade(Upgrade.MORE_STARS));
		player.learn(Talent.FAVORITES);
		assertEquals(3, player.limits().stars());
		assertEquals(1, player.limits().profiles());
		player.upgrade(Upgrade.MORE_STARS);
		player.upgrade(Upgrade.MORE_PROFILES);
		assertEquals(9, player.limits().stars());
		assertEquals(2, player.limits().profiles());
	}

	@Test
	void readingAWaitingTalentAgainActivatesItWhenThereIsRoom() {
		PlayerTalents player = new PlayerTalents();
		for (Talent talent : List.of(Talent.QUICK_STACK, Talent.FAVORITES, Talent.TAKE_ALL, Talent.RESTOCK)) {
			player.learn(talent);
		}
		assertEquals(PlayerTalents.Result.ALREADY_KNOWN, player.learn(Talent.RESTOCK));
		player.deactivate(Talent.TAKE_ALL);
		assertEquals(PlayerTalents.Result.ACTIVATED, player.learn(Talent.RESTOCK));
		assertTrue(player.limits().talents().contains(Talent.RESTOCK));
	}

	@Test
	void aScrollCountsOnlyForTheStepItWasWrittenFor() {
		PlayerTalents player = new PlayerTalents();
		assertEquals(PlayerTalents.Result.EARLIER_STEP, player.upgrade(Upgrade.TALENT_SLOT, 2));
		assertEquals(PlayerTalents.Result.LEARNED, player.upgrade(Upgrade.TALENT_SLOT, 1));
		assertEquals(PlayerTalents.Result.ALREADY_KNOWN, player.upgrade(Upgrade.TALENT_SLOT, 1));
		assertEquals(PlayerTalents.Result.LEARNED, player.upgrade(Upgrade.TALENT_SLOT, 2));
		assertEquals(5, player.slots());
	}

	@Test
	void keepFullNeedsFavSlotsActive() {
		PlayerTalents player = new PlayerTalents();
		player.learn(Talent.FAVORITES);
		player.learn(Talent.KEEP_FULL);
		player.deactivate(Talent.FAVORITES);
		assertTrue(player.limits().talents().isEmpty());
	}

	@Test
	void machineTalentsTakeNoSlot() {
		PlayerTalents player = new PlayerTalents();
		for (Talent talent : List.of(Talent.QUICK_STACK, Talent.FAVORITES, Talent.TAKE_ALL, Talent.ORGANISER)) {
			assertEquals(PlayerTalents.Result.LEARNED, player.learn(talent));
		}
		assertTrue(player.limits().talents().contains(Talent.ORGANISER));
		assertEquals(3, player.activeIds().size());
		assertEquals(PlayerTalents.Result.ALREADY_KNOWN, player.learn(Talent.ORGANISER));
	}

	@Test
	void cableTalentsNeedNoSlot() {
		for (Talent talent : List.of(Talent.ITEM_CABLES, Talent.CABLE_PULL, Talent.CABLE_PUSH, Talent.CABLE_FILTER,
				Talent.CABLE_PRIORITY, Talent.CABLE_SPLIT)) {
			assertFalse(talent.needsSlot(), talent.id());
		}
		assertTrue(Talent.QUICK_STACK.needsSlot());
	}

	@Test
	void cableTalentsFollowThePlan() {
		assertEquals(Talent.ITEM_CABLES, Talent.CABLE_PULL.parent());
		assertEquals(Talent.ITEM_CABLES, Talent.CABLE_PUSH.parent());
		assertEquals(Talent.ITEM_CABLES, Talent.CABLE_FILTER.parent());
		assertEquals(Talent.CABLE_PUSH, Talent.CABLE_PRIORITY.parent());
		assertEquals(Talent.CABLE_PULL, Talent.CABLE_SPLIT.parent());
		assertEquals(2, Upgrade.CABLE_TIER.steps());
		assertEquals(2, Upgrade.CABLE_SPEED.steps());
		assertEquals(1, Upgrade.CABLE_STACK.steps());
	}
}
