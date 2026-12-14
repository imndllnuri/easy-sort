package com.easysort.core.favorite;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * One favorite setup: inventory slot -> item id. A slot is
 * only protected while it really holds its favorite item, so an empty slot, or
 * one with something else in it, behaves like any other slot.
 */
public final class FavoriteSlots {

	private final Map<Integer, String> itemIds = new TreeMap<>();

	public FavoriteSlots() {
	}

	public FavoriteSlots(Map<Integer, String> itemIds) {
		itemIds.forEach((slot, itemId) -> {
			if (itemId != null) {
				this.itemIds.put(slot, itemId);
			}
		});
	}

	/**
	 * @param itemId what the slot holds now, or null when it is empty
	 * @return whether anything changed
	 */
	public boolean toggle(int slot, String itemId) {
		if (itemId == null || itemId.equals(itemIds.get(slot))) {
			return itemIds.remove(slot) != null;
		}
		itemIds.put(slot, itemId);
		return true;
	}

	/** The item that belongs in this slot, present or not. Null when the slot has no favorite. */
	public String favoriteItemId(int slot) {
		return itemIds.get(slot);
	}

	/** @param itemId what the slot holds now, or null when it is empty */
	public boolean isProtected(int slot, String itemId) {
		return itemId != null && Objects.equals(itemIds.get(slot), itemId);
	}

	public boolean isEmpty() {
		return itemIds.isEmpty();
	}

	public Map<Integer, String> asMap() {
		return Collections.unmodifiableMap(itemIds);
	}
}
