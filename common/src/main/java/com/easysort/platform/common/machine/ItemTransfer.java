package com.easysort.platform.common.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Moving items in and out of vanilla containers through one face of them, with the same side
 * rules a hopper follows (a furnace takes input on top and gives output from below).
 */
final class ItemTransfer {

	private ItemTransfer() {
	}

	/** Null when there is nothing that holds items, it is not loaded, or it is locked. */
	static ItemEnd open(Level level, BlockPos pos, Direction face) {
		if (!level.isLoaded(pos)) {
			return null;
		}
		BlockState state = level.getBlockState(pos);
		BlockEntity entity = level.getBlockEntity(pos);
		if (state.getBlock() instanceof ChestBlock chest && entity != null) {
			return Stores.usable(entity) ? new ContainerEnd(ChestBlock.getContainer(chest, state, level, pos, true), face) : null;
		}
		if (entity instanceof Container container) {
			return entity instanceof BaseContainerBlockEntity && !Stores.usable(entity) ? null : new ContainerEnd(container, face);
		}
		// Anything else that other mods expose as item storage.
		return MachineContent.foreignItems.open(level, pos, face);
	}

	/** True when something there holds items. {@code face} is the face of that block the cable touches. */
	static boolean holdsItems(net.minecraft.world.level.LevelReader level, BlockPos pos, Direction face) {
		if (level.getBlockEntity(pos) instanceof Container) {
			return true;
		}
		return level instanceof Level world && world.isLoaded(pos) && MachineContent.foreignItems.open(world, pos, face) != null;
	}

	/** One position for both halves of a double chest, so two ends on one chest are known to be the same. */
	static BlockPos same(Level level, BlockPos pos) {
		return Stores.canonical(level, pos);
	}

	private static int[] slots(Container container, Direction face) {
		if (container instanceof WorldlyContainer worldly) {
			return worldly.getSlotsForFace(face);
		}
		int[] all = new int[container.getContainerSize()];
		for (int i = 0; i < all.length; i++) {
			all[i] = i;
		}
		return all;
	}

	/** The slots whose items may be taken out through this face. */
	static int[] takeable(Container container, Direction face) {
		return slots(container, face);
	}

	static boolean canTake(Container container, int slot, ItemStack stack, Direction face) {
		return !stack.isEmpty() && (!(container instanceof WorldlyContainer worldly) || worldly.canTakeItemThroughFace(slot, stack, face));
	}

	private static boolean canPut(Container container, int slot, ItemStack stack, Direction face) {
		return container.canPlaceItem(slot, stack)
				&& (!(container instanceof WorldlyContainer worldly) || worldly.canPlaceItemThroughFace(slot, stack, face));
	}

	/** How many of this item fit through the face. Nothing is changed. */
	static int room(Container container, Direction face, ItemStack like) {
		int room = 0;
		for (int slot : slots(container, face)) {
			ItemStack there = container.getItem(slot);
			if (!canPut(container, slot, like, face)) {
				continue;
			}
			if (there.isEmpty()) {
				room += container.getMaxStackSize(like);
			} else if (ItemStack.isSameItemSameComponents(there, like)) {
				room += Math.max(0, Math.min(container.getMaxStackSize(like), there.getMaxStackSize()) - there.getCount());
			}
		}
		return room;
	}

	/**
	 * Puts up to {@code amount} of the item in: onto equal stacks first, then into empty slots.
	 *
	 * @return how many went in
	 */
	static int insert(Container container, Direction face, ItemStack like, int amount) {
		int left = amount;
		for (int pass = 0; pass < 2 && left > 0; pass++) {
			for (int slot : slots(container, face)) {
				if (left <= 0) {
					break;
				}
				ItemStack there = container.getItem(slot);
				boolean fits = pass == 0 ? !there.isEmpty() && ItemStack.isSameItemSameComponents(there, like) : there.isEmpty();
				if (!fits || !canPut(container, slot, like, face)) {
					continue;
				}
				int most = Math.min(container.getMaxStackSize(like), like.getMaxStackSize());
				int put = Math.min(left, most - there.getCount());
				if (put <= 0) {
					continue;
				}
				if (there.isEmpty()) {
					ItemStack added = like.copyWithCount(put);
					container.setItem(slot, added);
				} else {
					there.grow(put);
				}
				left -= put;
			}
		}
		int moved = amount - left;
		if (moved > 0) {
			container.setChanged();
		}
		return moved;
	}

	/** Takes exactly this many out of a slot. Only call with what was counted as inserted. */
	static void remove(Container container, int slot, int amount) {
		container.getItem(slot).shrink(amount);
		if (container.getItem(slot).isEmpty()) {
			container.setItem(slot, ItemStack.EMPTY);
		}
		container.setChanged();
	}

	/** A vanilla container, through one face. */
	private static final class ContainerEnd implements ItemEnd {
		private final Container container;
		private final Direction face;

		ContainerEnd(Container container, Direction face) {
			this.container = container;
			this.face = face;
		}

		@Override
		public java.util.List<ItemStack> stacks() {
			java.util.List<ItemStack> stacks = new java.util.ArrayList<>();
			for (int slot : takeable(container, face)) {
				ItemStack stack = container.getItem(slot);
				if (!stack.isEmpty() && canTake(container, slot, stack, face)) {
					stacks.add(stack.copy());
				}
			}
			return stacks;
		}

		@Override
		public int take(ItemStack like, int amount) {
			int left = amount;
			for (int slot : takeable(container, face)) {
				ItemStack there = container.getItem(slot);
				if (left <= 0) {
					break;
				}
				if (there.isEmpty() || !ItemStack.isSameItemSameComponents(there, like) || !canTake(container, slot, there, face)) {
					continue;
				}
				int took = Math.min(left, there.getCount());
				remove(container, slot, took);
				left -= took;
			}
			return amount - left;
		}

		@Override
		public int room(ItemStack like, int limit) {
			return Math.min(limit, ItemTransfer.room(container, face, like));
		}

		@Override
		public int put(ItemStack like, int amount) {
			return insert(container, face, like, amount);
		}
	}
}
