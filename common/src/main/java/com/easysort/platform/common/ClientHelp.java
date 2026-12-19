package com.easysort.platform.common;

import com.easysort.core.help.HelpRules;
import com.easysort.platform.common.machine.InventoryHelp;
import net.minecraft.core.BlockPos;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What the player's game knows from Inventory help: the junk list, the marks of the last search and chest labels. */
public final class ClientHelp {

	/** A label is asked for again after this many ticks, so a changed label shows up. */
	private static final int LABEL_REFRESH = 200;

	private record Cached(String text, long at) {
	}

	private static List<String> junk = List.of();
	private static final Map<BlockPos, Long> MARKS = new HashMap<>();
	private static final Map<BlockPos, Cached> LABELS = new HashMap<>();
	private static int foundCount = -1;

	private ClientHelp() {
	}

	public static void receive(InventoryHelp.Reply reply, long now) {
		switch (reply.kind()) {
			case InventoryHelp.REPLY_FOUND -> {
				MARKS.clear();
				reply.positions().forEach(pos -> MARKS.put(pos.immutable(), now + HelpRules.markTicks()));
				foundCount = reply.positions().size();
			}
			case InventoryHelp.REPLY_JUNK -> junk = List.copyOf(reply.texts());
			case InventoryHelp.REPLY_LABEL -> {
				if (!reply.positions().isEmpty() && !reply.texts().isEmpty()) {
					LABELS.put(reply.positions().getFirst().immutable(), new Cached(reply.texts().getFirst(), now));
				}
			}
			default -> {
			}
		}
	}

	public static List<String> junk() {
		return junk;
	}

	/** How many chests the last search found, or -1 before any search. */
	public static int foundCount() {
		return foundCount;
	}

	/** The marks that are still shown. Drops the old ones. */
	public static List<BlockPos> marks(long now) {
		MARKS.values().removeIf(until -> until < now);
		return List.copyOf(MARKS.keySet());
	}

	/** The last label the server told us for a chest, or "". */
	public static String label(BlockPos pos) {
		Cached cached = LABELS.get(pos);
		return cached == null ? "" : cached.text();
	}

	/** Whether the label of this chest should be asked from the server now. */
	public static boolean stale(BlockPos pos, long now) {
		Cached cached = LABELS.get(pos);
		return cached == null || now - cached.at() > LABEL_REFRESH || now < cached.at();
	}

	/** Marks a label as asked, so it is not asked again every tick. */
	public static void asked(BlockPos pos, long now) {
		Cached old = LABELS.get(pos);
		LABELS.put(pos.immutable(), new Cached(old == null ? "" : old.text(), now));
	}

	public static void reset() {
		junk = List.of();
		MARKS.clear();
		LABELS.clear();
		foundCount = -1;
	}
}
