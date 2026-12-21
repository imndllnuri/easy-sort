package com.easysort.platform.common;

import com.easysort.api.Registered;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * The blocks, items, block entity types and menu types that add-ons asked for. Add-ons only queue them
 * (in {@code EasySortAddon.register}); each loader registers the queue at the right moment, one kind
 * after the other: blocks, items, block entity types, menu types. No loader code in here.
 */
public final class AddonContent {

	/** The order is the order of registering: an item can use a block, a block entity type can use blocks. */
	public enum Kind {
		BLOCK, ITEM, BLOCK_ENTITY, MENU
	}

	private static final class Ticket<T> implements Registered<T> {
		private final Identifier id;
		private T value;

		private Ticket(Identifier id) {
			this.id = id;
		}

		@Override
		public T get() {
			if (value == null) {
				throw new IllegalStateException("'" + id + "' is not registered yet. Call get() later, not while the add-on is registering.");
			}
			return value;
		}

		@Override
		public Identifier id() {
			return id;
		}

		@Override
		public boolean isReady() {
			return value != null;
		}
	}

	private record Entry(Identifier id, Supplier<Object> create, Ticket<Object> ticket, boolean inCreativeTab) {
	}

	private static final Map<Kind, List<Entry>> QUEUE = new EnumMap<>(Kind.class);
	private static final Set<String> NAMES = new HashSet<>();
	private static final List<Registered<? extends Item>> CREATIVE = new ArrayList<>();

	/** Makes menu types. Set by each loader, because the game's own constructor is not open to this module. */
	public interface MenuMaker {
		<M extends net.minecraft.world.inventory.AbstractContainerMenu> net.minecraft.world.inventory.MenuType<M> make(
				com.easysort.api.ContentRegistrar.MenuFactory<M> factory);
	}

	public static MenuMaker menuMaker = new MenuMaker() {
		@Override
		public <M extends net.minecraft.world.inventory.AbstractContainerMenu> net.minecraft.world.inventory.MenuType<M> make(
				com.easysort.api.ContentRegistrar.MenuFactory<M> factory) {
			throw new IllegalStateException("The loader did not say how to make menu types.");
		}
	};

	private AddonContent() {
	}

	/** Queues a thing. Called by the content registrar while the add-on registers. */
	@SuppressWarnings("unchecked")
	public static synchronized <T> Registered<T> queue(Kind kind, Identifier id, Supplier<T> create, boolean inCreativeTab) {
		if (!NAMES.add(kind + " " + id)) {
			throw new IllegalArgumentException("The " + kind.name().toLowerCase().replace('_', ' ') + " '" + id + "' is registered twice.");
		}
		Ticket<Object> ticket = new Ticket<>(id);
		QUEUE.computeIfAbsent(kind, k -> new ArrayList<>()).add(new Entry(id, (Supplier<Object>) create, ticket, inCreativeTab));
		if (inCreativeTab) {
			CREATIVE.add((Registered<? extends Item>) (Registered<?>) ticket);
		}
		return (Registered<T>) (Registered<?>) ticket;
	}

	/**
	 * Makes every queued thing of one kind and hands it to the loader's register call. The loader calls this
	 * once per kind, in the order of {@link Kind}.
	 */
	public static synchronized void registerAll(Kind kind, BiConsumer<Identifier, Object> register) {
		for (Entry entry : QUEUE.getOrDefault(kind, List.of())) {
			if (entry.ticket.value != null) {
				continue;
			}
			Object value = entry.create.get();
			entry.ticket.value = value;
			register.accept(entry.id, value);
		}
	}

	/** The add-on items that belong in the creative tab of Easy Sort. */
	public static synchronized List<Item> creativeItems() {
		List<Item> items = new ArrayList<>();
		for (Registered<? extends Item> ticket : CREATIVE) {
			if (ticket.isReady()) {
				items.add(ticket.get());
			}
		}
		return items;
	}
}
