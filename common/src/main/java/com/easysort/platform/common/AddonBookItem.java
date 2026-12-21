package com.easysort.platform.common;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/** The handbook of an add-on, {@code modid:handbook}. Reading it changes nothing, so it only happens on the player's side. */
public final class AddonBookItem extends Item {

	private final String modId;

	/** Set by each loader's client: opens the book of the mod id. Servers have no screens. */
	public static Consumer<String> opener = modId -> {
	};

	public AddonBookItem(Properties properties, String modId) {
		super(properties.stacksTo(1));
		this.modId = modId;
	}

	public String modId() {
		return modId;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level.isClientSide()) {
			opener.accept(modId);
		}
		return InteractionResult.SUCCESS;
	}
}
