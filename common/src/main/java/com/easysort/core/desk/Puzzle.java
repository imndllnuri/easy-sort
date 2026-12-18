package com.easysort.core.desk;

/**
 * One try at a desk puzzle. It runs on the server; the player's screen only gets the
 * numbers from {@link #view} and sends back action numbers.
 */
public interface Puzzle {

	/** The most numbers any puzzle shows. */
	int VIEW_SIZE = 40;

	/** @return false when nothing happened */
	boolean act(int action);

	boolean won();

	boolean lost();

	/** How many more moves, or misses, are left. */
	int movesLeft();

	/** Fills an array of {@link #VIEW_SIZE} zeros with what the player may see. */
	void view(int[] out);
}
