package com.easysort.core.desk;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Turn two cards at a time and find every pair before the misses run out. */
public final class MemoryPairs implements Puzzle {

	public static final int FOUND = 100;

	private final int[] faces;
	private final boolean[] found;
	private int missesLeft;
	private int first = -1;
	// A wrong second card. Both stay up until the next turn, so they can be seen.
	private int second = -1;

	public MemoryPairs(int pairs, int misses, Random random) {
		List<Integer> deck = new ArrayList<>();
		for (int face = 0; face < pairs; face++) {
			deck.add(face);
			deck.add(face);
		}
		Collections.shuffle(deck, random);
		this.faces = deck.stream().mapToInt(Integer::intValue).toArray();
		this.found = new boolean[faces.length];
		this.missesLeft = misses;
	}

	/** @return false when that card cannot be turned */
	public boolean turn(int card) {
		if (card < 0 || card >= faces.length || won() || lost()) {
			return false;
		}
		if (second >= 0) {
			first = -1;
			second = -1;
		}
		if (found[card] || card == first) {
			return false;
		}
		if (first < 0) {
			first = card;
		} else if (faces[first] == faces[card]) {
			found[first] = true;
			found[card] = true;
			first = -1;
		} else {
			second = card;
			missesLeft--;
		}
		return true;
	}

	@Override
	public boolean act(int action) {
		return turn(action);
	}

	@Override
	public void addMoves(int extra) {
		missesLeft += extra;
	}

	@Override
	public int movesLeft() {
		return missesLeft;
	}

	/** Per card: 1 face down, 2 and up a face, 100 more once found. */
	@Override
	public void view(int[] out) {
		for (int card = 0; card < faces.length; card++) {
			out[card] = visibleFace(card) + 2 + (found[card] ? FOUND : 0);
		}
	}

	public int size() {
		return faces.length;
	}

	/** The face of a card that is showing, or -1. A hidden face is not given out. */
	public int visibleFace(int card) {
		return found[card] || card == first || card == second ? faces[card] : -1;
	}

	public boolean found(int card) {
		return found[card];
	}

	public int missesLeft() {
		return missesLeft;
	}

	public boolean won() {
		for (boolean each : found) {
			if (!each) {
				return false;
			}
		}
		return true;
	}

	public boolean lost() {
		return missesLeft <= 0;
	}
}
