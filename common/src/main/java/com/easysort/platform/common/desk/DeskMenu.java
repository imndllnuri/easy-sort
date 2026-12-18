package com.easysort.platform.common.desk;

import com.easysort.platform.common.ScrollItem;
import com.easysort.core.desk.MemoryPairs;
import com.easysort.core.desk.ScrollCost;
import com.easysort.core.talent.PlayerTalents;
import com.easysort.core.talent.Talent;
import com.easysort.core.talent.Upgrade;
import com.easysort.platform.common.LearnedTalents;
import com.easysort.platform.common.TalentRules;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Random;

/**
 * The desk has no item slots. The player's screen clicks "menu buttons" and reads a
 * few numbers back; the server keeps the puzzle and checks everything itself.
 *
 * <p>A "scroll number" is a talent's ordinal, or {@code TALENTS + upgrade ordinal}.
 */
public final class DeskMenu extends AbstractContainerMenu {

	public static final int TALENTS = Talent.values().length;
	public static final int SCROLLS = TALENTS + Upgrade.values().length;
	public static final int MAX_CARDS = 20;

	// Button ids: one of these plus a scroll or card number.
	public static final int TOGGLE = 0;
	public static final int SOLVE = 20;
	public static final int TURN = 40;
	public static final int LEAVE = 70;

	public enum State {
		IDLE, PLAYING, WON, LOST, CANNOT_PAY
	}

	private static final int LEARNED = 0;
	private static final int ACTIVE = 1;
	private static final int UPGRADES = 2;
	private static final int TARGET = UPGRADES + Upgrade.values().length;
	private static final int MISSES = TARGET + 1;
	private static final int STATE = MISSES + 1;
	private static final int FIRST_CARD = STATE + 1;
	private static final int FOUND = 100;

	private final ContainerData data = new SimpleContainerData(FIRST_CARD + MAX_CARDS);
	private final ContainerLevelAccess access;
	private final Player player;
	private MemoryPairs puzzle;
	private int target;
	private State state = State.IDLE;

	/** The player's side, which only shows what the server sends. */
	public DeskMenu(int id, Inventory inventory) {
		this(id, inventory, ContainerLevelAccess.NULL);
	}

	public DeskMenu(int id, Inventory inventory, ContainerLevelAccess access) {
		super(DeskContent.menu, id);
		this.access = access;
		this.player = inventory.player;
		addDataSlots(data);
		refresh();
	}

	@Override
	public boolean stillValid(Player user) {
		return access.evaluate((level, pos) -> level.getBlockState(pos).getBlock() instanceof ScribingDeskBlock
				&& user.isWithinBlockInteractionRange(pos, 4.0), true);
	}

	@Override
	public ItemStack quickMoveStack(Player user, int slot) {
		return ItemStack.EMPTY;
	}

	@Override
	public void broadcastChanges() {
		refresh();
		super.broadcastChanges();
	}

	@Override
	public boolean clickMenuButton(Player user, int button) {
		if (!(user instanceof ServerPlayer serverPlayer) || !stillValid(user)) {
			return false;
		}
		LearnedTalents saved = TalentRules.learned(serverPlayer);
		PlayerTalents talents = saved.of(serverPlayer.getUUID());
		if (button >= TOGGLE && button < TOGGLE + TALENTS) {
			Talent talent = Talent.values()[button - TOGGLE];
			if (talents.activeIds().contains(talent.id())) {
				talents.deactivate(talent);
			} else {
				talents.activate(talent);
			}
			saved.setDirty();
		} else if (button >= SOLVE && button < SOLVE + SCROLLS) {
			start(serverPlayer, talents, button - SOLVE);
		} else if (button >= TURN && button < TURN + MAX_CARDS && state == State.PLAYING) {
			if (puzzle.turn(button - TURN)) {
				finish(serverPlayer, talents);
			}
		} else if (button == LEAVE) {
			puzzle = null;
			state = State.IDLE;
		} else {
			return false;
		}
		broadcastChanges();
		return true;
	}

	private static boolean canMake(PlayerTalents talents, int scroll) {
		return scroll < TALENTS ? talents.canMake(Talent.values()[scroll])
				: talents.canMake(Upgrade.values()[scroll - TALENTS]);
	}

	/** Only for a scroll the player can make, or an upgrade step they have not finished. */
	private static ScrollCost cost(PlayerTalents talents, int scroll) {
		if (scroll < TALENTS) {
			return ScrollCost.of(Talent.values()[scroll]);
		}
		Upgrade upgrade = Upgrade.values()[scroll - TALENTS];
		return ScrollCost.of(upgrade, talents.level(upgrade));
	}

