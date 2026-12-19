package com.easysort.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CompactRulesTest {

	@Test
	void belowTheMinimumMakesNothing() {
		assertEquals(0, CompactRules.crafts(15, 9, 1, 0, 2, 0));
	}

	@Test
	void makesWholeCraftsAndKeepsTheRest() {
		assertEquals(3, CompactRules.crafts(29, 9, 1, 0, 2, 0));
	}

	@Test
	void fullToTheMaximumMakesNothing() {
		assertEquals(0, CompactRules.crafts(90, 9, 1, 64, 0, 64));
	}

	@Test
	void stopsAtTheMaximum() {
		assertEquals(4, CompactRules.crafts(90, 9, 1, 60, 0, 64));
	}

	@Test
	void oneCraftMayGiveSeveralItems() {
		// 4 logs make 4 planks... or 3 wood: here 3 per craft.
		assertEquals(2, CompactRules.crafts(8, 4, 3, 0, 0, 0));
		assertEquals(1, CompactRules.crafts(8, 4, 3, 0, 0, 5));
		assertEquals(0, CompactRules.crafts(8, 4, 3, 0, 4, 5));
	}

	@Test
	void notEnoughLooseItems() {
		assertEquals(0, CompactRules.crafts(8, 9, 1, 0, 0, 0));
		assertEquals(0, CompactRules.crafts(8, 0, 1, 0, 0, 0));
	}

	@Test
	void aPassIsCapped() {
		assertEquals(CompactRules.MAX_CRAFTS_PER_PASS, CompactRules.crafts(100000, 9, 1, 0, 0, 0));
	}

	@Test
	void limitStaysInRange() {
		assertEquals(0, CompactRules.limit(-5));
		assertEquals(CompactRules.MAX_LIMIT, CompactRules.limit(99999));
	}
}
