package com.easysort.platform.common.machine;

import com.easysort.core.energy.EnergyBuffer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.List;

/** Burns coal or charcoal into power and sends it out. */
public final class GeneratorBlockEntity extends BaseContainerBlockEntity implements PowerHolder, AreaShown {

	public static final int CAPACITY = 10_000;
	public static final int PER_TICK = 20;
	public static final int BURN_TICKS = 1600;
	public static final int MAX_OUT = 200;

	private final EnergyBuffer power = new EnergyBuffer(CAPACITY);
	private NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
	private int burnLeft;
	private List<PowerNetwork.Target> targets = List.of();
	private int age;
	private boolean shown;
	// Ticks without burning; the light waits this long, so it does not flicker.
	private int idle;

	final ContainerData data = new ContainerData() {
		@Override
		public int get(int index) {
			return switch (index) {
				case 0 -> power.amount();
				case 1 -> burnLeft;
				default -> shown ? 1 : 0;
			};
		}

		@Override
		public void set(int index, int value) {
		}

		@Override
		public int getCount() {
			return 3;
		}
	};

	public GeneratorBlockEntity(BlockPos pos, BlockState state) {
		super(MachineContent.generatorType, pos, state);
	}

	public void serverTick() {
		// Fuel is only burned while there is room for what it makes.
		boolean burning = false;
		if (power.space() >= PER_TICK) {
			if (burnLeft == 0 && isFuel(items.getFirst())) {
				items.getFirst().shrink(1);
				burnLeft = BURN_TICKS;
			}
			if (burnLeft > 0) {
				burnLeft--;
				burning = true;
				power.receive(PER_TICK);
				setChanged();
			}
		}
		idle = burning ? 0 : idle + 1;
		boolean lit = getBlockState().getValue(GeneratorBlock.LIT);
		if (burning ? !lit : lit && idle >= 20) {
			level.setBlock(worldPosition, getBlockState().setValue(GeneratorBlock.LIT, burning), 3);
		}
		if (age++ % 20 == 0) {
			targets = PowerNetwork.walk(level, worldPosition).targets();
		}
		if (power.amount() > 0) {
			int before = power.amount();
			PowerNetwork.send(level, targets, power, MAX_OUT);
			if (power.amount() != before) {
				setChanged();
			}
		}
	}

	private static boolean isFuel(ItemStack stack) {
		return stack.is(Items.COAL) || stack.is(Items.CHARCOAL);
	}

	@Override
	public EnergyBuffer power() {
		return power;
	}

	@Override
	public boolean takesPower() {
		return false;
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return isFuel(stack);
	}

	@Override
	public int getContainerSize() {
		return 1;
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return items;
	}

	@Override
	protected void setItems(NonNullList<ItemStack> items) {
		this.items = items;
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("block.easysort.generator");
	}

	@Override
	protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
		return new GeneratorMenu(id, inventory, this, data);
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
		ContainerHelper.saveAllItems(output, items);
		output.putInt("power", power.amount());
		output.putInt("burn", burnLeft);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		shown = input.getBooleanOr("shown", false);
		items = NonNullList.withSize(1, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		power.set(input.getIntOr("power", 0));
		burnLeft = input.getIntOr("burn", 0);
	}
}
