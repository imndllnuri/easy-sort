package com.easysort.platform.common;

import com.easysort.core.config.SortConfig;
import com.easysort.core.model.SortableItem;
import com.easysort.core.sort.SortEngine;
import com.easysort.core.sort.SortResult;
import com.easysort.core.transfer.TransferEngine;
import com.easysort.core.transfer.TransferResult;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Bridges a live vanilla {@link Container} to {@code core.sort}/{@code core.transfer}
 * and back. Pure vanilla Minecraft API (no Fabric imports) - this is expected
 * to be identical under a future NeoForge module, since Container is a
 * vanilla type.
 */
public final class ContainerAdapter {

	private ContainerAdapter() {
	}

	public static void sort(Container container, SortConfig config) {
		sort(container, 0, container.getContainerSize(), config);
	}

	/**
	 * Sorts only slots [fromSlot, toSlotExclusive) of the container, leaving
	 * everything outside that range untouched. Needed for the player's own
	 * Inventory: its Container view exposes armor/offhand past index
	 * Inventory.INVENTORY_SIZE, and those must never be reordered into the
	 * main inventory grid.
	 */
	public static void sort(Container container, int fromSlot, int toSlotExclusive, SortConfig config) {
		Variants variants = new Variants();
		List<SortableItem> slots = toSortableItems(container, fromSlot, toSlotExclusive, variants);

		SortResult result = SortEngine.sort(slots, config);

		writeBack(container, fromSlot, toSlotExclusive, result.items(), variants);
	}

	/**
	 * Moves everything in [sourceFrom, sourceToExclusive) of {@code source}
	 * that {@code destination} already contains into destination. See
	 * {@link TransferEngine#quickStack}.
	 *
	 * @return how many items moved
	 */
	public static int quickStack(Container source, int sourceFrom, int sourceToExclusive, Container destination) {
		Variants variants = new Variants();
		List<SortableItem> sourceItems = toSortableItems(source, sourceFrom, sourceToExclusive, variants);
		List<SortableItem> destinationItems = toSortableItems(destination, 0, destination.getContainerSize(), variants);

		TransferResult result = TransferEngine.quickStack(sourceItems, destinationItems);

		writeBack(source, sourceFrom, sourceToExclusive, result.source(), variants);
		writeBack(destination, 0, destination.getContainerSize(), result.destination(), variants);
		return result.itemsMoved();
	}

	/**
	 * Tops up destination's existing partial stacks in
	 * [destinationFrom, destinationToExclusive) from {@code source}. See
	 * {@link TransferEngine#restock}.
	 *
	 * @return how many items moved
	 */
	public static int restock(Container source, Container destination, int destinationFrom, int destinationToExclusive) {
		Variants variants = new Variants();
		List<SortableItem> sourceItems = toSortableItems(source, 0, source.getContainerSize(), variants);
		List<SortableItem> destinationItems = toSortableItems(destination, destinationFrom, destinationToExclusive, variants);

		TransferResult result = TransferEngine.restock(sourceItems, destinationItems);

		writeBack(source, 0, source.getContainerSize(), result.source(), variants);
		writeBack(destination, destinationFrom, destinationToExclusive, result.destination(), variants);
		return result.itemsMoved();
	}

	private static List<SortableItem> toSortableItems(Container container, int fromSlot, int toSlotExclusive,
			Variants variants) {
		List<SortableItem> slots = new ArrayList<>(toSlotExclusive - fromSlot);
		for (int i = fromSlot; i < toSlotExclusive; i++) {
			ItemStack stack = container.getItem(i);
			if (stack.isEmpty()) {
				slots.add(null);
				continue;
			}
			String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
			long variantKey = variants.keyOf(stack);
			slots.add(new SortableItem(itemId, stack.getHoverName().getString(), stack.getCount(),
					container.getMaxStackSize(stack), i - fromSlot, variantKey));
		}
		return slots;
	}

	private static void writeBack(Container container, int fromSlot, int toSlotExclusive, List<SortableItem> items,
			Variants variants) {
		int rangeSize = toSlotExclusive - fromSlot;
		for (int i = 0; i < rangeSize; i++) {
			int slotIndex = fromSlot + i;
			SortableItem item = i < items.size() ? items.get(i) : null;
			if (item == null) {
				container.setItem(slotIndex, ItemStack.EMPTY);
			} else {
				container.setItem(slotIndex, variants.templateOf(item.variantKey()).copyWithCount(item.count()));
			}
		}
		container.setChanged();
	}

	/**
	 * Hands out one key per distinct item + components, by real equality. Never
	 * use a hash as the key: different components can share one (names "Aa" and
	 * "BB" do), and writeBack would then overwrite one item with a copy of the
	 * other. Keys only mean something within one instance, so a transfer must
	 * share a single instance between its source and destination.
	 */
	private static final class Variants {
		private final List<ItemStack> templates = new ArrayList<>();

		// Linear scan is fine: bounded by the slot count of two containers.
		long keyOf(ItemStack stack) {
			for (int i = 0; i < templates.size(); i++) {
				if (ItemStack.isSameItemSameComponents(templates.get(i), stack)) {
					return i;
				}
			}
			templates.add(stack);
			return templates.size() - 1;
		}

		ItemStack templateOf(long key) {
			return templates.get((int) key);
		}
	}
}
