package com.easysort.platform.neoforge.client;

import com.easysort.platform.common.machine.MagicChestBlockEntity;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.client.renderer.blockentity.state.ChestRenderState;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;

/** The game's chest, with its own skin. */
public final class MagicChestRenderer extends ChestRenderer<MagicChestBlockEntity> {

	private static final SpriteId SKIN = Sheets.CHEST_MAPPER.apply(Identifier.fromNamespaceAndPath("easysort", "magic"));

	public MagicChestRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	protected SpriteId getCustomSprite(MagicChestBlockEntity chest, ChestRenderState state) {
		return SKIN;
	}
}
