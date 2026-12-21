package com.easysort.gametest;

import net.minecraft.server.level.ServerPlayer;
import com.easysort.platform.common.desk.DeskMenu;
import com.easysort.core.desk.StackMerge;
import com.easysort.core.desk.PuzzleType;
import net.minecraft.resources.Identifier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTab;
import com.easysort.core.favorite.FavoriteSlots;
import com.easysort.core.talent.Limits;
import com.easysort.core.talent.Talent;
import com.easysort.core.talent.Upgrade;
import com.easysort.platform.common.LearnedTalents;
import net.minecraft.nbt.NbtOps;
import java.util.Set;
import java.util.UUID;
import com.easysort.core.sort.SortKey;
import com.easysort.platform.common.FavoritesCodec;
import com.easysort.platform.common.PlayerFavorites;
import com.easysort.platform.common.PlayerInventoryActions;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Favorites finding their way back to their slots, in a real player inventory. */
public class FavoriteGameTests {

	private static final String SWORD = "minecraft:diamond_sword";
	private static final String TORCH = "minecraft:torch";
	private static final String DIRT = "minecraft:dirt";

	@GameTest
	public void talentsSurviveSaving(GameTestHelper helper) {
		LearnedTalents data = new LearnedTalents();
		UUID player = UUID.randomUUID();
		data.of(player).learn(Talent.FAVORITES);
		data.of(player).upgrade(Upgrade.MORE_STARS);

		LearnedTalents loaded = LearnedTalents.CODEC.parse(NbtOps.INSTANCE,
				LearnedTalents.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow()).getOrThrow();
		Limits limits = loaded.of(player).limits();
		helper.assertTrue(limits.talents().equals(Set.of(Talent.FAVORITES)) && limits.stars() == 9,
				Component.literal("got " + limits));
		helper.succeed();
	}

	@GameTest
	public void easySortTabHoldsEveryScroll(GameTestHelper helper) {
		CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(Identifier.fromNamespaceAndPath("easysort", "easysort"));
		helper.assertTrue(tab != null, Component.literal("no Easy Sort tab"));
		tab.buildContents(new CreativeModeTab.ItemDisplayParameters(helper.getLevel().enabledFeatures(), false,
				helper.getLevel().registryAccess()));
		helper.assertTrue(tab.getDisplayItems().size() == Talent.wireCount() + Upgrade.wireCount() + 19 + 3, // + the block item, the item and the handbook of the test add-on
				Component.literal("tab has " + tab.getDisplayItems().size()));
		helper.succeed();
	}

	@GameTest
	public void leavingThePuzzleIsFreeAndAnotherOneCostsALevel(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.giveExperienceLevels(12);
		player.getInventory().add(new ItemStack(Items.COPPER_INGOT, 3));
		player.getInventory().add(new ItemStack(Items.PAPER, 1));
		DeskMenu.force(player.getUUID(), PuzzleType.STACK_MERGE);
		DeskMenu menu = new DeskMenu(1, player.getInventory());

		menu.clickMenuButton(player, DeskMenu.SOLVE + Talent.FAVORITES.wireIndex());
		helper.assertTrue(menu.puzzleType() == PuzzleType.STACK_MERGE && menu.state() == DeskMenu.State.PLAYING,
				Component.literal("forced puzzle, got " + menu.puzzleType() + " " + menu.state()));
		helper.assertTrue(menu.view(StackMerge.SIDE * StackMerge.SIDE) == 5, Component.literal("target 32"));
		menu.clickMenuButton(player, DeskMenu.LEAVE);
		helper.assertTrue(player.experienceLevel == 12 && player.getInventory().countItem(Items.COPPER_INGOT) == 3,
				Component.literal("leaving is free"));

		menu.clickMenuButton(player, DeskMenu.SOLVE + Talent.FAVORITES.wireIndex());
		menu.clickMenuButton(player, DeskMenu.CHANGE);
		helper.assertTrue(menu.puzzleType() != PuzzleType.STACK_MERGE && player.experienceLevel == 11,
				Component.literal("another puzzle for one level, got " + menu.puzzleType() + " " + player.experienceLevel));
		DeskMenu.force(player.getUUID(), null);
		helper.succeed();
	}

