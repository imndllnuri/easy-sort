package com.easysort.platform.common;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.core.registries.BuiltInRegistries;
import com.easysort.core.talent.PlayerTalents;
import com.easysort.core.favorite.FavoriteSlots;
import com.easysort.core.talent.Limits;
import com.easysort.core.talent.Talent;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.serialization.Codec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.level.gamerules.GameRuleType;
import net.minecraft.world.level.gamerules.GameRuleTypeVisitor;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiPredicate;

/** The server's side of talents: what a player may use, and telling their game. */
public final class TalentRules {

	/** The same name on both loaders, so commands and guides do not differ. */
	public static final Identifier REQUIRE_SCROLLS_ID = Identifier.fromNamespaceAndPath("easysort", "require_scrolls");

	/** Registered by each loader. */
	public static final GameRule<Boolean> REQUIRE_SCROLLS = new GameRule<>(GameRuleCategory.PLAYER, GameRuleType.BOOL,
			BoolArgumentType.bool(), GameRuleTypeVisitor::visitBoolean, Codec.BOOL, value -> value ? 1 : 0, true,
			FeatureFlagSet.of());

	// A rejoin or respawn makes a new player object, which is told again.
	private static final Map<ServerPlayer, Limits> TOLD = new WeakHashMap<>();
	private static final Map<ServerPlayer, Boolean> ROSTER_TOLD = new WeakHashMap<>();

	private TalentRules() {
	}

	public static LearnedTalents learned(ServerPlayer player) {
		return player.level().getServer().getDataStorage().computeIfAbsent(LearnedTalents.TYPE);
	}

	public static Limits limits(ServerPlayer player) {
		if (!player.level().getServer().getGameRules().get(REQUIRE_SCROLLS) || player.isCreative()) {
			return Limits.none();
		}
		return learned(player).of(player.getUUID()).limits();
	}

	public static boolean allows(ServerPlayer player, Talent talent) {
		return limits(player).talents().contains(talent);
	}

	/** The favorites of a request, without what the player cannot use. */
	public static FavoriteSlots filter(ServerPlayer player, FavoriteSlots favorites) {
		Limits limits = limits(player);
		return favorites.restrictedTo(limits.talents().contains(Talent.FAVORITES), limits.talents().contains(Talent.EXACT_ITEM),
				limits.talents().contains(Talent.KEEP_FULL), limits.stars());
	}

	/** The first time a player is seen in a world. */
	private static void giveHandbook(ServerPlayer player) {
		LearnedTalents data = learned(player);
		PlayerTalents talents = data.of(player.getUUID());
		Item handbook = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("easysort", HandbookItem.NAME));
		// A full inventory gets it on a later join.
		if (!talents.gotHandbook() && player.getInventory().add(new ItemStack(handbook))) {
			talents.setGotHandbook(true);
			data.setDirty();
		}
	}

	/**
	 * Tells a player's game when what they can use has changed, whatever changed it: a
	 * scroll, a command, the game rule or their game mode.
	 *
	 * @param send returns false while that player's game cannot receive it
	 */
	public static void sync(ServerPlayer player, BiPredicate<ServerPlayer, Limits> send) {
		sync(player, send, p -> true);
	}

	/**
	 * Like {@link #sync(ServerPlayer, BiPredicate)}. Also sends the list of talents and add-ons once to each new
	 * player object (join, respawn), so their game can check that it has the same add-ons.
	 *
	 * @param sendRoster returns false while that player's game cannot receive it; it is then tried again next tick
	 */
	public static void sync(ServerPlayer player, BiPredicate<ServerPlayer, Limits> send, java.util.function.Predicate<ServerPlayer> sendRoster) {
		if (!ROSTER_TOLD.containsKey(player) && sendRoster.test(player)) {
			ROSTER_TOLD.put(player, Boolean.TRUE);
		}
		Limits limits = limits(player);
		if (!TOLD.containsKey(player)) {
			giveHandbook(player);
		}
		TalentEvents.update(player, limits.talents());
		if (!limits.equals(TOLD.get(player)) && send.test(player, limits)) {
			TOLD.put(player, limits);
		}
	}
}
