package com.easysort.platform.fabric;

import com.easysort.platform.fabric.network.KeepFullPayload;
import com.easysort.platform.fabric.network.QuickStackPayload;
import com.easysort.platform.fabric.network.QuickStackWithFavoritesPayload;
import com.easysort.platform.fabric.network.RestockPayload;
import com.easysort.platform.fabric.network.RestockWithFavoritesPayload;
import com.easysort.platform.fabric.network.SortContainerPayload;
import com.easysort.platform.fabric.network.SortPlayerInventoryPayload;
import com.easysort.platform.fabric.network.SortPlayerInventoryWithFavoritesPayload;
import com.easysort.platform.fabric.network.TagFavoritePayload;
import com.easysort.platform.fabric.network.TaggedFavoritesPayload;
import com.easysort.platform.fabric.server.FavoriteServerHandler;
import com.easysort.platform.fabric.server.QuickStackServerHandler;
import com.easysort.platform.fabric.server.RestockServerHandler;
import com.easysort.platform.fabric.server.SortContainerServerHandler;
import com.easysort.platform.fabric.server.SortPlayerInventoryServerHandler;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class EasySort implements ModInitializer {
	public static final String MOD_ID = "easy-sort";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("Easy Sort initializing");
		SortContainerPayload.register();
		SortContainerServerHandler.register();
		SortPlayerInventoryPayload.register();
		SortPlayerInventoryWithFavoritesPayload.register();
		SortPlayerInventoryServerHandler.register();
		QuickStackPayload.register();
		QuickStackWithFavoritesPayload.register();
		QuickStackServerHandler.register();
		RestockPayload.register();
		RestockWithFavoritesPayload.register();
		RestockServerHandler.register();
		TagFavoritePayload.register();
		TaggedFavoritesPayload.register();
		KeepFullPayload.register();
		FavoriteServerHandler.register();
	}
}
