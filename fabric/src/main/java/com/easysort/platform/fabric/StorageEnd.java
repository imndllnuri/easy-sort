package com.easysort.platform.fabric;

import com.easysort.platform.common.machine.ItemEnd;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Another mod's item storage, as an end of an item cable, through the Fabric Transfer API. */
final class StorageEnd implements ItemEnd {

	private final Storage<ItemVariant> storage;

	StorageEnd(Storage<ItemVariant> storage) {
		this.storage = storage;
	}

	@Override
	public List<ItemStack> stacks() {
		List<ItemStack> stacks = new ArrayList<>();
		if (!storage.supportsExtraction()) {
			return stacks;
		}
		try (Transaction transaction = Transaction.openOuter()) {
			for (StorageView<ItemVariant> view : storage) {
				if (!view.isResourceBlank() && view.getAmount() > 0) {
					stacks.add(view.getResource().toStack((int) Math.min(view.getAmount(), Integer.MAX_VALUE)));
				}
			}
		}
		return stacks;
	}

	@Override
	public int take(ItemStack like, int amount) {
		if (!storage.supportsExtraction()) {
			return 0;
		}
		try (Transaction transaction = Transaction.openOuter()) {
			int taken = (int) storage.extract(ItemVariant.of(like), amount, transaction);
			transaction.commit();
			return taken;
		}
	}

	@Override
	public int room(ItemStack like, int limit) {
		if (!storage.supportsInsertion()) {
			return 0;
		}
		// Asked, then rolled back: leaving the transaction without commit changes nothing.
		try (Transaction transaction = Transaction.openOuter()) {
			return (int) storage.insert(ItemVariant.of(like), limit, transaction);
		}
	}

	@Override
	public int put(ItemStack like, int amount) {
		if (!storage.supportsInsertion()) {
			return 0;
		}
		try (Transaction transaction = Transaction.openOuter()) {
			int put = (int) storage.insert(ItemVariant.of(like), amount, transaction);
			transaction.commit();
			return put;
		}
	}
}
