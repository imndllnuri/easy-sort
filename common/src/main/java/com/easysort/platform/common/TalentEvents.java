package com.easysort.platform.common;

import com.easysort.api.TalentListener;
import com.easysort.core.talent.Talent;
import net.minecraft.server.level.ServerPlayer;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;

/** Tells add-ons when a player can start or stop using a talent. Called from {@link TalentRules#sync}. */
public final class TalentEvents {

	private static final List<TalentListener> LISTENERS = new CopyOnWriteArrayList<>();
	// What each player could use the last time we looked. A new player object (join, respawn) starts empty.
	private static final Map<ServerPlayer, Set<Talent>> SEEN = new WeakHashMap<>();

	private TalentEvents() {
	}

	public static void add(TalentListener listener) {
		if (listener == null) {
			throw new IllegalArgumentException("A talent listener cannot be null.");
		}
		LISTENERS.add(listener);
	}

	/** Compares and calls the listeners. Cheap when nothing changed, so it is safe every tick. */
	static void update(ServerPlayer player, Set<Talent> now) {
		Set<Talent> before;
		synchronized (SEEN) {
			before = SEEN.getOrDefault(player, Set.of());
			if (before.equals(now)) {
				return;
			}
			SEEN.put(player, Set.copyOf(now));
		}
		diff(before, now, (talent, usable) -> {
			for (TalentListener listener : LISTENERS) {
				try {
					listener.changed(player, talent, usable);
				} catch (RuntimeException error) {
					// One broken add-on must not stop the others or the server.
					org.slf4j.LoggerFactory.getLogger("easy-sort").error("A talent listener failed for {}", talent.id(), error);
				}
			}
		});
	}

	/** Calls {@code result} with true for each talent that is only in {@code now}, false for each only in {@code before}. */
	public static void diff(Set<Talent> before, Set<Talent> now, BiConsumer<Talent, Boolean> result) {
		Set<Talent> lost = new LinkedHashSet<>(before);
		lost.removeAll(now);
		lost.stream().sorted().forEach(talent -> result.accept(talent, false));
		Set<Talent> gained = new LinkedHashSet<>(now);
		gained.removeAll(before);
		gained.stream().sorted().forEach(talent -> result.accept(talent, true));
	}
}
