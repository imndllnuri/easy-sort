package com.easysort.core.talent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import java.util.List;

class RosterTest {

	private static Roster of(List<String> talents) {
		return new Roster(talents, List.of(), List.of(), List.of());
	}

	@Test
	void sameListsAgree() {
		assertTrue(Roster.differences(of(List.of("easysort:a", "mod:b")), of(List.of("easysort:a", "mod:b"))).isEmpty());
	}

	@Test
	void aMissingAddonIsNamedByItsMod() {
		List<String> lines = Roster.differences(of(List.of("easysort:a")), of(List.of("easysort:a", "mod_x:b", "mod_x:c")));
		assertEquals(List.of("Missing here: mod_x"), lines);
	}

	@Test
	void anExtraAddonIsNamedToo() {
		List<String> lines = Roster.differences(of(List.of("easysort:a", "mod_y:b")), of(List.of("easysort:a")));
		assertEquals(List.of("Not on the other side: mod_y"), lines);
	}

	@Test
	void bothKindsAreListedAndEachModOnce() {
		List<String> lines = Roster.differences(of(List.of("m1:a", "m1:b")), of(List.of("m2:a", "m2:b")));
		assertEquals(List.of("Missing here: m2", "Not on the other side: m1"), lines);
	}

	@Test
	void theCurrentRosterIsSorted() {
		Roster current = Roster.current();
		assertEquals(current.talents().stream().sorted().toList(), current.talents());
	}
}
