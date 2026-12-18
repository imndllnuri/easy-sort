package com.easysort.platform.common.machine;

/** A machine whose window has a button that outlines what it works with. */
public interface AreaShown {

	/** The menu button number, the same on every machine. */
	int BUTTON = 100;

	boolean shown();

	void toggleShown();
}
