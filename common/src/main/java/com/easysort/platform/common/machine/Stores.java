package com.easysort.platform.common.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;

/** The chests, barrels and shulker boxes that machines may work with. */
public final class Stores {

	private Stores() {
	}

	public static boolean isStore(Level level, BlockPos pos) {
		var block = level.getBlockState(pos).getBlock();
		return block instanceof ChestBlock || block instanceof BarrelBlock || block instanceof ShulkerBoxBlock;
	}

	/** One position for a double chest, whichever half is asked about. */
	public static BlockPos canonical(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
			BlockPos other = pos.relative(ChestBlock.getConnectedDirection(state));
			return other.compareTo(pos) < 0 ? other : pos;
		}
		return pos;
	}

	/** Null when it is not there, not loaded, locked or still waiting for its loot. */
	public static Container open(Level level, BlockPos pos) {
		if (!level.isLoaded(pos) || !isStore(level, pos)) {
			return null;
		}
		BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof ChestBlock chest) {
			if (!usable(level.getBlockEntity(pos))) {
				return null;
			}
			if (state.getValue(ChestBlock.TYPE) != ChestType.SINGLE
					&& !usable(level.getBlockEntity(pos.relative(ChestBlock.getConnectedDirection(state))))) {
				return null;
			}
			return ChestBlock.getContainer(chest, state, level, pos, true);
		}
		BlockEntity entity = level.getBlockEntity(pos);
		return usable(entity) && entity instanceof Container container ? container : null;
	}

	private static boolean usable(BlockEntity entity) {
		return entity instanceof BaseContainerBlockEntity container && !container.isLocked()
				&& !(entity instanceof RandomizableContainer random && random.getLootTable() != null);
	}

	/** Whether any stack in it is exactly this item. */
	public static boolean holds(Container container, ItemStack like) {
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			if (ItemStack.isSameItemSameComponents(container.getItem(slot), like)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Moves as much of one slot as fits: onto equal stacks first, then into empty slots.
	 *
	 * @return how many items moved
	 */
	public static int move(Container from, int slot, Container to) {
		ItemStack stack = from.getItem(slot);
		int before = stack.getCount();
		for (int pass = 0; pass < 2; pass++) {
			for (int target = 0; target < to.getContainerSize() && !stack.isEmpty(); target++) {
				ItemStack there = to.getItem(target);
				boolean fits = pass == 0 ? !there.isEmpty() && ItemStack.isSameItemSameComponents(there, stack) : there.isEmpty();
				if (!fits || !to.canPlaceItem(target, stack)) {
					continue;
				}
				int room = to.getMaxStackSize(stack) - there.getCount();
				int amount = Math.min(room, stack.getCount());
				if (amount <= 0) {
					continue;
				}
				if (there.isEmpty()) {
					to.setItem(target, stack.split(amount));
				} else {
					there.grow(amount);
					stack.shrink(amount);
				}
			}
		}
		int moved = before - stack.getCount();
		if (moved > 0) {
			if (stack.isEmpty()) {
				from.setItem(slot, ItemStack.EMPTY);
			}
			from.setChanged();
			to.setChanged();
		}
		return moved;
	}
}
