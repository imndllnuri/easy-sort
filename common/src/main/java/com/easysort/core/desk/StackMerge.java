package com.easysort.core.desk;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Slide the whole 4x4 board; equal tiles that meet become one. Reach the target tile. */
public final class StackMerge implements Puzzle {

	public static final int SIDE = 4;
	public static final int UP = 0;
	public static final int DOWN = 1;
	public static final int LEFT = 2;
	public static final int RIGHT = 3;

	// Powers of two: 1 is the tile "2", 0 is empty.
	private final int[] cells;
	private final int target;
	private final Random random;
	private int movesLeft;

	/** @param target the power of two to reach */
	public StackMerge(int target, int moves, Random random) {
		this(new int[SIDE * SIDE], target, moves, random);
		spawn();
		spawn();
	}

	StackMerge(int[] cells, int target, int moves, Random random) {
		this.cells = cells.clone();
		this.target = target;
		this.movesLeft = moves;
		this.random = random;
	}

	int cell(int index) {
		return cells[index];
	}

	@Override
	public boolean act(int direction) {
		if (direction < UP || direction > RIGHT || won() || lost() || !slide(direction)) {
			return false;
		}
		movesLeft--;
		spawn();
		return true;
	}

	/** The cell that is {@code step} places from the wall the tiles slide to. */
	private static int index(int direction, int line, int step) {
		return switch (direction) {
			case UP -> step * SIDE + line;
			case DOWN -> (SIDE - 1 - step) * SIDE + line;
			case LEFT -> line * SIDE + step;
			default -> line * SIDE + SIDE - 1 - step;
		};
	}

	private boolean slide(int direction) {
		boolean moved = false;
		for (int line = 0; line < SIDE; line++) {
			int[] result = new int[SIDE];
			int filled = 0;
			boolean canMerge = false;
			for (int step = 0; step < SIDE; step++) {
				int tile = cells[index(direction, line, step)];
				if (tile == 0) {
					continue;
				}
				if (canMerge && result[filled - 1] == tile) {
					result[filled - 1]++;
					canMerge = false;
				} else {
					result[filled++] = tile;
					canMerge = true;
				}
			}
			for (int step = 0; step < SIDE; step++) {
				moved |= cells[index(direction, line, step)] != result[step];
				cells[index(direction, line, step)] = result[step];
			}
		}
		return moved;
	}

	private void spawn() {
		List<Integer> empty = new ArrayList<>();
		for (int i = 0; i < cells.length; i++) {
			if (cells[i] == 0) {
				empty.add(i);
			}
		}
		if (!empty.isEmpty()) {
			cells[empty.get(random.nextInt(empty.size()))] = random.nextInt(10) == 0 ? 2 : 1;
		}
	}

	@Override
	public boolean canGoOn() {
		return !stuck();
	}

	private boolean stuck() {
		for (int row = 0; row < SIDE; row++) {
			for (int column = 0; column < SIDE; column++) {
				int tile = cells[row * SIDE + column];
				if (tile == 0 || column + 1 < SIDE && tile == cells[row * SIDE + column + 1]
						|| row + 1 < SIDE && tile == cells[(row + 1) * SIDE + column]) {
					return false;
				}
			}
		}
		return true;
	}

	@Override
	public boolean won() {
		for (int tile : cells) {
			if (tile >= target) {
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean lost() {
		return !won() && (movesLeft <= 0 || stuck());
	}

	@Override
	public void addMoves(int extra) {
		movesLeft += extra;
	}

	@Override
	public int movesLeft() {
		return movesLeft;
	}

	/** The 16 cells, then the target. */
	@Override
	public void view(int[] out) {
		System.arraycopy(cells, 0, out, 0, cells.length);
		out[cells.length] = target;
	}
}
