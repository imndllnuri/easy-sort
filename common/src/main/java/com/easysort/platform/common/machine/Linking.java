package com.easysort.platform.common.machine;

import com.easysort.core.machine.MachineRules;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.WeakHashMap;

/** After "Add chests", a player's right clicks on chests link them instead of opening them. */
public final class Linking {

	/** Gives up by itself after two minutes. */
	private static final long TIMEOUT = 2400;

	private record Session(Level level, BlockPos organiser, long until) {
	}

	// A rejoin makes a new player object, so an old session is dropped with the old one.
	private static final Map<ServerPlayer, Session> SESSIONS = new WeakHashMap<>();

	private Linking() {
	}

	public static void start(ServerPlayer player, BlockPos organiser) {
		SESSIONS.put(player, new Session(player.level(), organiser, player.level().getGameTime() + TIMEOUT));
		player.closeContainer();
		player.sendOverlayMessage(Component.translatable("easy-sort.organiser.linking"));
	}

	/** @return true when the click was used for linking, so nothing else should happen */
	public static boolean onUseBlock(ServerPlayer player, BlockPos pos) {
		Session session = SESSIONS.get(player);
		if (session == null) {
			return false;
		}
		Level level = player.level();
		if (session.level() != level || level.getGameTime() > session.until()
				|| !(level.getBlockEntity(session.organiser()) instanceof OrganiserBlockEntity organiser)) {
			SESSIONS.remove(player);
			return false;
		}
		// Clicking the organiser again finishes, and opens it as usual.
		if (pos.equals(session.organiser())) {
			SESSIONS.remove(player);
			return false;
		}
		if (!Stores.isStore(level, pos) || player.isSpectator() || !level.mayInteract(player, pos)) {
			return false;
		}
		OrganiserBlockEntity.Linked result = organiser.link(pos);
		player.sendOverlayMessage(Component.translatable("easy-sort.organiser." + result.name().toLowerCase(java.util.Locale.ROOT),
				organiser.links().size(), result == OrganiserBlockEntity.Linked.TOO_FAR ? MachineRules.linkRange() : MachineRules.maxLinks()));
		return true;
	}
}
