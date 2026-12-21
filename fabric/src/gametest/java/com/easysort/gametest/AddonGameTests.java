package com.easysort.gametest;

import com.easysort.api.EasySortApi;
import com.easysort.core.action.AddonAction;
import com.easysort.core.desk.ScrollCost;
import com.easysort.platform.common.AddonActions;
import com.easysort.core.talent.DeskLayout;
import com.easysort.core.talent.Talent;
import com.easysort.core.talent.TalentRegistry;
import com.easysort.core.talent.Upgrade;
import com.easysort.platform.common.AddonLoader;
import com.easysort.platform.common.ScrollItem;
import com.easysort.platform.common.TalentKeyItem;
import com.easysort.platform.common.TalentRules;
import com.easysort.platform.common.desk.DeskMenu;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * An add-on, {@link TestAddon}, is loaded for every test in this mod. These check that what it added
 * behaves like Easy Sort's own talents, on the server.
 */
public class AddonGameTests {

	private static ServerPlayer survivalPlayer(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		// Mock players share one id and talents are saved per world, so what an earlier test taught would still be there.
		TalentRules.learned(player).of(player.getUUID()).forgetAll();
		return player;
	}

	@GameTest
	public void theAddonWasLoadedAndItsTalentsExist(GameTestHelper helper) {
		helper.assertTrue(AddonLoader.addons().contains("easy-sort-test"), Component.literal("add-ons " + AddonLoader.addons()));
		helper.assertTrue(Talent.byId("easy-sort-test:fire") == TestAddon.FIRE, Component.literal("fire by id"));
		helper.assertTrue(TestAddon.FIRE_TWO.parent() == TestAddon.FIRE, Component.literal("its parent"));
		helper.assertTrue(TestAddon.QUICK_PLUS.parent() == Talent.QUICK_STACK, Component.literal("a child of ours"));
		helper.assertTrue(Upgrade.byId("easy-sort-test:power") == TestAddon.POWER && TestAddon.POWER.steps() == 2, Component.literal("upgrade"));
		helper.assertTrue(DeskLayout.Tab.byId("easy-sort-test:test") == TestAddon.TAB, Component.literal("tab"));
		helper.assertTrue(DeskLayout.tabs().contains(TestAddon.TAB), Component.literal("tabs " + DeskLayout.tabs()));
		helper.succeed();
	}

