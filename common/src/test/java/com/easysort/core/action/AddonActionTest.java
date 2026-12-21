package com.easysort.core.action;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AddonActionTest {

	private static final String[] SQUARE = {
			"########", "#......#", "#......#", "#......#", "#......#", "#......#", "#......#", "########"};

	@Test
	void anIconIsReadFromItsRows() {
		CustomIcon icon = CustomIcon.of(SQUARE);
		assertTrue(icon.isFilled(0, 0));
		assertTrue(icon.isFilled(7, 7));
		assertFalse(icon.isFilled(3, 3));
	}

	@Test
	void anIconOfTheWrongSizeIsRefused() {
		assertThrows(IllegalArgumentException.class, () -> CustomIcon.of("####"));
		assertThrows(IllegalArgumentException.class, () -> CustomIcon.of("#######", "#", "#", "#", "#", "#", "#", "#"));
		assertThrows(IllegalArgumentException.class, () -> CustomIcon.of((String[]) null));
	}

	@Test
	void theBuiltInIconsAreIcons() {
		PixelIcon icon = EasySortAction.QUICK_STACK.icon();
		assertEquals(PixelIcon.SIZE, ButtonIcon.SIZE);
		assertTrue(icon.isFilled(3, 1));
	}

	@Test
	void anActionCannotUseTheNamespaceOfEasySort() {
		assertThrows(IllegalArgumentException.class, () -> AddonAction.of("easysort:mine", CustomIcon.of(SQUARE), null, false));
		assertThrows(IllegalArgumentException.class, () -> AddonAction.of("no_namespace", CustomIcon.of(SQUARE), null, false));
	}

	@Test
	void namesFollowTheModId() {
		// Another test class may have frozen the lists in this JVM already.
		org.junit.jupiter.api.Assumptions.assumeFalse(AddonAction.isFrozen());
		AddonAction action = AddonAction.of("unit-test-mod:shake", CustomIcon.of(SQUARE), null, true);
		assertEquals("key.unit-test-mod.shake", action.keyTranslationKey());
		assertEquals("unit-test-mod.button.shake", action.buttonTranslationKey());
		assertTrue(action.needsContainer());
		assertEquals(action, AddonAction.byId("unit-test-mod:shake"));
		assertThrows(IllegalArgumentException.class, () -> AddonAction.of("unit-test-mod:shake", CustomIcon.of(SQUARE), null, false));
	}
}
