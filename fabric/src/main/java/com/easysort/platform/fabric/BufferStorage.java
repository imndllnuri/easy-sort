package com.easysort.platform.fabric;

import com.easysort.core.energy.EnergyBuffer;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.world.level.block.entity.BlockEntity;
import team.reborn.energy.api.EnergyStorage;

/** One of our buffers as other mods see it, on Fabric. */
final class BufferStorage extends SnapshotParticipant<Integer> implements EnergyStorage {

	private final BlockEntity owner;
	private final EnergyBuffer buffer;
	private final boolean takes;

	BufferStorage(BlockEntity owner, EnergyBuffer buffer, boolean takes) {
		this.owner = owner;
		this.buffer = buffer;
		this.takes = takes;
	}

	@Override
	public boolean supportsInsertion() {
		return takes;
	}

	@Override
	public boolean supportsExtraction() {
		return !takes;
	}

	@Override
	public long insert(long amount, TransactionContext transaction) {
		if (!takes || amount <= 0 || buffer.space() == 0) {
			return 0;
		}
		updateSnapshots(transaction);
		return buffer.receive((int) Math.min(amount, Integer.MAX_VALUE));
	}

	@Override
	public long extract(long amount, TransactionContext transaction) {
		if (takes || amount <= 0 || buffer.amount() == 0) {
			return 0;
		}
		updateSnapshots(transaction);
		return buffer.extract((int) Math.min(amount, Integer.MAX_VALUE));
	}

	@Override
	public long getAmount() {
		return buffer.amount();
	}

	@Override
	public long getCapacity() {
		return buffer.capacity();
	}

	@Override
	protected Integer createSnapshot() {
		return buffer.amount();
	}

	@Override
	protected void readSnapshot(Integer snapshot) {
		buffer.set(snapshot);
	}

	@Override
	protected void onFinalCommit() {
		owner.setChanged();
	}
}
