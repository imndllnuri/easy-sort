package com.easysort.core.favorite;

import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * The favorites of one world or server: inventory slot -> item id. A slot is
 * only protected while it really holds its favorite item, so an empty slot, or
 * one with something else in it, behaves like any other slot.
 */
public final class FavoriteSlots {

	private final Map<Integer, String> itemIds = new TreeMap<>();

	public FavoriteSlots() {
	}

	FavoriteSlots(Map<Integer, String> itemIds) {
		this.itemIds.putAll(itemIds);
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

	/** Whether the slot has a favorite, present or not. */
	public boolean hasFavorite(int slot) {
		return itemIds.containsKey(slot);
	}

	/** @param itemId what the slot holds now, or null when it is empty */
	public boolean isProtected(int slot, String itemId) {
		return itemId != null && Objects.equals(itemIds.get(slot), itemId);
	}

	public boolean isEmpty() {
		return itemIds.isEmpty();
	}

	Map<Integer, String> asMap() {
		return itemIds;
	}
}
