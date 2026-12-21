package com.easysort.api;

import com.easysort.core.talent.Talent;
import com.easysort.core.talent.Upgrade;
import com.easysort.platform.common.AddonLoader;
import com.easysort.platform.common.TalentEvents;
import com.easysort.platform.common.TalentKeyItem;
import com.easysort.platform.common.ClientTalents;
import com.easysort.platform.common.TalentRules;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * What other mods call. Everything in {@code com.easysort.api} follows the version rules in VERSIONING.md:
 * it only changes in a breaking way with a new major version. The types it hands out
 * ({@code Talent}, {@code Upgrade}, {@code DeskLayout.Tab}, {@code DeskLayout.Place}) are part of it.
 */
public final class EasySortApi {

	private EasySortApi() {
	}

	/**
	 * Tells Easy Sort about an add-on. On NeoForge call this in your mod constructor. On Fabric you do not
	 * need it: use the {@code easysort} entrypoint.
	 *
	 * @param modId your mod id; every talent, upgrade and tab you add uses it as the start of its id
	 * @throws IllegalStateException if it is too late, because Easy Sort already locked its lists
	 */
	public static void registerAddon(String modId, EasySortAddon addon) {
		AddonLoader.add(modId, addon);
	}

	/**
	 * A key for one talent, which shines like an enchanted item. A player who uses it learns the talent for free
	 * (no XP), and the key is used up. Give it as a reward, for example at the end of a game or a quest. Keys can
	 * be traded: anyone can use any key.
	 */
	public static ItemStack issueKey(Talent talent) {
		return TalentKeyItem.create(talent);
	}

	/**
	 * Server side. Calls the listener when a player can start or stop using any talent, yours or ours. Add it
	 * while the game loads, in {@link EasySortAddon#register}.
	 */
	public static void onTalentUsable(TalentListener listener) {
		TalentEvents.add(listener);
	}

	/**
	 * Server side. True when the player can use the talent right now: it is learned and active, or the
	 * world does not require scrolls, or the player is in creative mode. Use this to lock your own feature
	 * behind a talent. It is safe to call every tick.
	 */
	public static boolean hasTalent(ServerPlayer player, Talent talent) {
		return TalentRules.allows(player, talent);
	}

	/** Server side. True when the player has learned the talent, active or not. Creative mode does not count. */
	public static boolean knowsTalent(ServerPlayer player, Talent talent) {
		return TalentRules.learned(player).of(player.getUUID()).knows(talent);
	}

	/** Server side. Steps of an upgrade the player has done. */
	public static int upgradeLevel(ServerPlayer player, Upgrade upgrade) {
		return TalentRules.learned(player).of(player.getUUID()).level(upgrade);
	}

	/**
	 * Client side. True when the server lets the player use the talent. Only for how things look (a grey
	 * button): the server must check again with {@link #hasTalent}.
	 */
	public static boolean clientHasTalent(Talent talent) {
		return ClientTalents.has(talent);
	}
}
