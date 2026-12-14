package com.easysort.platform.common;

import com.easysort.core.config.SortConfig;
import com.easysort.core.model.SortableItem;
import com.easysort.core.sort.SortEngine;
import com.easysort.core.sort.SortKey;
import com.easysort.core.sort.SortResult;
import com.easysort.core.transfer.TransferEngine;
import com.easysort.core.transfer.TransferResult;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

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
		sort(container, fromSlot, toSlotExclusive, 0, config);
	}

	/**
	 * @param protectedSlots bit i set = slot i of the container is neither moved,
	 *     merged nor filled
	 */
	public static void sort(Container container, int fromSlot, int toSlotExclusive, long protectedSlots, SortConfig config) {
		Variants variants = new Variants();
		int[] slots = slots(fromSlot, toSlotExclusive, protectedSlots);

		SortResult result = SortEngine.sort(toSortableItems(container, slots, variants), config);

		writeBack(container, slots, result.items(), variants);
	}

	/**
	 * Sorts only the 27 main storage slots - never the hotbar (reordering it mid-use
	 * would be jarring/dangerous, e.g. moving your held tool) and never armor/offhand,
	 * which sit past index INVENTORY_SIZE.
	 */
	public static void sortPlayerInventory(Inventory inventory, SortKey primarySortKey, long protectedSlots) {
		sort(inventory, Inventory.SELECTION_SIZE, Inventory.INVENTORY_SIZE, protectedSlots, SortConfig.withPrimary(primarySortKey));
	}

	/**
	 * Moves everything in [sourceFrom, sourceToExclusive) of {@code source}
	 * that {@code destination} already contains into destination. See
	 * {@link TransferEngine#quickStack}.
	 *
	 * @return how many items moved
	 */
	public static int quickStack(Container source, int sourceFrom, int sourceToExclusive, Container destination) {
		return quickStack(source, sourceFrom, sourceToExclusive, 0, destination);
	}

	/**
	 * @param protectedSourceSlots bit i set = nothing is taken from slot i of source
	 * @return how many items moved
	 */
	public static int quickStack(Container source, int sourceFrom, int sourceToExclusive, long protectedSourceSlots,
			Container destination) {
		Variants variants = new Variants();
		int[] sourceSlots = slots(sourceFrom, sourceToExclusive, protectedSourceSlots);
		int[] destinationSlots = slots(0, destination.getContainerSize(), 0);
		List<SortableItem> sourceItems = toSortableItems(source, sourceSlots, variants);
		List<SortableItem> destinationItems = toSortableItems(destination, destinationSlots, variants);

		TransferResult result = TransferEngine.quickStack(sourceItems, destinationItems);

		writeBack(source, sourceSlots, result.source(), variants);
		writeBack(destination, destinationSlots, result.destination(), variants);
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
		int[] sourceSlots = slots(0, source.getContainerSize(), 0);
		int[] destinationSlots = slots(destinationFrom, destinationToExclusive, 0);
		List<SortableItem> sourceItems = toSortableItems(source, sourceSlots, variants);
		List<SortableItem> destinationItems = toSortableItems(destination, destinationSlots, variants);

		TransferResult result = TransferEngine.restock(sourceItems, destinationItems);

		writeBack(source, sourceSlots, result.source(), variants);
		writeBack(destination, destinationSlots, result.destination(), variants);
		return result.itemsMoved();
	}

	/** The slots to work on, in order. Protected ones are left out, so nothing can read or write them. */
	private static int[] slots(int fromSlot, int toSlotExclusive, long protectedSlots) {
		return IntStream.range(fromSlot, toSlotExclusive)
				.filter(slot -> slot >= Long.SIZE || (protectedSlots & (1L << slot)) == 0)
				.toArray();
	}

	private static List<SortableItem> toSortableItems(Container container, int[] slots, Variants variants) {
		List<SortableItem> items = new ArrayList<>(slots.length);
		for (int i = 0; i < slots.length; i++) {
			ItemStack stack = container.getItem(slots[i]);
			if (stack.isEmpty()) {
				items.add(null);
				continue;
			}
			String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
			long variantKey = variants.keyOf(stack);
			items.add(new SortableItem(itemId, stack.getHoverName().getString(), stack.getCount(),
					container.getMaxStackSize(stack), i, variantKey));
		}
		return items;
	}

	private static void writeBack(Container container, int[] slots, List<SortableItem> items, Variants variants) {
		for (int i = 0; i < slots.length; i++) {
			int slotIndex = slots[i];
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
