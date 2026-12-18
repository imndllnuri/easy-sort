package com.easysort.platform.common.machine;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;

/** An ordinary chest window that also has the "show area" button. */
public final class MagicChestMenu extends ChestMenu {

	private final DataSlot shown = DataSlot.standalone();
	/** Null on the player's side. */
	private final AreaShown chest;

	private MagicChestMenu(MenuType<?> type, int id, Inventory inventory, Container container, int rows, AreaShown chest) {
		super(type, id, inventory, container, rows);
		this.chest = chest;
		addDataSlot(shown);
		if (chest != null) {
			shown.set(chest.shown() ? 1 : 0);
		}
	}

	/** The player's side, three or six rows. */
	public static ChestMenu client(int id, Inventory inventory, int rows) {
		return new MagicChestMenu(rows == 3 ? MachineContent.magicChestSmallMenu : MachineContent.magicChestMenu,
				id, inventory, new SimpleContainer(rows * 9), rows, null);
	}

	static ChestMenu server(int id, Inventory inventory, Container page, AreaShown chest) {
		int rows = page.getContainerSize() / 9;
		return new MagicChestMenu(rows == 3 ? MachineContent.magicChestSmallMenu : MachineContent.magicChestMenu,
				id, inventory, page, rows, chest);
	}

	public boolean shown() {
		return shown.get() != 0;
	}

	@Override
	public void broadcastChanges() {
		if (chest != null) {
			shown.set(chest.shown() ? 1 : 0);
		}
		super.broadcastChanges();
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		if (button != AreaShown.BUTTON || chest == null || player.isSpectator() || !stillValid(player)) {
			return false;
		}
		chest.toggleShown();
		return true;
	}
}
