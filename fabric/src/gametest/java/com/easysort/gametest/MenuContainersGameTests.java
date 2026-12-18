package com.easysort.gametest;

import com.easysort.platform.common.MenuContainers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/**
 * ShulkerBoxMenu has no public getter for its backing Container (unlike
 * ChestMenu), so MenuContainers reads it off the menu's own slot list
 * instead. This verifies that actually works against a real menu instance,
 * not just against the ChestMenu case it was designed around.
 */
public class MenuContainersGameTests {

	@GameTest
	public void hoppersAndDispensersOnlyRefill(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		SimpleContainer hopper = new SimpleContainer(5);
		SimpleContainer dispenser = new SimpleContainer(9);
		HopperMenu hopperMenu = new HopperMenu(1, player.getInventory(), hopper);
		DispenserMenu dispenserMenu = new DispenserMenu(2, player.getInventory(), dispenser);

		helper.assertTrue(MenuContainers.canRefillFrom(hopperMenu) && MenuContainers.canRefillFrom(dispenserMenu),
				Component.literal("kept-full slots fill from these"));
		helper.assertTrue(!MenuContainers.isSupported(hopperMenu) && !MenuContainers.isSupported(dispenserMenu),
				Component.literal("no buttons or auto-sort on these"));
		helper.assertTrue(MenuContainers.extractContainer(hopperMenu) == hopper
				&& MenuContainers.extractContainer(dispenserMenu) == dispenser, Component.literal("their own containers"));
		helper.succeed();
	}

	@GameTest
	public void extractsBackingContainerFromShulkerBoxMenu(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		SimpleContainer shulkerContainer = new SimpleContainer(27);
		shulkerContainer.setItem(0, new ItemStack(Items.DIAMOND, 3));
		ShulkerBoxMenu menu = new ShulkerBoxMenu(1, player.getInventory(), shulkerContainer);

		helper.assertTrue(MenuContainers.isSupported(menu), Component.literal("ShulkerBoxMenu should be a supported menu"));
		helper.assertTrue(MenuContainers.extractContainer(menu) == shulkerContainer,
				Component.literal("extracted container should be the exact same instance backing the menu"));

		helper.succeed();
	}

	@GameTest
	public void extractsBackingContainerFromChestMenu(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		SimpleContainer chestContainer = new SimpleContainer(27);
		ChestMenu menu = ChestMenu.threeRows(1, player.getInventory(), chestContainer);

		helper.assertTrue(MenuContainers.isSupported(menu), Component.literal("ChestMenu should be a supported menu"));
		helper.assertTrue(MenuContainers.extractContainer(menu) == chestContainer,
				Component.literal("slot-based extraction should agree with ChestMenu.getContainer()"));

		helper.succeed();
	}

	@GameTest
	public void onlySpectatorsAreBlockedFromInteracting(GameTestHelper helper) {
		helper.assertTrue(!MenuContainers.canPlayerInteract(helper.makeMockPlayer(GameType.SPECTATOR)),
				Component.literal("a spectator must not be allowed to sort/quick-stack/restock"));
		for (GameType allowed : new GameType[] {GameType.SURVIVAL, GameType.CREATIVE, GameType.ADVENTURE}) {
			helper.assertTrue(MenuContainers.canPlayerInteract(helper.makeMockPlayer(allowed)),
					Component.literal(allowed + " players must still be allowed to interact"));
		}

		helper.succeed();
	}
}
