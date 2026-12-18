package com.easysort.platform.common;

import com.easysort.core.action.EasySortAction;
import com.easysort.core.talent.Limits;
import com.easysort.core.talent.Talent;
import net.minecraft.network.chat.Component;

/**
 * What the server last said this player can use. Only for how the game looks and
 * behaves on the player's side: the server checks every request itself.
 */
public final class ClientTalents {

	// Nothing is locked until the server says so: an older or unmodded one never does.
	private static volatile Limits limits = Limits.NONE;

	private ClientTalents() {
	}

	public static void set(Limits current) {
		limits = current;
	}

	public static void reset() {
		limits = Limits.NONE;
	}

	/** @param talent null for things everyone can do */
	public static boolean has(Talent talent) {
		return talent == null || limits.talents().contains(talent);
	}

	public static boolean canUse(EasySortAction action) {
		return has(action.talent()) && (action != EasySortAction.NEXT_FAVORITE_PROFILE || limits.profiles() > 1);
	}

	/** Why {@link #canUse} is false. */
	public static Component lockReason(EasySortAction action) {
		return has(action.talent())
				? Component.translatable("easy-sort.talent.needs_profiles")
				: Component.translatable("easy-sort.talent.locked", Component.translatable(action.talent().translationKey()));
	}

	public static int maxStars() {
		return limits.stars();
	}

	public static int maxProfiles() {
		return limits.profiles();
	}
}
