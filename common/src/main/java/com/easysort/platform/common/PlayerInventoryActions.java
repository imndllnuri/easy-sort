package com.easysort.platform.common;

import com.easysort.core.config.SortConfig;
import com.easysort.core.favorite.FavoriteSlots;
import com.easysort.core.sort.SortKey;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.Comparator;
import java.util.function.Predicate;
import java.util.stream.IntStream;

/** The actions that involve the player's own inventory, and how they treat favorites. */
public final class PlayerInventoryActions {

	private static final int NONE = -1;

	private PlayerInventoryActions() {
	}

	/**
	 * Puts favorites into their slots and fills them up, then sorts what is left in the
	 * main storage. The
	 * hotbar is never sorted (reordering it mid-use would be jarring/dangerous, e.g.
	 * moving your held tool); only its favorite slots can change. Armor and offhand sit
	 * past index INVENTORY_SIZE and are never touched.
	 */
	public static void sort(Inventory inventory, SortKey primarySortKey, FavoriteSlots favorites) {
		placeFavorites(inventory, favorites);
		fillFavorites(inventory, favorites);
		ContainerAdapter.sort(inventory, Inventory.SELECTION_SIZE, Inventory.INVENTORY_SIZE,
				PlayerFavorites.protectedSlots(favorites, inventory), SortConfig.withPrimary(primarySortKey));
	}

	/** Moves matching items into the container, except favorites that are in their slot. */
	public static void quickStack(Inventory inventory, Container container, FavoriteSlots favorites) {
		ContainerAdapter.quickStack(inventory, 0, Inventory.INVENTORY_SIZE,
				PlayerFavorites.protectedSlots(favorites, inventory), container);
	}

	/**
	 * Puts favorites into their slots, gets the ones the player does not have from the
	 * container, then tops up all partial stacks.
	 */
	public static void restock(Container container, Inventory inventory, FavoriteSlots favorites) {
		placeFavorites(inventory, favorites);
		takeMissingFavorites(container, inventory, favorites);
		// Slots with their own number are filled separately, so they stop there.
		long limited = 0;
		for (int slot : favorites.keepCounts().keySet()) {
			if (slot >= 0 && slot < Inventory.INVENTORY_SIZE
					&& PlayerFavorites.isProtected(favorites, slot, inventory.getItem(slot))) {
				limited |= 1L << slot;
			}
		}
		ContainerAdapter.restock(container, inventory, 0, Inventory.INVENTORY_SIZE, limited);
		keepFull(container, inventory, favorites);
	}

	/**
	 * Moves everything from the hotbar and main storage into the container, except
	 * favorites that are in their slot. What does not fit stays.
	 *
	 * @param accepts what the container takes, e.g. no shulker box inside a shulker box
	 */
	public static void depositAll(Inventory inventory, Container container, FavoriteSlots favorites,
			Predicate<ItemStack> accepts) {
		long protectedSlots = PlayerFavorites.protectedSlots(favorites, inventory);
		int[] from = IntStream.range(0, Inventory.INVENTORY_SIZE).filter(i -> (protectedSlots & (1L << i)) == 0).toArray();
		int[] to = IntStream.range(0, container.getContainerSize()).toArray();
		move(inventory, from, container, to, accepts);
	}

	/**
	 * Moves everything from the container to the player: favorites to their slots, then
	 * onto matching stacks, then into main storage, then the hotbar. Empty slots that
	 * are waiting for a favorite are used last. What does not fit stays.
	 */
	public static void takeAll(Container container, Inventory inventory, FavoriteSlots favorites) {
		placeFavorites(inventory, favorites);
		takeMissingFavorites(container, inventory, favorites);
		int[] from = IntStream.range(0, container.getContainerSize()).toArray();
		int[] to = IntStream.concat(
						IntStream.range(Inventory.SELECTION_SIZE, Inventory.INVENTORY_SIZE),
						IntStream.range(0, Inventory.SELECTION_SIZE))
				.boxed()
				.sorted(Comparator.comparing((Integer i) -> favorites.favoriteItemId(i) != null))
				.mapToInt(Integer::intValue)
				.toArray();
		move(container, from, inventory, to, stack -> true);
	}

	/**
	 * Fills each slot that has a number up to it from the container. Also runs without
	 * the player asking, so it never moves what is in the way and never takes anything
	 * out of the player's inventory.
	 */
	public static void keepFull(Container container, Inventory inventory, FavoriteSlots favorites) {
		favorites.keepCounts().forEach((slot, count) -> {
			String itemId = favorites.favoriteItemId(slot);
			if (slot < 0 || slot >= Inventory.INVENTORY_SIZE || itemId == null) {
				return;
			}
			for (int from = 0; from < container.getContainerSize(); from++) {
				ItemStack held = inventory.getItem(slot);
				ItemStack offered = container.getItem(from);
				boolean matches = held.isEmpty()
						? PlayerFavorites.isProtected(favorites, slot, offered)
						: PlayerFavorites.isProtected(favorites, slot, held) && ItemStack.isSameItemSameComponents(held, offered);
				if (!matches) {
					continue;
				}
				int target = Math.min(count, inventory.getMaxStackSize(offered));
				int moved = Math.min(target - held.getCount(), offered.getCount());
				if (moved > 0) {
					inventory.setItem(slot, offered.copyWithCount(held.getCount() + moved));
					ItemStack left = offered.copyWithCount(offered.getCount() - moved);
					container.setItem(from, left.isEmpty() ? ItemStack.EMPTY : left);
				}
			}
		});
		container.setChanged();
		inventory.setChanged();
	}

