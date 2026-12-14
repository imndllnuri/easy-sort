package com.easysort.core.action;

import com.easysort.core.favorite.FavoriteProfiles;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EasySortActionTest {

	@Test
	void everyActionHasItsOwnKeyAndButtonText() {
		Set<String> names = new HashSet<>();
		for (EasySortAction action : EasySortAction.values()) {
			assertTrue(names.add(action.keyTranslationKey()), action + " reuses a key name");
			assertTrue(names.add(action.buttonTranslationKey()), action + " reuses a button name");
		}
	}

	@Test
	void existingKeyNamesNeverChangeSoPlayersKeepTheirKeys() {
		assertEquals("key.easy-sort.sort_inventory", EasySortAction.SORT_INVENTORY.keyTranslationKey());
		assertEquals("key.easy-sort.sort_container", EasySortAction.SORT_CONTAINER.keyTranslationKey());
	}

	@Test
	void everyIconIsCompleteAndAllButDigitsAreCentered() {
		for (ButtonIcon icon : ButtonIcon.values()) {
			boolean digit = icon.ordinal() >= ButtonIcon.DIGIT_1.ordinal();
			int filled = 0;
			for (int y = 0; y < ButtonIcon.SIZE; y++) {
				for (int x = 0; x < ButtonIcon.SIZE; x++) {
					assertTrue(digit || icon.isFilled(ButtonIcon.SIZE - 1 - x, y) == icon.isFilled(x, y),
							icon + " is not symmetric at " + x + "," + y);
					filled += icon.isFilled(x, y) ? 1 : 0;
				}
			}
			assertTrue(filled > 0, icon + " is empty");
		}
	}

	@Test
	void digitIconsMatchTheProfileNumbers() {
		assertEquals(ButtonIcon.DIGIT_1, ButtonIcon.digit(1));
		assertEquals(ButtonIcon.DIGIT_5, ButtonIcon.digit(FavoriteProfiles.COUNT));
	}

	@Test
	void restockArrowIsQuickStackArrowUpsideDown() {
		for (int y = 0; y < ButtonIcon.SIZE; y++) {
			for (int x = 0; x < ButtonIcon.SIZE; x++) {
				assertEquals(ButtonIcon.ARROW_UP.isFilled(x, y), ButtonIcon.ARROW_DOWN.isFilled(x, ButtonIcon.SIZE - 1 - y));
			}
		}
	}
}
