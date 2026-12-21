package com.easysort.api.client;

import com.easysort.platform.client.ClientContent;

/** Client side of the API. Lives in the loader jars, not in the shared part, because it uses client classes. */
public final class EasySortClientApi {

	private EasySortClientApi() {
	}

	/**
	 * NeoForge, client only: tells Easy Sort about the client part of an add-on (screens and renderers).
	 * Call it in your mod constructor, inside a check that you are on the client. On Fabric use the
	 * {@code easysort-client} entrypoint.
	 */
	public static void registerClientAddon(String modId, EasySortClientAddon addon) {
		ClientContent.add(addon);
	}
}
