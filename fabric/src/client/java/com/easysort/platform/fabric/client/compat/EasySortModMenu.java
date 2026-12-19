package com.easysort.platform.fabric.client.compat;

import com.easysort.platform.fabric.client.screen.EasySortConfigScreen;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/** Gives Easy Sort a config button in the Mod Menu mod. Only loaded when Mod Menu is installed. */
public final class EasySortModMenu implements ModMenuApi {

	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return EasySortConfigScreen::new;
	}
}