	@GameTest
	public void onlyTheAllowedNumberOfStarsCounts(GameTestHelper helper) {
		FavoriteSlots favorites = new FavoriteSlots(Map.of(1, DIRT, 2, DIRT, 3, DIRT, 4, DIRT));
		favorites.setKeepCount(4, 5);
		favorites.setAutoRefill(4, true);
		FavoriteSlots allowed = favorites.restrictedTo(true, true, true, 3);
		helper.assertTrue(allowed.keepCounts().isEmpty() && allowed.autoRefillSlots().isEmpty(),
				Component.literal("a paused star does not refill"));
		helper.assertTrue(allowed.asMap().keySet().equals(Set.of(1, 2, 3)) && favorites.size() == 4,
				Component.literal("three count, none are deleted"));
		helper.succeed();
	}

	@GameTest
	public void restockStopsAtTheSlotsNumber(GameTestHelper helper) {
		Inventory inventory = inventory(helper);
		inventory.setItem(0, new ItemStack(Items.DIRT, 10));
		inventory.setItem(2, new ItemStack(Items.DIRT, 5));
		FavoriteSlots favorites = new FavoriteSlots(Map.of(0, DIRT, 1, TORCH));
		favorites.setKeepCount(0, 32);
		favorites.setKeepCount(1, 16);
		Container chest = new SimpleContainer(4);
		chest.setItem(0, new ItemStack(Items.DIRT, 64));
		chest.setItem(1, new ItemStack(Items.TORCH, 64));
		chest.setItem(2, new ItemStack(Items.DIRT, 64));

		PlayerInventoryActions.restock(chest, inventory, favorites);

		expect(helper, inventory, 0, Items.DIRT, 32);
		expect(helper, inventory, 1, Items.TORCH, 16);
		expect(helper, inventory, 2, Items.DIRT, 64);
		helper.assertTrue(chest.countItem(Items.DIRT) == 47 && chest.countItem(Items.TORCH) == 48, Component.literal("nothing lost or copied"));
		helper.succeed();
	}

	@GameTest
	public void keepFullOnlyAddsUpToTheNumber(GameTestHelper helper) {
		Inventory inventory = inventory(helper);
		inventory.setItem(0, new ItemStack(Items.DIRT, 10));
		inventory.setItem(2, new ItemStack(Items.DIRT, 50));
		inventory.setItem(3, new ItemStack(Items.APPLE, 1));
		FavoriteSlots favorites = new FavoriteSlots(Map.of(0, DIRT, 1, TORCH, 2, DIRT, 3, DIRT));
		for (int slot = 0; slot < 4; slot++) {
			favorites.setKeepCount(slot, 32);
		}
		Container chest = new SimpleContainer(4);
		chest.setItem(0, new ItemStack(Items.DIRT, 15));
		chest.setItem(1, new ItemStack(Items.TORCH, 64));
		chest.setItem(2, new ItemStack(Items.DIRT, 64));

		ByteBuf buffer = Unpooled.buffer();
		FavoritesCodec.TAGGED_CODEC.encode(buffer, favorites);
		PlayerInventoryActions.keepFull(chest, inventory, FavoritesCodec.TAGGED_CODEC.decode(buffer));

		expect(helper, inventory, 0, Items.DIRT, 32);
		expect(helper, inventory, 1, Items.TORCH, 32);
		expect(helper, inventory, 2, Items.DIRT, 50);
		expect(helper, inventory, 3, Items.APPLE, 1);
		helper.assertTrue(chest.countItem(Items.DIRT) == 57 && chest.countItem(Items.TORCH) == 32, Component.literal("only what was needed"));
		helper.succeed();
	}

