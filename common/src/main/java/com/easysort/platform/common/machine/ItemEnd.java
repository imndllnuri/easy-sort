package com.easysort.platform.common.machine;

import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Whatever is on the far side of a cable end that holds items, seen through one face of it: a
 * vanilla container, or another mod's storage reached through the loader's own item API.
 */
public interface ItemEnd {

	/** What may be taken out through this face, a stack for each slot or kind. Copies: changing them changes nothing. */
	List<ItemStack> stacks();

	/** Takes up to {@code amount} of this item (same kind and components) out. @return how many came out */
	int take(ItemStack like, int amount);

	/** How many of this item would fit, counting no more than {@code limit}. Nothing is changed. */
	int room(ItemStack like, int limit);

	/** Puts up to {@code amount} of this item in. @return how many went in */
	int put(ItemStack like, int amount);
}
