package com.easysort.core.machine;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CableRulesTest {

	@Test
	void tiersMatchThePlan() {
		assertEquals(4, CableRules.Tier.COPPER.items());
		assertEquals(20, CableRules.Tier.COPPER.interval());
		assertEquals(8, CableRules.Tier.COPPER.length());
		assertEquals(16, CableRules.Tier.GOLD.items());
		assertEquals(10, CableRules.Tier.GOLD.interval());
		assertEquals(16, CableRules.Tier.GOLD.length());
		assertEquals(64, CableRules.Tier.DIAMOND.items());
		assertEquals(5, CableRules.Tier.DIAMOND.interval());
		assertEquals(32, CableRules.Tier.DIAMOND.length());
	}

	@Test
	void eachTierIsClearlyFasterThanTheOneBefore() {
		int copper = itemsPerSecond(CableRules.Tier.COPPER);
		int gold = itemsPerSecond(CableRules.Tier.GOLD);
		int diamond = itemsPerSecond(CableRules.Tier.DIAMOND);
		assertEquals(4, copper);
		assertTrue(gold >= copper * 4, "gold " + gold);
		assertTrue(diamond >= gold * 4, "diamond " + diamond);
	}

	private static int itemsPerSecond(CableRules.Tier tier) {
		return CableRules.itemsPerMove(tier, false) * 20 / CableRules.interval(tier, 0);
	}

	@Test
	void speedStepsHalveTheWaitAndNeverGoBelowOneTick() {
		assertEquals(20, CableRules.interval(CableRules.Tier.COPPER, 0));
		assertEquals(10, CableRules.interval(CableRules.Tier.COPPER, 1));
		assertEquals(5, CableRules.interval(CableRules.Tier.COPPER, 2));
		assertEquals(5, CableRules.interval(CableRules.Tier.COPPER, 9));
		assertEquals(20, CableRules.interval(CableRules.Tier.COPPER, -1));
		assertEquals(1, CableRules.interval(CableRules.Tier.DIAMOND, 2));
	}

	@Test
	void stackDoublesTheItems() {
		assertEquals(4, CableRules.itemsPerMove(CableRules.Tier.COPPER, false));
		assertEquals(8, CableRules.itemsPerMove(CableRules.Tier.COPPER, true));
		assertEquals(128, CableRules.itemsPerMove(CableRules.Tier.DIAMOND, true));
	}

	@Test
	void tierStepsPickTheBestCable() {
		assertEquals(CableRules.Tier.COPPER, CableRules.bestTier(0));
		assertEquals(CableRules.Tier.GOLD, CableRules.bestTier(1));
		assertEquals(CableRules.Tier.DIAMOND, CableRules.bestTier(2));
		assertEquals(CableRules.Tier.DIAMOND, CableRules.bestTier(7));
	}

	@Test
	void anEmptyFilterLetsEverythingThrough() {
		assertTrue(CableRules.passes(List.<String>of(), true, "iron"));
		assertTrue(CableRules.passes(List.<String>of(), false, "iron"));
	}

	@Test
	void onlyTheseAndAllButThese() {
		List<String> listed = List.of("iron", "coal");
		assertTrue(CableRules.passes(listed, true, "iron"));
		assertFalse(CableRules.passes(listed, true, "dirt"));
		assertFalse(CableRules.passes(listed, false, "iron"));
		assertTrue(CableRules.passes(listed, false, "dirt"));
	}

	@Test
	void shareGivesEqualPartsAndRespectsRoom() {
		assertArrayEquals(new int[] {2, 2, 2}, CableRules.share(6, new int[] {9, 9, 9}));
		assertArrayEquals(new int[] {3, 2, 2}, CableRules.share(7, new int[] {9, 9, 9}));
		// The middle place is full after one: the rest goes to the others.
		assertArrayEquals(new int[] {3, 1, 3}, CableRules.share(7, new int[] {9, 1, 9}));
		assertArrayEquals(new int[] {1, 1}, CableRules.share(9, new int[] {1, 1}));
	}

	@Test
	void fillInOrderFillsTheFirstPlaceFirst() {
		assertArrayEquals(new int[] {5, 3, 0}, CableRules.fillInOrder(8, new int[] {5, 9, 9}));
		assertArrayEquals(new int[] {2, 0}, CableRules.fillInOrder(2, new int[] {5, 9}));
		assertEquals(8, CableRules.total(CableRules.fillInOrder(8, new int[] {5, 9, 9})));
	}

	@Test
	void badModeNumbersMeanOff() {
		assertEquals(CableRules.Mode.PULL, CableRules.Mode.byOrdinal(1));
		assertEquals(CableRules.Mode.OFF, CableRules.Mode.byOrdinal(7));
		assertEquals(CableRules.Mode.OFF, CableRules.Mode.byOrdinal(-1));
	}
}
