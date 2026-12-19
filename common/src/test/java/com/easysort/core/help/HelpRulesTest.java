package com.easysort.core.help;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HelpRulesTest {

	@Test
	void aLabelIsCleaned() {
		assertEquals("Iron", HelpRules.cleanLabel("  Iron \n"));
		assertEquals("", HelpRules.cleanLabel(null));
		assertEquals("AB", HelpRules.cleanLabel("A§B"));
		assertEquals(HelpRules.MAX_LABEL, HelpRules.cleanLabel("x".repeat(100)).length());
	}

	@Test
	void findMatchesNameOrIdWithoutCapitals() {
		assertTrue(HelpRules.matches("IRON", "Iron Ingot", "iron_ingot"));
		assertTrue(HelpRules.matches("iron ingot", "Eisenbarren", "iron_ingot"));
		assertTrue(HelpRules.matches("ingot", "Iron Ingot", "iron_ingot"));
		assertFalse(HelpRules.matches("gold", "Iron Ingot", "iron_ingot"));
	}

	@Test
	void anEmptySearchFindsNothing() {
		assertFalse(HelpRules.matches("  ", "Iron Ingot", "iron_ingot"));
		assertFalse(HelpRules.matches(null, "Iron Ingot", "iron_ingot"));
	}
}