	public static Item item(String id) {
		return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
	}

	public static Item scrollItem(int scroll) {
		String name = scroll < TALENTS ? Talent.values()[scroll].id() : Upgrade.values()[scroll - TALENTS].id();
		return item("easysort:scroll_" + name);
	}

	public static boolean canPay(Player user, ScrollCost cost) {
		return user.hasInfiniteMaterials() || user.experienceLevel >= cost.xpLevels()
				&& cost.materials().stream().allMatch(material -> user.getInventory().countItem(item(material.itemId())) >= material.count());
	}

	private void start(ServerPlayer user, PlayerTalents talents, int scroll) {
		if (!canMake(talents, scroll)) {
			return;
		}
		ScrollCost cost = cost(talents, scroll);
		target = scroll;
		if (!canPay(user, cost)) {
			puzzle = null;
			state = State.CANNOT_PAY;
			return;
		}
		puzzle = new MemoryPairs(cost.pairs(), cost.misses(), new Random());
		state = State.PLAYING;
	}

	/** Takes the price only now, after checking it all again. */
	private void finish(ServerPlayer user, PlayerTalents talents) {
		if (puzzle.lost()) {
			state = State.LOST;
		} else if (puzzle.won()) {
			if (!canMake(talents, target) || !canPay(user, cost(talents, target))) {
				state = State.CANNOT_PAY;
				return;
			}
			ScrollCost cost = cost(talents, target);
			if (!user.hasInfiniteMaterials()) {
				user.giveExperienceLevels(-cost.xpLevels());
				cost.materials().forEach(material -> {
					Item wanted = item(material.itemId());
					user.getInventory().clearOrCountMatchingItems(stack -> stack.is(wanted), false, material.count(),
							user.inventoryMenu.getCraftSlots());
				});
				user.inventoryMenu.broadcastChanges();
			}
			ItemStack scroll = new ItemStack(scrollItem(target));
			if (target >= TALENTS) {
				ScrollItem.writeStep(scroll, talents.level(Upgrade.values()[target - TALENTS]) + 1);
			}
			if (!user.getInventory().add(scroll)) {
				user.spawnAtLocation((ServerLevel) user.level(), scroll);
			}
			state = State.WON;
		}
	}

	private void refresh() {
		if (!(player instanceof ServerPlayer serverPlayer)) {
			return;
		}
		PlayerTalents talents = TalentRules.learned(serverPlayer).of(serverPlayer.getUUID());
		int learned = 0;
		int active = 0;
		for (Talent talent : Talent.values()) {
			learned |= talents.knows(talent) ? 1 << talent.ordinal() : 0;
			active |= talents.activeIds().contains(talent.id()) ? 1 << talent.ordinal() : 0;
		}
		data.set(LEARNED, learned);
		data.set(ACTIVE, active);
		for (Upgrade upgrade : Upgrade.values()) {
			data.set(UPGRADES + upgrade.ordinal(), talents.level(upgrade));
		}
		data.set(TARGET, target);
		data.set(MISSES, puzzle == null ? 0 : puzzle.missesLeft());
		data.set(STATE, state.ordinal());
		for (int card = 0; card < MAX_CARDS; card++) {
			int value = 0;
			if (puzzle != null && card < puzzle.size()) {
				// 1 is face down, 2 and up are a face.
				value = puzzle.visibleFace(card) + 2 + (puzzle.found(card) ? FOUND : 0);
			}
			data.set(FIRST_CARD + card, value);
		}
	}

	// What the screen shows.

	public boolean learned(Talent talent) {
		return (data.get(LEARNED) & 1 << talent.ordinal()) != 0;
	}

	public boolean active(Talent talent) {
		return (data.get(ACTIVE) & 1 << talent.ordinal()) != 0;
	}

	public int level(Upgrade upgrade) {
		return data.get(UPGRADES + upgrade.ordinal());
	}

	/** The scroll number of the puzzle. */
	public int target() {
		return data.get(TARGET);
	}

	public int missesLeft() {
		return data.get(MISSES);
	}

	public State state() {
		return State.values()[data.get(STATE)];
	}

	/** Cards on the table: 0 when there is no puzzle. */
	public int cards() {
		int count = 0;
		while (count < MAX_CARDS && data.get(FIRST_CARD + count) != 0) {
			count++;
		}
		return count;
	}

	/** The face of a showing card, or -1 for one that is face down. */
	public int face(int card) {
		int value = data.get(FIRST_CARD + card) % FOUND;
		return value < 2 ? -1 : value - 2;
	}

	public boolean found(int card) {
		return data.get(FIRST_CARD + card) >= FOUND;
	}
}
