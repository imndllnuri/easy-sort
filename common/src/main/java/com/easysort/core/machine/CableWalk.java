package com.easysort.core.machine;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * How far an item cable line reaches. A line is at most {@code maxSegment} cables long, but a
 * pump starts a new count, like a repeater does for redstone. No Minecraft code, so it can be tested.
 */
public final class CableWalk {

	/**
	 * @param segment cables since the last pump (or the start), counting this one; a pump is 0
	 * @param total   cables from the start, used to fill the nearest end first
	 */
	public record Reach(int segment, int total) {
	}

	private CableWalk() {
	}

	/**
	 * @param start      the cable the walk starts from; it counts as the first cable
	 * @param joined     the cables and pumps joined to a cable or pump
	 * @param pump       whether a node is a pump
	 * @param maxSegment the longest run of cables between pumps
	 * @return every cable and pump the start can reach, with how far
	 */
	public static <N> Map<N, Reach> reach(N start, Function<N, ? extends Collection<N>> joined, Predicate<N> pump, int maxSegment) {
		Map<N, Reach> found = new LinkedHashMap<>();
		Deque<N> open = new ArrayDeque<>();
		found.put(start, new Reach(1, 1));
		open.add(start);
		while (!open.isEmpty()) {
			N from = open.remove();
			Reach here = found.get(from);
			for (N next : joined.apply(from)) {
				int segment = here.segment() + 1;
				// Reaching a pump still takes a cable's worth of line; after the pump the count starts again.
				if (segment > maxSegment) {
					continue;
				}
				Reach now = new Reach(pump.test(next) ? 0 : segment, here.total() + 1);
				Reach before = found.get(next);
				// A place is looked at again when it is now reached with a shorter run, so a long way
				// that got there first cannot hide a better one through a pump.
				if (before == null || now.segment() < before.segment()) {
					found.put(next, new Reach(now.segment(), before == null ? now.total() : Math.min(before.total(), now.total())));
					open.add(next);
				} else if (now.total() < before.total()) {
					found.put(next, new Reach(before.segment(), now.total()));
				}
			}
		}
		return found;
	}
}
