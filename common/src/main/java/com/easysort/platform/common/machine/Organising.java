package com.easysort.platform.common.machine;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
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
		int moved = 0;
		List<ItemStack> done = new ArrayList<>();
		for (Container store : stores) {
			for (int slot = 0; slot < store.getContainerSize(); slot++) {
				ItemStack found = store.getItem(slot);
				if (moved >= limit) {
					return moved;
				}
				// Shulker boxes stay where their owner put them.
				if (found.isEmpty() || !found.getItem().canFitInsideContainerItems() || skip.test(found)
						|| done.stream().anyMatch(each -> ItemStack.isSameItemSameComponents(each, found))) {
					continue;
				}
				ItemStack kind = found.copyWithCount(1);
				done.add(kind);
				moved += gather(stores, kind, limit - moved);
			}
		}
		return moved;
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
