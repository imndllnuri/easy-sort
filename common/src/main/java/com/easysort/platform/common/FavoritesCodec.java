package com.easysort.platform.common;

import com.easysort.core.favorite.FavoriteSlots;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Inventory;

import java.util.HashMap;

/** Sends the profile in use along with a request. Limited to what one inventory can hold. */
public final class FavoritesCodec {

	private static final int MAX_ITEM_ID_LENGTH = 256;

	public static final StreamCodec<ByteBuf, FavoriteSlots> CODEC = ByteBufCodecs
			.<ByteBuf, Integer, String, HashMap<Integer, String>>map(HashMap::new, ByteBufCodecs.VAR_INT,
					ByteBufCodecs.stringUtf8(MAX_ITEM_ID_LENGTH), Inventory.INVENTORY_SIZE)
			.map(FavoriteSlots::new, favorites -> new HashMap<>(favorites.asMap()));

	private FavoritesCodec() {
	}
}
