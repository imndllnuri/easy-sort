package com.easysort.platform.common.desk;

import net.minecraft.world.inventory.MenuType;

/** What both loaders register for the Scribing Desk. */
public final class DeskContent {

	public static final String NAME = "scribing_desk";

	/** Created and registered by each loader: the constructor is not open to shared code. */
	public static MenuType<DeskMenu> menu;

	private DeskContent() {
	}
}
