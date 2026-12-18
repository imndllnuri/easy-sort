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

	private static final StreamCodec<ByteBuf, HashMap<Integer, String>> SLOT_MAP = ByteBufCodecs
			.map(HashMap::new, ByteBufCodecs.VAR_INT, ByteBufCodecs.stringUtf8(MAX_ITEM_ID_LENGTH), Inventory.INVENTORY_SIZE);

	/** Item ids only. This is what servers up to 1.7.0 read, so it must not change. */
	public static final StreamCodec<ByteBuf, FavoriteSlots> CODEC = SLOT_MAP
			.map(FavoriteSlots::new, favorites -> new HashMap<>(favorites.asMap()));

	/** Item ids and tags. */
	public static final StreamCodec<ByteBuf, FavoriteSlots> TAGGED_CODEC = StreamCodec.composite(
			SLOT_MAP, favorites -> new HashMap<>(favorites.asMap()),
			SLOT_MAP, favorites -> new HashMap<>(favorites.tags()),
			FavoriteSlots::new);

	private FavoritesCodec() {
	}
}
