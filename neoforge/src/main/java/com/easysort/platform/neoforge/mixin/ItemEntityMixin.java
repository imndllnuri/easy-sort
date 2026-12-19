package com.easysort.platform.neoforge.mixin;

import com.easysort.platform.common.machine.InventoryHelp;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The junk list: a player never picks up what is on it. The item stays on the ground. */
@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {

	@Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
	private void easysort$leaveJunk(Player player, CallbackInfo callback) {
		if (InventoryHelp.isJunk(player, ((ItemEntity) (Object) this).getItem())) {
			callback.cancel();
		}
	}
}
