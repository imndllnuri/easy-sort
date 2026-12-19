package com.easysort.core.machine;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.Function;
import java.util.function.ToIntFunction;

/**
 * The numbers for power cables, and the walk that finds how much power can reach each
 * block. No Minecraft code, so it can be tested. See ROADMAP.md, "Tiered power cables".
 */
public final class PowerRules {

	/** How much power (RF) one cable lets through each tick. */
	public enum Tier {
		COPPER("copper", 200),
		GOLD("gold", 800),
		DIAMOND("diamond", 3200);

		private final String id;
		private final int perTick;

		Tier(String id, int perTick) {
			this.id = id;
			this.perTick = perTick;
		}

		public String id() {
			return id;
		}

		public int perTick() {
			return perTick;
		}
	}

	/** How fast the fuel burns: a gold generator burns 4 times faster and makes 4 times the power per tick. */
	public static int generatorSpeed(Tier tier) {
		return switch (tier) {
			case COPPER -> 1;
			case GOLD -> 4;
			case DIAMOND -> 16;
		};
	}

	/** RF a generator makes each tick while it burns. Fuel gives the same total at every tier. */
	public static int generatorPerTick(Tier tier) {
		return GENERATOR_BASE * generatorSpeed(tier);
	}

	/** What a generator stores. Below 65,536, because the window gets it in 16 bits. */
	public static int generatorCapacity(Tier tier) {
		return switch (tier) {
			case COPPER -> 10_000;
			case GOLD -> 40_000;
			case DIAMOND -> 60_000;
		};
	}

	/** The copper generator makes this many RF per tick. */
	public static final int GENERATOR_BASE = 20;

	/** A walk goes through at most this many cables, the best ones first. */
	public static final int MAX_CABLES = 256;

	/** A bottleneck with nothing in the way: the start itself, or a block that touches it. */
	public static final int OPEN = Integer.MAX_VALUE;

	private PowerRules() {
	}

	private record Step<N>(N node, int bottleneck, int order) {
	}

	/**
	 * Walks out from {@code start} the widest way first, and says how much can pass to each block.
	 * The limit of a path is its slowest cable: a copper cable inside a diamond line makes the
	 * line copper. When a block can be reached two ways, the wider way counts.
	 *
	 * @param limit more than 0 for a cable (its limit per tick), 0 for a block that ends the
	 *              walk (a machine or generator: it is listed but not walked on), below 0 for
	 *              a block that does not matter
	 * @return every cable and end block found, with its limit, in the order they were reached
	 */
	public static <N> Map<N, Integer> widest(N start, Function<N, ? extends Collection<N>> neighbours,
			ToIntFunction<N> limit, int maxCables) {
		Map<N, Integer> found = new LinkedHashMap<>();
		Set<N> settled = new HashSet<>();
		PriorityQueue<Step<N>> open = new PriorityQueue<>((a, b) -> a.bottleneck() != b.bottleneck()
				? Integer.compare(b.bottleneck(), a.bottleneck()) : Integer.compare(a.order(), b.order()));
		int order = 0;
		int cables = 0;
		open.add(new Step<>(start, OPEN, order++));
		while (!open.isEmpty()) {
			Step<N> step = open.remove();
			if (!settled.add(step.node())) {
				continue;
			}
			boolean first = step.node().equals(start);
			int kind = first ? 1 : limit.applyAsInt(step.node());
			if (kind < 0) {
				continue;
			}
			if (!first) {
				if (kind > 0 && cables >= maxCables) {
					continue;
				}
				found.put(step.node(), step.bottleneck());
				if (kind == 0) {
					continue;
				}
				cables++;
			}
			for (N next : neighbours.apply(step.node())) {
				if (settled.contains(next)) {
					continue;
				}
				int nextLimit = limit.applyAsInt(next);
				if (nextLimit < 0) {
					continue;
				}
				int bottleneck = nextLimit > 0 ? Math.min(step.bottleneck(), nextLimit) : step.bottleneck();
				open.add(new Step<>(next, bottleneck, order++));
			}
		}
		return found;
	}
}
