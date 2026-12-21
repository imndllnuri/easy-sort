package com.easysort.core.talent;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The registry and the checks around it. Uses its own lists, so it never changes the real talents. */
class RegistryTest {

	@Test
	void keepsTheOrderThingsWereAddedIn() {
		Registry<String> registry = new Registry<>("thing");
		assertEquals(0, registry.add("a", "A"));
		assertEquals(1, registry.add("b", "B"));
		assertEquals(List.of("A", "B"), registry.all());
		assertSame("B", registry.get("b"));
		assertNull(registry.get("c"));
	}

	@Test
	void anOldListNeverChanges() {
		Registry<String> registry = new Registry<>("thing");
		registry.add("a", "A");
		List<String> before = registry.all();
		registry.add("b", "B");
		assertEquals(List.of("A"), before);
		assertEquals(List.of("A", "B"), registry.all());
	}

	@Test
	void twoThingsCannotShareAnId() {
		Registry<String> registry = new Registry<>("talent");
		registry.add("a", "A");
		IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> registry.add("a", "other"));
		assertTrue(error.getMessage().contains("'a'"), error.getMessage());
		assertEquals(1, registry.size());
	}

	@Test
	void anEmptyIdIsRefused() {
		Registry<String> registry = new Registry<>("talent");
		assertThrows(IllegalArgumentException.class, () -> registry.add("", "A"));
		assertThrows(IllegalArgumentException.class, () -> registry.add(null, "A"));
	}

	@Test
	void nothingCanBeAddedAfterFreezing() {
		Registry<String> registry = new Registry<>("talent");
		registry.add("a", "A");
		assertFalse(registry.isFrozen());
		registry.freeze();
		assertTrue(registry.isFrozen());
		IllegalStateException error = assertThrows(IllegalStateException.class, () -> registry.add("b", "B"));
		assertTrue(error.getMessage().contains("frozen"), error.getMessage());
		assertEquals(List.of("A"), registry.all());
		assertSame("A", registry.get("a"));
	}

	@Test
	void aTalentWithAnUsedIdIsRefusedAndTheListStaysTheSame() {
		int before = Talent.all().size();
		assertThrows(IllegalArgumentException.class, () -> Talent.builder("quick_stack").tier(1).build());
		assertEquals(before, Talent.all().size());
	}

	@Test
	void aTalentIsCheckedBeforeItIsAdded() {
		int before = Talent.all().size();
		assertThrows(IllegalArgumentException.class, () -> Talent.builder("bad_tier").tier(0).build());
		assertThrows(IllegalArgumentException.class, () -> Talent.builder("bad_xp").xpLevels(-1).build());
		assertNull(Talent.byId("bad_tier"));
		assertNull(Talent.byId("bad_xp"));
		assertEquals(before, Talent.all().size());
	}

	@Test
	void anUpgradeNeedsAtLeastOneStep() {
		assertThrows(IllegalArgumentException.class, () -> Upgrade.of("no_steps", null));
		assertNull(Upgrade.byId("no_steps"));
	}

	@Test
	void builtInTalentsAreFoundById() {
		assertSame(Talent.RESTOCK, Talent.byId("restock"));
		assertSame(Upgrade.MORE_STARS, Upgrade.byId("more_stars"));
		assertSame(DeskLayout.Tab.CABLES, DeskLayout.Tab.byId("cables"));
		assertNull(Talent.byId("nothing"));
	}

	@Test
	void exactItemAndKeepFullWorkWithFavorites() {
		assertSame(Talent.FAVORITES, Talent.EXACT_ITEM.worksWith());
		assertSame(Talent.FAVORITES, Talent.KEEP_FULL.worksWith());
		assertNull(Talent.RESTOCK.worksWith());
	}

	@Test
	void aCellThatIsTakenIsRefusedAndTheMessageNamesBoth() {
		// The slot upgrade has no place, so it is free to try: quick_stack sits at 0,0 on the inventory tab.
		IllegalStateException error = assertThrows(IllegalStateException.class,
				() -> DeskLayout.place(Upgrade.TALENT_SLOT, new DeskLayout.Place(DeskLayout.Tab.INVENTORY, "other", 0, 0)));
		assertTrue(error.getMessage().contains("quick_stack") && error.getMessage().contains("slot"), error.getMessage());
		assertNull(DeskLayout.of(Upgrade.TALENT_SLOT));
	}

	@Test
	void aTalentCannotBePlacedTwice() {
		assertThrows(IllegalStateException.class,
				() -> DeskLayout.place(Talent.QUICK_STACK, new DeskLayout.Place(DeskLayout.Tab.INVENTORY, "x", 9, 9)));
	}

	@Test
	void talentsCanBeSortedAndAParentComesFirst() {
		// The /easysort talent command sorts a talent with its parents before learning them.
		List<Talent> sorted = Talent.AUTO_COMPACT.withParents().stream().sorted().toList();
		assertEquals(List.of(Talent.QUICK_STACK, Talent.RESTOCK, Talent.AUTO_SORT, Talent.AUTO_COMPACT), sorted);
		assertEquals(List.of(Upgrade.TALENT_SLOT, Upgrade.MORE_STARS), List.of(Upgrade.MORE_STARS, Upgrade.TALENT_SLOT).stream().sorted().toList());
	}
}
