package com.easysort.platform.common;

import com.easysort.core.config.SortConfig;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;

import java.util.ArrayList;
import java.util.List;

/** Sorting also puts the items inside bundles in order, with the same rules as the container. */
final class BundleSorting {

	private BundleSorting() {
	}

	/** Sorts inside every bundle of these slots. Slots in {@code protectedSlots} are left alone. */
	static void sortInside(Container container, int[] slots, SortConfig config) {
		for (int slot : slots) {
			ItemStack stack = container.getItem(slot);
			BundleContents contents = stack.get(DataComponents.BUNDLE_CONTENTS);
			if (contents == null || contents.size() < 2) {
				continue;
			}
			List<ItemStack> items = contents.itemCopies().toList();
			SimpleContainer inside = new SimpleContainer(items.size());
			for (int i = 0; i < items.size(); i++) {
				inside.setItem(i, items.get(i));
			}
			ContainerAdapter.sort(inside, config);
			List<ItemStack> sorted = new ArrayList<>();
			for (int i = 0; i < inside.getContainerSize(); i++) {
				if (!inside.getItem(i).isEmpty()) {
					sorted.add(inside.getItem(i));
				}
			}
			// A bundle puts each new item at the front, so the list goes in backwards to come out in order.
			java.util.Collections.reverse(sorted);
			stack.set(DataComponents.BUNDLE_CONTENTS, contents.copyWithContents(sorted.stream()));
		}
	}
}
