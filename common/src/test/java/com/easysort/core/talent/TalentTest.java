package com.easysort.core.talent;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TalentTest {

	@Test
	void savedIdsNeverChange() {
		assertEquals(List.of("quick_stack", "favorites", "take_all", "restock", "exact_item", "put_all",
				"auto_sort", "keep_full", "organiser", "magic_tricks"), Arrays.stream(Talent.values()).map(Talent::id).toList());
		assertEquals(List.of("slot", "more_stars", "more_profiles", "chest_size", "chest_reach"), Arrays.stream(Upgrade.values()).map(Upgrade::id).toList());
	}

	@Test
	void parentsComeFirstSoThereAreNoLoops() {
		for (Talent talent : Talent.values()) {
			assertTrue(talent.parent() == null || talent.parent().ordinal() < talent.ordinal(), talent.id());
		}
	}

	@Test
	void treeHasParentsAndChildren() {
		assertEquals(EnumSet.of(Talent.FAVORITES, Talent.EXACT_ITEM), Talent.EXACT_ITEM.withParents());
		assertEquals(EnumSet.of(Talent.QUICK_STACK, Talent.RESTOCK, Talent.AUTO_SORT), Talent.QUICK_STACK.withChildren());
	}

	@Test
	void threeSlotsAtFirstAndSixAtMost() {
		PlayerTalents player = new PlayerTalents();
		assertEquals(PlayerTalents.Result.NEEDS_OTHER, player.learn(Talent.RESTOCK));
		for (Talent talent : List.of(Talent.QUICK_STACK, Talent.FAVORITES, Talent.TAKE_ALL, Talent.RESTOCK)) {
			assertEquals(PlayerTalents.Result.LEARNED, player.learn(talent));
		}
		assertEquals(EnumSet.of(Talent.QUICK_STACK, Talent.FAVORITES, Talent.TAKE_ALL), player.limits().talents());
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
}
