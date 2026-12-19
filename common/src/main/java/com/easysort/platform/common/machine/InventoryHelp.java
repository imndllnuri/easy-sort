package com.easysort.platform.common.machine;

import com.easysort.core.help.HelpRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Inventory help on the server: find an item in the chests around you, labels for chests, and a junk list
 * of items that are never picked up (they stay on the ground; nothing is deleted).
 */
public final class InventoryHelp {

	public static final int FIND = 0;
	public static final int JUNK_ADD = 1;
	public static final int JUNK_REMOVE = 2;
	public static final int LABEL_SET = 3;
	public static final int LABEL_ASK = 4;
	public static final int JUNK_ASK = 5;

	public static final int REPLY_FOUND = 0;
	public static final int REPLY_JUNK = 1;
	public static final int REPLY_LABEL = 2;

	/** What the server answers. {@code positions} and {@code texts} depend on the kind. */
	public record Reply(int kind, List<BlockPos> positions, List<String> texts) {
	}

	private static final Map<ServerPlayer, Long> LAST_FIND = new WeakHashMap<>();

	private InventoryHelp() {
	}

	/** @return the answer to send back, or null when there is none */
	public static Reply handle(ServerPlayer player, int action, String text, BlockPos pos) {
		if (player.isSpectator() || !(player.level() instanceof ServerLevel level)) {
			return null;
		}
		return switch (action) {
			case FIND -> find(player, level, text);
			case JUNK_ADD -> {
				addJunk(level, player, text);
				yield junkReply(level, player);
			}
			case JUNK_REMOVE -> {
				HelpData.players(level).junk(player.getUUID()).remove(text);
				HelpData.players(level).setDirty();
				yield junkReply(level, player);
			}
			case JUNK_ASK -> junkReply(level, player);
			case LABEL_SET -> {
				setLabel(player, level, pos, text);
				yield labelReply(level, pos);
			}
			case LABEL_ASK -> labelReply(level, pos);
			default -> null;
		};
	}

	private static Reply find(ServerPlayer player, ServerLevel level, String query) {
		long now = level.getGameTime();
		Long last = LAST_FIND.get(player);
		if (last != null && now - last < HelpRules.FIND_COOLDOWN && now >= last) {
			return null;
		}
		LAST_FIND.put(player, now);
		return new Reply(REPLY_FOUND, findIn(level, player.blockPosition(), query), List.of());
	}

	/**
	 * The chests, barrels and shulker boxes within {@link HelpRules#findRadius()} that hold something that
	 * matches. Only loaded chunks are looked at. It ignores a chest's protection by a claim mod, so it
	 * can show where something is, but not what else is in the chest.
	 */
	public static List<BlockPos> findIn(ServerLevel level, BlockPos center, String query) {
		Set<BlockPos> found = new LinkedHashSet<>();
		int radius = HelpRules.findRadius();
		for (int chunkX = (center.getX() - radius) >> 4; chunkX <= (center.getX() + radius) >> 4; chunkX++) {
			for (int chunkZ = (center.getZ() - radius) >> 4; chunkZ <= (center.getZ() + radius) >> 4; chunkZ++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
				if (chunk == null) {
					continue;
				}
				for (BlockEntity entity : new ArrayList<>(chunk.getBlockEntities().values())) {
					BlockPos pos = entity.getBlockPos();
					if (Math.abs(pos.getX() - center.getX()) > radius || Math.abs(pos.getY() - center.getY()) > radius
							|| Math.abs(pos.getZ() - center.getZ()) > radius || !Stores.isStore(level, pos)) {
						continue;
					}
					BlockPos chest = Stores.canonical(level, pos);
					Container container = Stores.open(level, chest);
					if (container != null && !found.contains(chest) && holds(container, query)) {
						found.add(chest);
						if (found.size() >= HelpRules.MAX_FOUND) {
							return new ArrayList<>(found);
						}
					}
				}
			}
		}
		return new ArrayList<>(found);
	}

	private static boolean holds(Container container, String query) {
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			ItemStack stack = container.getItem(slot);
			if (!stack.isEmpty() && HelpRules.matches(query, stack.getHoverName().getString(),
					BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath())) {
				return true;
			}
		}
		return false;
	}

	private static void addJunk(ServerLevel level, ServerPlayer player, String itemId) {
		Identifier id = Identifier.tryParse(itemId);
		if (id == null || BuiltInRegistries.ITEM.getOptional(id).isEmpty()) {
			return;
		}
		List<String> junk = HelpData.players(level).junk(player.getUUID());
		if (!junk.contains(itemId) && junk.size() < HelpRules.MAX_JUNK) {
			junk.add(itemId);
			HelpData.players(level).setDirty();
		}
	}

	private static Reply junkReply(ServerLevel level, ServerPlayer player) {
		return new Reply(REPLY_JUNK, List.of(), List.copyOf(HelpData.players(level).junk(player.getUUID())));
	}

	/** Whether this player never picks this up. Players that are not on a server are never asked. */
	public static boolean isJunk(Player player, ItemStack stack) {
		if (!(player instanceof ServerPlayer user) || !(user.level() instanceof ServerLevel level) || stack.isEmpty()) {
			return false;
		}
		List<String> junk = HelpData.players(level).allJunk().get(user.getUUID());
		return junk != null && !junk.isEmpty() && junk.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
	}

	private static void setLabel(ServerPlayer player, ServerLevel level, BlockPos pos, String text) {
		if (pos == null || !Stores.isStore(level, pos) || !level.mayInteract(player, pos)
				|| !player.isWithinBlockInteractionRange(pos, 4.0)) {
			return;
		}
		HelpData.of(level).setLabel(Stores.canonical(level, pos), HelpRules.cleanLabel(text));
	}

	/** The label of a chest. A label of a chest that is gone is dropped. */
	public static String labelAt(ServerLevel level, BlockPos pos) {
		if (pos == null || !level.isLoaded(pos)) {
			return "";
		}
		BlockPos chest = Stores.isStore(level, pos) ? Stores.canonical(level, pos) : pos;
		HelpData data = HelpData.of(level);
		String label = data.label(chest);
		if (!label.isEmpty() && !Stores.isStore(level, chest)) {
			data.setLabel(chest, "");
			return "";
		}
		return label;
	}

	private static Reply labelReply(ServerLevel level, BlockPos pos) {
		if (pos == null) {
			return null;
		}
		BlockPos chest = Stores.isStore(level, pos) ? Stores.canonical(level, pos) : pos;
		return new Reply(REPLY_LABEL, List.of(chest), List.of(labelAt(level, chest)));
	}
}
