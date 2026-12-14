package com.easysort.platform.common;

/**
 * Implemented by every container screen through the platform mixins. While
 * favorite mode is on, clicking an inventory slot marks or unmarks it instead
 * of picking the item up.
 */
public interface FavoriteModeScreen {

	void easysort$toggleFavoriteMode();
}