	@GameTest
	public void putAllKeepsFavoritesAndWhatDoesNotFit(GameTestHelper helper) {
		Inventory inventory = inventory(helper);
		inventory.setItem(0, new ItemStack(Items.DIAMOND_SWORD));
		inventory.setItem(1, new ItemStack(Items.TORCH, 40));
		inventory.setItem(9, new ItemStack(Items.DIRT, 30));
		inventory.setItem(10, new ItemStack(Items.APPLE, 5));
		Container chest = new SimpleContainer(1);
		chest.setItem(0, new ItemStack(Items.TORCH, 50));

		PlayerInventoryActions.depositAll(inventory, chest, new FavoriteSlots(Map.of(0, SWORD)), stack -> true);

		helper.assertTrue(inventory.getItem(0).is(Items.DIAMOND_SWORD), Component.literal("favorites stay"));
		helper.assertTrue(chest.countItem(Items.TORCH) == 64 && inventory.countItem(Items.TORCH) == 26,
				Component.literal("the stack fills up and the rest stays"));
		helper.assertTrue(chest.countItem(Items.TORCH) + inventory.countItem(Items.TORCH) == 90
				&& chest.countItem(Items.DIRT) + inventory.countItem(Items.DIRT) == 30
				&& inventory.countItem(Items.APPLE) == 5, Component.literal("nothing is lost or copied"));
		helper.succeed();
	}

	@GameTest
	public void takeAllFillsFavoriteSlotsAndKeepsWhatDoesNotFit(GameTestHelper helper) {
		Inventory inventory = inventory(helper);
		for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
			inventory.setItem(i, new ItemStack(Items.STONE, 64));
		}
		inventory.setItem(0, ItemStack.EMPTY);
		inventory.setItem(20, ItemStack.EMPTY);
		Container chest = new SimpleContainer(27);
		chest.setItem(0, new ItemStack(Items.APPLE, 3));
		chest.setItem(1, new ItemStack(Items.DIAMOND_SWORD));
		chest.setItem(2, new ItemStack(Items.DIRT, 7));

		PlayerInventoryActions.takeAll(chest, inventory, new FavoriteSlots(Map.of(0, SWORD)));

