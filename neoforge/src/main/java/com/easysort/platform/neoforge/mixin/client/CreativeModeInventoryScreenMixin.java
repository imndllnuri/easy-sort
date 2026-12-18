package com.easysort.platform.neoforge.mixin.client;

import com.easysort.platform.neoforge.client.ClientFavorites;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The creative screen overrides slotClicked without calling the parent method,
 * so it needs its own drop-key protection for favorites.
 */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeModeInventoryScreenMixin {

	@Inject(method = "slotClicked(Lnet/minecraft/world/inventory/Slot;IILnet/minecraft/world/inventory/ContainerInput;)V",
			at = @At("HEAD"), cancellable = true)
	private void easysort$protectFavorite(Slot slot, int slotId, int button, ContainerInput input, CallbackInfo ci) {
		if (input == ContainerInput.THROW && ClientFavorites.isProtected((Screen) (Object) this, slot)) {
			ci.cancel();
		}
	}
}
