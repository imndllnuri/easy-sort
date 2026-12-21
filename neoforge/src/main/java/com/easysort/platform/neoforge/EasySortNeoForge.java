package com.easysort.platform.neoforge;

import com.easysort.platform.common.HandbookItem;
import com.easysort.platform.common.Scribe;
import com.google.common.collect.ImmutableSet;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import com.easysort.platform.common.desk.DeskMenu;
import net.minecraft.world.flag.FeatureFlags;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.SoundType;
import com.easysort.platform.common.desk.ScribingDeskBlock;
import com.easysort.platform.common.desk.DeskContent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.CreativeModeTab;
import com.easysort.core.talent.Limits;
import com.easysort.core.talent.Talent;
import com.easysort.core.talent.Upgrade;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import com.easysort.platform.common.ScrollItem;
import com.easysort.platform.common.TalentCommand;
import com.easysort.platform.common.TalentRules;
import com.easysort.platform.neoforge.client.EasySortNeoForgeClient;
import com.easysort.platform.neoforge.network.NetworkSetup;
import com.easysort.platform.neoforge.network.TalentsPayload;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.gamerules.GameRule;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;


@Mod(EasySortNeoForge.MOD_ID)
public final class EasySortNeoForge {

	// NeoForge's modid validation rejects hyphens (unlike Fabric, which
	// allows them - confirmed earlier against Fabric's own Identifier
	// validator). "easysort" here only affects NeoForge's internal loader
	// identifier; branding/display name/resource namespaces elsewhere are
	// unaffected.
	public static final String MOD_ID = "easysort";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public EasySortNeoForge(IEventBus modEventBus, ModContainer modContainer) {
		LOGGER.info("Easy Sort (NeoForge) initializing");
		com.easysort.platform.common.SettingsFile.load(net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get());
		modEventBus.addListener(NetworkSetup::register);

		DeferredRegister<GameRule<?>> gameRules = DeferredRegister.create(Registries.GAME_RULE,
				TalentRules.REQUIRE_SCROLLS_ID.getNamespace());
		gameRules.register(TalentRules.REQUIRE_SCROLLS_ID.getPath(), () -> TalentRules.REQUIRE_SCROLLS);
		gameRules.register(modEventBus);
		DeferredRegister.Items items = DeferredRegister.createItems("easysort");
		// Scrolls are made when the first registry is filled, not here: add-ons call the API in their own
		// constructors, which may run after this one. By then every add-on has been heard and the talent
		// lists are locked, and each scroll goes in the namespace of its talent.
		com.easysort.platform.common.AddonContent.menuMaker = new com.easysort.platform.common.AddonContent.MenuMaker() {
			@Override
			public <M extends net.minecraft.world.inventory.AbstractContainerMenu> MenuType<M> make(
					com.easysort.api.ContentRegistrar.MenuFactory<M> factory) {
				return new MenuType<>(factory::create, FeatureFlags.VANILLA_SET);
			}
		};
		modEventBus.addListener((net.neoforged.neoforge.registries.RegisterEvent event) -> {
			com.easysort.platform.common.AddonLoader.load();
			// The add-ons' own things. RegisterEvent comes for each registry in turn: blocks first, so an item
			// or a block entity type can use the blocks already made.
			addContent(event, Registries.BLOCK, com.easysort.platform.common.AddonContent.Kind.BLOCK);
			addContent(event, Registries.BLOCK_ENTITY_TYPE, com.easysort.platform.common.AddonContent.Kind.BLOCK_ENTITY);
			addContent(event, Registries.MENU, com.easysort.platform.common.AddonContent.Kind.MENU);
			event.register(Registries.RECIPE_SERIALIZER, helper -> helper.register(Identifier.fromNamespaceAndPath("easysort", "book_cycle"),
					com.easysort.platform.common.BookCycleRecipe.SERIALIZER));
			event.register(Registries.ITEM, helper -> {
				com.easysort.platform.common.AddonContent.registerAll(com.easysort.platform.common.AddonContent.Kind.ITEM,
						(id, value) -> helper.register(id, (Item) value));
				for (ScrollItem.Entry entry : ScrollItem.all()) {
					Identifier id = Identifier.fromNamespaceAndPath(entry.namespace(), entry.name());
					ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
					helper.register(id, entry.factory().apply(new Item.Properties().setId(key)));
				}
			});
		});
		DeferredRegister.Blocks blocks = DeferredRegister.createBlocks("easysort");
		DeferredBlock<ScribingDeskBlock> desk = blocks.registerBlock(DeskContent.NAME, ScribingDeskBlock::new,
				properties -> properties.mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.WOOD));
		DeferredItem<?> deskItem = items.registerSimpleBlockItem(desk);
		DeferredItem<?> handbook = items.registerItem(HandbookItem.NAME, HandbookItem::new);
		items.registerItem(com.easysort.platform.common.TalentKeyItem.NAME, com.easysort.platform.common.TalentKeyItem::new);
		DeferredRegister<PoiType> jobSites = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, "easysort");
		jobSites.register(Scribe.NAME, () -> new PoiType(ImmutableSet.copyOf(desk.get().getStateDefinition().getPossibleStates()), 1, 1));
		jobSites.register(modEventBus);
		DeferredRegister<VillagerProfession> professions = DeferredRegister.create(Registries.VILLAGER_PROFESSION, "easysort");
		professions.register(Scribe.NAME, Scribe::profession);
		professions.register(modEventBus);
		List<DeferredItem<?>> machines = NeoForgeMachines.register(modEventBus, blocks, items);
		blocks.register(modEventBus);
		items.register(modEventBus);
		DeferredRegister<MenuType<?>> menus = DeferredRegister.create(Registries.MENU, "easysort");
		menus.register(DeskContent.NAME, () -> DeskContent.menu = new MenuType<>(DeskMenu::new, FeatureFlags.VANILLA_SET));
		menus.register(modEventBus);
		DeferredRegister<CreativeModeTab> tabs = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "easysort");
		tabs.register("easysort", () -> CreativeModeTab.builder()
				.title(Component.translatable("itemGroup.easysort"))
				.icon(() -> new ItemStack(DeskMenu.scrollOf(Talent.FAVORITES)))
				.displayItems((parameters, output) -> {
					output.accept(deskItem.get());
					output.accept(handbook.get());
					Talent.all().forEach(talent -> output.accept(DeskMenu.scrollOf(talent)));
					Upgrade.all().forEach(upgrade -> output.accept(DeskMenu.scrollOf(upgrade)));
					machines.forEach(machine -> output.accept(machine.get()));
					com.easysort.platform.common.AddonContent.creativeItems().forEach(output::accept);
				})
				.build());
		tabs.register(modEventBus);
		NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> TalentCommand.register(event.getDispatcher()));
		NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> event.getServer().getPlayerList().getPlayers()
				.forEach(player -> TalentRules.sync(player, EasySortNeoForge::sendTalents, EasySortNeoForge::sendRoster)));

		// EasySortNeoForgeClient (and the client-only NeoForge/vanilla classes
		// it references) is only ever loaded when this branch actually runs,
		// so it never loads on a dedicated server.
		if (FMLEnvironment.getDist() == Dist.CLIENT) {
			EasySortNeoForgeClient.init(modEventBus);
			// Kept in the client class: a lambda here would make the game check client classes while loading a server.
			EasySortNeoForgeClient.registerConfigScreen(modContainer);
		}
	}

	/** Registers the add-ons' things of one kind when the game fills that registry. */
	@SuppressWarnings("unchecked")
	private static <T> void addContent(net.neoforged.neoforge.registries.RegisterEvent event,
			ResourceKey<? extends net.minecraft.core.Registry<T>> registry, com.easysort.platform.common.AddonContent.Kind kind) {
		event.register(registry, helper -> com.easysort.platform.common.AddonContent.registerAll(kind,
				(id, value) -> helper.register(id, (T) value)));
	}

	/** True once sent. Servers hear nothing from a game that does not have Easy Sort. */
	private static boolean sendRoster(ServerPlayer player) {
		if (!player.connection.hasChannel(com.easysort.platform.neoforge.network.RosterPayload.TYPE)) {
			return false;
		}
		PacketDistributor.sendToPlayer(player, com.easysort.platform.neoforge.network.RosterPayload.current());
		return true;
	}

	private static boolean sendTalents(ServerPlayer player, Limits limits) {
		if (!player.connection.hasChannel(TalentsPayload.TYPE)) {
			return false;
		}
		PacketDistributor.sendToPlayer(player, new TalentsPayload(limits.talents().stream().map(Talent::id).toList(),
				limits.stars(), limits.profiles()));
		return true;
	}
}
