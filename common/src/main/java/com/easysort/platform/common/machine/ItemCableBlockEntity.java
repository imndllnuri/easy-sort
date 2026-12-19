package com.easysort.platform.common.machine;

import com.easysort.core.machine.CableRules;
import com.easysort.platform.common.machine.CableNetwork.End;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * The settings of a cable's six ends, and the work of its Pull ends. The mode of a side lives in
 * the block state, so the cable draws it and most cables never tick. The filter, priority and
 * split live here.
 */
public final class ItemCableBlockEntity extends BlockEntity {

	private final boolean[] only = new boolean[6];
	private final boolean[] exact = new boolean[6];
	private final int[] priority = new int[6];
	private final boolean[] split = new boolean[6];
	private final ItemStack[][] filter = new ItemStack[6][CableRules.FILTER_BOXES];
	private UUID owner;
	private int age;
	private CableLevels levels = new CableLevels(0, false);
	private List<End> ends = List.of();

	public ItemCableBlockEntity(BlockPos pos, BlockState state) {
		super(MachineContent.itemCableType, pos, state);
		Arrays.fill(only, true);
		for (ItemStack[] boxes : filter) {
			Arrays.fill(boxes, ItemStack.EMPTY);
		}
	}

	public void setOwner(UUID owner) {
		this.owner = owner;
		setChanged();
	}

	// The settings of one end.

	public boolean onlyThese(Direction side) {
		return only[side.ordinal()];
	}

	public void setOnlyThese(Direction side, boolean value) {
		only[side.ordinal()] = value;
		setChanged();
	}

	/** True when the filter compares everything about an item (enchantments, names), not only its kind. */
	public boolean exact(Direction side) {
		return exact[side.ordinal()];
	}

	public void setExact(Direction side, boolean value) {
		exact[side.ordinal()] = value;
		setChanged();
	}

	public int priority(Direction side) {
		return priority[side.ordinal()];
	}

	public void setPriority(Direction side, int value) {
		priority[side.ordinal()] = Math.max(0, Math.min(CableRules.MAX_PRIORITY, value));
		setChanged();
	}

	public boolean split(Direction side) {
		return split[side.ordinal()];
	}

	public void setSplit(Direction side, boolean value) {
		split[side.ordinal()] = value;
		setChanged();
	}

	public ItemStack filterBox(Direction side, int box) {
		return filter[side.ordinal()][box];
	}

	/** A picture only: a copy of one item, so the real item is never used up. */
	public void setFilterBox(Direction side, int box, ItemStack stack) {
		filter[side.ordinal()][box] = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
		setChanged();
	}

	/** Sets what an end does. Nothing happens where no container is joined. */
	public void setMode(Direction side, CableRules.Mode mode) {
		if (level == null || getBlockState().getValue(ItemCableBlock.side(side)) == ItemCableBlock.Side.NONE
				|| level.getBlockState(worldPosition.relative(side)).getBlock() instanceof ItemCableBlock) {
			return;
		}
		ItemCableBlock.Side value = switch (mode) {
			case PULL -> ItemCableBlock.Side.PULL;
			case PUSH -> ItemCableBlock.Side.PUSH;
			case OFF -> ItemCableBlock.Side.ARM;
		};
		level.setBlock(worldPosition, getBlockState().setValue(ItemCableBlock.side(side), value), 3);
		ends = List.of();
		Arrays.fill(statuses, null);
		setChanged();
	}

	private final CableStatus[] statuses = new CableStatus[6];
	private final long[] statusAt = new long[6];

	/** What this end reaches, looked at again at most once a second. Server only. */
	public CableStatus status(Direction side) {
		int i = side.ordinal();
		long now = level == null ? 0 : level.getGameTime();
		if (statuses[i] == null || now - statusAt[i] >= 20 || now < statusAt[i]) {
			statuses[i] = level == null ? new CableStatus(CableStatus.Kind.OFF, 0, 0) : CableNetwork.status(level, worldPosition, side);
			statusAt[i] = now;
		}
		return statuses[i];
	}

	public CableRules.Mode mode(Direction side) {
		return getBlockState().getValue(ItemCableBlock.side(side)).mode();
	}

	/** Whether the end's filter lets this item pass. Empty boxes are ignored. */
	boolean passes(Direction side, ItemStack stack) {
		boolean listed = false;
		boolean any = false;
		for (ItemStack box : filter[side.ordinal()]) {
			if (box.isEmpty()) {
				continue;
			}
			any = true;
			if (exact[side.ordinal()] ? ItemStack.isSameItemSameComponents(box, stack) : box.is(stack.getItem())) {
				listed = true;
			}
		}
		return !any || listed == only[side.ordinal()];
	}

	// The work.

