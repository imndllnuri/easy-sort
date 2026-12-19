package com.easysort.core.machine;

import java.util.Arrays;
import java.util.Collection;

/** The numbers and rules of item cables. See ITEM_CABLES_PLAN.md. No Minecraft code. */
public final class CableRules {

	/**
	 * Items per move, ticks between moves and the longest line, for each kind of cable. Each
	 * step is clearly faster: copper moves 4 items every second, gold 16 every half second,
	 * diamond 64 every quarter second. A pump lets a line go further (see {@code ItemPumpBlock}).
	 */
	public enum Tier {
		COPPER("copper", 4, 20, 8),
		GOLD("gold", 16, 10, 16),
		DIAMOND("diamond", 64, 5, 32);

		private final String id;
		private final int items;
		private final int interval;
		private final int length;

		Tier(String id, int items, int interval, int length) {
			this.id = id;
			this.items = items;
			this.interval = interval;
			this.length = length;
		}

		/** Ticks between moves with no Cable Speed step. */
		public int interval() {
			return interval;
		}

		public String id() {
			return id;
		}

		public int items() {
			return items;
		}

		/** Cables in one line, counted from the Pull end. */
		public int length() {
			return length;
		}
	}

	/** What one side of a cable does where it touches a block. */
	public enum Mode {
		OFF, PULL, PUSH;

		/** Unknown or damaged numbers become OFF. */
		public static Mode byOrdinal(int ordinal) {
			return ordinal >= 0 && ordinal < values().length ? values()[ordinal] : OFF;
		}
	}

	/** Boxes in an end's filter. */
	public static final int FILTER_BOXES = 9;
	/** Each Cable Speed step halves the time between moves. */
	public static final int MAX_SPEED_STEPS = 2;
	public static final int MAX_PRIORITY = 9;

	private CableRules() {
	}

	/** @param speedSteps steps of Cable Speed learned, 0 to 2; never faster than every tick */
	public static int interval(Tier tier, int speedSteps) {
		return Math.max(1, tier.interval() >> Math.max(0, Math.min(speedSteps, MAX_SPEED_STEPS)));
	}

	/** @param stack true with the Cable Stack step */
	public static int itemsPerMove(Tier tier, boolean stack) {
		return tier.items() * (stack ? 2 : 1);
	}

	/** The cable tier a player may make, from their steps of Cable Tier. */
	public static Tier bestTier(int tierSteps) {
		return Tier.values()[Math.max(0, Math.min(tierSteps, Tier.values().length - 1))];
	}

	/**
	 * Whether a filter lets an item through.
	 *
	 * @param listed  the items in the filter boxes (empty boxes left out)
	 * @param allowed true = only these items, false = all but these
	 */
	public static <T> boolean passes(Collection<T> listed, boolean allowed, T item) {
		if (listed.isEmpty()) {
			return true;
		}
		return listed.contains(item) == allowed;
	}

	/**
	 * Shares items equally between places, one at a time in turn, so no place gets
	 * more than it has room for.
	 *
	 * @param capacities room in each place, in the order they are filled
	 * @return how many go to each place; the sum is at most {@code amount}
	 */
	public static int[] share(int amount, int[] capacities) {
		int[] given = new int[capacities.length];
		int left = amount;
		boolean any = true;
		while (left > 0 && any) {
			any = false;
			for (int i = 0; i < capacities.length && left > 0; i++) {
				if (given[i] < capacities[i]) {
					given[i]++;
					left--;
					any = true;
				}
			}
		}
		return given;
	}

	/** Fills the places in order: the first takes all it can, then the next. */
	public static int[] fillInOrder(int amount, int[] capacities) {
		int[] given = new int[capacities.length];
		int left = amount;
		for (int i = 0; i < capacities.length && left > 0; i++) {
			given[i] = Math.min(left, capacities[i]);
			left -= given[i];
		}
		return given;
	}

	public static int total(int[] values) {
		return Arrays.stream(values).sum();
	}
}
