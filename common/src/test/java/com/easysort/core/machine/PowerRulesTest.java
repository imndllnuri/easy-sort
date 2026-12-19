package com.easysort.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PowerRulesTest {

	/** Blocks are numbers. Edges are given both ways. */
	private static Map<Integer, Integer> walk(int[][] edges, Map<Integer, Integer> limits, int max) {
		return PowerRules.widest(0, node -> {
			List<Integer> next = new ArrayList<>();
			for (int[] edge : edges) {
				if (edge[0] == node) {
					next.add(edge[1]);
				} else if (edge[1] == node) {
					next.add(edge[0]);
				}
			}
			return next;
		}, node -> limits.getOrDefault(node, -1), max);
	}

	@Test
	void tiersGetFasterAndCopperKeepsTheOldLimit() {
		assertEquals(200, PowerRules.Tier.COPPER.perTick());
		assertTrue(PowerRules.Tier.GOLD.perTick() > PowerRules.Tier.COPPER.perTick());
		assertTrue(PowerRules.Tier.DIAMOND.perTick() > PowerRules.Tier.GOLD.perTick());
	}

	@Test
	void aBlockTouchingTheStartIsOpen() {
		Map<Integer, Integer> found = walk(new int[][] {{0, 1}}, Map.of(1, 0), 10);
		assertEquals(PowerRules.OPEN, found.get(1));
	}

	@Test
	void theSlowestCableOnTheLineSetsTheLimit() {
		// start - diamond - copper - diamond - machine
		Map<Integer, Integer> found = walk(new int[][] {{0, 1}, {1, 2}, {2, 3}, {3, 4}},
				Map.of(1, 3200, 2, 200, 3, 3200, 4, 0), 10);
		assertEquals(200, found.get(4));
		assertEquals(3200, found.get(1));
		assertEquals(200, found.get(3));
	}

	@Test
	void theWiderOfTwoPathsCounts() {
		// start - 1(copper) - machine 9, and start - 2(gold) - 3(gold) - machine 9
		Map<Integer, Integer> found = walk(new int[][] {{0, 1}, {1, 9}, {0, 2}, {2, 3}, {3, 9}},
				Map.of(1, 200, 2, 800, 3, 800, 9, 0), 10);
		assertEquals(800, found.get(9));
	}

	@Test
	void aMachineEndsTheWalk() {
		Map<Integer, Integer> found = walk(new int[][] {{0, 1}, {1, 2}}, Map.of(1, 0, 2, 200), 10);
		assertTrue(found.containsKey(1));
		assertFalse(found.containsKey(2));
	}

	@Test
	void blocksThatDoNotMatterAreSkipped() {
		Map<Integer, Integer> found = walk(new int[][] {{0, 1}, {1, 2}}, Map.of(2, 0), 10);
		assertTrue(found.isEmpty());
	}

	@Test
	void theCableCountIsCappedAndTheWiderCablesGoFirst() {
		// start - copper chain 1,2 and start - gold chain 3,4, with room for 2 cables
		Map<Integer, Integer> found = walk(new int[][] {{0, 1}, {1, 2}, {0, 3}, {3, 4}},
				Map.of(1, 200, 2, 200, 3, 800, 4, 800), 2);
		assertTrue(found.containsKey(3) && found.containsKey(4));
		assertFalse(found.containsKey(1));
	}

	@Test
	void equalCablesAreReachedNearestFirst() {
		Map<Integer, Integer> found = walk(new int[][] {{0, 1}, {1, 2}, {2, 3}}, Map.of(1, 200, 2, 200, 3, 200), 10);
		assertEquals(List.of(1, 2, 3), new ArrayList<>(found.keySet()));
	}
}
