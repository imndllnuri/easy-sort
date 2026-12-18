package com.easysort.platform.common;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** The Sorter's Handbook. Reading it changes nothing, so it only happens on the player's side. */
public final class HandbookItem extends Item {

	public static final String NAME = "handbook";

	/** Set by each loader's client; this class is also loaded on servers, which have no screens. */
	public static Runnable opener = () -> {
	};

	public HandbookItem(Properties properties) {
		super(properties.stacksTo(1));
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level.isClientSide()) {
			opener.run();
		}
		return InteractionResult.SUCCESS;
	}
}
