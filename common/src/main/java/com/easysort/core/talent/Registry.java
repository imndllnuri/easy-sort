package com.easysort.core.talent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * An ordered list of things with unique ids, which can be added to until it is frozen.
 * It does the job an enum did, but other mods can add to it while they load.
 * No Minecraft code, so it can be tested.
 *
 * <p>Order is the order of adding. It can differ from one game to another when mods are
 * loaded in a different order, so never save or send a position: use the id.
 */
public final class Registry<T> {

	private final String kind;
	private final Map<String, T> byId = new LinkedHashMap<>();
	// Replaced on every add, so readers on other threads never see a half-changed list.
	private volatile List<T> view = List.of();
	private volatile boolean frozen;

	/** @param kind what is in it, for error messages: "talent", "upgrade", "tab" */
	public Registry(String kind) {
		this.kind = kind;
	}

	/** Returns the position the new entry got. */
	public synchronized int add(String id, T value) {
		if (id == null || id.isEmpty()) {
			throw new IllegalArgumentException("A " + kind + " needs an id.");
		}
		if (byId.containsKey(id)) {
			throw new IllegalArgumentException("Two " + kind + "s have the id '" + id + "'.");
		}
		if (frozen) {
			throw new IllegalStateException("Cannot add " + kind + " '" + id + "': the " + kind + " list is frozen. "
					+ "Register it while the game is loading.");
		}
		byId.put(id, value);
		List<T> next = new ArrayList<>(view);
		next.add(value);
		view = List.copyOf(next);
		return next.size() - 1;
	}

	/** Null for an id that is not here. */
	public synchronized T get(String id) {
		return byId.get(id);
	}

	/** Everything, in order. This list never changes; a later add gives a new list. */
	public List<T> all() {
		return view;
	}

	public int size() {
		return view.size();
	}

	/** After this, adding fails. */
	public void freeze() {
		frozen = true;
	}

	public boolean isFrozen() {
		return frozen;
	}
}
