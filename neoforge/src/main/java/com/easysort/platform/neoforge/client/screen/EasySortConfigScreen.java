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
	private int autoSortSeconds;

	public EasySortConfigScreen(Screen parent) {
		super(Component.translatable("easy-sort.config.title"));
		this.parent = parent;
		this.primarySortKey = EasySortClientConfig.getPrimarySortKey();
		this.autoSortOnClose = EasySortClientConfig.isAutoSortOnClose();
		this.autoSortSeconds = EasySortClientConfig.getAutoSortSeconds();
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

		Button timer = this.addRenderableWidget(Button.builder(timerLabel(), button -> {
					autoSortSeconds = nextTimer(autoSortSeconds);
					button.setMessage(timerLabel());
				})
				.tooltip(Tooltip.create(Component.translatable("easy-sort.config.auto_sort_timer.tooltip")))
				.bounds(this.width / 2 - 100, this.height / 2 + 14, 200, 20)
				.build());
		if (!ClientTalents.has(Talent.AUTO_SORT)) {
			timer.active = false;
			timer.setTooltip(Tooltip.create(Component.translatable("easy-sort.talent.locked",
					Component.translatable(Talent.AUTO_SORT.translationKey()))));
		}

		this.addRenderableWidget(Button.builder(Component.translatable("easy-sort.config.gameplay"),
						button -> this.minecraft.setScreenAndShow(new GameplaySettingsScreen(this)))
				.bounds(this.width / 2 - 100, this.height / 2 + 38, 200, 20)
				.build());

		this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> {
					EasySortClientConfig.update(primarySortKey, autoSortOnClose, autoSortSeconds);
					this.onClose();
				})
				.bounds(this.width / 2 - 100, this.height / 2 + 66, 200, 20)
				.build());
	}

	@Override
	public void onClose() {
		this.minecraft.setScreenAndShow(parent);
	}

	private Component sortByLabel() {
		return Component.translatable("easy-sort.config.sort_by", Component.translatable(keyTranslationKey(primarySortKey)));
	}

	private static final int[] TIMER_CHOICES = {0, 30, 60, 120, 300};

	private static int nextTimer(int seconds) {
		for (int choice : TIMER_CHOICES) {
			if (choice > seconds) {
				return choice;
			}
		}
		return 0;
	}

	private Component timerLabel() {
		return Component.translatable("easy-sort.config.auto_sort_timer", autoSortSeconds == 0
				? Component.translatable("options.off") : Component.literal(autoSortSeconds + " s"));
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
