package com.easysort.platform.neoforge;

import com.easysort.core.energy.EnergyBuffer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** One of our buffers as other mods see it, on NeoForge. */
final class BufferHandler extends SnapshotJournal<Integer> implements EnergyHandler {

	private final BlockEntity owner;
	private final EnergyBuffer buffer;
	private final boolean takes;

	BufferHandler(BlockEntity owner, EnergyBuffer buffer, boolean takes) {
		this.owner = owner;
		this.buffer = buffer;
		this.takes = takes;
	}

	@Override
	public int insert(int amount, TransactionContext transaction) {
		if (!takes || amount <= 0 || buffer.space() == 0) {
			return 0;
		}
		updateSnapshots(transaction);
		return buffer.receive(amount);
	}

	@Override
	public int extract(int amount, TransactionContext transaction) {
		if (takes || amount <= 0 || buffer.amount() == 0) {
			return 0;
		}
		updateSnapshots(transaction);
		return buffer.extract(amount);
	}

	@Override
	public long getAmountAsLong() {
		return buffer.amount();
	}

	@Override
	public long getCapacityAsLong() {
		return buffer.capacity();
	}

	@Override
	protected Integer createSnapshot() {
		return buffer.amount();
	}

	@Override
	protected void revertToSnapshot(Integer snapshot) {
		buffer.set(snapshot);
	}

	@Override
	protected void onRootCommit(Integer original) {
		owner.setChanged();
	}
}
