package com.easysort.platform.neoforge.client;

import com.easysort.platform.common.machine.Outlines;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** While sneaking and looking at a machine, outlines what it reaches. */
public final class MachineOutlines {

	private MachineOutlines() {
	}

	/** Outlines last one tick, so this draws them again every tick. */
	public static void tick() {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level == null || minecraft.player == null || !minecraft.player.isShiftKeyDown()
				|| !(minecraft.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
			return;
		}
		for (Outlines.Mark mark : Outlines.of(minecraft.level, hit.getBlockPos())) {
			Gizmos.cuboid(mark.box(), GizmoStyle.stroke(mark.color(), 3.0F)).setAlwaysOnTop();
		}
	}
}
