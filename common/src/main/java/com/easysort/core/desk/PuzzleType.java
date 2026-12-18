package com.easysort.core.desk;

import java.util.Locale;
import java.util.Random;

/** The kinds of puzzle the desk can hand out. */
public enum PuzzleType {
	MEMORY_PAIRS, CHEST_PACKING, STACK_MERGE;

	/** Used in commands and translation keys. */
	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** @param difficulty 1 to 3 */
	public Puzzle create(int difficulty, Random random) {
		return switch (this) {
			case MEMORY_PAIRS -> new MemoryPairs(4 + 2 * difficulty, 12 + 4 * difficulty, random);
			case CHEST_PACKING -> new ChestPacking(difficulty == 1 ? 4 : 5, difficulty == 3 ? 5 : 4, 24 - 4 * difficulty, random);
			case STACK_MERGE -> new StackMerge(4 + difficulty, difficulty == 1 ? 60 : difficulty == 2 ? 90 : 160, random);
		};
	}

	/** XP levels for more tries after a loss. */
	public static final int MORE_TRIES_XP = 2;

	/** How many tries that buys. */
	public int moreTries() {
		return this == STACK_MERGE ? 20 : 4;
	}

	/** A random kind that is not {@code last}. */
	public static PuzzleType other(PuzzleType last, Random random) {
		PuzzleType[] types = values();
		if (last == null) {
			return types[random.nextInt(types.length)];
		}
		return types[(last.ordinal() + 1 + random.nextInt(types.length - 1)) % types.length];
	}
}
