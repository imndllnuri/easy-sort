package com.easysort.platform.common;

import com.easysort.core.action.ActionInfo;
import com.easysort.core.action.EasySortAction;
import com.easysort.core.talent.Limits;
import com.easysort.core.talent.Talent;
import net.minecraft.network.chat.Component;

/**
 * What the server last said this player can use. Only for how the game looks and
 * behaves on the player's side: the server checks every request itself.
 */
public final class ClientTalents {

	// Null until the server says. Nothing is locked until then: an older or unmodded server never says.
	private static volatile Limits limits;

	private ClientTalents() {
	}

	public static void set(Limits current) {
		limits = current;
	}

	public static void reset() {
		limits = null;
	}

	private static Limits current() {
		Limits told = limits;
		return told != null ? told : Limits.none();
	}

	/** @param talent null for things everyone can do */
	public static boolean has(Talent talent) {
		return talent == null || current().talents().contains(talent);
	}

	public static boolean canUse(ActionInfo action) {
		return has(action.talent()) && (action != EasySortAction.NEXT_FAVORITE_PROFILE || current().profiles() > 1);
	}

	/** Why {@link #canUse} is false. */
	public static Component lockReason(ActionInfo action) {
		return has(action.talent())
				? Component.translatable("easy-sort.talent.needs_profiles")
				: Component.translatable("easy-sort.talent.locked", Component.translatable(action.talent().translationKey()));
	}

	public static int maxStars() {
		return current().stars();
	}

	public static int maxProfiles() {
		return current().profiles();
	}
}
