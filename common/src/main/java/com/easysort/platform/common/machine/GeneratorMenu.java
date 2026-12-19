package com.easysort.platform.common.machine;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** One fuel slot above the player's inventory. */
public final class GeneratorMenu extends AbstractContainerMenu {

	public static final int FUEL_X = 80;
	public static final int FUEL_Y = 36;

	private final Container fuel;
	private final ContainerData data;

	/** The player's side. */
	public GeneratorMenu(int id, Inventory inventory) {
		this(id, inventory, new SimpleContainer(1), new SimpleContainerData(5));
	}

	GeneratorMenu(int id, Inventory inventory, Container fuel, ContainerData data) {
		super(MachineContent.generatorMenu, id);
		this.fuel = fuel;
		this.data = data;
		addSlot(new Slot(fuel, 0, FUEL_X, FUEL_Y) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return fuel.canPlaceItem(0, stack);
			}
		});
		addStandardInventorySlots(inventory, 8, 84);
		addDataSlots(data);
	}

	public int power() {
		return data.get(0) & 0xFFFF;
	}

	/** What this generator can store. */
	public int capacity() {
		return Math.max(1, data.get(4) & 0xFFFF);
	}

	public int burnLeft() {
		return data.get(1);
	}

	public boolean shown() {
		return data.get(2) != 0;
	}

	/** How long the piece that is burning lasts in all (at least 1, to divide by). */
	public int burnTotal() {
		return Math.max(1, data.get(3));
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		if (button != AreaShown.BUTTON || !(fuel instanceof AreaShown machine) || player.isSpectator() || !stillValid(player)) {
			return false;
		}
		machine.toggleShown();
		return true;
	}

	@Override
	public boolean stillValid(Player player) {
		return fuel.stillValid(player);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack before = stack.copy();
		boolean moved = index == 0 ? moveItemStackTo(stack, 1, slots.size(), true)
				: slots.getFirst().mayPlace(stack) && moveItemStackTo(stack, 0, 1, false);
		if (!moved) {
			return ItemStack.EMPTY;
		}
		slot.setByPlayer(stack.isEmpty() ? ItemStack.EMPTY : stack);
		slot.setChanged();
		return before;
	}
}
