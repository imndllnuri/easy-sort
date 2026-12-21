package com.easysort.platform.fabric;

import com.easysort.platform.common.HandbookItem;
import com.easysort.platform.common.Scribe;
import net.fabricmc.fabric.api.object.builder.v1.world.poi.PoiHelper;
import com.easysort.platform.common.desk.DeskMenu;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.Block;
import com.easysort.platform.common.desk.ScribingDeskBlock;
import com.easysort.platform.common.desk.DeskContent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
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
import com.easysort.core.talent.Limits;
import com.easysort.core.talent.Talent;
import com.easysort.platform.common.ScrollItem;
import com.easysort.platform.common.TalentKeyItem;
import com.easysort.platform.common.TalentCommand;
import com.easysort.platform.common.TalentRules;
import com.easysort.platform.fabric.network.TalentsPayload;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;


public final class EasySort implements ModInitializer {
	public static final String MOD_ID = "easy-sort";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("Easy Sort initializing");
		// Add-ons first: their talents need scrolls, and the scrolls are registered below. The lists are locked after this.
		for (net.fabricmc.loader.api.entrypoint.EntrypointContainer<com.easysort.api.EasySortAddon> addon
				: net.fabricmc.loader.api.FabricLoader.getInstance().getEntrypointContainers("easysort", com.easysort.api.EasySortAddon.class)) {
			com.easysort.api.EasySortApi.registerAddon(addon.getProvider().getMetadata().getId(), addon.getEntrypoint());
		}
		com.easysort.platform.common.AddonLoader.load();
		LOGGER.info("Easy Sort: {} talents, add-ons: {}", Talent.all().size(), com.easysort.platform.common.AddonLoader.addons());
		com.easysort.platform.common.SettingsFile.load(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir());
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
		com.easysort.platform.fabric.network.AddonActionPayload.register();
		ServerPlayNetworking.registerGlobalReceiver(com.easysort.platform.fabric.network.AddonActionPayload.TYPE, (payload, context) ->
				context.server().execute(() -> com.easysort.platform.common.AddonActions.handle(context.player(), payload.id(), payload.containerId())));
		TalentsPayload.register();
		com.easysort.platform.fabric.network.RosterPayload.register();
		com.easysort.platform.fabric.network.HelpRequestPayload.register();
		com.easysort.platform.fabric.network.HelpReplyPayload.register();
		com.easysort.platform.fabric.server.HelpServerHandler.register();

		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Identifier.fromNamespaceAndPath("easysort", "book_cycle"),
				com.easysort.platform.common.BookCycleRecipe.SERIALIZER);
		Registry.register(BuiltInRegistries.GAME_RULE, TalentRules.REQUIRE_SCROLLS_ID, TalentRules.REQUIRE_SCROLLS);
		Identifier deskId = Identifier.fromNamespaceAndPath("easysort", DeskContent.NAME);
		ResourceKey<Block> deskBlockKey = ResourceKey.create(Registries.BLOCK, deskId);
		Block desk = Registry.register(BuiltInRegistries.BLOCK, deskBlockKey, new ScribingDeskBlock(BlockBehaviour.Properties.of()
				.mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.WOOD).setId(deskBlockKey)));
		ResourceKey<Item> deskItemKey = ResourceKey.create(Registries.ITEM, deskId);
		Item deskItem = Registry.register(BuiltInRegistries.ITEM, deskItemKey,
				new BlockItem(desk, new Item.Properties().setId(deskItemKey).useBlockDescriptionPrefix()));
		DeskContent.menu = Registry.register(BuiltInRegistries.MENU, deskId, new MenuType<>(DeskMenu::new, FeatureFlags.VANILLA_SET));
		ResourceKey<Item> bookKey = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("easysort", HandbookItem.NAME));
		Item handbook = Registry.register(BuiltInRegistries.ITEM, bookKey, new HandbookItem(new Item.Properties().setId(bookKey)));
		ResourceKey<Item> keyKey = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("easysort", TalentKeyItem.NAME));
		Registry.register(BuiltInRegistries.ITEM, keyKey, new TalentKeyItem(new Item.Properties().setId(keyKey)));
		List<Item> scrolls = new ArrayList<>();
		for (ScrollItem.Entry entry : ScrollItem.all()) {
			ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(entry.namespace(), entry.name()));
			scrolls.add(Registry.register(BuiltInRegistries.ITEM, key, entry.factory().apply(new Item.Properties().setId(key))));
		}
		PoiHelper.register(Scribe.JOB_SITE.identifier(), 1, 1, desk);
		Registry.register(BuiltInRegistries.VILLAGER_PROFESSION, Scribe.JOB_SITE.identifier(), Scribe.profession());
		List<Item> machines = FabricMachines.register();
		registerAddonContent();
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath("easysort", "easysort"),
				FabricCreativeModeTab.builder()
						.title(Component.translatable("itemGroup.easysort"))
						.icon(() -> new ItemStack(scrolls.get(Talent.FAVORITES.index())))
						.displayItems((parameters, output) -> {
							output.accept(deskItem);
							output.accept(handbook);
							scrolls.forEach(output::accept);
							machines.forEach(output::accept);
							com.easysort.platform.common.AddonContent.creativeItems().forEach(output::accept);
						})
						.build());
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> TalentCommand.register(dispatcher));
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers()
				.forEach(player -> TalentRules.sync(player, EasySort::sendTalents, EasySort::sendRoster)));
		FavoriteServerHandler.register();
	}

	/** The blocks, items, block entity types and menus of the add-ons, one kind after the other. */
	@SuppressWarnings({"unchecked", "rawtypes"})
	private static void registerAddonContent() {
		com.easysort.platform.common.AddonContent.menuMaker = new com.easysort.platform.common.AddonContent.MenuMaker() {
			@Override
			public <M extends net.minecraft.world.inventory.AbstractContainerMenu> MenuType<M> make(
					com.easysort.api.ContentRegistrar.MenuFactory<M> factory) {
				return new MenuType<>(factory::create, FeatureFlags.VANILLA_SET);
			}
		};
		com.easysort.platform.common.AddonContent.registerAll(com.easysort.platform.common.AddonContent.Kind.BLOCK,
				(id, value) -> Registry.register((Registry) BuiltInRegistries.BLOCK, id, value));
		com.easysort.platform.common.AddonContent.registerAll(com.easysort.platform.common.AddonContent.Kind.ITEM,
				(id, value) -> Registry.register((Registry) BuiltInRegistries.ITEM, id, value));
		com.easysort.platform.common.AddonContent.registerAll(com.easysort.platform.common.AddonContent.Kind.BLOCK_ENTITY,
				(id, value) -> Registry.register((Registry) BuiltInRegistries.BLOCK_ENTITY_TYPE, id, value));
		com.easysort.platform.common.AddonContent.registerAll(com.easysort.platform.common.AddonContent.Kind.MENU,
				(id, value) -> Registry.register((Registry) BuiltInRegistries.MENU, id, value));
	}

	/** True once sent. Servers hear nothing from a game that does not have Easy Sort. */
	private static boolean sendRoster(ServerPlayer player) {
		if (!ServerPlayNetworking.canSend(player, com.easysort.platform.fabric.network.RosterPayload.TYPE)) {
			return false;
		}
		ServerPlayNetworking.send(player, com.easysort.platform.fabric.network.RosterPayload.current());
		return true;
	}

	private static boolean sendTalents(ServerPlayer player, Limits limits) {
		if (!ServerPlayNetworking.canSend(player, TalentsPayload.TYPE)) {
			return false;
		}
		ServerPlayNetworking.send(player, new TalentsPayload(limits.talents().stream().map(Talent::id).toList(),
				limits.stars(), limits.profiles()));
		return true;
	}
}