		helper.assertTrue(inventory.getItem(0).is(Items.DIAMOND_SWORD), Component.literal("the favorite goes to its slot"));
		helper.assertTrue(inventory.getItem(20).is(Items.APPLE), Component.literal("the free slot is used"));
		helper.assertTrue(chest.countItem(Items.DIRT) == 7, Component.literal("what does not fit stays"));
		helper.succeed();
	}

	@GameTest
	public void aTaggedFavoriteIsOneExactSword(GameTestHelper helper) {
		Inventory inventory = inventory(helper);
		inventory.setItem(0, new ItemStack(Items.DIAMOND_SWORD));
		inventory.setItem(20, new ItemStack(Items.DIAMOND_SWORD));
		PlayerFavorites.addTag(inventory, 20, "mine");
		FavoriteSlots favorites = new FavoriteSlots(Map.of(0, SWORD), Map.of(0, "mine"));

		PlayerInventoryActions.sort(inventory, SortKey.ITEM_ID, favorites);
		helper.assertTrue("mine".equals(PlayerFavorites.tag(inventory.getItem(0))), Component.literal("Sort must bring the tagged sword back"));

		Container chest = new SimpleContainer(27);
		chest.setItem(0, new ItemStack(Items.DIAMOND_SWORD));
		PlayerInventoryActions.quickStack(inventory, chest, favorites);
		helper.assertTrue("mine".equals(PlayerFavorites.tag(inventory.getItem(0))), Component.literal("Quick Stack must keep the tagged sword"));
		helper.assertTrue(chest.countItem(Items.DIAMOND_SWORD) == 2, Component.literal("the other sword is not a favorite"));

		// The tagged sword is now in the chest, between the two others.
		chest.setItem(5, inventory.getItem(0));
		inventory.setItem(0, ItemStack.EMPTY);
		PlayerInventoryActions.restock(chest, inventory, favorites);
		helper.assertTrue("mine".equals(PlayerFavorites.tag(inventory.getItem(0))), Component.literal("Restock must take the tagged sword"));
		helper.succeed();
	}

	/** Must end: an untagged twin in a main storage favorite slot is not a source for that slot. */
	@GameTest
	public void aTwinInTheFavoriteSlotDoesNotLoopForever(GameTestHelper helper) {
		Inventory inventory = inventory(helper);
		inventory.setItem(12, new ItemStack(Items.DIAMOND_SWORD));

		PlayerInventoryActions.sort(inventory, SortKey.ITEM_ID, new FavoriteSlots(Map.of(12, SWORD), Map.of(12, "gone")));

		helper.assertTrue(inventory.countItem(Items.DIAMOND_SWORD) == 1, Component.literal("the twin must survive"));
		helper.succeed();
	}

	@GameTest
	public void tagsAreOnlyWrittenOnceAndOnlyOnItemsWithDurability(GameTestHelper helper) {
		Inventory inventory = inventory(helper);
		inventory.setItem(0, new ItemStack(Items.DIAMOND_SWORD));
		inventory.setItem(1, new ItemStack(Items.TORCH, 64));
		PlayerFavorites.addTag(inventory, 0, "first");
		PlayerFavorites.addTag(inventory, 0, "second");
		PlayerFavorites.addTag(inventory, 1, "torch");
		PlayerFavorites.addTag(inventory, 99, "outside");
		inventory.setItem(2, new ItemStack(Items.TOTEM_OF_UNDYING));
		PlayerFavorites.addTag(inventory, 2, "totem");
		helper.assertTrue(PlayerFavorites.tag(inventory.getItem(2)) == null, Component.literal("a spare totem must still count"));

		helper.assertTrue("first".equals(PlayerFavorites.tag(inventory.getItem(0))), Component.literal("a tag is never replaced"));
		helper.assertTrue(PlayerFavorites.tag(inventory.getItem(1)) == null, Component.literal("torches must keep stacking"));

		FavoriteSlots favorites = new FavoriteSlots(Map.of(0, SWORD, 1, TORCH), Map.of(0, "first"));
		ByteBuf buffer = Unpooled.buffer();
		FavoritesCodec.TAGGED_CODEC.encode(buffer, favorites);
		FavoriteSlots decoded = FavoritesCodec.TAGGED_CODEC.decode(buffer);
		helper.assertTrue(decoded.asMap().equals(favorites.asMap()) && decoded.tags().equals(favorites.tags()),
				Component.literal("tags must survive the network"));
		helper.succeed();
	}

	@GameTest
	public void sortPutsFavoritesIntoEmptyAndOccupiedSlots(GameTestHelper helper) {
		Inventory inventory = inventory(helper);
		inventory.setItem(9, new ItemStack(Items.DIAMOND_SWORD));
		inventory.setItem(10, new ItemStack(Items.TORCH, 5));
		inventory.setItem(11, new ItemStack(Items.TORCH, 20));
		inventory.setItem(0, new ItemStack(Items.STONE, 3));
		inventory.setItem(1, new ItemStack(Items.APPLE, 1));

		// Hotbar slot 0 holds something else, main slot 25 is empty.
		PlayerInventoryActions.sort(inventory, SortKey.ITEM_ID, new FavoriteSlots(Map.of(0, SWORD, 25, TORCH)));

		expect(helper, inventory, 0, Items.DIAMOND_SWORD, 1);
		expect(helper, inventory, 25, Items.TORCH, 25);
		expect(helper, inventory, 1, Items.APPLE, 1);
		expect(helper, inventory, 9, Items.STONE, 3);
		helper.assertTrue(inventory.getItem(10).isEmpty(), Component.literal("the other torches must be in the favorite stack"));
		helper.succeed();
	}

	@GameTest
	public void sortFillsUpFavoriteStacksAndSortsTheRest(GameTestHelper helper) {
		Inventory inventory = inventory(helper);
		inventory.setItem(20, new ItemStack(Items.CHEST, 10));
		inventory.setItem(30, new ItemStack(Items.CHEST, 25));
		inventory.setItem(3, new ItemStack(Items.TORCH, 60));
		inventory.setItem(15, new ItemStack(Items.TORCH, 10));
		inventory.setItem(1, new ItemStack(Items.TORCH, 7));
		FavoriteSlots favorites = new FavoriteSlots(Map.of(20, "minecraft:chest", 3, TORCH));

		PlayerInventoryActions.sort(inventory, SortKey.ITEM_ID, favorites);

		expect(helper, inventory, 20, Items.CHEST, 35);
		expect(helper, inventory, 3, Items.TORCH, 64);
		expect(helper, inventory, 9, Items.TORCH, 6);
		// Not a favorite and in the hotbar: never touched.
		expect(helper, inventory, 1, Items.TORCH, 7);
		helper.succeed();
	}

	@GameTest
	public void sortNeverMixesDifferentItemsIntoAFavoriteStack(GameTestHelper helper) {
		Inventory inventory = inventory(helper);
		ItemStack named = new ItemStack(Items.CHEST, 25);
		named.set(DataComponents.CUSTOM_NAME, Component.literal("Loot"));
		inventory.setItem(20, new ItemStack(Items.CHEST, 10));
		inventory.setItem(30, named);

		PlayerInventoryActions.sort(inventory, SortKey.ITEM_ID, new FavoriteSlots(Map.of(20, "minecraft:chest")));

		expect(helper, inventory, 20, Items.CHEST, 10);
		expect(helper, inventory, 9, Items.CHEST, 25);
		helper.assertTrue(inventory.getItem(9).getHoverName().getString().equals("Loot"), Component.literal("the name must survive"));
		helper.succeed();
	}

	@GameTest
	public void sortPutsFavoritesThatBlockEachOtherIntoPlace(GameTestHelper helper) {
		Inventory inventory = inventory(helper);
		inventory.setItem(0, new ItemStack(Items.DIRT, 2));
		inventory.setItem(20, new ItemStack(Items.DIAMOND_SWORD));
		inventory.setItem(30, new ItemStack(Items.TORCH, 4));

		PlayerInventoryActions.sort(inventory, SortKey.ITEM_ID, new FavoriteSlots(Map.of(0, SWORD, 20, TORCH, 30, DIRT)));

		expect(helper, inventory, 0, Items.DIAMOND_SWORD, 1);
		expect(helper, inventory, 20, Items.TORCH, 4);
		expect(helper, inventory, 30, Items.DIRT, 2);
		helper.succeed();
	}

	@GameTest
	public void sortNeverTakesAFavoriteOutOfItsSlotForAnother(GameTestHelper helper) {
		Inventory inventory = inventory(helper);
		inventory.setItem(20, new ItemStack(Items.DIAMOND_SWORD));
		inventory.setItem(2, new ItemStack(Items.DIAMOND_SWORD));

		// Slot 0 wants a sword too, but the only others are a favorite and in the hotbar.
		PlayerInventoryActions.sort(inventory, SortKey.ITEM_ID, new FavoriteSlots(Map.of(0, SWORD, 20, SWORD)));

		expect(helper, inventory, 20, Items.DIAMOND_SWORD, 1);
		expect(helper, inventory, 2, Items.DIAMOND_SWORD, 1);
		helper.assertTrue(inventory.getItem(0).isEmpty(), Component.literal("slot 0 must stay empty"));
		helper.succeed();
	}

	@GameTest
	public void restockTakesMissingFavoritesFromTheContainer(GameTestHelper helper) {
		Inventory inventory = inventory(helper);
		Container chest = new SimpleContainer(27);
		chest.setItem(3, new ItemStack(Items.DIAMOND_SWORD));
		chest.setItem(4, new ItemStack(Items.TORCH, 10));
		chest.setItem(5, new ItemStack(Items.TORCH, 30));
		inventory.setItem(0, new ItemStack(Items.STONE, 3));

		PlayerInventoryActions.restock(chest, inventory, new FavoriteSlots(Map.of(0, SWORD, 25, TORCH)));

		expect(helper, inventory, 0, Items.DIAMOND_SWORD, 1);
		expect(helper, inventory, 25, Items.TORCH, 40);
		expect(helper, inventory, 9, Items.STONE, 3);
		helper.assertTrue(chest.isEmpty(), Component.literal("everything taken must be gone from the chest"));
		helper.succeed();
	}

	@GameTest
	public void restockLeavesTheFavoriteWhenThereIsNoRoomForWhatIsInItsSlot(GameTestHelper helper) {
		Inventory inventory = inventory(helper);
		for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
			inventory.setItem(i, new ItemStack(Items.STONE, 64));
		}
		Container chest = new SimpleContainer(27);
		chest.setItem(3, new ItemStack(Items.DIAMOND_SWORD));

		PlayerInventoryActions.restock(chest, inventory, new FavoriteSlots(Map.of(0, SWORD)));

		expect(helper, inventory, 0, Items.STONE, 64);
		expect(helper, chest, 3, Items.DIAMOND_SWORD, 1);
		helper.succeed();
	}

	@GameTest
	public void noActionEverCreatesOrLosesItems(GameTestHelper helper) {
		Random random = new Random(42);
		List<Item> items = List.of(Items.DIRT, Items.TORCH, Items.DIAMOND_SWORD, Items.STONE, Items.APPLE);
		List<String> ids = List.of(DIRT, TORCH, SWORD, "minecraft:stone", "minecraft:apple");
		for (int round = 0; round < 2000; round++) {
			Inventory inventory = inventory(helper);
			Container chest = new SimpleContainer(27);
			fill(inventory, Inventory.INVENTORY_SIZE, items, random);
			fill(chest, 27, items, random);
			Map<Integer, String> favorites = new HashMap<>();
			for (int i = random.nextInt(12); i > 0; i--) {
				favorites.put(random.nextInt(Inventory.INVENTORY_SIZE), ids.get(random.nextInt(ids.size())));
			}
			FavoriteSlots slots = new FavoriteSlots(favorites);
			Map<Item, Integer> before = count(inventory, chest);
			for (int step = 0; step < 4; step++) {
				switch (random.nextInt(3)) {
					case 0 -> PlayerInventoryActions.sort(inventory, SortKey.ITEM_ID, slots);
					case 1 -> PlayerInventoryActions.quickStack(inventory, chest, slots);
					default -> PlayerInventoryActions.restock(chest, inventory, slots);
				}
				helper.assertTrue(before.equals(count(inventory, chest)),
						Component.literal("items changed in round " + round + " with favorites " + favorites));
			}
		}
		helper.succeed();
	}

	@GameTest
	public void favoritesSurviveTheNetwork(GameTestHelper helper) {
		ByteBuf buffer = Unpooled.buffer();
		FavoritesCodec.CODEC.encode(buffer, new FavoriteSlots(Map.of(0, SWORD, 35, TORCH)));
		helper.assertTrue(FavoritesCodec.CODEC.decode(buffer).asMap().equals(Map.of(0, SWORD, 35, TORCH)),
				Component.literal("favorites must arrive unchanged"));
		helper.succeed();
	}

	private static Inventory inventory(GameTestHelper helper) {
		return helper.makeMockPlayer(GameType.SURVIVAL).getInventory();
	}

	private static void fill(Container container, int size, List<Item> items, Random random) {
		int density = random.nextInt(4) + 1;
		for (int i = 0; i < size; i++) {
			if (random.nextInt(4) < density) {
				ItemStack stack = new ItemStack(items.get(random.nextInt(items.size())));
				stack.setCount(1 + random.nextInt(stack.getMaxStackSize()));
				container.setItem(i, stack);
			}
		}
	}

	private static Map<Item, Integer> count(Container... containers) {
		Map<Item, Integer> counts = new HashMap<>();
		for (Container container : containers) {
			for (int i = 0; i < container.getContainerSize(); i++) {
				ItemStack stack = container.getItem(i);
				if (!stack.isEmpty()) {
					counts.merge(stack.getItem(), stack.getCount(), Integer::sum);
				}
			}
		}
		return counts;
	}

	private static void expect(GameTestHelper helper, Container container, int slot, Item item, int count) {
		ItemStack stack = container.getItem(slot);
		helper.assertTrue(stack.is(item) && stack.getCount() == count,
				Component.literal("slot " + slot + ": expected " + count + " " + item + ", got " + stack));
	}
}
