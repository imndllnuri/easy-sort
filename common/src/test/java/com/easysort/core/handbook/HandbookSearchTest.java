package com.easysort.core.handbook;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HandbookSearchTest {

	@Test
	void everyWordMustAppearInAnyOrderAndCase() {
		String page = "Keep Full. Set a number for a starred slot.";
		assertTrue(HandbookSearch.matches("", page));
		assertTrue(HandbookSearch.matches("  SLOT   keep ", page));
		assertTrue(HandbookSearch.matches("star", page));
		assertFalse(HandbookSearch.matches("keep puzzle", page));
	}
}
