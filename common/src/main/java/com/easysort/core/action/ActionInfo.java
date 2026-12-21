package com.easysort.core.action;

import com.easysort.core.talent.Talent;

/** What a screen needs to know to show an action as a button and as a key. Built-in or from an add-on. */
public interface ActionInfo {

	String keyTranslationKey();

	String buttonTranslationKey();

	PixelIcon icon();

	/** The talent this needs, or null for what everyone can do. */
	Talent talent();

	/** Whether this only works in a supported storage screen (chest, shulker box, ...). */
	boolean needsContainer();
}
