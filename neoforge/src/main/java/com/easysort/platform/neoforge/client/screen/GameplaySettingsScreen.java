package com.easysort.platform.neoforge.client.screen;

import com.easysort.core.config.Settings;
import com.easysort.platform.common.SettingsFile;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/**
 * Lets the player change the gameplay numbers of the mod: cable speeds, generator power, organiser
 * and so on. Rows are shown a page at a time. Save writes {@code easy-sort-gameplay.json}.
 * On a server, the server's own file counts.
 */
public final class GameplaySettingsScreen extends Screen {

	private static final int ROWS = 7;

	private record Row(String key, IntSupplier get, IntConsumer set) {
	}

	private final Screen parent;
	private final Settings edit = SettingsFile.copy(Settings.get());
	private final List<Row> rows = new ArrayList<>();
	private final List<EditBox> boxes = new ArrayList<>();
	private int page;

	public GameplaySettingsScreen(Screen parent) {
		super(Component.translatable("easy-sort.settings.title"));
		this.parent = parent;
		String[] tiers = {"copper", "gold", "diamond"};
		for (int i = 0; i < 3; i++) {
			int t = i;
			rows.add(new Row("easy-sort.settings.cable_items." + tiers[t], () -> edit.cableItems[t], v -> edit.cableItems[t] = v));
		}
		for (int i = 0; i < 3; i++) {
			int t = i;
			rows.add(new Row("easy-sort.settings.cable_interval." + tiers[t], () -> edit.cableInterval[t], v -> edit.cableInterval[t] = v));
		}
		for (int i = 0; i < 3; i++) {
			int t = i;
			rows.add(new Row("easy-sort.settings.cable_length." + tiers[t], () -> edit.cableLength[t], v -> edit.cableLength[t] = v));
		}
		for (int i = 0; i < 3; i++) {
			int t = i;
			rows.add(new Row("easy-sort.settings.power_cable." + tiers[t], () -> edit.powerCableLimit[t], v -> edit.powerCableLimit[t] = v));
		}
		rows.add(new Row("easy-sort.settings.generator_base", () -> edit.generatorBaseRf, v -> edit.generatorBaseRf = v));
		for (int i = 0; i < 3; i++) {
			int t = i;
			rows.add(new Row("easy-sort.settings.generator_speed." + tiers[t], () -> edit.generatorSpeed[t], v -> edit.generatorSpeed[t] = v));
		}
		for (int i = 0; i < 3; i++) {
			int t = i;
			rows.add(new Row("easy-sort.settings.generator_capacity." + tiers[t], () -> edit.generatorCapacity[t], v -> edit.generatorCapacity[t] = v));
		}
		rows.add(new Row("easy-sort.settings.organiser_capacity", () -> edit.organiserCapacity, v -> edit.organiserCapacity = v));
		rows.add(new Row("easy-sort.settings.power_per_stack", () -> edit.powerPerStack, v -> edit.powerPerStack = v));
		rows.add(new Row("easy-sort.settings.stacks_per_run", () -> edit.stacksPerRun, v -> edit.stacksPerRun = v));
		rows.add(new Row("easy-sort.settings.max_links", () -> edit.maxLinks, v -> edit.maxLinks = v));
		rows.add(new Row("easy-sort.settings.link_range", () -> edit.linkRange, v -> edit.linkRange = v));
		rows.add(new Row("easy-sort.settings.find_radius", () -> edit.findRadius, v -> edit.findRadius = v));
		rows.add(new Row("easy-sort.settings.find_glow", () -> edit.findGlowSeconds, v -> edit.findGlowSeconds = v));
		rows.add(new Row("easy-sort.settings.compact_crafts", () -> edit.maxCraftsPerPass, v -> edit.maxCraftsPerPass = v));
	}

	private int pages() {
		return (rows.size() + ROWS - 1) / ROWS;
	}

	/** Keeps what is typed, so turning a page does not lose it. */
	private void store() {
		for (int i = 0; i < boxes.size(); i++) {
			Row row = rows.get(page * ROWS + i);
			try {
				row.set().accept(Integer.parseInt(boxes.get(i).getValue().trim()));
			} catch (NumberFormatException e) {
				// Not a number: the old value stays.
			}
		}
	}

	private void show(int next) {
		store();
		page = Math.clamp(next, 0, pages() - 1);
		rebuildWidgets();
	}

	@Override
	protected void init() {
		boxes.clear();
		int left = width / 2 - 130;
		int top = 40;
		for (int i = 0; i < ROWS && page * ROWS + i < rows.size(); i++) {
			Row row = rows.get(page * ROWS + i);
			EditBox box = new EditBox(font, left + 190, top + i * 24, 70, 18, Component.translatable(row.key()));
			box.setValue(Integer.toString(row.get().getAsInt()));
			box.setTooltip(Tooltip.create(Component.translatable(row.key() + ".tip")));
			boxes.add(addRenderableWidget(box));
		}
		int bottom = height - 52;
		addRenderableWidget(Button.builder(Component.literal("<"), b -> show(page - 1)).bounds(width / 2 - 100, bottom, 30, 20).build()).active = page > 0;
		addRenderableWidget(Button.builder(Component.literal(">"), b -> show(page + 1)).bounds(width / 2 + 70, bottom, 30, 20).build()).active = page < pages() - 1;
		addRenderableWidget(Button.builder(Component.translatable("easy-sort.settings.reset"), b -> {
			Settings defaults = new Settings();
			defaults.sanitize();
			edit.cableItems = defaults.cableItems;
			edit.cableInterval = defaults.cableInterval;
			edit.cableLength = defaults.cableLength;
			edit.powerCableLimit = defaults.powerCableLimit;
			edit.generatorBaseRf = defaults.generatorBaseRf;
			edit.generatorSpeed = defaults.generatorSpeed;
			edit.generatorCapacity = defaults.generatorCapacity;
			edit.organiserCapacity = defaults.organiserCapacity;
			edit.powerPerStack = defaults.powerPerStack;
			edit.stacksPerRun = defaults.stacksPerRun;
			edit.maxLinks = defaults.maxLinks;
			edit.linkRange = defaults.linkRange;
			edit.findRadius = defaults.findRadius;
			edit.findGlowSeconds = defaults.findGlowSeconds;
			edit.maxCraftsPerPass = defaults.maxCraftsPerPass;
			rebuildWidgets();
		}).bounds(width / 2 - 64, bottom, 128, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("easy-sort.settings.save"), b -> {
			store();
			Settings.set(edit);
			SettingsFile.save(Settings.get());
			onClose();
		}).bounds(width / 2 - 100, height - 28, 98, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), b -> onClose())
				.bounds(width / 2 + 2, height - 28, 98, 20).build());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
		super.extractRenderState(graphics, mouseX, mouseY, partial);
		graphics.centeredText(font, title, width / 2, 12, 0xFFFFFFFF);
		graphics.centeredText(font, Component.translatable("easy-sort.settings.note"), width / 2, 24, 0xFFAAAAAA);
		int left = width / 2 - 130;
		for (int i = 0; i < boxes.size(); i++) {
			graphics.text(font, Component.translatable(rows.get(page * ROWS + i).key()), left, 40 + i * 24 + 5, 0xFFFFFFFF, true);
		}
		graphics.centeredText(font, Component.translatable("book.pageIndicator", page + 1, pages()), width / 2, height - 52 - 12, 0xFFAAAAAA);
	}

	@Override
	public void onClose() {
		minecraft.setScreenAndShow(parent);
	}
}
