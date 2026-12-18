package com.easysort.core.desk;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChestPackingTest {

	private static int[] view(ChestPacking game) {
		int[] out = new int[Puzzle.VIEW_SIZE];
		game.view(out);
		return out;
	}

	/** Selects a piece, turns it the way it was cut, and puts it back there. */
	private static void placeAsCut(ChestPacking game, int piece, int width, int height) {
		List<Integer> wanted = game.solution().get(piece);
		assertTrue(game.act(ChestPacking.SELECT + piece));
		int first = Collections.min(wanted);
		for (int turn = 0; turn < 4; turn++) {
			int[] covered = ChestPacking.cells(game.shapeOf(piece), first, width, height);
			Arrays.sort(covered);
			if (Arrays.equals(covered, wanted.stream().mapToInt(Integer::intValue).sorted().toArray())) {
				assertTrue(game.act(ChestPacking.CELL + first));
				return;
			}
			game.act(ChestPacking.ROTATE);
		}
		throw new AssertionError("no turn fits piece " + piece);
	}

	@Test
	void everyPuzzleCanBeSolved() {
		for (PuzzleType type : List.of(PuzzleType.CHEST_PACKING)) {
			for (int difficulty = 1; difficulty <= 3; difficulty++) {
				for (int seed = 0; seed < 300; seed++) {
					ChestPacking game = (ChestPacking) type.create(difficulty, new Random(seed));
					int[] view = view(game);
					assertTrue(view[ChestPacking.VIEW_PIECES] <= ChestPacking.MAX_PIECES);
					for (int piece = 0; piece < view[ChestPacking.VIEW_PIECES]; piece++) {
						placeAsCut(game, piece, view[ChestPacking.VIEW_WIDTH], view[ChestPacking.VIEW_HEIGHT]);
					}
					assertTrue(game.won(), "difficulty " + difficulty + " seed " + seed);
				}
			}
		}
	}

	@Test
	void takingAPieceBackIsFreeButPlacingAgainCostsAMove() {
		ChestPacking game = new ChestPacking(4, 4, 2, new Random(3));
		int moves = game.movesLeft();
		placeAsCut(game, 0, 4, 4);
		int cell = Collections.min(game.solution().get(0));
		assertTrue(game.act(ChestPacking.CELL + cell), "take it back");
		assertEquals(0, view(game)[ChestPacking.VIEW_BOARD + cell]);
		assertEquals(moves - 1, game.movesLeft());
		assertTrue(game.act(ChestPacking.CELL + cell), "it is still selected");
		assertEquals(moves - 2, game.movesLeft());
	}

	@Test
	void aPieceCannotStickOut() {
		// Two squares side by side do not fit in the last column.
		assertEquals(0, ChestPacking.cells(0b11, 3, 4, 4).length);
		assertFalse(ChestPacking.cells(0b11, 2, 4, 4).length == 0);
	}

	@Test
	void fourTurnsComeBackToTheStart() {
		int shape = 0b0001_0011;
		int turned = shape;
		for (int i = 0; i < 4; i++) {
			turned = ChestPacking.rotate(turned);
		}
		assertEquals(shape, turned);
	}

	@Test
	void theNextPuzzleIsNeverTheSameKind() {
		Random random = new Random(1);
		for (PuzzleType last : PuzzleType.values()) {
			for (int i = 0; i < 50; i++) {
				assertFalse(PuzzleType.other(last, random) == last);
			}
		}
	}
}
