package com.easysort.platform.common.machine;

import com.easysort.core.machine.PowerRules;
import com.easysort.core.talent.Talent;
import com.easysort.platform.common.TalentRules;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Faces its placer, and glows, smokes and crackles while it burns, like a furnace. */
public final class GeneratorBlock extends Block implements EntityBlock {

	public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
	public static final BooleanProperty LIT = BlockStateProperties.LIT;

	private final PowerRules.Tier tier;

	public GeneratorBlock(Properties properties, PowerRules.Tier tier) {
		super(properties);
		this.tier = tier;
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
	}

	public PowerRules.Tier tier() {
		return tier;
	}

	/** The talent needed to place this generator, or null for the first one. */
	public Talent needed() {
		return switch (tier) {
			case COPPER -> null;
			case GOLD -> Talent.GOLD_POWER_CABLES;
			case DIAMOND -> Talent.DIAMOND_POWER_CABLES;
		};
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, LIT);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Talent needed = needed();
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
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (!state.getValue(LIT)) {
			return;
		}
		double x = pos.getX() + 0.5;
		double y = pos.getY();
		double z = pos.getZ() + 0.5;
		if (random.nextDouble() < 0.1) {
			level.playLocalSound(x, y, z, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 1.0F, 1.0F, false);
		}
		Direction facing = state.getValue(FACING);
		double side = random.nextDouble() * 0.6 - 0.3;
		double dx = facing.getAxis() == Direction.Axis.X ? facing.getStepX() * 0.52 : side;
		double dy = random.nextDouble() * 6.0 / 16.0;
		double dz = facing.getAxis() == Direction.Axis.Z ? facing.getStepZ() * 0.52 : side;
		level.addParticle(ParticleTypes.SMOKE, x + dx, y + dy, z + dz, 0.0, 0.0, 0.0);
		level.addParticle(ParticleTypes.FLAME, x + dx, y + dy, z + dz, 0.0, 0.0, 0.0);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new GeneratorBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null : (world, pos, current, entity) -> {
			if (entity instanceof GeneratorBlockEntity generator) {
				generator.serverTick();
			}
		};
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof GeneratorBlockEntity generator) {
			player.openMenu(generator);
		}
		return InteractionResult.SUCCESS;
	}
}
