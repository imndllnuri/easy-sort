package com.easysort.core.talent;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WordsTest {

	@Test
	void countRoundsUp() {
		assertEquals(0, Words.count(0));
		assertEquals(1, Words.count(1));
		assertEquals(1, Words.count(16));
		assertEquals(2, Words.count(17));
		assertEquals(7, Words.count(100));
	}

	@Test
	void everyFlagComesBackAsItWasSet() {
		boolean[] flags = new boolean[200];
		for (int i = 0; i < flags.length; i++) {
			flags[i] = i % 3 == 0 || i == 64 || i == 199;
		}
		int[] words = Words.pack(flags);
		for (int i = 0; i < flags.length; i++) {
			assertEquals(flags[i], Words.get(words, i), "flag " + i);
		}
	}

	@Test
	void flag64DoesNotSwitchOnFlag0() {
		// The old code kept the flags in a long, and 1L << 64 is 1L << 0.
		boolean[] flags = new boolean[70];
		flags[64] = true;
		int[] words = Words.pack(flags);
		assertTrue(Words.get(words, 64));
		assertFalse(Words.get(words, 0));
	}

	@Test
	void aNumberIsReadAs16BitsEvenIfItCameBackSigned() {
		// A data slot is sent as 16 bits, so the top bit can come back as a negative number.
		assertTrue(Words.get(new int[] {0xFFFF8000}, 15));
		assertFalse(Words.get(new int[] {0xFFFF8000}, 3));
	}
}
