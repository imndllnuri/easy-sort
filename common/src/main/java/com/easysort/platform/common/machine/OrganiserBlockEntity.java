package com.easysort.platform.common.machine;

import com.easysort.core.energy.EnergyBuffer;
import com.easysort.core.machine.MachineRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Once a second, brings equal items in its linked chests together, for power. */
public final class OrganiserBlockEntity extends BlockEntity implements PowerHolder, AreaShown {

	private List<PowerNetwork.Source> sources = List.of();
	private final EnergyBuffer power = new EnergyBuffer(MachineRules.organiserCapacity());
	private final List<BlockPos> links = new ArrayList<>();
	/** Pictures of the items to leave alone, not real items. */
	final SimpleContainer ignored = new SimpleContainer(MachineRules.IGNORE_SLOTS) {
		@Override
		public void setChanged() {
			super.setChanged();
			OrganiserBlockEntity.this.setChanged();
		}
	};
	private boolean working = true;
	private int age;
	private boolean shown;

	final ContainerData data = new ContainerData() {
		@Override
		public int get(int index) {
			return switch (index) {
				case 0 -> power.amount();
				case 1 -> working ? 1 : 0;
				case 2 -> links.size();
				default -> shown ? 1 : 0;
			};
		}

		@Override
		public void set(int index, int value) {
		}

		@Override
		public int getCount() {
			return 4;
		}
	};

	public OrganiserBlockEntity(BlockPos pos, BlockState state) {
		super(MachineContent.organiserType, pos, state);
	}

	public List<BlockPos> links() {
		return List.copyOf(links);
	}

	public void toggle() {
		working = !working;
		setChanged();
	}

	public void clearLinks() {
		links.clear();
		sync();
	}

	public enum Linked {
		ADDED, REMOVED, TOO_FAR, FULL
	}

	/** Adds a chest, or takes it away again if it was linked. */
	public Linked link(BlockPos chest) {
		BlockPos pos = Stores.canonical(level, chest);
		Linked result;
		if (links.remove(pos)) {
			result = Linked.REMOVED;
		} else if (pos.distChessboard(worldPosition) > MachineRules.linkRange()) {
			return Linked.TOO_FAR;
		} else if (links.size() >= MachineRules.maxLinks()) {
			return Linked.FULL;
		} else {
			links.add(pos);
			result = Linked.ADDED;
		}
		sync();
		return result;
	}

	public void serverTick() {
		if (age % 20 == 0) {
			sources = PowerNetwork.walk(level, worldPosition).sources();
		}
		// Power from other mods' generators and batteries, through cables or touching.
		if (!sources.isEmpty() && power.space() > 0) {
			int before = power.amount();
			PowerNetwork.draw(level, sources, power);
			if (power.amount() != before) {
				setChanged();
			}
		}
		if (age++ % 20 == 0) {
			organise();
		}
	}

	/** One pass, as far as the power lasts. */
	public void organise() {
		// A link to a chest that was broken is forgotten.
		if (links.removeIf(pos -> level.isLoaded(pos) && !Stores.isStore(level, pos))) {
			sync();
		}
		int affordable = Math.min(MachineRules.stacksPerRun(), power.amount() / MachineRules.powerPerStack());
		if (!working || affordable == 0) {
			return;
		}
		List<BlockPos> nearest = new ArrayList<>(links.stream().map(pos -> Stores.canonical(level, pos)).distinct().toList());
		nearest.sort(Comparator.comparingDouble((BlockPos pos) -> pos.distSqr(worldPosition)));
		List<Container> stores = nearest.stream().map(pos -> Stores.open(level, pos)).filter(java.util.Objects::nonNull).toList();
		int moved = Organising.run(stores, this::ignores, affordable);
		if (moved > 0) {
			power.extract(moved * MachineRules.powerPerStack());
			setChanged();
		}
	}

	private boolean ignores(ItemStack stack) {
		return ignored.getItems().stream().anyMatch(each -> each.is(stack.getItem()));
	}

	@Override
	public EnergyBuffer power() {
		return power;
	}

	@Override
	public boolean takesPower() {
		return true;
	}

	@Override
	public boolean shown() {
		return shown;
	}

	@Override
	public void toggleShown() {
		shown = !shown;
		sync();
	}

	private void sync() {
		setChanged();
		if (level != null) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
		}
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		CompoundTag tag = new CompoundTag();
		tag.putBoolean("shown", shown);
		tag.store("links", BlockPos.CODEC.listOf(), links());
		return tag;
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putBoolean("shown", shown);
		output.putInt("power", power.amount());
		output.putBoolean("working", working);
		var saved = output.list("links", BlockPos.CODEC);
		links.forEach(saved::add);
		ContainerHelper.saveAllItems(output.child("ignored"), ignored.getItems());
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		shown = input.getBooleanOr("shown", false);
		power.set(input.getIntOr("power", 0));
		working = input.getBooleanOr("working", true);
		links.clear();
		input.listOrEmpty("links", BlockPos.CODEC).forEach(links::add);
		NonNullList<ItemStack> list = ignored.getItems();
		list.clear();
		input.child("ignored").ifPresent(child -> ContainerHelper.loadAllItems(child, list));
	}
}
