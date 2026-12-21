package com.easysort.gametest;

import com.easysort.api.EasySortAddon;
import com.easysort.api.EasySortRegistrar;
import com.easysort.core.action.AddonAction;
import com.easysort.core.talent.DeskLayout;
import com.easysort.core.talent.Talent;
import com.easysort.core.talent.Upgrade;

/**
 * An add-on that lives in the tests, loaded through the real {@code easysort} entrypoint like any
 * other mod. Its mod id sorts before {@code easysort}, so the numbers that stand for the built-in talents
 * between server and client are all different from what they would be without it.
 */
public class TestAddon implements EasySortAddon {

	/** How many times the add-on's action handlers ran, on the server. */
	public static final java.util.concurrent.atomic.AtomicInteger PULSES = new java.util.concurrent.atomic.AtomicInteger();
	public static final java.util.concurrent.atomic.AtomicInteger CHEST_PULSES = new java.util.concurrent.atomic.AtomicInteger();
	/** What the talent listener saw for FIRE: +1 for each gain, and -1 for each loss, in order. */
	public static final java.util.List<Boolean> FIRE_EVENTS = java.util.Collections.synchronizedList(new java.util.ArrayList<>());
	public static AddonAction PULSE;
	public static AddonAction CHEST_PULSE;

	public static com.easysort.api.Registered<net.minecraft.world.level.block.Block> BLOCK;
	public static com.easysort.api.Registered<net.minecraft.world.item.Item> ITEM;
	public static com.easysort.api.Registered<net.minecraft.world.inventory.MenuType<net.minecraft.world.inventory.ChestMenu>> MENU;

	public static DeskLayout.Tab TAB;
	public static Talent FIRE;
	public static Talent FIRE_TWO;
	public static Talent QUICK_PLUS;
	public static Upgrade POWER;

	@Override
	public void register(EasySortRegistrar registrar) {
		TAB = registrar.tab("test");
		registrar.book("basics");
		var content = registrar.content();
		BLOCK = content.blockWithItem("test_block", net.minecraft.world.level.block.Block::new, p -> p.strength(1.0F));
		ITEM = content.item("test_item", net.minecraft.world.item.Item::new);
		content.item("test_core", net.minecraft.world.item.Item::new, false);
		MENU = content.menu("test_menu", (id, inventory) -> net.minecraft.world.inventory.ChestMenu.threeRows(id, inventory));
		FIRE = registrar.talent("fire").tier(1).xpLevels(5).material("minecraft:coal", 2)
				.place(TAB, "test_branch", 0, 0).register();
		FIRE_TWO = registrar.talent("fire_two").parent(FIRE).tier(2).xpLevels(8)
				.core("test_core", 3, new com.easysort.core.desk.ScrollCost.Material("minecraft:iron_ingot", 1))
				.place(TAB, "test_branch", 0, 1).register();
		POWER = registrar.upgrade("power").needs(FIRE).steps(5, 10).material("minecraft:iron_ingot", 1)
				.place(TAB, "test_branch", 1, 0).register();
		// A talent under a talent of Easy Sort, on Easy Sort's own tab.
		QUICK_PLUS = registrar.talent("quick_plus").parent(Talent.QUICK_STACK).tier(2).xpLevels(7)
				.place(DeskLayout.Tab.INVENTORY, "packing", 1, 2).register();
		com.easysort.api.EasySortApi.onTalentUsable((player, talent, usable) -> {
			if (talent == FIRE) {
				FIRE_EVENTS.add(usable);
			}
		});

		// A button and key that needs the Fire talent, and one that needs a chest.
		PULSE = registrar.action("pulse").talent(FIRE).inGame()
				.icon("........", "...##...", "..####..", ".######.", ".######.", "..####..", "...##...", "........")
				.handler((player, menu) -> PULSES.incrementAndGet()).register();
		CHEST_PULSE = registrar.action("chest_pulse").needsContainer()
				.icon("########", "#......#", "#.####.#", "#.#..#.#", "#.#..#.#", "#.####.#", "#......#", "########")
				.handler((player, menu) -> CHEST_PULSES.incrementAndGet()).register();
	}
}
