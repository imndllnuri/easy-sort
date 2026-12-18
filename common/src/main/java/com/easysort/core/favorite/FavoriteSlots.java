package com.easysort.core.favorite;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Predicate;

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

	private final Map<Integer, Integer> keepCounts = new TreeMap<>();
	private final Set<Integer> autoRefillSlots = new TreeSet<>();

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

	/** The most Restock puts in this slot, or 0 for a full stack. */
	public int keepCount(int slot) {
		return keepCounts.getOrDefault(slot, 0);
	}

	/** @param count 0 or less removes the number, and auto refill with it. Ignored for a slot without a favorite. */
	public void setKeepCount(int slot, int count) {
		if (count > 0 && itemIds.containsKey(slot)) {
			keepCounts.put(slot, count);
		} else {
			keepCounts.remove(slot);
			autoRefillSlots.remove(slot);
		}
	}

	/** Whether closing a container fills this slot up to its number. */
	public boolean autoRefill(int slot) {
		return autoRefillSlots.contains(slot);
	}

	/** Ignored for a slot without a number. */
	public void setAutoRefill(int slot, boolean auto) {
		if (auto && keepCounts.containsKey(slot)) {
			autoRefillSlots.add(slot);
		} else {
			autoRefillSlots.remove(slot);
		}
	}

	public Set<Integer> autoRefillSlots() {
		return Collections.unmodifiableSet(autoRefillSlots);
	}

	public Map<Integer, Integer> keepCounts() {
		return Collections.unmodifiableMap(keepCounts);
	}

	/** A copy with only the auto refill slots whose item passes. */
	public FavoriteSlots autoRefillOnly(Predicate<String> itemIdFilter) {
		FavoriteSlots result = new FavoriteSlots();
		keepCounts.forEach((slot, count) -> {
			String itemId = itemIds.get(slot);
			if (autoRefillSlots.contains(slot) && itemIdFilter.test(itemId)) {
				result.itemIds.put(slot, itemId);
				if (tags.containsKey(slot)) {
					result.tags.put(slot, tags.get(slot));
				}
				result.keepCounts.put(slot, count);
			}
		});
		return result;
	}

	/**
	 * These favorites without the parts that are not allowed. Nothing stored changes.
	 *
	 * @param maxStars only the first this many starred slots count
	 */
	public FavoriteSlots restrictedTo(boolean favorites, boolean exactItems, boolean keepFull, int maxStars) {
		if (favorites && exactItems && keepFull && itemIds.size() <= maxStars) {
			return this;
		}
		if (!favorites) {
			return new FavoriteSlots();
		}
		Map<Integer, String> allowed = new TreeMap<>();
		itemIds.forEach((slot, itemId) -> {
			if (allowed.size() < maxStars) {
				allowed.put(slot, itemId);
			}
		});
		FavoriteSlots result = new FavoriteSlots(allowed, exactItems ? tags : Map.of());
		if (keepFull) {
			keepCounts.forEach(result::setKeepCount);
			autoRefillSlots.forEach(slot -> result.setAutoRefill(slot, true));
		}
		return result;
	}

	public int size() {
		return itemIds.size();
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
			keepCounts.remove(slot);
			autoRefillSlots.remove(slot);
			return itemIds.remove(slot) != null;
		}
		if (!itemId.equals(itemIds.put(slot, itemId))) {
			keepCounts.remove(slot);
			autoRefillSlots.remove(slot);
		}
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
