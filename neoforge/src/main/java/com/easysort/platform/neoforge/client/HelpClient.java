package com.easysort.platform.neoforge.client;

import com.easysort.platform.common.ClientHelp;
import com.easysort.platform.common.machine.InventoryHelp;
import com.easysort.platform.common.machine.Stores;
import com.easysort.platform.neoforge.client.screen.HelpScreen;
import com.easysort.platform.neoforge.network.HelpRequestPayload;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** The player's side of Inventory help: the key, the marks of a search and the label under the crosshair. */
public final class HelpClient {

	/** Set when the key mappings are made. */
	static KeyMapping key;

	private HelpClient() {
	}

	public static void send(int action, String text, BlockPos pos) {
		if (Minecraft.getInstance().getConnection() != null && Minecraft.getInstance().getConnection().hasChannel(HelpRequestPayload.TYPE)) {
			ClientPacketDistributor.sendToServer(new HelpRequestPayload(action, text, pos));
		}
	}

	public static void tick() {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level == null || minecraft.player == null) {
			return;
		}
		long now = minecraft.level.getGameTime();
		while (key != null && key.consumeClick()) {
			send(InventoryHelp.JUNK_ASK, "", BlockPos.ZERO);
			minecraft.setScreenAndShow(new HelpScreen());
		}
		for (BlockPos pos : ClientHelp.marks(now)) {
			Gizmos.cuboid(new AABB(pos).inflate(0.01), GizmoStyle.strokeAndFill(0xFFFFD83A, 3.0F, 0x40FFD83A)).setAlwaysOnTop();
		}
		if (minecraft.gui.screen() == null && minecraft.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
				&& Stores.isStore(minecraft.level, hit.getBlockPos())) {
			BlockPos chest = Stores.canonical(minecraft.level, hit.getBlockPos());
			if (ClientHelp.stale(chest, now)) {
				ClientHelp.asked(chest, now);
				send(InventoryHelp.LABEL_ASK, "", chest);
			}
			String label = ClientHelp.label(chest);
			if (!label.isEmpty() && now % 10 == 0) {
				minecraft.player.sendOverlayMessage(Component.literal(label));
			}
		}
	}
}
