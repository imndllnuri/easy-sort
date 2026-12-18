package com.easysort.core.desk;

import com.easysort.core.talent.Talent;
import com.easysort.core.talent.Upgrade;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MemoryPairsTest {

	// Reads the deck the only way a player can, one card per throwaway game.
	private static int[] deck(long seed) {
		int[] faces = new int[12];
		for (int card = 0; card < 12; card++) {
			MemoryPairs game = new MemoryPairs(6, 8, new Random(seed));
			game.turn(card);
			faces[card] = game.visibleFace(card);
		}
		return faces;
	}

	@Test
	void hiddenFacesAreNotGivenOut() {
		MemoryPairs game = new MemoryPairs(6, 8, new Random(1));
		for (int card = 0; card < game.size(); card++) {
			assertEquals(-1, game.visibleFace(card));
		}
	}

	@Test
	void findingEveryPairWins() {
		int[] faces = deck(1);
		MemoryPairs game = new MemoryPairs(6, 8, new Random(1));
		for (int a = 0; a < 12; a++) {
			for (int b = a + 1; b < 12; b++) {
				if (faces[a] == faces[b]) {
					assertTrue(game.turn(a));
					assertTrue(game.turn(b));
				}
			}
		}
		assertTrue(game.won());
		assertEquals(8, game.missesLeft());
		assertFalse(game.turn(0));
	}

	@Test
	void wrongPairsUseUpMissesAndEndTheGame() {
		int[] faces = deck(1);
		int other = 1;
		while (faces[other] == faces[0]) {
			other++;
		}
		MemoryPairs game = new MemoryPairs(6, 2, new Random(1));
		game.turn(0);
		assertFalse(game.turn(0), "the same card is not a pair");
		game.turn(other);
		assertEquals(faces[other], game.visibleFace(other), "stays up to be seen");
		game.turn(0);
		assertEquals(-1, game.visibleFace(other), "hidden by the next turn");
		game.turn(other);
		assertTrue(game.lost());
		assertFalse(game.turn(2));
	}

	@Test
	void costsGrowWithTheStep() {
		assertEquals(5, ScrollCost.of(Talent.FAVORITES).xpLevels());
		assertEquals(1, ScrollCost.of(Talent.FAVORITES).difficulty());
		assertEquals(35, ScrollCost.of(Upgrade.TALENT_SLOT, 2).xpLevels());
		assertEquals(3, ScrollCost.of(Upgrade.MORE_PROFILES, 3).difficulty());
	}
}
