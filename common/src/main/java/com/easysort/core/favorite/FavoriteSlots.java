package com.easysort.core.favorite;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * One favorite setup: inventory slot -> item id, plus an optional tag that names one
 * exact item. A slot is only protected while it really holds its favorite, so an
 * empty slot, or one with something else in it, behaves like any other slot.
 *
 * <p>With a tag, only the item carrying that tag is the favorite, whatever its type
 * (a sword upgraded to netherite stays the same sword). Without one, every item of
 * that type is.
 */
public final class FavoriteSlots {

	private final Map<Integer, String> itemIds = new TreeMap<>();
	private final Map<Integer, String> tags = new TreeMap<>();

	public FavoriteSlots() {
	}

	public FavoriteSlots(Map<Integer, String> itemIds) {
		this(itemIds, Map.of());
	}

	/** Tags of slots without an item id are dropped. */
	public FavoriteSlots(Map<Integer, String> itemIds, Map<Integer, String> tags) {
		itemIds.forEach((slot, itemId) -> {
			if (itemId != null) {
				this.itemIds.put(slot, itemId);
			}
		});
		tags.forEach((slot, tag) -> {
			if (tag != null && this.itemIds.containsKey(slot)) {
				this.tags.put(slot, tag);
			}
		});
	}

	/**
	 * Removes the favorite when the slot holds it or is empty, otherwise makes what the
	 * slot holds the favorite.
	 *
	 * @param itemId what the slot holds now, or null when it is empty
	 * @param tag that item's tag, or null when it has none
	 * @return whether anything changed
	 */
	public boolean toggle(int slot, String itemId, String tag) {
		if (itemId == null || isProtected(slot, itemId, tag)) {
			tags.remove(slot);
			return itemIds.remove(slot) != null;
		}
		itemIds.put(slot, itemId);
		if (tag == null) {
			tags.remove(slot);
		} else {
			tags.put(slot, tag);
		}
		return true;
	}

	/** The item that belongs in this slot, present or not. Null when the slot has no favorite. */
	public String favoriteItemId(int slot) {
		return itemIds.get(slot);
	}

	/**
	 * @param itemId what the slot holds now, or null when it is empty
	 * @param tag that item's tag, or null when it has none
	 */
	public boolean isProtected(int slot, String itemId, String tag) {
		if (itemId == null) {
			return false;
		}
		String wanted = tags.get(slot);
		return wanted != null ? wanted.equals(tag) : Objects.equals(itemIds.get(slot), itemId);
	}

	public boolean isEmpty() {
		return itemIds.isEmpty();
	}

	public boolean hasTags() {
		return !tags.isEmpty();
	}

	public Map<Integer, String> asMap() {
		return Collections.unmodifiableMap(itemIds);
	}

	public Map<Integer, String> tags() {
		return Collections.unmodifiableMap(tags);
	}
}
