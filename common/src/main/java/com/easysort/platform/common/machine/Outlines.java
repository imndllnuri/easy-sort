package com.easysort.platform.common.machine;

import com.easysort.core.machine.MachineRules;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/** What to outline in the world for the machines whose "show" button is on. */
public final class Outlines {

	public static final int REACH = 0xFFB76BFF;
	public static final int CHEST = 0xFF55E05A;
	public static final int CABLE = 0xFFFF9A3C;
	public static final int MACHINE = 0xFFFF4D3D;

	/** Clear paint (alpha only) for the faces of the reach box and of the chests inside it. */
	public static final int REACH_FILL = 0x2EB76BFF;
	public static final int STORE_FILL = 0x66B76BFF;

	/**
	 * @param onTop drawn through walls and ground
	 * @param fill  colour (with alpha) painted on the faces, or 0 for just the lines
	 */
	public record Mark(AABB box, int color, boolean onTop, int fill) {

		Mark(AABB box, int color) {
			this(box, color, true, 0);
		}
	}

	private Outlines() {
	}

	/** How far around the player machines are looked for, in chunks. */
	private static final int CHUNKS = 4;

	private static Level cachedLevel;
	private static long cachedAt;
	private static List<Mark> cached = List.of();

	/** Worked out twice a second; the loaders draw it every tick. */
	public static List<Mark> near(Level level, BlockPos center) {
		long now = level.getGameTime();
		if (level != cachedLevel || now < cachedAt || now - cachedAt >= 10) {
			cachedLevel = level;
			cachedAt = now;
			cached = new ArrayList<>();
			for (int x = (center.getX() >> 4) - CHUNKS; x <= (center.getX() >> 4) + CHUNKS; x++) {
				for (int z = (center.getZ() >> 4) - CHUNKS; z <= (center.getZ() >> 4) + CHUNKS; z++) {
					LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
					if (chunk == null) {
						continue;
					}
					for (var entry : chunk.getBlockEntities().entrySet()) {
						if (entry.getValue() instanceof AreaShown machine && machine.shown()) {
							cached.addAll(of(level, entry.getKey()));
						}
					}
				}
			}
		}
		return cached;
	}

	private static List<Mark> of(Level level, BlockPos pos) {
		var state = level.getBlockState(pos);
		List<Mark> marks = new ArrayList<>();
		if (state.getBlock() instanceof MagicChestBlock) {
			int reach = MachineRules.chestReach(state.getValue(MagicChestBlock.REACH));
			// The ground hides what is under it, or the far edges seem to lie on the grass.
			AABB area = new AABB(pos).inflate(reach);
			marks.add(new Mark(area, REACH, false, REACH_FILL));
			double floor = pos.getY() + 0.05;
			marks.add(new Mark(new AABB(area.minX, floor, area.minZ, area.maxX, floor, area.maxZ), REACH, false, 0));
			for (int x = pos.getX() - reach >> 4; x <= pos.getX() + reach >> 4; x++) {
				for (int z = pos.getZ() - reach >> 4; z <= pos.getZ() + reach >> 4; z++) {
					LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
					if (chunk == null) {
						continue;
					}
					for (BlockPos found : chunk.getBlockEntities().keySet()) {
						if (found.distChessboard(pos) <= reach && Stores.isStore(level, found)) {
							// Both halves of a double chest give the same box.
							Mark mark = new Mark(store(level, found), REACH, true, STORE_FILL);
							if (!marks.contains(mark)) {
								marks.add(mark);
							}
						}
					}
				}
			}
		} else if (state.getBlock() instanceof GeneratorBlock) {
			PowerNetwork.Network network = PowerNetwork.walk(level, pos);
			network.cables().forEach(cable -> marks.add(new Mark(new AABB(cable).deflate(0.3), CABLE)));
			// Only cables and the machines they power. An organiser's chests belong to its own button.
			network.targets().forEach(target -> marks.add(new Mark(new AABB(target.pos()), MACHINE)));
		} else {
			addLinks(level, pos, marks);
		}
		return marks;
	}

	/** One box around a whole double chest. */
	private static AABB store(Level level, BlockPos pos) {
		var state = level.getBlockState(pos);
		AABB box = new AABB(pos);
		if (state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
			box = box.minmax(new AABB(pos.relative(ChestBlock.getConnectedDirection(state))));
		}
		return box;
	}

	private static void addLinks(Level level, BlockPos pos, List<Mark> marks) {
		if (level.getBlockEntity(pos) instanceof OrganiserBlockEntity organiser) {
			organiser.links().forEach(link -> marks.add(new Mark(store(level, link), CHEST)));
		}
	}
}
