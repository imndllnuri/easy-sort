package com.easysort.platform.common.machine;

import com.easysort.core.energy.EnergyBuffer;
import com.easysort.core.machine.PowerRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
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
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.List;

/** Burns any fuel a furnace accepts (coal, logs, planks, ...) into power and sends it out. */
public final class GeneratorBlockEntity extends BaseContainerBlockEntity implements PowerHolder, AreaShown {

	/** What the first (copper) generator does; the better ones are in {@link PowerRules}. */
	public static final int CAPACITY = PowerRules.generatorCapacity(PowerRules.Tier.COPPER);
	public static final int PER_TICK = PowerRules.generatorPerTick(PowerRules.Tier.COPPER);
	public static final int MAX_OUT = PowerRules.Tier.COPPER.perTick();

	private final PowerRules.Tier tier;
	private final EnergyBuffer power;
	private NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
	private int burnLeft;
	// How long the piece now burning lasts in all, for the flame.
	private int burnTotal;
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
				case 2 -> shown ? 1 : 0;
				case 3 -> burnTotal;
				default -> power.capacity();
			};
		}

		@Override
		public void set(int index, int value) {
		}

		@Override
		public int getCount() {
			return 5;
		}
	};

	public GeneratorBlockEntity(BlockPos pos, BlockState state) {
		super(MachineContent.generatorType, pos, state);
		this.tier = state.getBlock() instanceof GeneratorBlock block ? block.tier() : PowerRules.Tier.COPPER;
		this.power = new EnergyBuffer(PowerRules.generatorCapacity(tier));
	}

	public void serverTick() {
		// Fuel is only burned while there is room for what it makes.
		boolean burning = false;
		int speed = PowerRules.generatorSpeed(tier);
		int perTick = PowerRules.generatorPerTick(tier);
		if (power.space() >= perTick) {
			if (burnLeft == 0 && isFuel(items.getFirst()) && level instanceof ServerLevel server) {
				burnLeft = burnTime(server, items.getFirst());
				burnTotal = burnLeft;
				if (burnLeft > 0) {
					useUpOne(server);
				}
			}
			if (burnLeft > 0) {
				// A faster generator burns the fuel faster, so one coal still makes 32,000 RF.
				burnLeft = Math.max(0, burnLeft - speed);
				burning = true;
				power.receive(perTick);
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
			PowerNetwork.send(level, targets, power, tier.perTick());
			if (power.amount() != before) {
				setChanged();
			}
		}
	}

	/** Anything with a furnace burn time; the same test on the client, so the slot agrees. */
	private static boolean isFuel(ItemStack stack) {
		return stack.has(DataComponents.COOKING_FUEL);
	}

	/** Ticks the furnace would burn this item for. Coal gives 1600, so 32,000 RF as before. */
	private int burnTime(ServerLevel server, ItemStack stack) {
		return ResolvableInt.getFromItem(stack, DataComponents.COOKING_FUEL, CookingFuel::burnTime, getLootContext(server), 0);
	}

	/** Takes one piece, and leaves what it came in (an empty bucket) like a furnace does. */
	private void useUpOne(ServerLevel server) {
		ItemStack fuel = items.getFirst();
		ItemStackTemplate remainder = fuel.getItem().getCraftingRemainder();
		fuel.shrink(1);
		if (remainder != null) {
			if (fuel.isEmpty()) {
				items.set(0, remainder.create());
			} else {
				Containers.dropItemStack(server, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5, remainder.create());
			}
		}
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
		return Component.translatable(getBlockState().getBlock().getDescriptionId());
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
		output.putInt("burnTotal", burnTotal);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		shown = input.getBooleanOr("shown", false);
		items = NonNullList.withSize(1, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		power.set(input.getIntOr("power", 0));
		burnLeft = input.getIntOr("burn", 0);
		// Saves from before this had no total; they were burning coal.
		burnTotal = input.getIntOr("burnTotal", 1600);
	}
}
