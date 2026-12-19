package com.easysort.gametest;

import com.easysort.core.machine.CableRules;
import com.easysort.platform.common.machine.ItemCableBlock;
import com.easysort.platform.common.machine.ItemCableBlock.Side;
import com.easysort.platform.common.machine.ItemCableBlockEntity;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Item cables really move items, and never make or lose any. */
public class CableGameTests {

	/** A copper cable with the given sides. Sides not named are joined only if a neighbour needs them. */
	private static BlockState cable(Object... sides) {
		BlockState state = MachineGameTests.block("item_cable_copper").defaultBlockState();
		for (int i = 0; i < sides.length; i += 2) {
			state = state.setValue(ItemCableBlock.side((Direction) sides[i]), (Side) sides[i + 1]);
		}
		return state;
	}

	private static Container container(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, net.minecraft.world.level.block.entity.BlockEntity.class) instanceof Container container
				? container : null;
	}

	private static int count(GameTestHelper helper, BlockPos pos, Item item) {
		Container container = container(helper, pos);
		int total = 0;
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			if (container.getItem(slot).is(item)) {
				total += container.getItem(slot).getCount();
			}
		}
		return total;
	}

	private static void put(GameTestHelper helper, BlockPos pos, ItemStack... stacks) {
		Container container = container(helper, pos);
		for (int i = 0; i < stacks.length; i++) {
			container.setItem(i, stacks[i]);
		}
	}

	/** Chest, Pull cable, Push cable, chest, in a row. */
	private static void line(GameTestHelper helper) {
		helper.setBlock(new BlockPos(0, 1, 1), Blocks.BARREL);
		helper.setBlock(new BlockPos(3, 1, 1), Blocks.BARREL);
		helper.setBlock(new BlockPos(1, 1, 1), cable(Direction.WEST, Side.PULL, Direction.EAST, Side.ARM));
		helper.setBlock(new BlockPos(2, 1, 1), cable(Direction.WEST, Side.ARM, Direction.EAST, Side.PUSH));
	}

	@GameTest(maxTicks = 120)
	public void aCableMovesItemsAndTheTotalStaysTheSame(GameTestHelper helper) {
		line(helper);
		BlockPos from = new BlockPos(0, 1, 1);
		BlockPos to = new BlockPos(3, 1, 1);
		put(helper, from, new ItemStack(Items.IRON_INGOT, 10), new ItemStack(Items.DIRT, 5));
		helper.runAfterDelay(45, () -> {
			int moved = count(helper, to, Items.IRON_INGOT);
			helper.assertTrue(moved >= 4 && moved % 4 == 0, Component.literal("moves are 4 items each, got " + moved));
			helper.assertTrue(count(helper, from, Items.IRON_INGOT) + moved == 10, Component.literal("iron was lost or made"));
			helper.assertTrue(count(helper, to, Items.DIRT) == 0, Component.literal("the iron slot goes first"));
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 120)
	public void aFullTargetKeepsTheItemsAtTheSource(GameTestHelper helper) {
		line(helper);
		BlockPos from = new BlockPos(0, 1, 1);
		BlockPos to = new BlockPos(3, 1, 1);
		put(helper, from, new ItemStack(Items.IRON_INGOT, 10));
		Container target = container(helper, to);
		for (int slot = 0; slot < target.getContainerSize(); slot++) {
			target.setItem(slot, new ItemStack(Items.STONE, 64));
		}
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(count(helper, from, Items.IRON_INGOT) == 10, Component.literal("nothing should leave a full line"));
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 120)
	public void aFilterLetsOnlyTheChosenItemsThrough(GameTestHelper helper) {
		line(helper);
		BlockPos from = new BlockPos(0, 1, 1);
		BlockPos to = new BlockPos(3, 1, 1);
		put(helper, from, new ItemStack(Items.IRON_INGOT, 10), new ItemStack(Items.DIRT, 10));
		ItemCableBlockEntity pull = helper.getBlockEntity(new BlockPos(1, 1, 1), ItemCableBlockEntity.class);
		// All but iron: the dirt moves.
		pull.setFilterBox(Direction.WEST, 0, new ItemStack(Items.IRON_INGOT));
		pull.setOnlyThese(Direction.WEST, false);
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(count(helper, to, Items.IRON_INGOT) == 0, Component.literal("iron should be kept back"));
			helper.assertTrue(count(helper, to, Items.DIRT) == 4, Component.literal("dirt should pass"));
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 120)
	public void aCableFeedsAFurnaceThroughItsTop(GameTestHelper helper) {
		BlockPos chest = new BlockPos(0, 2, 1);
		BlockPos furnace = new BlockPos(1, 1, 1);
		helper.setBlock(chest, Blocks.BARREL);
		helper.setBlock(furnace, Blocks.FURNACE);
		helper.setBlock(new BlockPos(1, 2, 1), cable(Direction.WEST, Side.PULL, Direction.DOWN, Side.PUSH));
		put(helper, chest, new ItemStack(Items.RAW_IRON, 10));
		helper.runAfterDelay(30, () -> {
			Container oven = container(helper, furnace);
			helper.assertTrue(oven.getItem(0).is(Items.RAW_IRON) && oven.getItem(0).getCount() == 4,
					Component.literal("the top is the input slot, got " + oven.getItem(0)));
			helper.assertTrue(oven.getItem(1).isEmpty() && oven.getItem(2).isEmpty(), Component.literal("fuel and output slots stay empty"));
			helper.succeed();
		});
	}

	/** A Pull cable, then a cable with a Push end up, then a cable with a Push end east. */
	private static void twoTargets(GameTestHelper helper) {
		helper.setBlock(new BlockPos(0, 1, 1), Blocks.BARREL);
		helper.setBlock(new BlockPos(2, 2, 1), Blocks.BARREL);
		helper.setBlock(new BlockPos(4, 1, 1), Blocks.BARREL);
		helper.setBlock(new BlockPos(1, 1, 1), cable(Direction.WEST, Side.PULL, Direction.EAST, Side.ARM));
		helper.setBlock(new BlockPos(2, 1, 1), cable(Direction.WEST, Side.ARM, Direction.EAST, Side.ARM, Direction.UP, Side.PUSH));
		helper.setBlock(new BlockPos(3, 1, 1), cable(Direction.WEST, Side.ARM, Direction.EAST, Side.PUSH));
	}

	@GameTest(maxTicks = 120)
	public void theNearestPushEndIsFilledFirst(GameTestHelper helper) {
		twoTargets(helper);
		put(helper, new BlockPos(0, 1, 1), new ItemStack(Items.IRON_INGOT, 10));
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(count(helper, new BlockPos(2, 2, 1), Items.IRON_INGOT) == 4, Component.literal("the near end takes all"));
			helper.assertTrue(count(helper, new BlockPos(4, 1, 1), Items.IRON_INGOT) == 0, Component.literal("the far end waits"));
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 120)
	public void aHigherPriorityIsFilledFirst(GameTestHelper helper) {
		twoTargets(helper);
		put(helper, new BlockPos(0, 1, 1), new ItemStack(Items.IRON_INGOT, 10));
		helper.getBlockEntity(new BlockPos(3, 1, 1), ItemCableBlockEntity.class).setPriority(Direction.EAST, 5);
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(count(helper, new BlockPos(4, 1, 1), Items.IRON_INGOT) == 4, Component.literal("the far end has priority"));
			helper.assertTrue(count(helper, new BlockPos(2, 2, 1), Items.IRON_INGOT) == 0, Component.literal("the near end waits"));
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 120)
	public void splitSharesBetweenPushEnds(GameTestHelper helper) {
		twoTargets(helper);
		put(helper, new BlockPos(0, 1, 1), new ItemStack(Items.IRON_INGOT, 10));
		helper.getBlockEntity(new BlockPos(1, 1, 1), ItemCableBlockEntity.class).setSplit(Direction.WEST, true);
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(count(helper, new BlockPos(2, 2, 1), Items.IRON_INGOT) == 2, Component.literal("half to the near end"));
			helper.assertTrue(count(helper, new BlockPos(4, 1, 1), Items.IRON_INGOT) == 2, Component.literal("half to the far end"));
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 120)
	public void anOffEndMovesNothing(GameTestHelper helper) {
		line(helper);
		put(helper, new BlockPos(0, 1, 1), new ItemStack(Items.IRON_INGOT, 10));
		helper.getBlockEntity(new BlockPos(1, 1, 1), ItemCableBlockEntity.class).setMode(Direction.WEST, CableRules.Mode.OFF);
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(count(helper, new BlockPos(0, 1, 1), Items.IRON_INGOT) == 10, Component.literal("Off must not pull"));
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 120)
	public void aCableDoesNotJoinAPowerCable(GameTestHelper helper) {
		helper.setBlock(new BlockPos(1, 1, 1), MachineGameTests.block("cable"));
		helper.setBlock(new BlockPos(2, 1, 1), cable());
		BlockState item = helper.getBlockState(new BlockPos(2, 1, 1));
		helper.assertTrue(item.getValue(ItemCableBlock.side(Direction.WEST)) == Side.NONE, Component.literal("an item cable joined a power cable"));
		helper.succeed();
	}

	/** What a player does: open the window of an end, press Pull and Push, set a filter. */
	@GameTest(maxTicks = 120)
	public void theEndWindowSetsPullPushAndTheFilter(GameTestHelper helper) {
		BlockPos from = new BlockPos(0, 1, 1);
		BlockPos to = new BlockPos(4, 1, 1);
		helper.setBlock(from, Blocks.BARREL);
		helper.setBlock(to, Blocks.BARREL);
		// Two cables, joined to each other and to a barrel each. Every end starts Off.
		helper.setBlock(new BlockPos(1, 1, 1), cable(Direction.WEST, Side.ARM, Direction.EAST, Side.ARM));
		helper.setBlock(new BlockPos(2, 1, 1), cable(Direction.WEST, Side.ARM, Direction.EAST, Side.ARM));
		helper.setBlock(new BlockPos(3, 1, 1), cable(Direction.WEST, Side.ARM, Direction.EAST, Side.ARM));
		put(helper, from, new ItemStack(Items.IRON_INGOT, 10), new ItemStack(Items.DIRT, 10));

		net.minecraft.server.level.ServerPlayer player = helper.makeMockServerPlayerInLevel();
		BlockPos first = helper.absolutePos(new BlockPos(1, 1, 1));
		player.snapTo(first.getX() + 0.5, first.getY() + 1.0, first.getZ() + 0.5);
		BlockPos last = helper.absolutePos(new BlockPos(3, 1, 1));
		// A click on the west arm of the first cable is the west end.
		helper.assertTrue(com.easysort.platform.common.machine.ItemCableBlock.endAt(helper.getLevel(), first,
				helper.getLevel().getBlockState(first), net.minecraft.world.phys.Vec3.atLowerCornerOf(first).add(0.1, 0.5, 0.5)) == Direction.WEST,
				Component.literal("the west arm should give the west end"));

		ItemCableBlockEntity pullCable = helper.getBlockEntity(new BlockPos(1, 1, 1), ItemCableBlockEntity.class);
		ItemCableBlockEntity pushCable = helper.getBlockEntity(new BlockPos(3, 1, 1), ItemCableBlockEntity.class);
		com.easysort.platform.common.machine.ItemCableMenu pull = new com.easysort.platform.common.machine.ItemCableMenu(1,
				player.getInventory(), pullCable, Direction.WEST);
		com.easysort.platform.common.machine.ItemCableMenu push = new com.easysort.platform.common.machine.ItemCableMenu(2,
				player.getInventory(), pushCable, Direction.EAST);
		helper.assertTrue(pull.clickMenuButton(player, com.easysort.platform.common.machine.ItemCableMenu.PULL), Component.literal("Pull refused"));
		helper.assertTrue(push.clickMenuButton(player, com.easysort.platform.common.machine.ItemCableMenu.PUSH), Component.literal("Push refused"));
		helper.assertTrue(pullCable.mode(Direction.WEST) == CableRules.Mode.PULL && pull.mode() == CableRules.Mode.PULL,
				Component.literal("the west end should be Pull"));
		helper.assertTrue(pushCable.mode(Direction.EAST) == CableRules.Mode.PUSH, Component.literal("the east end should be Push"));

		// Filter: only dirt, set by clicking the first box with dirt on the cursor.
		pull.setCarried(new ItemStack(Items.DIRT));
		pull.clicked(0, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, player);
		helper.assertTrue(pullCable.filterBox(Direction.WEST, 0).is(Items.DIRT), Component.literal("the filter box should hold a dirt picture"));
		helper.assertTrue(pull.getCarried().is(Items.DIRT), Component.literal("the real item stays on the cursor"));
		pull.setCarried(ItemStack.EMPTY);
		pull.clickMenuButton(player, com.easysort.platform.common.machine.ItemCableMenu.PRIORITY_UP);
		push.clickMenuButton(player, com.easysort.platform.common.machine.ItemCableMenu.PRIORITY_UP);
		helper.assertTrue(pushCable.priority(Direction.EAST) == 1, Component.literal("priority up"));
		pull.clickMenuButton(player, com.easysort.platform.common.machine.ItemCableMenu.SPLIT);
		helper.assertTrue(pullCable.split(Direction.WEST), Component.literal("split on"));

		helper.runAfterDelay(60, () -> {
			helper.assertTrue(count(helper, to, Items.DIRT) >= 4, Component.literal("dirt should pass, got " + count(helper, to, Items.DIRT)));
			helper.assertTrue(count(helper, to, Items.IRON_INGOT) == 0, Component.literal("iron is not on the list"));
			helper.assertTrue(last != null, Component.literal("ok"));
			helper.succeed();
		});
	}

	/** The simplest setup: a chest, one cable and a chest, with the ends set through the window. */
	@GameTest(maxTicks = 120)
	public void oneCableBetweenTwoChestsMovesItems(GameTestHelper helper) {
		BlockPos from = new BlockPos(0, 1, 1);
		BlockPos to = new BlockPos(2, 1, 1);
		helper.setBlock(from, Blocks.CHEST);
		helper.setBlock(to, Blocks.CHEST);
		helper.setBlock(new BlockPos(1, 1, 1), cable(Direction.WEST, Side.ARM, Direction.EAST, Side.ARM));
		put(helper, from, new ItemStack(Items.IRON_INGOT, 10));
		net.minecraft.server.level.ServerPlayer player = helper.makeMockServerPlayerInLevel();
		BlockPos cablePos = helper.absolutePos(new BlockPos(1, 1, 1));
		player.snapTo(cablePos.getX() + 0.5, cablePos.getY() + 1.0, cablePos.getZ() + 0.5);
		ItemCableBlockEntity cable = helper.getBlockEntity(new BlockPos(1, 1, 1), ItemCableBlockEntity.class);
		new com.easysort.platform.common.machine.ItemCableMenu(1, player.getInventory(), cable, Direction.WEST)
				.clickMenuButton(player, com.easysort.platform.common.machine.ItemCableMenu.PULL);
		new com.easysort.platform.common.machine.ItemCableMenu(2, player.getInventory(), cable, Direction.EAST)
				.clickMenuButton(player, com.easysort.platform.common.machine.ItemCableMenu.PUSH);
		helper.runAfterDelay(60, () -> {
			helper.assertTrue(count(helper, to, Items.IRON_INGOT) >= 4, Component.literal("iron should arrive, got " + count(helper, to, Items.IRON_INGOT)));
			helper.succeed();
		});
	}

	/** Cables set by placing: the sides come from the world, not from the test. */
	@GameTest(maxTicks = 120)
	public void cablesPlacedByHandJoinTheChestsAndMoveItems(GameTestHelper helper) {
		BlockPos from = new BlockPos(0, 1, 1);
		BlockPos to = new BlockPos(3, 1, 1);
		helper.setBlock(new BlockPos(1, 1, 1), MachineGameTests.block("item_cable_copper"));
		helper.setBlock(new BlockPos(2, 1, 1), MachineGameTests.block("item_cable_copper"));
		helper.setBlock(from, Blocks.CHEST);
		helper.setBlock(to, Blocks.CHEST);
		put(helper, from, new ItemStack(Items.IRON_INGOT, 10));
		BlockState a = helper.getBlockState(new BlockPos(1, 1, 1));
		helper.assertTrue(a.getValue(ItemCableBlock.side(Direction.WEST)) == Side.ARM, Component.literal("west should be an arm, got " + a));
		helper.assertTrue(a.getValue(ItemCableBlock.side(Direction.EAST)) == Side.ARM, Component.literal("east should be an arm to the next cable, got " + a));
		net.minecraft.server.level.ServerPlayer player = helper.makeMockServerPlayerInLevel();
		BlockPos cablePos = helper.absolutePos(new BlockPos(1, 1, 1));
		player.snapTo(cablePos.getX() + 0.5, cablePos.getY() + 1.0, cablePos.getZ() + 0.5);
		new com.easysort.platform.common.machine.ItemCableMenu(1, player.getInventory(),
				helper.getBlockEntity(new BlockPos(1, 1, 1), ItemCableBlockEntity.class), Direction.WEST)
				.clickMenuButton(player, com.easysort.platform.common.machine.ItemCableMenu.PULL);
		new com.easysort.platform.common.machine.ItemCableMenu(2, player.getInventory(),
				helper.getBlockEntity(new BlockPos(2, 1, 1), ItemCableBlockEntity.class), Direction.EAST)
				.clickMenuButton(player, com.easysort.platform.common.machine.ItemCableMenu.PUSH);
		helper.runAfterDelay(60, () -> {
			helper.assertTrue(count(helper, to, Items.IRON_INGOT) >= 4, Component.literal("iron should arrive, got " + count(helper, to, Items.IRON_INGOT)));
			helper.succeed();
		});
	}

	/** Everything a player does, through the same calls the game makes: place, right-click, press, wait. */
	@GameTest(maxTicks = 160)
	public void thePlayersWholeWayMovesItems(GameTestHelper helper) {
		net.minecraft.server.level.ServerPlayer player = helper.makeMockServerPlayerInLevel();
		BlockPos chestA = helper.absolutePos(new BlockPos(0, 1, 1));
		BlockPos chestB = helper.absolutePos(new BlockPos(4, 1, 1));
		player.snapTo(chestA.getX() + 2.5, chestA.getY() + 1.0, chestA.getZ() + 0.5);
		helper.setBlock(new BlockPos(0, 1, 1), Blocks.CHEST);
		helper.setBlock(new BlockPos(4, 1, 1), Blocks.CHEST);
		put(helper, new BlockPos(0, 1, 1), new ItemStack(Items.IRON_INGOT, 10));
		Block copper = MachineGameTests.block("item_cable_copper");
		// Three cables, each placed against the one before, like a player building a line.
		for (int x = 1; x <= 3; x++) {
			BlockPos against = helper.absolutePos(new BlockPos(x - 1, 1, 1));
			ItemStack held = new ItemStack(copper);
			player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, held);
			net.minecraft.world.InteractionResult placed = held.useOn(new net.minecraft.world.item.context.UseOnContext(
					player, net.minecraft.world.InteractionHand.MAIN_HAND,
					new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(against), Direction.EAST, against, false)));
			helper.assertTrue(placed.consumesAction(), Component.literal("placing cable " + x + " failed: " + placed));
		}
		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		BlockPos first = helper.absolutePos(new BlockPos(1, 1, 1));
		BlockPos last = helper.absolutePos(new BlockPos(3, 1, 1));
		helper.assertTrue(helper.getLevel().getBlockState(first).getValue(ItemCableBlock.side(Direction.WEST)) == Side.ARM,
				Component.literal("the first cable should reach the chest: " + helper.getLevel().getBlockState(first)));
		helper.assertTrue(helper.getLevel().getBlockState(last).getValue(ItemCableBlock.side(Direction.EAST)) == Side.ARM,
				Component.literal("the last cable should reach the chest: " + helper.getLevel().getBlockState(last)));

		// Right-click each end with an empty hand, then press the button in the window that opens.
		rightClickEnd(helper, player, first, Direction.WEST, com.easysort.platform.common.machine.ItemCableMenu.PULL);
		rightClickEnd(helper, player, last, Direction.EAST, com.easysort.platform.common.machine.ItemCableMenu.PUSH);
		helper.assertTrue(helper.getLevel().getBlockState(first).getValue(ItemCableBlock.side(Direction.WEST)) == Side.PULL,
				Component.literal("the first end should be Pull: " + helper.getLevel().getBlockState(first)));
		helper.assertTrue(helper.getLevel().getBlockState(last).getValue(ItemCableBlock.side(Direction.EAST)) == Side.PUSH,
				Component.literal("the last end should be Push: " + helper.getLevel().getBlockState(last)));
		helper.runAfterDelay(100, () -> {
			helper.assertTrue(count(helper, new BlockPos(4, 1, 1), Items.IRON_INGOT) >= 4,
					Component.literal("iron should arrive, got " + count(helper, new BlockPos(4, 1, 1), Items.IRON_INGOT)));
			helper.assertTrue(chestB != null, Component.literal("ok"));
			helper.succeed();
		});
	}

	private static void rightClickEnd(GameTestHelper helper, net.minecraft.server.level.ServerPlayer player, BlockPos cable,
			Direction end, int button) {
		net.minecraft.world.phys.Vec3 on = net.minecraft.world.phys.Vec3.atLowerCornerOf(cable).add(0.5 + end.getStepX() * 0.35,
				0.5 + end.getStepY() * 0.35, 0.5 + end.getStepZ() * 0.35);
		net.minecraft.world.InteractionResult result = helper.getLevel().getBlockState(cable).useWithoutItem(helper.getLevel(), player,
				new net.minecraft.world.phys.BlockHitResult(on, end.getOpposite(), cable, false));
		helper.assertTrue(player.containerMenu instanceof com.easysort.platform.common.machine.ItemCableMenu,
				Component.literal("the window did not open: " + result + " " + player.containerMenu));
		com.easysort.platform.common.machine.ItemCableMenu menu = (com.easysort.platform.common.machine.ItemCableMenu) player.containerMenu;
		helper.assertTrue(menu.side() == end, Component.literal("the window is for " + menu.side() + ", not " + end));
		helper.assertTrue(menu.clickMenuButton(player, button), Component.literal("the button was refused"));
		player.closeContainer();
	}

	/** A straight line of cables from x = 1 to x = {@code length}, between two chests, Pull at one end and Push at the other. */
	private static void longLine(GameTestHelper helper, int length, int pumpAt) {
		helper.setBlock(new BlockPos(0, 1, 1), Blocks.BARREL);
		helper.setBlock(new BlockPos(length + 1, 1, 1), Blocks.BARREL);
		for (int x = 1; x <= length; x++) {
			Side west = x == 1 ? Side.PULL : Side.ARM;
			Side east = x == length ? Side.PUSH : Side.ARM;
			BlockState state = (x == pumpAt ? MachineGameTests.block("item_pump") : MachineGameTests.block("item_cable_copper")).defaultBlockState()
					.setValue(ItemCableBlock.side(Direction.WEST), x == pumpAt ? Side.ARM : west)
					.setValue(ItemCableBlock.side(Direction.EAST), x == pumpAt ? Side.ARM : east);
			helper.setBlock(new BlockPos(x, 1, 1), state);
		}
		put(helper, new BlockPos(0, 1, 1), new ItemStack(Items.IRON_INGOT, 10));
	}

	@GameTest(maxTicks = 160)
	public void aLineLongerThanCopperReachesNothingWithoutAPump(GameTestHelper helper) {
		int length = CableRules.Tier.COPPER.length() + 2;
		longLine(helper, length, -1);
		helper.runAfterDelay(100, () -> {
			helper.assertTrue(count(helper, new BlockPos(length + 1, 1, 1), Items.IRON_INGOT) == 0,
					Component.literal("a line of " + length + " cables is too long for copper"));
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 160)
	public void aPumpLetsTheSameLineWork(GameTestHelper helper) {
		int length = CableRules.Tier.COPPER.length() + 2;
		longLine(helper, length, 5);
		helper.runAfterDelay(100, () -> {
			helper.assertTrue(count(helper, new BlockPos(length + 1, 1, 1), Items.IRON_INGOT) >= 4,
					Component.literal("the pump should make the line reach, got " + count(helper, new BlockPos(length + 1, 1, 1), Items.IRON_INGOT)));
			helper.succeed();
		});
	}

	@GameTest
	public void aPumpNeverJoinsAContainer(GameTestHelper helper) {
		helper.setBlock(new BlockPos(1, 1, 1), MachineGameTests.block("item_pump"));
		helper.setBlock(new BlockPos(0, 1, 1), Blocks.CHEST);
		helper.setBlock(new BlockPos(2, 1, 1), MachineGameTests.block("item_cable_copper"));
		BlockState pump = helper.getBlockState(new BlockPos(1, 1, 1));
		helper.assertTrue(pump.getValue(ItemCableBlock.side(Direction.WEST)) == Side.NONE, Component.literal("a pump touched a chest: " + pump));
		helper.assertTrue(pump.getValue(ItemCableBlock.side(Direction.EAST)) == Side.ARM, Component.literal("a pump should join a cable: " + pump));
		helper.succeed();
	}

	// Another mod's storage: every emerald block in the test world is a storage that is not a vanilla container.
	private static final java.util.Map<BlockPos, net.minecraft.world.SimpleContainer> STORAGES = new java.util.HashMap<>();

	static {
		net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.registerForBlocks(
				(level, pos, state, entity, face) -> net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage.of(
						STORAGES.computeIfAbsent(pos.immutable(), each -> new net.minecraft.world.SimpleContainer(9)), face),
				Blocks.EMERALD_BLOCK);
	}

	private static net.minecraft.world.SimpleContainer storage(GameTestHelper helper, BlockPos pos) {
		return STORAGES.computeIfAbsent(helper.absolutePos(pos).immutable(), each -> new net.minecraft.world.SimpleContainer(9));
	}

	private static int stored(net.minecraft.world.SimpleContainer container, Item item) {
		int total = 0;
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			if (container.getItem(slot).is(item)) {
				total += container.getItem(slot).getCount();
			}
		}
		return total;
	}

	@GameTest(maxTicks = 120)
	public void cablesFillAnotherModsStorage(GameTestHelper helper) {
		helper.setBlock(new BlockPos(0, 1, 1), Blocks.BARREL);
		helper.setBlock(new BlockPos(1, 1, 1), cable(Direction.WEST, Side.PULL, Direction.EAST, Side.PUSH));
		helper.setBlock(new BlockPos(2, 1, 1), Blocks.EMERALD_BLOCK);
		put(helper, new BlockPos(0, 1, 1), new ItemStack(Items.IRON_INGOT, 10));
		net.minecraft.world.SimpleContainer target = storage(helper, new BlockPos(2, 1, 1));
		helper.runAfterDelay(50, () -> {
			int arrived = stored(target, Items.IRON_INGOT);
			helper.assertTrue(arrived >= 4 && arrived % 4 == 0, Component.literal("iron should reach the other mod's storage, got " + arrived));
			helper.assertTrue(arrived + count(helper, new BlockPos(0, 1, 1), Items.IRON_INGOT) == 10, Component.literal("items were lost or made"));
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 120)
	public void cablesEmptyAnotherModsStorage(GameTestHelper helper) {
		net.minecraft.world.SimpleContainer source = storage(helper, new BlockPos(0, 1, 1));
		source.clearContent();
		source.setItem(0, new ItemStack(Items.IRON_INGOT, 10));
		helper.setBlock(new BlockPos(0, 1, 1), Blocks.EMERALD_BLOCK);
		helper.setBlock(new BlockPos(1, 1, 1), cable(Direction.WEST, Side.PULL, Direction.EAST, Side.PUSH));
		helper.setBlock(new BlockPos(2, 1, 1), Blocks.BARREL);
		helper.runAfterDelay(50, () -> {
			int arrived = count(helper, new BlockPos(2, 1, 1), Items.IRON_INGOT);
			helper.assertTrue(arrived >= 4 && arrived % 4 == 0, Component.literal("iron should come out of the other mod's storage, got " + arrived));
			helper.assertTrue(arrived + stored(source, Items.IRON_INGOT) == 10, Component.literal("items were lost or made"));
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 120)
	public void anotherModsStorageJoinsACableWhenItIsPlaced(GameTestHelper helper) {
		helper.setBlock(new BlockPos(1, 1, 1), MachineGameTests.block("item_cable_copper"));
		helper.setBlock(new BlockPos(0, 1, 1), Blocks.EMERALD_BLOCK);
		BlockState state = helper.getBlockState(new BlockPos(1, 1, 1));
		helper.assertTrue(state.getValue(ItemCableBlock.side(Direction.WEST)) == Side.ARM, Component.literal("the storage should get an arm: " + state));
		helper.succeed();
	}

	@GameTest
	public void theEndsSayWhenALineNeedsAPump(GameTestHelper helper) {
		int length = CableRules.Tier.COPPER.length() + 2;
		longLine(helper, length, -1);
		ItemCableBlockEntity pull = helper.getBlockEntity(new BlockPos(1, 1, 1), ItemCableBlockEntity.class);
		ItemCableBlockEntity push = helper.getBlockEntity(new BlockPos(length, 1, 1), ItemCableBlockEntity.class);
		helper.assertTrue(pull.status(Direction.WEST).kind() == com.easysort.platform.common.machine.CableStatus.Kind.PULL_FAR,
				Component.literal("the Pull end should say it is too far: " + pull.status(Direction.WEST)));
		helper.assertTrue(push.status(Direction.EAST).kind() == com.easysort.platform.common.machine.CableStatus.Kind.PUSH_FAR,
				Component.literal("the Push end should say it is too far: " + push.status(Direction.EAST)));
		helper.succeed();
	}

	@GameTest
	public void thePumpMakesTheEndsSayAllIsWell(GameTestHelper helper) {
		int length = CableRules.Tier.COPPER.length() + 2;
		longLine(helper, length, 5);
		ItemCableBlockEntity pull = helper.getBlockEntity(new BlockPos(1, 1, 1), ItemCableBlockEntity.class);
		ItemCableBlockEntity push = helper.getBlockEntity(new BlockPos(length, 1, 1), ItemCableBlockEntity.class);
		helper.assertTrue(pull.status(Direction.WEST).kind() == com.easysort.platform.common.machine.CableStatus.Kind.PULL_OK
				&& pull.status(Direction.WEST).near() == 1, Component.literal("the Pull end should reach the Push end: " + pull.status(Direction.WEST)));
		helper.assertTrue(push.status(Direction.EAST).kind() == com.easysort.platform.common.machine.CableStatus.Kind.PUSH_OK,
				Component.literal("the Push end should be reached: " + push.status(Direction.EAST)));
		helper.succeed();
	}

	@GameTest
	public void aLonelyEndSaysNothingIsJoined(GameTestHelper helper) {
		helper.setBlock(new BlockPos(0, 1, 1), Blocks.BARREL);
		helper.setBlock(new BlockPos(1, 1, 1), cable(Direction.WEST, Side.PULL));
		ItemCableBlockEntity pull = helper.getBlockEntity(new BlockPos(1, 1, 1), ItemCableBlockEntity.class);
		helper.assertTrue(pull.status(Direction.WEST).kind() == com.easysort.platform.common.machine.CableStatus.Kind.PULL_NONE,
				Component.literal("no Push end is joined: " + pull.status(Direction.WEST)));
		helper.succeed();
	}
}