	/** Fills up matching stacks first, then empty slots, in the order given. */
	private static void move(Container source, int[] sourceSlots, Container target, int[] targetSlots,
			Predicate<ItemStack> accepts) {
		for (int from : sourceSlots) {
			ItemStack stack = source.getItem(from);
			if (stack.isEmpty() || !accepts.test(stack)) {
				continue;
			}
			ItemStack left = stack.copy();
			for (int to : targetSlots) {
				ItemStack there = target.getItem(to);
				int moved = Math.min(left.getCount(), target.getMaxStackSize(left) - there.getCount());
				if (moved > 0 && !there.isEmpty() && ItemStack.isSameItemSameComponents(there, left)) {
					target.setItem(to, there.copyWithCount(there.getCount() + moved));
					left.shrink(moved);
				}
			}
			for (int to : targetSlots) {
				if (!left.isEmpty() && target.getItem(to).isEmpty()) {
					target.setItem(to, left.split(target.getMaxStackSize(left)));
				}
			}
			if (left.getCount() != stack.getCount()) {
				source.setItem(from, left.isEmpty() ? ItemStack.EMPTY : left);
			}
		}
		source.setChanged();
		target.setChanged();
	}

	/**
	 * Swaps each missing favorite from the main storage into its slot. Repeated until
	 * nothing changes, because what comes out of a slot can be another slot's favorite.
	 * That ends: every swap fills one more favorite slot and never empties one.
	 */
	private static void placeFavorites(Inventory inventory, FavoriteSlots favorites) {
		boolean changed = !favorites.isEmpty();
		while (changed) {
			changed = false;
			for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
				if (!isMissing(inventory, favorites, slot)) {
					continue;
				}
				int source = largestFavorite(inventory, Inventory.SELECTION_SIZE, Inventory.INVENTORY_SIZE,
						favorites, slot, true);
				if (source != NONE) {
					ItemStack displaced = inventory.getItem(slot);
					inventory.setItem(slot, inventory.getItem(source));
					inventory.setItem(source, displaced);
					changed = true;
				}
			}
		}
	}

	/** Adds loose stacks from the main storage to the favorite stacks they can merge with. */
	private static void fillFavorites(Inventory inventory, FavoriteSlots favorites) {
		for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
			if (!isInPlace(inventory, favorites, slot)) {
				continue;
			}
			for (int source = Inventory.SELECTION_SIZE; source < Inventory.INVENTORY_SIZE; source++) {
				ItemStack favorite = inventory.getItem(slot);
				ItemStack loose = inventory.getItem(source);
				int moved = Math.min(loose.getCount(), inventory.getMaxStackSize(favorite) - favorite.getCount());
				if (moved > 0 && !isInPlace(inventory, favorites, source) && ItemStack.isSameItemSameComponents(favorite, loose)) {
					inventory.setItem(slot, favorite.copyWithCount(favorite.getCount() + moved));
					inventory.setItem(source, loose.copyWithCount(loose.getCount() - moved));
				}
			}
		}
	}

	/**
	 * Whatever is in the way moves to a free main storage slot. Without a free one the
	 * favorite stays in the container: the player's items never go in there unasked.
	 */
	private static void takeMissingFavorites(Container container, Inventory inventory, FavoriteSlots favorites) {
		for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
			if (!isMissing(inventory, favorites, slot)) {
				continue;
			}
			int source = largestFavorite(container, 0, container.getContainerSize(), favorites, slot, false);
			if (source == NONE) {
				continue;
			}
			ItemStack displaced = inventory.getItem(slot);
			if (!displaced.isEmpty()) {
				int free = freeSlot(inventory, favorites);
				if (free == NONE) {
					continue;
				}
				inventory.setItem(free, displaced);
			}
			ItemStack offered = container.getItem(source);
			int limit = favorites.keepCount(slot);
			int moved = limit > 0 ? Math.min(limit, offered.getCount()) : offered.getCount();
			inventory.setItem(slot, offered.copyWithCount(moved));
			container.setItem(source, moved == offered.getCount() ? ItemStack.EMPTY
					: offered.copyWithCount(offered.getCount() - moved));
		}
	}

	private static boolean isMissing(Inventory inventory, FavoriteSlots favorites, int slot) {
		return favorites.favoriteItemId(slot) != null && !isInPlace(inventory, favorites, slot);
	}

	private static boolean isInPlace(Inventory inventory, FavoriteSlots favorites, int slot) {
		return PlayerFavorites.isProtected(favorites, slot, inventory.getItem(slot));
	}

	/**
	 * The biggest stack in the range that is the target slot's favorite.
	 *
	 * @param skipInPlace leave stacks that already are in their own favorite slot
	 */
	private static int largestFavorite(Container container, int from, int toExclusive, FavoriteSlots favorites,
			int target, boolean skipInPlace) {
		int best = NONE;
		for (int i = from; i < toExclusive; i++) {
			ItemStack stack = container.getItem(i);
			if (PlayerFavorites.isProtected(favorites, target, stack)
					&& !(skipInPlace && PlayerFavorites.isProtected(favorites, i, stack))
					&& (best == NONE || stack.getCount() > container.getItem(best).getCount())) {
				best = i;
			}
		}
		return best;
	}

	/** Prefers a slot that is not waiting for a favorite of its own. */
	private static int freeSlot(Inventory inventory, FavoriteSlots favorites) {
		int fallback = NONE;
		for (int i = Inventory.SELECTION_SIZE; i < Inventory.INVENTORY_SIZE; i++) {
			if (inventory.getItem(i).isEmpty()) {
				if (favorites.favoriteItemId(i) == null) {
					return i;
				}
				fallback = fallback == NONE ? i : fallback;
			}
		}
		return fallback;
	}
}
