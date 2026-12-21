package com.easysort.api;

import net.minecraft.resources.Identifier;

import java.util.function.Supplier;

/**
 * A block, item, block entity type or menu type that an add-on asked Easy Sort to register. Think of it
 * as a ticket: you get the ticket when you ask, and the real thing when the game has made it.
 *
 * <p>{@link #get()} works once the game registered the thing (a bit after your {@code register} call
 * returned). Calling it earlier throws an exception. Keep the ticket in a static field and call
 * {@code get()} later, for example inside a block's code.
 */
public interface Registered<T> extends Supplier<T> {

	/** The id the thing has in the game, as in {@code mymod:my_block}. */
	Identifier id();

	/** True once the game made the thing. */
	boolean isReady();
}
