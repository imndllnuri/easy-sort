package com.easysort.core.desk;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StackMergeTest {

	private static int[] board(int... first) {
		int[] cells = new int[16];
		System.arraycopy(first, 0, cells, 0, first.length);
		return cells;
	}

	@Test
	void equalTilesJoinOncePerMove() {
		StackMerge game = new StackMerge(board(1, 1, 1, 1), 9, 5, new Random(1));
		assertTrue(game.act(StackMerge.LEFT));
		assertEquals(2, game.cell(0));
		assertEquals(2, game.cell(1));
		assertEquals(4, game.movesLeft());
	}

	@Test
	void everyDirectionSlidesToItsOwnWall() {
		int[][] walls = {{StackMerge.UP, 1}, {StackMerge.DOWN, 13}, {StackMerge.LEFT, 4}, {StackMerge.RIGHT, 7}};
		for (int[] wall : walls) {
			int[] cells = new int[16];
			cells[5] = 3;
			StackMerge game = new StackMerge(cells, 9, 5, new Random(1));
			assertTrue(game.act(wall[0]));
			assertEquals(3, game.cell(wall[1]), "direction " + wall[0]);
		}
	}

	@Test
	void aMoveThatChangesNothingCostsNothing() {
		StackMerge game = new StackMerge(board(1, 2), 9, 5, new Random(1));
		assertFalse(game.act(StackMerge.UP));
		assertEquals(5, game.movesLeft());
	}

	@Test
	void reachingTheTargetWinsAndRunningOutLoses() {
		StackMerge win = new StackMerge(board(4, 4), 5, 1, new Random(1));
		assertTrue(win.act(StackMerge.LEFT));
		assertTrue(win.won());
		assertFalse(win.lost());

		StackMerge lose = new StackMerge(board(1, 1), 5, 1, new Random(1));
		lose.act(StackMerge.LEFT);
		assertTrue(lose.lost());
		assertFalse(lose.act(StackMerge.RIGHT));
	}

	@Test
	void aFullBoardWithNoPairIsLost() {
		StackMerge game = new StackMerge(new int[] {1, 2, 1, 2, 2, 1, 2, 1, 1, 2, 1, 2, 2, 1, 2, 1}, 9, 50, new Random(1));
		assertTrue(game.lost());
	}

	@Test
	void boughtMovesReviveALostGameUnlessTheBoardIsStuck() {
		StackMerge game = new StackMerge(board(1, 1), 5, 1, new Random(1));
		game.act(StackMerge.LEFT);
		assertTrue(game.lost());
		assertTrue(game.canGoOn());
		game.addMoves(20);
		assertFalse(game.lost());
		StackMerge full = new StackMerge(new int[] {1, 2, 1, 2, 2, 1, 2, 1, 1, 2, 1, 2, 2, 1, 2, 1}, 9, 0, new Random(1));
		assertFalse(full.canGoOn());
	}
}