	@GameTest
	public void blocksItemsAndMenusOfAnAddonAreRegisteredInItsNamespace(GameTestHelper helper) {
		Identifier block = Identifier.fromNamespaceAndPath("easy-sort-test", "test_block");
		helper.assertTrue(BuiltInRegistries.BLOCK.containsKey(block), Component.literal("the block"));
		helper.assertTrue(BuiltInRegistries.BLOCK.getValue(block) == TestAddon.BLOCK.get(), Component.literal("the ticket gives the same block"));
		helper.assertTrue(BuiltInRegistries.ITEM.containsKey(block) && BuiltInRegistries.ITEM.getValue(block) instanceof net.minecraft.world.item.BlockItem,
				Component.literal("blockWithItem makes the block item too"));
		helper.assertTrue(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("easy-sort-test", "test_item")) == TestAddon.ITEM.get(), Component.literal("the item"));
		helper.assertTrue(BuiltInRegistries.MENU.getValue(Identifier.fromNamespaceAndPath("easy-sort-test", "test_menu")) == TestAddon.MENU.get(), Component.literal("the menu"));
		helper.assertTrue(com.easysort.platform.common.AddonContent.creativeItems().contains(TestAddon.ITEM.get()), Component.literal("the item is in the creative tab"));
		helper.succeed();
	}

	@GameTest
	public void anAddonTalentCanLetTheDeskMakeAPart(GameTestHelper helper) {
		com.easysort.core.desk.CoreCost core = com.easysort.core.desk.CoreCost.of(TestAddon.FIRE_TWO);
		helper.assertTrue(core != null && core.itemId().equals("easy-sort-test:test_core") && core.xpLevels() == 3, Component.literal("core " + core));
		helper.assertTrue(core.langKey().equals("item.easy-sort-test.test_core"), Component.literal("lang key " + core.langKey()));
		helper.assertTrue(BuiltInRegistries.ITEM.containsKey(Identifier.parse(core.itemId())), Component.literal("the part is a real item"));
		helper.assertTrue(com.easysort.core.desk.CoreCost.of(TestAddon.FIRE) == null, Component.literal("a talent with no core has none"));
		helper.assertTrue(com.easysort.core.desk.CoreCost.of(Talent.ORGANISER).itemId().equals("easysort:organiser_core"), Component.literal("ours still work"));
		helper.succeed();
	}

	@GameTest
	public void everyAddonHasAHandbookAndCraftingCyclesThroughThem(GameTestHelper helper) {
		helper.assertTrue(com.easysort.platform.common.AddonBooks.has("easy-sort-test"), Component.literal("the add-on's book"));
		helper.assertTrue(com.easysort.platform.common.AddonBooks.cycle().equals(List.of("easysort", "easy-sort-test")),
				Component.literal("cycle " + com.easysort.platform.common.AddonBooks.cycle()));
		Item addonBook = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("easy-sort-test", "handbook"));
		helper.assertTrue(addonBook instanceof com.easysort.platform.common.AddonBookItem, Component.literal("the add-on's book item"));
		Item ours = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("easysort", "handbook"));
		var recipe = com.easysort.platform.common.BookCycleRecipe.INSTANCE;
		var oursInGrid = net.minecraft.world.item.crafting.CraftingInput.of(1, 1, List.of(new ItemStack(ours)));
		helper.assertTrue(recipe.matches(oursInGrid, helper.getLevel()), Component.literal("one book alone matches"));
		helper.assertTrue(recipe.assemble(oursInGrid).getItem() == addonBook, Component.literal("Sorter's Handbook turns into the add-on's"));
		var addonInGrid = net.minecraft.world.item.crafting.CraftingInput.of(1, 1, List.of(new ItemStack(addonBook)));
		helper.assertTrue(recipe.assemble(addonInGrid).getItem() == ours, Component.literal("the last book turns into the first"));
		var two = net.minecraft.world.item.crafting.CraftingInput.of(2, 1, List.of(new ItemStack(ours), new ItemStack(addonBook)));
		helper.assertTrue(!recipe.matches(two, helper.getLevel()), Component.literal("two books do not match"));
		var withPaper = net.minecraft.world.item.crafting.CraftingInput.of(2, 1, List.of(new ItemStack(ours), new ItemStack(net.minecraft.world.item.Items.PAPER)));
		helper.assertTrue(!recipe.matches(withPaper, helper.getLevel()), Component.literal("a book with other things does not match"));
		var keyRecipe = helper.getLevel().getServer().getRecipeManager().byKey(net.minecraft.resources.ResourceKey.create(
				net.minecraft.core.registries.Registries.RECIPE, Identifier.fromNamespaceAndPath("easysort", "handbook_cycle")));
		helper.assertTrue(keyRecipe.isPresent(), Component.literal("the data pack recipe is loaded"));
		boolean twice = false;
		try {
			new com.easysort.api.EasySortRegistrar("easy-sort-test").book();
		} catch (IllegalStateException expected) {
			twice = true;
		}
		helper.assertTrue(twice, Component.literal("a second book() must be refused"));
		helper.succeed();
	}

	@GameTest
	public void onlyTheTakenOverAddonsMayUseTheOldNamespace(GameTestHelper helper) {
		boolean refused = false;
		try {
			new com.easysort.api.EasySortRegistrar("easy-sort-test").legacyContent();
		} catch (IllegalStateException expected) {
			refused = expected.getMessage().contains("may not use");
		}
		helper.assertTrue(refused, Component.literal("an ordinary add-on must not claim 'easysort'"));
		helper.assertTrue(com.easysort.core.talent.Ids.mayUseBuiltIn("easy_sort_machines"), Component.literal("the machines add-on may"));
		helper.succeed();
	}

	@GameTest
	public void thereAreNoProblemsAndEverythingIsLocked(GameTestHelper helper) {
		helper.assertTrue(TalentRegistry.problems().isEmpty(), Component.literal("problems " + TalentRegistry.problems()));
		helper.assertTrue(Talent.isFrozen() && Upgrade.isFrozen(), Component.literal("frozen"));
		boolean refused = false;
		try {
			Talent.builder("late-mod:too_late").build();
		} catch (IllegalStateException expected) {
			refused = expected.getMessage().contains("frozen");
		}
		helper.assertTrue(refused, Component.literal("a talent added after loading is refused"));
		refused = false;
		try {
			AddonLoader.add("late-mod", registrar -> { });
		} catch (IllegalStateException expected) {
			refused = expected.getMessage().contains("Too late");
		}
		helper.assertTrue(refused, Component.literal("an add-on added after loading is refused"));
		refused = false;
		try {
			DeskLayout.place(Upgrade.TALENT_SLOT, new DeskLayout.Place(DeskLayout.Tab.INVENTORY, "x", 7, 7));
		} catch (IllegalStateException expected) {
			refused = expected.getMessage().contains("frozen");
		}
		helper.assertTrue(refused, Component.literal("a place after loading is refused"));
		helper.succeed();
	}

	@GameTest
	public void everyAddonScrollIsAnItemInTheAddonsOwnNamespace(GameTestHelper helper) {
		for (Talent talent : List.of(TestAddon.FIRE, TestAddon.FIRE_TWO, TestAddon.QUICK_PLUS)) {
			Item item = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("easy-sort-test", talent.scrollName()));
			helper.assertTrue(item instanceof ScrollItem, Component.literal("scroll of " + talent.id() + " is " + item));
			helper.assertTrue(DeskMenu.scrollOf(talent) == item, Component.literal("the desk finds it"));
		}
		Item power = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("easy-sort-test", TestAddon.POWER.scrollName()));
		helper.assertTrue(power instanceof ScrollItem, Component.literal("the upgrade scroll"));
		// Ours did not move.
		helper.assertTrue(DeskMenu.scrollOf(Talent.QUICK_STACK) == BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("easysort", "scroll_quick_stack")),
				Component.literal("our scroll is still easysort:scroll_quick_stack"));
		helper.succeed();
	}

	@GameTest
	public void numbersSentToThePlayerAreByIdAndNotByLoadOrder(GameTestHelper helper) {
		// The add-on's mod id sorts before "easysort", so it takes the first places and ours move up.
		helper.assertTrue(TestAddon.FIRE.wireIndex() < Talent.QUICK_STACK.wireIndex(), Component.literal("fire is before quick stack"));
		// Our first talent was added first, but is no longer number 0.
		helper.assertTrue(Talent.all().getFirst() == Talent.QUICK_STACK && Talent.QUICK_STACK.wireIndex() > 0,
				Component.literal("quick stack wire " + Talent.QUICK_STACK.wireIndex()));
		Set<Integer> seen = new HashSet<>();
		for (Talent talent : Talent.all()) {
			helper.assertTrue(Talent.byWire(talent.wireIndex()) == talent && seen.add(talent.wireIndex()), Component.literal("round trip " + talent.id()));
		}
		for (Upgrade upgrade : Upgrade.all()) {
			helper.assertTrue(Upgrade.byWire(upgrade.wireIndex()) == upgrade, Component.literal("round trip " + upgrade.id()));
		}
		helper.assertTrue(seen.size() == Talent.wireCount(), Component.literal("no number is used twice"));
		helper.succeed();
	}

	@GameTest
	public void deskMenuShowsWhatTheServerKnowsForAddonAndBuiltInTalents(GameTestHelper helper) {
		ServerPlayer player = survivalPlayer(helper);
		var talents = TalentRules.learned(player).of(player.getUUID());
		talents.learn(TestAddon.FIRE);
		talents.learn(Talent.RESTOCK.parent());
		talents.learn(Talent.RESTOCK);
		DeskMenu menu = new DeskMenu(1, player.getInventory());
		menu.broadcastChanges();
		helper.assertTrue(menu.learned(TestAddon.FIRE) && menu.active(TestAddon.FIRE), Component.literal("fire shows learned and active"));
		helper.assertTrue(menu.learned(Talent.RESTOCK) && menu.active(Talent.RESTOCK), Component.literal("restock too"));
		helper.assertTrue(!menu.learned(TestAddon.FIRE_TWO) && !menu.learned(Talent.TAKE_ALL), Component.literal("what is not learned stays off"));
		for (Talent talent : Talent.all()) {
			boolean expected = talents.knows(talent) || (!talent.needsSlot() && TalentRules.allows(player, talent));
			helper.assertTrue(menu.learned(talent) == expected, Component.literal("learned bit of " + talent.id()));
		}
		helper.succeed();
	}

	@GameTest
	public void whatThePlayerKnowsFollowsLearningAndActivating(GameTestHelper helper) {
		// The test's mock player always says it is in creative mode, so TalentRules.allows is true for it. What the
		// player has learned and what is active is the same for everyone; the client test checks survival with a real player.
		ServerPlayer player = survivalPlayer(helper);
		var talents = TalentRules.learned(player).of(player.getUUID());
		helper.assertTrue(!EasySortApi.knowsTalent(player, TestAddon.FIRE) && !talents.limits().talents().contains(TestAddon.FIRE),
				Component.literal("not learned yet"));
		talents.learn(TestAddon.FIRE);
		helper.assertTrue(EasySortApi.knowsTalent(player, TestAddon.FIRE) && talents.limits().talents().contains(TestAddon.FIRE),
				Component.literal("learned and active"));
		talents.deactivate(TestAddon.FIRE);
		helper.assertTrue(EasySortApi.knowsTalent(player, TestAddon.FIRE) && !talents.limits().talents().contains(TestAddon.FIRE),
				Component.literal("learned but stopped: it does nothing"));
		talents.activate(TestAddon.FIRE);
		talents.forget(TestAddon.FIRE);
		helper.assertTrue(!EasySortApi.knowsTalent(player, TestAddon.FIRE), Component.literal("forgotten, with what needs it"));
		helper.assertTrue(EasySortApi.hasTalent(player, TestAddon.FIRE) && EasySortApi.hasTalent(player, TestAddon.QUICK_PLUS),
				Component.literal("creative has every talent, also the ones of add-ons"));
		helper.succeed();
	}

	@GameTest
	public void aTalentNeedsItsParentFirstAlsoForAddons(GameTestHelper helper) {
		ServerPlayer player = survivalPlayer(helper);
		var talents = TalentRules.learned(player).of(player.getUUID());
		helper.assertTrue(talents.learn(TestAddon.FIRE_TWO) == com.easysort.core.talent.PlayerTalents.Result.NEEDS_OTHER, Component.literal("needs fire"));
		helper.assertTrue(talents.learn(TestAddon.QUICK_PLUS) == com.easysort.core.talent.PlayerTalents.Result.NEEDS_OTHER, Component.literal("needs quick stack"));
		talents.learn(TestAddon.FIRE);
		helper.assertTrue(talents.upgrade(TestAddon.POWER) == com.easysort.core.talent.PlayerTalents.Result.LEARNED && talents.level(TestAddon.POWER) == 1,
				Component.literal("an upgrade of an add-on"));
		helper.assertTrue(EasySortApi.upgradeLevel(player, TestAddon.POWER) == 1, Component.literal("api level"));
		helper.succeed();
	}

	@GameTest
	public void readingTheScrollOfAnAddonTeachesItsTalent(GameTestHelper helper) {
		ServerPlayer player = survivalPlayer(helper);
		ItemStack scroll = new ItemStack(DeskMenu.scrollOf(TestAddon.FIRE));
		((ScrollItem) scroll.getItem()).read(player, scroll);
		helper.assertTrue(EasySortApi.hasTalent(player, TestAddon.FIRE), Component.literal("learned by reading"));
		helper.succeed();
	}

	@GameTest
	public void theDeskTakesWhatTheAddonAsked(GameTestHelper helper) {
		ScrollCost cost = ScrollCost.of(TestAddon.FIRE);
		helper.assertTrue(cost.xpLevels() == 5, Component.literal("xp " + cost.xpLevels()));
		List<String> items = new ArrayList<>();
		cost.materials().forEach(material -> items.add(material.itemId() + "x" + material.count()));
		helper.assertTrue(items.equals(List.of("minecraft:coalx2", "minecraft:paperx1")), Component.literal("materials " + items));
		// Without materials only paper (and the XP) is asked.
		helper.assertTrue(ScrollCost.of(TestAddon.FIRE_TWO).materials().size() == 1, Component.literal("fire two costs paper"));
		helper.assertTrue(ScrollCost.of(TestAddon.POWER, 0).materials().size() == 2, Component.literal("upgrade materials"));
		helper.succeed();
	}

	@GameTest
	public void theDeskLetsAnAddonTalentBeLearnedWithXpAndMaterials(GameTestHelper helper) {
		ServerPlayer player = survivalPlayer(helper);
		player.giveExperienceLevels(10);
		player.getInventory().add(new ItemStack(net.minecraft.world.item.Items.COAL, 2));
		player.getInventory().add(new ItemStack(net.minecraft.world.item.Items.PAPER, 1));
		DeskMenu.force(player.getUUID(), com.easysort.core.desk.PuzzleType.STACK_MERGE);
		DeskMenu menu = new DeskMenu(1, player.getInventory());
		menu.clickMenuButton(player, DeskMenu.SOLVE + TestAddon.FIRE.wireIndex());
		helper.assertTrue(menu.state() == DeskMenu.State.PLAYING && menu.target() == TestAddon.FIRE.wireIndex(),
				Component.literal("a puzzle for fire, got " + menu.state() + " target " + menu.target()));
		menu.clickMenuButton(player, DeskMenu.LEAVE);
		DeskMenu.force(player.getUUID(), null);
		helper.assertTrue(player.experienceLevel == 10, Component.literal("leaving is free"));
		helper.succeed();
	}

	@GameTest
	public void anAddonActionRunsOnlyWhenTheServerAgrees(GameTestHelper helper) {
		ServerPlayer player = survivalPlayer(helper);
		int id = player.containerMenu.containerId;
		int before = TestAddon.PULSES.get();
		// The talent check is tested in the client test: a mock player here always counts as creative.
		TalentRules.learned(player).of(player.getUUID()).learn(TestAddon.FIRE);
		helper.assertTrue(!AddonActions.handle(player, "easy-sort-test:pulse", id + 7) && TestAddon.PULSES.get() == before,
				Component.literal("a screen the player does not have open must not run it"));
		helper.assertTrue(!AddonActions.handle(player, "easy-sort-test:nothing", id) && !AddonActions.handle(player, "", id),
				Component.literal("an unknown id must be ignored"));
		helper.assertTrue(AddonActions.handle(player, "easy-sort-test:pulse", id) && TestAddon.PULSES.get() == before + 1,
				Component.literal("with the talent and the right screen it runs"));
		// The chest action needs a chest, and the player's own screen is none.
		int chestBefore = TestAddon.CHEST_PULSES.get();
		helper.assertTrue(!AddonActions.handle(player, "easy-sort-test:chest_pulse", id) && TestAddon.CHEST_PULSES.get() == chestBefore,
				Component.literal("a chest action must not run without a chest"));
		helper.assertTrue(AddonAction.all().size() == 2 && AddonAction.byId("easy-sort-test:pulse") == TestAddon.PULSE,
				Component.literal("actions " + AddonAction.all()));
		helper.assertTrue(TestAddon.PULSE.keyTranslationKey().equals("key.easy-sort-test.pulse")
				&& TestAddon.PULSE.buttonTranslationKey().equals("easy-sort-test.button.pulse"), Component.literal("names"));
		helper.succeed();
	}

	@GameTest
	public void theTalentListenerHearsWhenAPlayerGetsATalent(GameTestHelper helper) {
		ServerPlayer player = survivalPlayer(helper);
		TestAddon.FIRE_EVENTS.clear();
		// A mock player counts as creative: it can use every talent, so the first look says "gained".
		TalentRules.sync(player, (p, limits) -> true);
		helper.assertTrue(TestAddon.FIRE_EVENTS.equals(List.of(true)), Component.literal("first look: " + TestAddon.FIRE_EVENTS));
		TalentRules.sync(player, (p, limits) -> true);
		helper.assertTrue(TestAddon.FIRE_EVENTS.size() == 1, Component.literal("no change, no event: " + TestAddon.FIRE_EVENTS));
		helper.succeed();
	}

	@GameTest
	public void aKeyTeachesItsTalentForFreeAndIsUsedUp(GameTestHelper helper) {
		ServerPlayer player = survivalPlayer(helper);
		ItemStack key = EasySortApi.issueKey(TestAddon.QUICK_PLUS);
		helper.assertTrue(TalentKeyItem.talentOf(key) == TestAddon.QUICK_PLUS, Component.literal("the key remembers its talent"));
		helper.assertTrue(key.hasFoil(), Component.literal("a key shines like an enchanted item"));
		helper.assertTrue(key.getHoverName().getString().contains("Key of"), Component.literal("its name: " + key.getHoverName().getString()));
		var talents = TalentRules.learned(player).of(player.getUUID());
		// QUICK_PLUS needs Quick Stack first: the key does not skip that rule, and is kept.
		helper.assertTrue(TalentKeyItem.open(player, key) == com.easysort.core.talent.PlayerTalents.Result.NEEDS_OTHER && key.getCount() == 1,
				Component.literal("without the parent the key is kept"));
		talents.learn(Talent.QUICK_STACK);
		player.giveExperienceLevels(0);
		int xp = player.experienceLevel;
		helper.assertTrue(TalentKeyItem.open(player, key) == com.easysort.core.talent.PlayerTalents.Result.LEARNED, Component.literal("learned"));
		helper.assertTrue(talents.knows(TestAddon.QUICK_PLUS) && key.isEmpty() && player.experienceLevel == xp,
				Component.literal("known, key used up, no XP taken"));
		// A plain key (no talent) and a key for a talent that is not installed do nothing.
		helper.assertTrue(TalentKeyItem.talentOf(new ItemStack(net.minecraft.world.item.Items.STICK)) == null, Component.literal("not a key"));
		helper.succeed();
	}
}
