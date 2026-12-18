package com.easysort.platform.common;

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

	private TalentRules() {
	}

	public static LearnedTalents learned(ServerPlayer player) {
		return player.level().getServer().getDataStorage().computeIfAbsent(LearnedTalents.TYPE);
	}

	public static Limits limits(ServerPlayer player) {
		if (!player.level().getServer().getGameRules().get(REQUIRE_SCROLLS) || player.isCreative()) {
			return Limits.NONE;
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

	/**
	 * Tells a player's game when what they can use has changed, whatever changed it: a
	 * scroll, a command, the game rule or their game mode.
	 *
	 * @param send returns false while that player's game cannot receive it
	 */
	public static void sync(ServerPlayer player, BiPredicate<ServerPlayer, Limits> send) {
		Limits limits = limits(player);
		if (!limits.equals(TOLD.get(player)) && send.test(player, limits)) {
			TOLD.put(player, limits);
		}
	}
}
