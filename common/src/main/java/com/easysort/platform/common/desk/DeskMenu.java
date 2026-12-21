package com.easysort.platform.common.desk;

import com.easysort.platform.common.ScrollItem;
import com.easysort.core.desk.CoreCost;
import com.easysort.core.desk.Puzzle;
import com.easysort.core.desk.PuzzleType;
import com.easysort.core.desk.ScrollCost;
import com.easysort.core.talent.PlayerTalents;
import net.minecraft.network.chat.Component;
import com.easysort.core.talent.Talent;
import com.easysort.core.talent.Upgrade;
import com.easysort.core.talent.Words;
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

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * The desk has no item slots. The player's screen clicks "menu buttons" and reads a
 * few numbers back; the server keeps the puzzle and checks everything itself.
 *
 * <p>The puzzle kinds are in core. A "scroll number" is a talent's {@link Talent#wireIndex() wire index}, or
 * {@code TALENTS + upgrade wire index}. Wire indexes are the order by id, so the server and the player's game
 * agree even when mods loaded in a different order.
 */
public final class DeskMenu extends AbstractContainerMenu {

	// Counted when this class first loads, which freezes the lists of talents and upgrades: after that
	// no mod can add one, so the numbers below cannot change. Client and server count the same.
	public static final int TALENTS = Talent.wireCount();
	public static final int SCROLLS = TALENTS + Upgrade.wireCount();

	// Button ids: one of these plus a scroll number or a puzzle action. They travel as a VarInt. Each
	// range has room for 1000 scrolls: other mods add talents and upgrades too.
	private static final int RANGE = 1000;
	public static final int TOGGLE = 0;
	public static final int SOLVE = RANGE;
	public static final int ACT = 2 * RANGE;
	public static final int LEAVE = 3 * RANGE;
	/** A different kind of puzzle, for one XP level. */
	public static final int CHANGE = LEAVE + 1;
	/** More tries on a lost board, for XP. */
	public static final int BUY = LEAVE + 2;
	/** The crafting part of a machine talent or upgrade: this plus its scroll number. */
	public static final int CRAFT = 4 * RANGE;
	private static final int MAX_ACTION = 100;

	public enum State {
		IDLE, PLAYING, WON, LOST, CANNOT_PAY
	}

	static {
		// Every range must stay apart from the next one.
		if (TOGGLE + TALENTS > SOLVE || SOLVE + SCROLLS > ACT || ACT + MAX_ACTION > LEAVE || CRAFT + SCROLLS > CRAFT + RANGE) {
			throw new IllegalStateException("Desk button ranges overlap: too many talents or upgrades");
		}
	}

	// A data slot is sent as 16 bits, so the talents are packed 16 to a slot.
	private static final int WORDS = Words.count(TALENTS);
	private static final int LEARNED = 0;
	private static final int ACTIVE = LEARNED + WORDS;
	private static final int UPGRADES = ACTIVE + WORDS;
	private static final int TARGET = UPGRADES + Upgrade.wireCount();
	private static final int MOVES = TARGET + 1;
	private static final int STATE = MOVES + 1;
	private static final int TYPE = STATE + 1;
	private static final int CAN_GO_ON = TYPE + 1;
	private static final int FIRST_VIEW = CAN_GO_ON + 1;

	// Which kind of puzzle each player gets next, and had last. A kind stays until it
	// is solved or failed, so leaving and coming back does not change it for free.
	private static final Map<UUID, PuzzleType> NEXT = new HashMap<>();
	private static final Map<UUID, PuzzleType> LAST = new HashMap<>();
	// Set by an operator's command, to try one kind.
	private static final Map<UUID, PuzzleType> FORCED = new HashMap<>();

	private static final Random RANDOM = new Random();

