package com.easysort.core.talent;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeskLayoutTest {

	@Test
	void everyTalentHasAPlace() {
		for (Talent talent : Talent.values()) {
			assertNotNull(DeskLayout.of(talent), talent.id());
		}
	}

	@Test
	void everyUpgradeHasAPlaceExceptTheSlot() {
		for (Upgrade upgrade : Upgrade.values()) {
			if (upgrade == Upgrade.TALENT_SLOT) {
				assertNull(DeskLayout.of(upgrade));
			} else {
				assertNotNull(DeskLayout.of(upgrade), upgrade.id());
			}
		}
	}

	@Test
	void noTwoShareACell() {
		Set<String> cells = new HashSet<>();
		for (Talent talent : Talent.values()) {
			DeskLayout.Place place = DeskLayout.of(talent);
			assertTrue(cells.add(place.tab() + ":" + place.column() + ":" + place.row()), talent.id());
		}
		for (Upgrade upgrade : Upgrade.values()) {
			DeskLayout.Place place = DeskLayout.of(upgrade);
			if (place != null) {
				assertTrue(cells.add(place.tab() + ":" + place.column() + ":" + place.row()), upgrade.id());
			}
		}
	}

	@Test
	void aTalentSitsBelowItsParentOnTheSameTab() {
		for (Talent talent : Talent.values()) {
			if (talent.parent() != null) {
				DeskLayout.Place place = DeskLayout.of(talent);
				DeskLayout.Place parent = DeskLayout.of(talent.parent());
				assertEquals(parent.tab(), place.tab(), talent.id());
				assertTrue(place.row() > parent.row(), talent.id());
			}
		}
	}

	@Test
	void anUpgradeSitsOnTheTabOfTheTalentItNeeds() {
		for (Upgrade upgrade : Upgrade.values()) {
			if (upgrade.needs() != null) {
				DeskLayout.Place place = DeskLayout.of(upgrade);
				DeskLayout.Place parent = DeskLayout.of(upgrade.needs());
				assertEquals(parent.tab(), place.tab(), upgrade.id());
				assertTrue(place.row() >= parent.row(), upgrade.id());
			}
		}
	}

	@Test
	void onlyTabsWithPlacesAreShown() {
		assertEquals(java.util.List.of(DeskLayout.Tab.INVENTORY, DeskLayout.Tab.MACHINES, DeskLayout.Tab.CABLES), DeskLayout.tabs());
	}

	@Test
	void sizeIsTheLargestColumnAndRowPlusOne() {
		assertEquals(5, DeskLayout.columns(DeskLayout.Tab.INVENTORY));
		assertEquals(4, DeskLayout.rows(DeskLayout.Tab.INVENTORY));
		assertEquals(5, DeskLayout.columns(DeskLayout.Tab.MACHINES));
		assertEquals(2, DeskLayout.rows(DeskLayout.Tab.MACHINES));
		assertEquals(6, DeskLayout.columns(DeskLayout.Tab.CABLES));
		assertEquals(3, DeskLayout.rows(DeskLayout.Tab.CABLES));
	}
}
