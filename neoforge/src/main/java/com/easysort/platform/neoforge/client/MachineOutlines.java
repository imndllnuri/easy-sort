package com.easysort.platform.neoforge.client;

import com.easysort.platform.common.machine.Outlines;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;

/** Outlines what the machines with their "show" button on are working with. */
public final class MachineOutlines {

	private MachineOutlines() {
	}

	/** Outlines last one tick, so this draws them again every tick. */
	public static void tick() {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level == null || minecraft.player == null) {
			return;
		}
		for (Outlines.Mark mark : Outlines.near(minecraft.level, minecraft.player.blockPosition())) {
			GizmoStyle style = mark.fill() == 0
					? GizmoStyle.stroke(mark.color(), 3.0F)
					: GizmoStyle.strokeAndFill(mark.color(), 3.0F, mark.fill());
			var drawn = Gizmos.cuboid(mark.box(), style);
			if (mark.onTop()) {
				drawn.setAlwaysOnTop();
			}
		}
	}
}
