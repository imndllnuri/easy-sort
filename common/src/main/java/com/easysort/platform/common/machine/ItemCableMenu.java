package com.easysort.platform.common.machine;

import com.easysort.core.machine.CableRules;
import com.easysort.core.talent.Talent;
import com.easysort.platform.common.TalentRules;
import net.minecraft.core.Direction;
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

/**
 * The window of one cable end: Off, Pull or Push, the filter, priority and split. The server
 * checks the talent for every change, so a changed game cannot use what it has not learned.
 */
public final class ItemCableMenu extends AbstractContainerMenu {

	public static final int OFF = 0;
	public static final int PULL = 1;
	public static final int PUSH = 2;
	public static final int ONLY = 3;
	public static final int PRIORITY_UP = 4;
	public static final int PRIORITY_DOWN = 5;
	public static final int SPLIT = 6;
	public static final int CLEAR = 7;
	public static final int EXACT = 8;

	public static final int FILTER_X = 8;
	public static final int FILTER_Y = 66;
	public static final int INVENTORY_Y = 132;

	/** A filter that tells the cable when a picture was set. */
	private static final class Filter extends SimpleContainer {
		private Runnable onChange = () -> {
		};

		Filter() {
			super(CableRules.FILTER_BOXES);
		}

		@Override
		public void setChanged() {
			super.setChanged();
			onChange.run();
		}
	}

	/** Null on the player's side. */
	private final ItemCableBlockEntity cable;
	private final Direction side;
	private final ContainerData data;
	/** Whether the filter panel is shown. Only the player's screen sets it: it hides the boxes, nothing more. */
	public boolean filterOpen;

	public ItemCableMenu(int id, Inventory inventory) {
		this(id, inventory, null, Direction.NORTH, new Filter(), new SimpleContainerData(9));
	}

	public ItemCableMenu(int id, Inventory inventory, ItemCableBlockEntity cable, Direction side) {
		this(id, inventory, cable, side, new Filter(), new SideData(cable, side));
		Filter filter = (Filter) slots.getFirst().container;
		for (int box = 0; box < CableRules.FILTER_BOXES; box++) {
			filter.setItem(box, cable.filterBox(side, box));
		}
		filter.onChange = () -> {
			for (int box = 0; box < CableRules.FILTER_BOXES; box++) {
				cable.setFilterBox(side, box, filter.getItem(box));
			}
		};
	}

	private ItemCableMenu(int id, Inventory inventory, ItemCableBlockEntity cable, Direction side, Container filter, ContainerData data) {
		super(MachineContent.itemCableMenu, id);
		this.cable = cable;
		this.side = side;
		this.data = data;
		for (int box = 0; box < CableRules.FILTER_BOXES; box++) {
			addSlot(new Slot(filter, box, FILTER_X + box * 18, FILTER_Y) {
				@Override
				public boolean mayPlace(ItemStack stack) {
					return false;
				}

				@Override
				public boolean mayPickup(Player player) {
					return false;
				}

				@Override
				public boolean isActive() {
					return filterOpen;
				}
			});
		}
		addStandardInventorySlots(inventory, 8, INVENTORY_Y);
		addDataSlots(data);
	}

	/** The numbers the window shows, read from the cable on the server. */
	private record SideData(ItemCableBlockEntity cable, Direction side) implements ContainerData {
		@Override
		public int get(int index) {
			return switch (index) {
				case 0 -> side.ordinal();
				case 1 -> cable.mode(side).ordinal();
				case 2 -> cable.onlyThese(side) ? 1 : 0;
				case 3 -> cable.priority(side);
				case 4 -> cable.split(side) ? 1 : 0;
				case 5 -> cable.exact(side) ? 1 : 0;
				case 6 -> cable.status(side).kind().ordinal();
				case 7 -> cable.status(side).near();
				default -> cable.status(side).far();
			};
		}

		@Override
		public void set(int index, int value) {
		}

		@Override
		public int getCount() {
			return 9;
		}
	}

	public Direction side() {
		return Direction.values()[data.get(0)];
	}

	public CableRules.Mode mode() {
		return CableRules.Mode.values()[data.get(1)];
	}

	public boolean onlyThese() {
		return data.get(2) != 0;
	}

	public int priority() {
		return data.get(3);
	}

	public boolean split() {
		return data.get(4) != 0;
	}

	/** What the end reaches, and whether a pump is needed. */
	public CableStatus status() {
		return new CableStatus(CableStatus.Kind.byOrdinal(data.get(6)), data.get(7), data.get(8));
	}

	public boolean exact() {
		return data.get(5) != 0;
	}

	@Override
	public void clicked(int slot, int button, ContainerInput input, Player player) {
		if (slot >= 0 && slot < CableRules.FILTER_BOXES) {
			// A picture of what is carried; the item itself stays on the cursor.
			if (input == ContainerInput.PICKUP && (cable == null || player instanceof ServerPlayer user
					&& !user.isSpectator() && TalentRules.allows(user, Talent.CABLE_FILTER))) {
				ItemStack carried = getCarried();
				slots.get(slot).set(carried.isEmpty() ? ItemStack.EMPTY : carried.copyWithCount(1));
			}
			return;
		}
		super.clicked(slot, button, input, player);
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		if (cable == null || !(player instanceof ServerPlayer user) || user.isSpectator() || !stillValid(user)) {
			return false;
		}
		switch (button) {
			case OFF -> cable.setMode(side, CableRules.Mode.OFF);
			case PULL -> {
				if (!TalentRules.allows(user, Talent.CABLE_PULL)) {
					return false;
				}
				cable.setMode(side, CableRules.Mode.PULL);
			}
			case PUSH -> {
				if (!TalentRules.allows(user, Talent.CABLE_PUSH)) {
					return false;
				}
				cable.setMode(side, CableRules.Mode.PUSH);
			}
			case ONLY -> {
				if (!TalentRules.allows(user, Talent.CABLE_FILTER)) {
					return false;
				}
				cable.setOnlyThese(side, !cable.onlyThese(side));
			}
			case EXACT -> {
				if (!TalentRules.allows(user, Talent.CABLE_FILTER)) {
					return false;
				}
				cable.setExact(side, !cable.exact(side));
			}
			case CLEAR -> {
				if (!TalentRules.allows(user, Talent.CABLE_FILTER)) {
					return false;
				}
				for (int box = 0; box < CableRules.FILTER_BOXES; box++) {
					slots.get(box).set(ItemStack.EMPTY);
				}
			}
			case PRIORITY_UP, PRIORITY_DOWN -> {
				if (!TalentRules.allows(user, Talent.CABLE_PRIORITY)) {
					return false;
				}
				cable.setPriority(side, cable.priority(side) + (button == PRIORITY_UP ? 1 : -1));
			}
			case SPLIT -> {
				if (!TalentRules.allows(user, Talent.CABLE_SPLIT)) {
					return false;
				}
				cable.setSplit(side, !cable.split(side));
			}
			default -> {
				return false;
			}
		}
		return true;
	}

	@Override
	public boolean stillValid(Player player) {
		return cable == null || !cable.isRemoved() && player.isWithinBlockInteractionRange(cable.getBlockPos(), 4.0);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slot) {
		return ItemStack.EMPTY;
	}
}