	public void serverTick() {
		if (!(level instanceof ServerLevel server) || !ItemCableBlock.hasPull(getBlockState())) {
			return;
		}
		if (age % 20 == 0) {
			levels = CableLevels.of(server, owner);
			ends = CableNetwork.pushEnds(server, worldPosition, ((ItemCableBlock) getBlockState().getBlock()).tier().length());
		}
		age++;
		if (age % CableRules.interval(((ItemCableBlock) getBlockState().getBlock()).tier(), levels.speed()) != 0) {
			return;
		}
		for (Direction side : Direction.values()) {
			if (getBlockState().getValue(ItemCableBlock.side(side)) == ItemCableBlock.Side.PULL) {
				pull(server, side);
			}
		}
	}

	private void pull(ServerLevel server, Direction side) {
		BlockPos sourcePos = worldPosition.relative(side);
		ItemEnd source = ItemTransfer.open(server, sourcePos, side.getOpposite());
		if (source == null || ends.isEmpty()) {
			return;
		}
		int budget = CableRules.itemsPerMove(((ItemCableBlock) getBlockState().getBlock()).tier(), levels.stack());
		BlockPos home = ItemTransfer.same(server, sourcePos);
		List<End> order = new ArrayList<>(ends);
		order.sort(Comparator.comparingInt((End end) -> -priorityOf(server, end)).thenComparingInt(End::distance));

		for (ItemStack stack : source.stacks()) {
			if (stack.isEmpty() || !passes(side, stack)) {
				continue;
			}
			int count = Math.min(budget, stack.getCount());
			List<ItemEnd> targets = new ArrayList<>();
			List<Integer> room = new ArrayList<>();
			for (End end : order) {
				if (ItemTransfer.same(server, end.target()).equals(home)) {
					continue;
				}
				if (server.getBlockEntity(end.cable()) instanceof ItemCableBlockEntity there && !there.passes(end.side(), stack)) {
					continue;
				}
				ItemEnd target = ItemTransfer.open(server, end.target(), end.side().getOpposite());
				if (target == null) {
					continue;
				}
				int fits = target.room(stack, count);
				if (fits > 0) {
					targets.add(target);
					room.add(fits);
				}
			}
			if (targets.isEmpty()) {
				continue;
			}
			// Out of the source first, then in: if a storage gives less than it showed, nothing is made.
			ItemStack like = stack.copyWithCount(1);
			int taken = source.take(like, count);
			if (taken <= 0) {
				continue;
			}
			int[] capacities = room.stream().mapToInt(Integer::intValue).toArray();
			int[] parts = split(side) ? CableRules.share(taken, capacities) : CableRules.fillInOrder(taken, capacities);
			int inserted = 0;
			for (int i = 0; i < targets.size(); i++) {
				if (parts[i] > 0) {
					inserted += targets.get(i).put(like, parts[i]);
				}
			}
			// What no target took goes back; if even that does not fit, it lands in front of the cable end.
			int leftover = taken - inserted;
			if (leftover > 0) {
				leftover -= source.put(like, leftover);
				while (leftover > 0) {
					int drop = Math.min(leftover, like.getMaxStackSize());
					net.minecraft.world.Containers.dropItemStack(server, sourcePos.getX() + 0.5, sourcePos.getY() + 1.0,
							sourcePos.getZ() + 0.5, like.copyWithCount(drop));
					leftover -= drop;
				}
			}
			if (inserted > 0) {
				return;
			}
		}
	}

	private int priorityOf(ServerLevel server, End end) {
		return server.getBlockEntity(end.cable()) instanceof ItemCableBlockEntity there ? there.priority(end.side()) : 0;
	}

	// Saving.

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.storeNullable("owner", UUIDUtil.CODEC, owner);
		for (Direction side : Direction.values()) {
			int i = side.ordinal();
			ValueOutput end = output.child("end_" + i);
			end.putBoolean("only", only[i]);
			end.putBoolean("exact", exact[i]);
			end.putInt("priority", priority[i]);
			end.putBoolean("split", split[i]);
			var boxes = end.list("filter", ItemStack.OPTIONAL_CODEC);
			for (ItemStack box : filter[i]) {
				boxes.add(box);
			}
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		owner = input.read("owner", UUIDUtil.CODEC).orElse(null);
		for (Direction side : Direction.values()) {
			int i = side.ordinal();
			ValueInput end = input.childOrEmpty("end_" + i);
			only[i] = end.getBooleanOr("only", true);
			exact[i] = end.getBooleanOr("exact", false);
			priority[i] = end.getIntOr("priority", 0);
			split[i] = end.getBooleanOr("split", false);
			Arrays.fill(filter[i], ItemStack.EMPTY);
			int box = 0;
			for (ItemStack stack : end.listOrEmpty("filter", ItemStack.OPTIONAL_CODEC)) {
				if (box < CableRules.FILTER_BOXES) {
					filter[i][box++] = stack;
				}
			}
		}
		ends = List.of();
		age = 0;
	}
}
