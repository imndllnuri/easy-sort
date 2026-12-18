package com.easysort.platform.common.machine;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/** Brings equal items together: each goes to the container that has the most of it. */
public final class Organising {

	private Organising() {
	}

	/**
	 * @param stores nearest first, which settles a tie
	 * @param skip items to leave where they are
	 * @param limit the most stacks to move
	 * @return how many stacks moved
	 */
	public static int run(List<Container> stores, Predicate<ItemStack> skip, int limit) {
		// Only an item that is in two or more places needs any work.
		Map<Kind, Integer> places = new LinkedHashMap<>();
		for (Container store : stores) {
			Set<Kind> here = new HashSet<>();
			for (int slot = 0; slot < store.getContainerSize(); slot++) {
				ItemStack found = store.getItem(slot);
				// Shulker boxes stay where their owner put them.
				if (!found.isEmpty() && found.getItem().canFitInsideContainerItems() && !skip.test(found)) {
					here.add(new Kind(found.copyWithCount(1)));
				}
			}
			here.forEach(kind -> places.merge(kind, 1, Integer::sum));
		}
		int moved = 0;
		for (var entry : places.entrySet()) {
			if (moved >= limit) {
				break;
			}
			if (entry.getValue() > 1) {
				moved += gather(stores, entry.getKey().stack(), limit - moved);
			}
		}
		return moved;
	}

	/** Equal when the item and everything written on it are. */
	private record Kind(ItemStack stack) {

		@Override
		public boolean equals(Object other) {
			return other instanceof Kind kind && ItemStack.isSameItemSameComponents(stack, kind.stack);
		}

		@Override
		public int hashCode() {
			return ItemStack.hashItemAndComponents(stack);
		}
	}

	private static int gather(List<Container> stores, ItemStack kind, int limit) {
		Container home = null;
		int most = 0;
		for (Container store : stores) {
			int count = 0;
			for (int slot = 0; slot < store.getContainerSize(); slot++) {
				ItemStack stack = store.getItem(slot);
				count += ItemStack.isSameItemSameComponents(stack, kind) ? stack.getCount() : 0;
			}
			if (count > most) {
				most = count;
				home = store;
			}
		}
		int moved = 0;
		for (Container store : stores) {
			if (store == home) {
				continue;
			}
			for (int slot = 0; slot < store.getContainerSize() && moved < limit; slot++) {
				if (ItemStack.isSameItemSameComponents(store.getItem(slot), kind) && Stores.move(store, slot, home) > 0) {
					moved++;
				}
			}
		}
		return moved;
	}
}
