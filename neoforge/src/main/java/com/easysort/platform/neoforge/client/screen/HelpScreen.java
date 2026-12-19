package com.easysort.platform.neoforge.client.screen;

import com.easysort.core.help.HelpRules;
import com.easysort.platform.common.ClientHelp;
import com.easysort.platform.common.machine.InventoryHelp;
import com.easysort.platform.common.machine.Stores;
import com.easysort.platform.neoforge.client.HelpClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.List;

/** Inventory help: find an item in the chests near you, a junk list that is never picked up, and a label for a chest. */
public final class HelpScreen extends Screen {

	private static final int WIDTH = 220;
	private static final int ROWS = 6;

	private EditBox search;
	private EditBox label;
	/** The chest looked at when the window opened; null when it was not one. */
	private BlockPos chest;
	private int left;
	private int top;

	public HelpScreen() {
		super(Component.translatable("easy-sort.help.title"));
	}

	@Override
	protected void init() {
		left = (width - WIDTH) / 2;
		top = Math.max(4, (height - 220) / 2);
		Minecraft minecraft = Minecraft.getInstance();
		chest = minecraft.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
				&& Stores.isStore(minecraft.level, hit.getBlockPos()) ? Stores.canonical(minecraft.level, hit.getBlockPos()) : null;

		search = addRenderableWidget(new EditBox(font, left, top + 28, 150, 18, Component.translatable("easy-sort.help.find")));
		search.setMaxLength(40);
		search.setHint(Component.translatable("easy-sort.help.find_hint"));
		setInitialFocus(search);
		addRenderableWidget(Button.builder(Component.translatable("easy-sort.help.find_button"), pressed -> find())
				.bounds(left + 154, top + 27, 66, 20).build());

		addRenderableWidget(Button.builder(Component.translatable("easy-sort.help.junk_add"), pressed -> {
			ItemStack held = minecraft.player.getMainHandItem();
			if (!held.isEmpty()) {
				HelpClient.send(InventoryHelp.JUNK_ADD, BuiltInRegistries.ITEM.getKey(held.getItem()).toString(), BlockPos.ZERO);
			}
		}).bounds(left, top + 78, 220, 18).build());
		List<String> junk = ClientHelp.junk();
		for (int row = 0; row < Math.min(ROWS, junk.size()); row++) {
			String id = junk.get(row);
			addRenderableWidget(Button.builder(Component.literal("x"), pressed -> {
				HelpClient.send(InventoryHelp.JUNK_REMOVE, id, BlockPos.ZERO);
			}).bounds(left + 204, top + 100 + row * 12, 16, 12).build());
		}

		label = addRenderableWidget(new EditBox(font, left, top + 192, 150, 18, Component.translatable("easy-sort.help.label")));
		label.setMaxLength(HelpRules.MAX_LABEL);
		label.setHint(Component.translatable("easy-sort.help.label_hint"));
		Button set = addRenderableWidget(Button.builder(Component.translatable("easy-sort.help.label_button"), pressed -> {
			if (chest != null) {
				HelpClient.send(InventoryHelp.LABEL_SET, label.getValue(), chest);
			}
		}).bounds(left + 154, top + 191, 66, 20).build());
		set.active = chest != null;
	}

	private void find() {
		if (!search.getValue().isBlank()) {
			HelpClient.send(InventoryHelp.FIND, search.getValue(), BlockPos.ZERO);
		}
	}

	@Override
	public void tick() {
		super.tick();
		// The junk list may have changed: build the buttons again.
		if (lastJunk != ClientHelp.junk()) {
			lastJunk = ClientHelp.junk();
			String search = this.search.getValue();
			String label = this.label.getValue();
			rebuildWidgets();
			this.search.setValue(search);
			this.label.setValue(label);
		}
	}

	private List<String> lastJunk = ClientHelp.junk();

	@Override
	public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
		if (event.key() == 257 && search.isFocused()) {
			find();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
		super.extractRenderState(graphics, mouseX, mouseY, partial);
		graphics.text(font, title, left, top + 6, 0xFFFFFFFF, true);
		graphics.text(font, Component.translatable("easy-sort.help.find"), left, top + 17, 0xFFDDDDDD, false);
		int found = ClientHelp.foundCount();
		if (found >= 0) {
			graphics.text(font, found == 0 ? Component.translatable("easy-sort.help.found_none")
					: Component.translatable(found == 1 ? "easy-sort.help.found_one" : "easy-sort.help.found", found), left, top + 50, found == 0 ? 0xFFFF7777 : 0xFF77FF77, false);
		}
		graphics.text(font, Component.translatable("easy-sort.help.junk_title"), left, top + 64, 0xFFDDDDDD, false);
		List<String> junk = ClientHelp.junk();
		for (int row = 0; row < Math.min(ROWS, junk.size()); row++) {
			Identifier id = Identifier.tryParse(junk.get(row));
			Component name = id == null ? Component.literal(junk.get(row))
					: BuiltInRegistries.ITEM.getOptional(id).map(item -> new ItemStack(item).getHoverName()).orElse(Component.literal(junk.get(row)));
			graphics.text(font, name, left + 2, top + 102 + row * 12, 0xFFFFFFFF, false);
		}
		if (junk.size() > ROWS) {
			graphics.text(font, Component.translatable("easy-sort.help.junk_more", junk.size() - ROWS), left + 2, top + 102 + ROWS * 12, 0xFFAAAAAA, false);
		} else if (junk.isEmpty()) {
			graphics.text(font, Component.translatable("easy-sort.help.junk_empty"), left + 2, top + 102, 0xFFAAAAAA, false);
		}
		graphics.text(font, Component.translatable(chest != null ? "easy-sort.help.label_title" : "easy-sort.help.label_look"),
				left, top + 180, chest != null ? 0xFFDDDDDD : 0xFFFF9999, false);
	}
}
