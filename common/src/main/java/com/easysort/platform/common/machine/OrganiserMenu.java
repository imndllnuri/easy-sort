package com.easysort.platform.common.machine;

import com.easysort.core.machine.MachineRules;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The "leave alone" pictures above the player's inventory, and three buttons. */
public final class OrganiserMenu extends AbstractContainerMenu {

	public static final int TOGGLE = 0;
	public static final int ADD = 1;
	public static final int CLEAR = 2;

	public static final int IGNORE_X = 44;
	public static final int IGNORE_Y = 58;

	/** Null on the player's side. */
	private final OrganiserBlockEntity organiser;
	private final ContainerData data;

	public OrganiserMenu(int id, Inventory inventory) {
		this(id, inventory, null, new SimpleContainer(MachineRules.IGNORE_SLOTS), new SimpleContainerData(4));
	}

	OrganiserMenu(int id, Inventory inventory, OrganiserBlockEntity organiser) {
		this(id, inventory, organiser, organiser.ignored, organiser.data);
	}

	private OrganiserMenu(int id, Inventory inventory, OrganiserBlockEntity organiser, Container ignored, ContainerData data) {
		super(MachineContent.organiserMenu, id);
		this.organiser = organiser;
		this.data = data;
		for (int slot = 0; slot < MachineRules.IGNORE_SLOTS; slot++) {
			addSlot(new Slot(ignored, slot, IGNORE_X + slot * 18, IGNORE_Y) {
				@Override
				public boolean mayPlace(ItemStack stack) {
					return false;
				}

				@Override
				public boolean mayPickup(Player player) {
					return false;
				}
			});
		}
		addStandardInventorySlots(inventory, 8, 108);
		addDataSlots(data);
	}

	public int power() {
		return data.get(0) & 0xFFFF;
	}

	public boolean working() {
		return data.get(1) != 0;
	}

	public int links() {
		return data.get(2);
	}

	public boolean shown() {
		return data.get(3) != 0;
	}

	@Override
	public void clicked(int slot, int button, ContainerInput input, Player player) {
		if (slot >= 0 && slot < MachineRules.IGNORE_SLOTS) {
			// A picture of what is carried; the item itself stays on the cursor.
			if (input == ContainerInput.PICKUP) {
				ItemStack carried = getCarried();
				slots.get(slot).set(carried.isEmpty() ? ItemStack.EMPTY : carried.copyWithCount(1));
			}
			return;
		}
		super.clicked(slot, button, input, player);
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		if (organiser == null || !(player instanceof ServerPlayer user) || user.isSpectator() || !stillValid(user)) {
			return false;
		}
		switch (button) {
			case TOGGLE -> organiser.toggle();
			case CLEAR -> organiser.clearLinks();
			case AreaShown.BUTTON -> organiser.toggleShown();
			case ADD -> Linking.start(user, organiser.getBlockPos());
			default -> {
				return false;
			}
		}
		return true;
	}

	@Override
	public boolean stillValid(Player player) {
		return organiser == null || !organiser.isRemoved() && player.isWithinBlockInteractionRange(organiser.getBlockPos(), 4.0);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slot) {
		return ItemStack.EMPTY;
	}
}
