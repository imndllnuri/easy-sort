package com.easysort.platform.common.machine;

import com.easysort.core.machine.PowerRules;
import com.easysort.core.talent.Talent;
import com.easysort.platform.common.TalentRules;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

import java.util.EnumMap;
import java.util.Map;

/** Carries power from a generator. It draws an arm to everything it touches that uses power. */
public final class CableBlock extends PipeBlock {

	/** A side where the cable plugs into something that is not a cable. */
	private static final Map<Direction, BooleanProperty> PLUGS = new EnumMap<>(Direction.class);

	static {
		for (Direction direction : Direction.values()) {
			PLUGS.put(direction, BooleanProperty.create("plug_" + direction.getSerializedName()));
		}
	}

	private final PowerRules.Tier tier;

	public CableBlock(Properties properties) {
		this(properties, PowerRules.Tier.COPPER);
	}

	public CableBlock(Properties properties, PowerRules.Tier tier) {
		super(6.0F, properties);
		this.tier = tier;
		BlockState state = stateDefinition.any();
		for (Direction direction : Direction.values()) {
			state = state.setValue(PROPERTY_BY_DIRECTION.get(direction), false).setValue(PLUGS.get(direction), false);
		}
		registerDefaultState(state);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN);
		PLUGS.values().forEach(builder::add);
	}

	public PowerRules.Tier tier() {
		return tier;
	}

	/** How much power this cable lets through each tick. */
	public int perTick() {
		return tier.perTick();
	}

	/** The talent needed to place this cable, or null for copper. */
	public Talent needed() {
		return switch (tier) {
			case COPPER -> null;
			case GOLD -> Talent.GOLD_POWER_CABLES;
			case DIAMOND -> Talent.DIAMOND_POWER_CABLES;
		};
	}

	private static boolean connects(LevelReader level, BlockPos neighbour, Direction towards) {
		Block block = level.getBlockState(neighbour).getBlock();
		return block instanceof CableBlock || block instanceof GeneratorBlock || block instanceof OrganiserBlock
				|| level instanceof Level world && MachineContent.foreignPower.connects(world, neighbour, towards.getOpposite());
	}

	private static BlockState arm(BlockState state, LevelReader level, BlockPos neighbour, Direction direction) {
		boolean joined = connects(level, neighbour, direction);
		return state.setValue(PROPERTY_BY_DIRECTION.get(direction), joined)
				.setValue(PLUGS.get(direction), joined && !(level.getBlockState(neighbour).getBlock() instanceof CableBlock));
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Talent needed = needed();
		// Checked on the server, and on the player's game too, so there is no ghost block.
		if (needed != null) {
			if (context.getPlayer() instanceof ServerPlayer player && !TalentRules.allows(player, needed)) {
				player.sendOverlayMessage(Component.translatable("easy-sort.cable.needs_power_talent",
						Component.translatable(needed.translationKey())));
				return null;
			}
			if (context.getLevel().isClientSide() && !com.easysort.platform.common.ClientTalents.has(needed)) {
				return null;
			}
		}
		BlockState state = defaultBlockState();
		for (Direction direction : Direction.values()) {
			state = arm(state, context.getLevel(), context.getClickedPos().relative(direction), direction);
		}
		return state;
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
			Direction direction, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
		return arm(state, level, neighbourPos, direction);
	}
}
