package com.easysort.platform.neoforge.mixin.client;

import com.easysort.platform.neoforge.client.ClientFavorites;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The drop key with no screen open: a held favorite stays in the hand. */
@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {

	@Inject(method = "dropItem", at = @At("HEAD"), cancellable = true)
	private void easysort$keepHeldFavorite(LocalPlayer player, boolean all, CallbackInfo ci) {
		if (ClientFavorites.isHeldItemProtected(player)) {
			ci.cancel();
		}
	}
}
