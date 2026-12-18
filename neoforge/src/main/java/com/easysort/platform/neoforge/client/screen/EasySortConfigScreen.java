package com.easysort.platform.neoforge.client.screen;

import com.easysort.core.sort.SortKey;
import com.easysort.core.talent.Talent;
import com.easysort.platform.common.ClientTalents;
import com.easysort.platform.neoforge.client.config.EasySortClientConfig;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.Locale;

public final class EasySortConfigScreen extends Screen {

	private final Screen parent;
	private SortKey primarySortKey;
	private boolean autoSortOnClose;

	public EasySortConfigScreen(Screen parent) {
		super(Component.translatable("easy-sort.config.title"));
		this.parent = parent;
		this.primarySortKey = EasySortClientConfig.getPrimarySortKey();
		this.autoSortOnClose = EasySortClientConfig.isAutoSortOnClose();
	}

	@Override
	protected void init() {
		this.addRenderableWidget(Button.builder(sortByLabel(), button -> {
					primarySortKey = next(primarySortKey);
					button.setMessage(sortByLabel());
				})
				.bounds(this.width / 2 - 100, this.height / 2 - 34, 200, 20)
				.build());

		Button autoSort = this.addRenderableWidget(Button.builder(autoSortLabel(), button -> {
					autoSortOnClose = !autoSortOnClose;
					button.setMessage(autoSortLabel());
				})
				.tooltip(Tooltip.create(Component.translatable("easy-sort.config.auto_sort_on_close.tooltip")))
				.bounds(this.width / 2 - 100, this.height / 2 - 10, 200, 20)
				.build());
		if (!ClientTalents.has(Talent.AUTO_SORT)) {
			autoSort.active = false;
			autoSort.setTooltip(Tooltip.create(Component.translatable("easy-sort.talent.locked",
					Component.translatable(Talent.AUTO_SORT.translationKey()))));
		}

		this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> {
					EasySortClientConfig.update(primarySortKey, autoSortOnClose);
					this.onClose();
				})
				.bounds(this.width / 2 - 100, this.height / 2 + 20, 200, 20)
				.build());
	}

	@Override
	public void onClose() {
		this.minecraft.setScreenAndShow(parent);
	}

	private Component sortByLabel() {
		return Component.translatable("easy-sort.config.sort_by", Component.translatable(keyTranslationKey(primarySortKey)));
	}

	private Component autoSortLabel() {
		return CommonComponents.optionStatus(Component.translatable("easy-sort.config.auto_sort_on_close"), autoSortOnClose);
	}

	private static SortKey next(SortKey key) {
		SortKey[] values = SortKey.values();
		return values[(key.ordinal() + 1) % values.length];
	}

	private static String keyTranslationKey(SortKey key) {
		return "easy-sort.sort_key." + key.name().toLowerCase(Locale.ROOT);
	}
}
