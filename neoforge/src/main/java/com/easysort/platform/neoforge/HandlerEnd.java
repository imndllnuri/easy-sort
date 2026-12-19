package com.easysort.platform.neoforge;

import com.easysort.platform.common.machine.ItemEnd;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.ArrayList;
import java.util.List;

/** Another mod's item storage, as an end of an item cable, through NeoForge's item capability. */
final class HandlerEnd implements ItemEnd {

	private final ResourceHandler<ItemResource> handler;

	HandlerEnd(ResourceHandler<ItemResource> handler) {
		this.handler = handler;
	}

	@Override
	public List<ItemStack> stacks() {
		List<ItemStack> stacks = new ArrayList<>();
		for (int slot = 0; slot < handler.size(); slot++) {
			ItemResource resource = handler.getResource(slot);
			int amount = handler.getAmountAsInt(slot);
			if (!resource.isEmpty() && amount > 0) {
				stacks.add(resource.toStack(amount));
			}
		}
		return stacks;
	}

	@Override
	public int take(ItemStack like, int amount) {
		try (Transaction transaction = Transaction.openRoot()) {
			int taken = handler.extract(ItemResource.of(like), amount, transaction);
			transaction.commit();
			return taken;
		}
	}

	@Override
	public int room(ItemStack like, int limit) {
		// Asked, then rolled back: leaving the transaction without commit changes nothing.
		try (Transaction transaction = Transaction.openRoot()) {
			return handler.insert(ItemResource.of(like), limit, transaction);
		}
	}

	@Override
	public int put(ItemStack like, int amount) {
		try (Transaction transaction = Transaction.openRoot()) {
			int put = handler.insert(ItemResource.of(like), amount, transaction);
			transaction.commit();
			return put;
		}
	}
}
