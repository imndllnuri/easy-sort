package com.easysort.platform.common.machine;

import com.easysort.core.machine.CompactRules;
import com.easysort.core.talent.Talent;
import com.easysort.platform.common.TalentRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The Auto-compact window of one chest: nine picture boxes for what to compact, nine read-only boxes
 * that show what each becomes, the 2x2 and 3x3 switches, and the minimum and maximum.
 */
public final class CompactMenu extends AbstractContainerMenu {

	public static final int SMALL = 0;
	public static final int BIG = 1;
	public static final int MIN_DOWN = 2;
	public static final int MIN_UP = 3;
	public static final int MAX_DOWN = 4;
	public static final int MAX_UP = 5;
	public static final int MIN_DOWN_10 = 6;
	public static final int MIN_UP_10 = 7;
	public static final int MAX_DOWN_10 = 8;
	public static final int MAX_UP_10 = 9;

	public static final int BOX_X = 8;
	public static final int FILTER_Y = 44;
	public static final int RESULT_Y = 74;
	public static final int INVENTORY_Y = 140;

	/** Null on the player's side. */
	private final ServerLevel level;
	private final BlockPos chest;
	private final SimpleContainer filter = new SimpleContainer(CompactRules.FILTER_BOXES);
	private final SimpleContainer results = new SimpleContainer(CompactRules.FILTER_BOXES);
	private final ContainerData data;

	public CompactMenu(int id, Inventory inventory) {
		this(id, inventory, null, BlockPos.ZERO, new SimpleContainerData(4));
	}

	public CompactMenu(int id, Inventory inventory, ServerLevel level, BlockPos chest) {
		this(id, inventory, level, chest, new Data(level, chest));
		CompactSetting setting = CompactSettings.of(level).get(chest);
		for (int box = 0; box < setting.items().size(); box++) {
			Identifier identifier = Identifier.tryParse(setting.items().get(box));
			if (identifier != null) {
				BuiltInRegistries.ITEM.getOptional(identifier).ifPresent(item -> filter.setItem(firstEmpty(), new ItemStack(item)));
			}
		}
		refreshResults();
	}

	private int firstEmpty() {
		for (int box = 0; box < filter.getContainerSize(); box++) {
			if (filter.getItem(box).isEmpty()) {
				return box;
			}
		}
		return 0;
	}

	private CompactMenu(int id, Inventory inventory, ServerLevel level, BlockPos chest, ContainerData data) {
		super(MachineContent.compactMenu, id);
		this.level = level;
		this.chest = chest;
		this.data = data;
		for (int box = 0; box < CompactRules.FILTER_BOXES; box++) {
			addSlot(new Slot(filter, box, BOX_X + box * 18, FILTER_Y) {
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
		for (int box = 0; box < CompactRules.FILTER_BOXES; box++) {
			addSlot(new Slot(results, box, BOX_X + box * 18, RESULT_Y) {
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
		addStandardInventorySlots(inventory, 8, INVENTORY_Y);
		addDataSlots(data);
	}

	/** The switches and numbers the window shows, read from the saved setting on the server. */
	private record Data(ServerLevel level, BlockPos chest) implements ContainerData {
		@Override
		public int get(int index) {
			CompactSetting setting = CompactSettings.of(level).get(chest);
			return switch (index) {
				case 0 -> setting.small() ? 1 : 0;
				case 1 -> setting.big() ? 1 : 0;
				case 2 -> setting.min();
				default -> setting.max();
			};
		}

		@Override
		public void set(int index, int value) {
		}

		@Override
		public int getCount() {
			return 4;
		}
	}

	public boolean small() {
		return data.get(0) != 0;
	}

	public boolean big() {
		return data.get(1) != 0;
	}

	public int min() {
		return data.get(2);
	}

	public int max() {
		return data.get(3);
	}

	private boolean mayEdit(Player player) {
		return level != null && player instanceof ServerPlayer user && !user.isSpectator() && stillValid(user)
				&& TalentRules.allows(user, Talent.AUTO_COMPACT);
	}

	private void save(CompactSetting setting) {
		CompactSettings.of(level).set(chest, setting);
	}

	private CompactSetting current() {
		return CompactSettings.of(level).get(chest);
	}

	private List<String> itemIds() {
		List<String> ids = new ArrayList<>();
		for (int box = 0; box < filter.getContainerSize(); box++) {
			ItemStack stack = filter.getItem(box);
			if (!stack.isEmpty()) {
				ids.add(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
			}
		}
		return ids;
	}

	/** What each box becomes, for the player to read. Server only; the slots sync by themselves. */
	private void refreshResults() {
		CompactSetting setting = current();
		for (int box = 0; box < results.getContainerSize(); box++) {
			ItemStack shown = ItemStack.EMPTY;
			Item item = filter.getItem(box).getItem();
			if (!filter.getItem(box).isEmpty()) {
				Optional<ItemStack> made = setting.big() ? Compacting.result(level, item, 9) : Optional.empty();
				if (made.isEmpty() && setting.small()) {
					made = Compacting.result(level, item, 4);
				}
				shown = made.map(ItemStack::copy).orElse(ItemStack.EMPTY);
			}
			if (!ItemStack.matches(results.getItem(box), shown)) {
				results.setItem(box, shown);
			}
		}
	}

	@Override
	public void broadcastChanges() {
		if (level != null) {
			refreshResults();
		}
		super.broadcastChanges();
	}

	@Override
	public void clicked(int slot, int button, ContainerInput input, Player player) {
		if (slot >= 0 && slot < CompactRules.FILTER_BOXES) {
			// A picture of the item on the cursor; the item itself stays there.
			if (input == ContainerInput.PICKUP && mayEdit(player)) {
				ItemStack carried = getCarried();
				filter.setItem(slot, carried.isEmpty() ? ItemStack.EMPTY : carried.copyWithCount(1));
				save(current().withItems(itemIds()));
				refreshResults();
			}
			return;
		}
		if (slot >= CompactRules.FILTER_BOXES && slot < 2 * CompactRules.FILTER_BOXES) {
			return;
		}
		super.clicked(slot, button, input, player);
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		if (!mayEdit(player)) {
			return false;
		}
		CompactSetting now = current();
		switch (button) {
			case SMALL -> save(now.withSmall(!now.small()));
			case BIG -> save(now.withBig(!now.big()));
			case MIN_DOWN -> save(now.withMin(now.min() - 1));
			case MIN_UP -> save(now.withMin(now.min() + 1));
			case MIN_DOWN_10 -> save(now.withMin(now.min() - 10));
			case MIN_UP_10 -> save(now.withMin(now.min() + 10));
			case MAX_DOWN -> save(now.withMax(now.max() - 1));
			case MAX_UP -> save(now.withMax(now.max() + 1));
			case MAX_DOWN_10 -> save(now.withMax(now.max() - 10));
			case MAX_UP_10 -> save(now.withMax(now.max() + 10));
			default -> {
				return false;
			}
		}
		refreshResults();
		return true;
	}

	@Override
	public boolean stillValid(Player player) {
		return level == null || Stores.isStore(level, chest) && player.isWithinBlockInteractionRange(chest, 8.0);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slot) {
		return ItemStack.EMPTY;
	}
}
