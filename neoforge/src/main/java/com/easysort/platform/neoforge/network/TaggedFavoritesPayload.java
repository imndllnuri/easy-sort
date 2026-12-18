package com.easysort.platform.neoforge.network;

import com.easysort.core.action.EasySortAction;
import com.easysort.core.favorite.FavoriteSlots;
import com.easysort.core.sort.SortKey;
import com.easysort.platform.common.FavoritesCodec;
import com.easysort.platform.neoforge.EasySortNeoForge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadHandler;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** An action with favorites that name exact items. Take All and Put All always use it. */
public record TaggedFavoritesPayload(EasySortAction action, int containerId, SortKey primarySortKey, FavoriteSlots favorites) implements CustomPacketPayload {

	public static final Type<TaggedFavoritesPayload> TYPE =
			new Type<>(Identifier.fromNamespaceAndPath(EasySortNeoForge.MOD_ID, "action_with_tagged_favorites"));

	public static final StreamCodec<RegistryFriendlyByteBuf, TaggedFavoritesPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT.map(i -> EasySortAction.values()[i], EasySortAction::ordinal), TaggedFavoritesPayload::action,
			ByteBufCodecs.VAR_INT, TaggedFavoritesPayload::containerId,
			SortKeyCodec.CODEC, TaggedFavoritesPayload::primarySortKey,
			FavoritesCodec.TAGGED_CODEC, TaggedFavoritesPayload::favorites,
			TaggedFavoritesPayload::new);

	public static void register(PayloadRegistrar registrar, IPayloadHandler<TaggedFavoritesPayload> handler) {
		registrar.playToServer(TYPE, CODEC, handler);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
