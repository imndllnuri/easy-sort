package com.easysort.api.client;

/**
 * The client part of an add-on: screens and block renderers. It is a separate class so that a dedicated
 * server never loads client code.
 *
 * <ul>
 *   <li><b>Fabric:</b> list the class under the entrypoint {@code easysort-client} in {@code fabric.mod.json}.</li>
 *   <li><b>NeoForge:</b> in your mod constructor, only on the client, call
 *       {@link EasySortClientApi#registerClientAddon(String, EasySortClientAddon)}.</li>
 * </ul>
 */
public interface EasySortClientAddon {

	/** Adds the screens and renderers. Do not keep the registrar. */
	void registerClient(ClientRegistrar registrar);
}
