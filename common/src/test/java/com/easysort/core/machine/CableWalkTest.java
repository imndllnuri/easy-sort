package com.easysort.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CableWalkTest {

	/** A straight line of nodes 0, 1, 2, ... */
	private static Map<Integer, CableWalk.Reach> line(int length, Set<Integer> pumps, int max) {
		return CableWalk.reach(0, node -> {
			List<Integer> next = new ArrayList<>();
			if (node > 0) {
				next.add(node - 1);
			}
			if (node < length - 1) {
				next.add(node + 1);
			}
			return next;
		}, pumps::contains, max);
	}

	@Test
	void aLineStopsAtTheLongestRun() {
		Map<Integer, CableWalk.Reach> found = line(30, Set.of(), 8);
		assertTrue(found.containsKey(7));
		assertFalse(found.containsKey(8));
	}

	@Test
	void aPumpStartsANewRun() {
		Map<Integer, CableWalk.Reach> found = line(30, Set.of(7), 8);
		// Cables 0 to 6, the pump at 7 (the 8th), then 8 more cables.
		assertTrue(found.containsKey(7));
		assertTrue(found.containsKey(15));
		assertFalse(found.containsKey(16));
	}

	@Test
	void everyPumpAddsAnotherRun() {
		Map<Integer, CableWalk.Reach> found = line(100, Set.of(7, 15, 23), 8);
		assertTrue(found.containsKey(31));
		assertFalse(found.containsKey(32));
	}

	@Test
	void aPumpTooFarAwayDoesNotHelp() {
		Map<Integer, CableWalk.Reach> found = line(30, Set.of(9), 8);
		assertFalse(found.containsKey(9));
		assertFalse(found.containsKey(10));
	}

	@Test
	void totalDistanceIsCountedFromTheStart() {
		Map<Integer, CableWalk.Reach> found = line(30, Set.of(7), 8);
		assertEquals(1, found.get(0).total());
		assertEquals(13, found.get(12).total());
	}

	@Test
	void aShortcutThroughAPumpBeatsALongWayThatArrivedFirst() {
		// 0 - 1 - 2 - 3 - 4 - 5 (a plain way, 5 cables), and 0 - 6(pump) - 5. Node 5 is reached
		// at segment 5 by the plain way first (6 is far down the queue), then at segment 1 via the pump.
		Map<Integer, List<Integer>> graph = new java.util.HashMap<>();
		int[][] edges = {{0, 1}, {1, 2}, {2, 3}, {3, 4}, {4, 5}, {0, 6}, {6, 5}, {5, 7}, {7, 8}, {8, 9}, {9, 10}};
		for (int[] edge : edges) {
			graph.computeIfAbsent(edge[0], k -> new ArrayList<>()).add(edge[1]);
			graph.computeIfAbsent(edge[1], k -> new ArrayList<>()).add(edge[0]);
		}
		Map<Integer, CableWalk.Reach> found = CableWalk.reach(0, graph::get, node -> node == 6, 7);
		// Reached through the pump, node 10 is within 7; the plain way would be 10 cables.
		assertTrue(found.containsKey(10), found.keySet().toString());
		assertEquals(1, found.get(5).segment());
	}
}
