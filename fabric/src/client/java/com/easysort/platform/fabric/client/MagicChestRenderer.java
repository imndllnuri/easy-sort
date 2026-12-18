package com.easysort.platform.fabric.client;

import com.easysort.platform.common.machine.MagicChestBlock;
import com.easysort.platform.common.machine.MagicChestBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.chest.ChestModel;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.client.renderer.blockentity.state.ChestRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/** The game's chest model with its own skin. */
public final class MagicChestRenderer implements BlockEntityRenderer<MagicChestBlockEntity, ChestRenderState> {

	private static final SpriteId SKIN = Sheets.CHEST_MAPPER.apply(Identifier.fromNamespaceAndPath("easysort", "magic"));

	private final SpriteGetter sprites;
	private final ChestModel model;

	public MagicChestRenderer(BlockEntityRendererProvider.Context context) {
		this.sprites = context.sprites();
		this.model = new ChestModel(context.bakeLayer(ModelLayers.CHEST));
	}

	@Override
	public ChestRenderState createRenderState() {
		return new ChestRenderState();
	}

	@Override
	public void extractRenderState(MagicChestBlockEntity chest, ChestRenderState state, float partial, Vec3 camera,
			ModelFeatureRenderer.CrumblingOverlay breaking) {
		BlockEntityRenderer.super.extractRenderState(chest, state, partial, camera, breaking);
		state.facing = chest.getBlockState().getValue(MagicChestBlock.FACING);
		state.open = chest.getOpenNess(partial);
	}

	@Override
	public void submit(ChestRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		pose.pushPose();
		pose.mulPose(ChestRenderer.modelTransformation(state.facing));
		float shut = 1.0F - state.open;
		float open = 1.0F - shut * shut * shut;
		collector.submitModel(model, open, pose, state.lightCoords, OverlayTexture.NO_OVERLAY, -1, SKIN, sprites, 0);
		if (state.breakProgress != null) {
			collector.order(1).submitCrumblingOverlay(model, open, pose, SKIN.renderType(model.renderType()), state.lightCoords,
					OverlayTexture.NO_OVERLAY, -1, state.breakProgress);
		}
		pose.popPose();
	}
}