	private final ContainerData data = new SimpleContainerData(FIRST_VIEW + Puzzle.VIEW_SIZE);
	private final ContainerLevelAccess access;
	private final Player player;
	private Puzzle puzzle;
	private PuzzleType type;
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
			Talent talent = Talent.byWire(button - TOGGLE);
			if (!talent.needsSlot()) {
				return false;
			}
			if (talents.activeIds().contains(talent.id())) {
				talents.deactivate(talent);
			} else if (talents.activate(talent) == PlayerTalents.Result.NO_FREE_SLOT) {
				// The desk screen says this itself; a game without the desk's new text, or a chat-only player, still hears it.
				serverPlayer.sendSystemMessage(Component.translatable("easy-sort.desk.full_click", talents.slots()));
			}
			saved.setDirty();
		} else if (button >= SOLVE && button < SOLVE + SCROLLS) {
			start(serverPlayer, talents, button - SOLVE);
		} else if (button >= ACT && button < ACT + MAX_ACTION && state == State.PLAYING) {
			if (puzzle.act(button - ACT)) {
				finish(serverPlayer, talents);
			}
		} else if (button == CHANGE && state == State.PLAYING) {
			change(serverPlayer, talents);
		} else if (button >= CRAFT && button < CRAFT + SCROLLS) {
			craft(serverPlayer, talents, button - CRAFT);
		} else if (button == BUY && state == State.LOST) {
			buy(serverPlayer, talents);
		} else if (button == LEAVE) {
			puzzle = null;
			state = State.IDLE;
		} else {
			return false;
		}
		broadcastChanges();
		return true;
	}

	/** Pays for and hands out a machine part. */
	private void craft(ServerPlayer user, PlayerTalents talents, int scroll) {
		CoreCost cost;
		if (scroll < TALENTS) {
			Talent talent = Talent.byWire(scroll);
			cost = TalentRules.allows(user, talent) ? CoreCost.of(talent) : null;
		} else {
			Upgrade upgrade = Upgrade.byWire(scroll - TALENTS);
			cost = CoreCost.of(upgrade, talents.level(upgrade));
		}
		if (cost == null || !canPay(user, cost.xpLevels(), cost.materials())) {
			return;
		}
		pay(user, cost.xpLevels(), cost.materials());
		give(user, new ItemStack(item(cost.itemId())));
	}

	private static void pay(ServerPlayer user, int xpLevels, List<ScrollCost.Material> materials) {
		if (user.hasInfiniteMaterials()) {
			return;
		}
		user.giveExperienceLevels(-xpLevels);
		materials.forEach(material -> {
			Item wanted = item(material.itemId());
			user.getInventory().clearOrCountMatchingItems(stack -> stack.is(wanted), false, material.count(),
					user.inventoryMenu.getCraftSlots());
		});
		user.inventoryMenu.broadcastChanges();
	}

	private static void give(ServerPlayer user, ItemStack stack) {
		if (!user.getInventory().add(stack)) {
			user.spawnAtLocation((ServerLevel) user.level(), stack);
		}
		// The desk has no inventory slots, so the new item is sent here.
		user.inventoryMenu.broadcastChanges();
	}

	private static boolean canMake(PlayerTalents talents, int scroll) {
		return scroll < TALENTS ? talents.canMake(Talent.byWire(scroll))
				: talents.canMake(Upgrade.byWire(scroll - TALENTS));
	}

	/** Only for a scroll the player can make, or an upgrade step they have not finished. */
	private static ScrollCost cost(PlayerTalents talents, int scroll) {
		if (scroll < TALENTS) {
			return ScrollCost.of(Talent.byWire(scroll));
		}
		Upgrade upgrade = Upgrade.byWire(scroll - TALENTS);
		return ScrollCost.of(upgrade, talents.level(upgrade));
	}

	public static Item item(String id) {
		return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
	}

	public static Item scrollItem(int scroll) {
		return scroll < TALENTS ? scrollOf(Talent.byWire(scroll)) : scrollOf(Upgrade.byWire(scroll - TALENTS));
	}

	/** A scroll is in the namespace of its talent: {@code easysort:scroll_quick_stack}. */
	public static Item scrollOf(Talent talent) {
		return item(talent.namespace() + ":" + talent.scrollName());
	}

	public static Item scrollOf(Upgrade upgrade) {
		return item(upgrade.namespace() + ":" + upgrade.scrollName());
	}

	public static boolean canPay(Player user, ScrollCost cost) {
		return canPay(user, cost.xpLevels(), cost.materials());
	}

	public static boolean canPay(Player user, int xpLevels, List<ScrollCost.Material> materials) {
		return user.hasInfiniteMaterials() || user.experienceLevel >= xpLevels && materials.stream()
				.allMatch(material -> user.getInventory().countItem(item(material.itemId())) >= material.count());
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
		deal(user.getUUID(), cost);
	}

	private void deal(UUID user, ScrollCost cost) {
		type = FORCED.containsKey(user) ? FORCED.get(user)
				: NEXT.computeIfAbsent(user, id -> PuzzleType.other(LAST.get(id), RANDOM));
		puzzle = type.create(cost.difficulty(), RANDOM);
		state = State.PLAYING;
	}

	/** Never leaves the player unable to pay for the scroll itself afterwards. */
	private void change(ServerPlayer user, PlayerTalents talents) {
		ScrollCost cost = cost(talents, target);
		if (!user.hasInfiniteMaterials()) {
			if (user.experienceLevel <= cost.xpLevels()) {
				return;
			}
			user.giveExperienceLevels(-1);
		}
		FORCED.remove(user.getUUID());
		NEXT.put(user.getUUID(), PuzzleType.other(type, RANDOM));
		deal(user.getUUID(), cost);
	}

	/** Like {@link #change}, the XP for the scroll itself is not touched. */
	private void buy(ServerPlayer user, PlayerTalents talents) {
		if (puzzle == null || !puzzle.canGoOn() || !canMake(talents, target)) {
			return;
		}
		if (!user.hasInfiniteMaterials()) {
			if (user.experienceLevel < cost(talents, target).xpLevels() + PuzzleType.MORE_TRIES_XP) {
				return;
			}
			user.giveExperienceLevels(-PuzzleType.MORE_TRIES_XP);
		}
		puzzle.addMoves(type.moreTries());
		// The board is in play again, so leaving keeps the same kind for next time.
		NEXT.put(user.getUUID(), type);
		state = State.PLAYING;
	}

	/** Which kind this player gets from now on, or null for random again. */
	public static void force(UUID user, PuzzleType kind) {
		if (kind == null) {
			FORCED.remove(user);
		} else {
			FORCED.put(user, kind);
		}
	}

	/** Takes the price only now, after checking it all again. */
	private void finish(ServerPlayer user, PlayerTalents talents) {
		if (puzzle.won() || puzzle.lost()) {
			LAST.put(user.getUUID(), type);
			NEXT.remove(user.getUUID());
		}
		if (puzzle.lost()) {
			state = State.LOST;
		} else if (puzzle.won()) {
			if (!canMake(talents, target) || !canPay(user, cost(talents, target))) {
				state = State.CANNOT_PAY;
				return;
			}
			ScrollCost cost = cost(talents, target);
			pay(user, cost.xpLevels(), cost.materials());
			ItemStack scroll = new ItemStack(scrollItem(target));
			if (target >= TALENTS) {
				ScrollItem.writeStep(scroll, talents.level(Upgrade.byWire(target - TALENTS)) + 1);
			}
			give(user, scroll);
			state = State.WON;
		}
	}

	private void refresh() {
		if (!(player instanceof ServerPlayer serverPlayer)) {
			return;
		}
		PlayerTalents talents = TalentRules.learned(serverPlayer).of(serverPlayer.getUUID());
		boolean[] learned = new boolean[TALENTS];
		boolean[] active = new boolean[TALENTS];
		for (Talent talent : Talent.values()) {
			// With scrolls not required, or in creative, machine parts need no learning.
			boolean free = !talent.needsSlot() && TalentRules.allows(serverPlayer, talent);
			learned[talent.wireIndex()] = talents.knows(talent) || free;
			active[talent.wireIndex()] = talents.activeIds().contains(talent.id()) || free;
		}
		int[] learnedWords = Words.pack(learned);
		int[] activeWords = Words.pack(active);
		for (int word = 0; word < WORDS; word++) {
			data.set(LEARNED + word, learnedWords[word]);
			data.set(ACTIVE + word, activeWords[word]);
		}
		for (Upgrade upgrade : Upgrade.values()) {
			data.set(UPGRADES + upgrade.wireIndex(), talents.level(upgrade));
		}
		data.set(TARGET, target);
		data.set(MOVES, puzzle == null ? 0 : puzzle.movesLeft());
		data.set(STATE, state.ordinal());
		data.set(TYPE, puzzle == null ? 0 : type.ordinal() + 1);
		data.set(CAN_GO_ON, puzzle != null && puzzle.canGoOn() ? 1 : 0);
		int[] view = new int[Puzzle.VIEW_SIZE];
		if (puzzle != null) {
			puzzle.view(view);
		}
		for (int i = 0; i < view.length; i++) {
			data.set(FIRST_VIEW + i, view[i]);
		}
	}

	// What the screen shows.

	public boolean learned(Talent talent) {
		return (data.get(LEARNED + talent.wireIndex() / 16) & 0xFFFF & 1 << talent.wireIndex() % 16) != 0;
	}

	public boolean active(Talent talent) {
		return (data.get(ACTIVE + talent.wireIndex() / 16) & 0xFFFF & 1 << talent.wireIndex() % 16) != 0;
	}

	public int level(Upgrade upgrade) {
		return data.get(UPGRADES + upgrade.wireIndex());
	}

	/** The scroll number of the puzzle. */
	public int target() {
		return data.get(TARGET);
	}

	public int movesLeft() {
		return data.get(MOVES);
	}

	public boolean canGoOn() {
		return data.get(CAN_GO_ON) != 0;
	}

	/** The puzzle on the table, or null. */
	public PuzzleType puzzleType() {
		int type = data.get(TYPE);
		return type == 0 ? null : PuzzleType.values()[type - 1];
	}

	/** One of the puzzle's numbers. They travel as 16 bits, so read them without a sign. */
	public int view(int index) {
		return data.get(FIRST_VIEW + index) & 0xFFFF;
	}

	public State state() {
		return State.values()[data.get(STATE)];
	}
}
