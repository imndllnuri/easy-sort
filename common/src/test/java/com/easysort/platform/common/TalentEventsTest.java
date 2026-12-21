package com.easysort.platform.common;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.easysort.core.talent.Talent;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

class TalentEventsTest {

	private static List<String> run(Set<Talent> before, Set<Talent> now) {
		List<String> seen = new ArrayList<>();
		TalentEvents.diff(before, now, (talent, usable) -> seen.add((usable ? "+" : "-") + talent.id()));
		return seen;
	}

	@Test
	void nothingChangedGivesNoEvents() {
		assertEquals(List.of(), run(Set.of(Talent.QUICK_STACK), Set.of(Talent.QUICK_STACK)));
	}

	@Test
	void gainedAndLostAreReported() {
		assertEquals(List.of("-" + Talent.RESTOCK.id(), "+" + Talent.QUICK_STACK.id()),
				run(Set.of(Talent.RESTOCK), Set.of(Talent.QUICK_STACK)));
	}

	@Test
	void aNewPlayerGetsEverythingAsGained() {
		assertEquals(List.of("+" + Talent.QUICK_STACK.id()), run(Set.of(), Set.of(Talent.QUICK_STACK)));
	}
}
