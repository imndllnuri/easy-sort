package com.easysort.platform.common.machine;

import net.minecraft.world.Container;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Part of a bigger container, shown as one of its own. */
record ChestPage(Container whole, int first, int size) implements Container {

	@Override
	public int getContainerSize() {
		return size;
	}

	@Override
	public boolean isEmpty() {
		for (int slot = 0; slot < size; slot++) {
			if (!getItem(slot).isEmpty()) {
				return false;
			}
		}
		return true;
	}

	@Override
	public ItemStack getItem(int slot) {
		return whole.getItem(first + slot);
	}

	@Override
	public ItemStack removeItem(int slot, int count) {
		return whole.removeItem(first + slot, count);
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		return whole.removeItemNoUpdate(first + slot);
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		whole.setItem(first + slot, stack);
	}

	@Override
	public void setChanged() {
		whole.setChanged();
	}

	@Override
	public void startOpen(ContainerUser user) {
		whole.startOpen(user);
	}

	@Override
	public void stopOpen(ContainerUser user) {
		whole.stopOpen(user);
	}

	@Override
	public boolean stillValid(Player player) {
		return whole.stillValid(player);
	}

	@Override
	public void clearContent() {
		for (int slot = 0; slot < size; slot++) {
			setItem(slot, ItemStack.EMPTY);
		}
	}
}
