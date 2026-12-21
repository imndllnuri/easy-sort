package com.easysort.core.action;

import com.easysort.core.talent.Talent;

/**
 * Everything the player can trigger. Each action has one on-screen button and
 * one key binding; both platforms build both from this list, so a button and
 * its key can't drift apart.
 */
public enum EasySortAction implements ActionInfo {
	// Sent over the network by position: add new actions at the end only.
	SORT_CONTAINER("sort_container", "sort", ButtonIcon.EQUALS, true),
	QUICK_STACK("quick_stack", "quick_stack", ButtonIcon.ARROW_UP, true),
	RESTOCK("restock", "restock", ButtonIcon.ARROW_DOWN, true),
	SETTINGS("settings", "settings", ButtonIcon.GEAR, true),
	SORT_INVENTORY("sort_inventory", "sort_inventory", ButtonIcon.EQUALS, false),
	FAVORITES("favorites", "favorites", ButtonIcon.STAR, false),
	NEXT_FAVORITE_PROFILE("next_favorite_profile", "favorite_profile", ButtonIcon.DIGIT_1, false),
	TAKE_ALL("take_all", "take_all", ButtonIcon.DOUBLE_ARROW_DOWN, true),
	DEPOSIT_ALL("deposit_all", "deposit_all", ButtonIcon.DOUBLE_ARROW_UP, true);

	private final String keyId;
	private final String buttonId;
	private final ButtonIcon icon;
	private final boolean needsContainer;

	EasySortAction(String keyId, String buttonId, ButtonIcon icon, boolean needsContainer) {
		this.keyId = keyId;
		this.buttonId = buttonId;
		this.icon = icon;
		this.needsContainer = needsContainer;
	}

	/**
	 * Name of the key binding. Minecraft also saves the player's chosen key under
	 * this name in options.txt, so changing one resets that key for everybody.
	 */
	@Override
	public String keyTranslationKey() {
		return "key.easy-sort." + keyId;
	}

	@Override
	public String buttonTranslationKey() {
		return "easy-sort.button." + buttonId;
	}

	@Override
	public ButtonIcon icon() {
		return icon;
	}

	/** The talent this needs, or null for what everyone can do. */
	@Override
	public Talent talent() {
		return switch (this) {
			case QUICK_STACK -> Talent.QUICK_STACK;
			case RESTOCK -> Talent.RESTOCK;
			case FAVORITES -> Talent.FAVORITES;
			case NEXT_FAVORITE_PROFILE -> Talent.FAVORITES;
			case TAKE_ALL -> Talent.TAKE_ALL;
			case DEPOSIT_ALL -> Talent.PUT_ALL;
			case SORT_CONTAINER, SORT_INVENTORY, SETTINGS -> null;
		};
	}

	/** Whether this only works in a supported storage screen (chest, shulker box, ...). */
	@Override
	public boolean needsContainer() {
		return needsContainer;
	}
}
