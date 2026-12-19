package com.easysort.platform.common.machine;

import com.easysort.core.machine.CableRules;
import com.easysort.core.talent.Talent;
import com.easysort.platform.common.TalentRules;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/**
 * Moves items between chests, furnaces and other containers. One class for the copper, gold and
 * diamond cable; the tier sets how many items and how far. Each of its six sides is joined to a
 * cable, joined to a container (Off), or set to Pull or Push. See ITEM_CABLES_PLAN.md.
 */
public final class ItemCableBlock extends Block implements EntityBlock {

	/** What one side of the cable is. A side set to Off is drawn like a plain arm. */
	public enum Side implements StringRepresentable {
		NONE("none"), ARM("arm"), PULL("pull"), PUSH("push");

		private final String id;

		Side(String id) {
			this.id = id;
		}

		@Override
		public String getSerializedName() {
			return id;
		}

		public CableRules.Mode mode() {
			return switch (this) {
				case PULL -> CableRules.Mode.PULL;
				case PUSH -> CableRules.Mode.PUSH;
				default -> CableRules.Mode.OFF;
			};
		}
	}

	private static final Map<Direction, EnumProperty<Side>> SIDES = new EnumMap<>(Direction.class);
	// The shape for every combination of joined sides, counted in bits by direction order.
	private static final VoxelShape[] SHAPES = new VoxelShape[64];

	static {
		for (Direction direction : Direction.values()) {
			SIDES.put(direction, EnumProperty.create(direction.getSerializedName(), Side.class));
		}
		VoxelShape core = Block.box(5, 5, 5, 11, 11, 11);
		for (int mask = 0; mask < SHAPES.length; mask++) {
			VoxelShape shape = core;
			for (Direction direction : Direction.values()) {
				if ((mask >> direction.ordinal() & 1) != 0) {
					shape = Shapes.or(shape, arm(direction));
				}
			}
			SHAPES[mask] = shape;
		}
	}

	private final CableRules.Tier tier;

	public ItemCableBlock(Properties properties, CableRules.Tier tier) {
		super(properties);
		this.tier = tier;
		BlockState state = stateDefinition.any();
		for (Direction direction : Direction.values()) {
			state = state.setValue(SIDES.get(direction), Side.NONE);
		}
		registerDefaultState(state);
	}

	public static EnumProperty<Side> side(Direction direction) {
		return SIDES.get(direction);
	}

	public CableRules.Tier tier() {
		return tier;
	}

	private static VoxelShape arm(Direction direction) {
		return switch (direction) {
			case NORTH -> Block.box(5, 5, 0, 11, 11, 5);
			case SOUTH -> Block.box(5, 5, 11, 11, 11, 16);
			case WEST -> Block.box(0, 5, 5, 5, 11, 11);
			case EAST -> Block.box(11, 5, 5, 16, 11, 11);
			case DOWN -> Block.box(5, 0, 5, 11, 5, 11);
			case UP -> Block.box(5, 11, 5, 11, 16, 11);
		};
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		int mask = 0;
		for (Direction direction : Direction.values()) {
			if (state.getValue(SIDES.get(direction)) != Side.NONE) {
				mask |= 1 << direction.ordinal();
			}
		}
		return SHAPES[mask];
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		SIDES.values().forEach(builder::add);
	}

	/** What one side should be, given what is next to it. A Pull or Push stays while there is still a container. */
	private static Side sideFor(LevelReader level, BlockPos pos, Direction direction, Side current) {
		BlockPos next = pos.relative(direction);
		if (level.getBlockState(next).getBlock() instanceof ItemCableBlock) {
			return Side.ARM;
		}
		if (ItemTransfer.holdsItems(level, next)) {
			return current == Side.PULL || current == Side.PUSH ? current : Side.ARM;
		}
		return Side.NONE;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		// Without the Item Cables talent no cable is placed, on the player's game too, so there is no ghost block.
		if (context.getPlayer() instanceof ServerPlayer player && !TalentRules.allows(player, Talent.ITEM_CABLES)) {
			player.sendOverlayMessage(Component.translatable("easy-sort.cable.needs_talent",
					Component.translatable(Talent.ITEM_CABLES.translationKey())));
			return null;
		}
		if (context.getLevel().isClientSide() && !com.easysort.platform.common.ClientTalents.has(Talent.ITEM_CABLES)) {
			return null;
		}
		BlockState state = defaultBlockState();
		for (Direction direction : Direction.values()) {
			state = state.setValue(SIDES.get(direction), sideFor(context.getLevel(), context.getClickedPos(), direction, Side.NONE));
		}
		return state;
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
			Direction direction, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
		EnumProperty<Side> property = SIDES.get(direction);
		return state.setValue(property, sideFor(level, pos, direction, state.getValue(property)));
	}

	/**
	 * The end next to a container that was clicked: the one whose arm is nearest to the hit point.
	 * Cable to cable joins have nothing to set. Null when no end can be set.
	 */
	public static Direction endAt(Level level, BlockPos pos, BlockState state, Vec3 hit) {
		Vec3 local = hit.subtract(pos.getX(), pos.getY(), pos.getZ());
		Direction best = null;
		double bestDistance = Double.MAX_VALUE;
		for (Direction direction : Direction.values()) {
			if (state.getValue(SIDES.get(direction)) == Side.NONE
					|| level.getBlockState(pos.relative(direction)).getBlock() instanceof ItemCableBlock) {
				continue;
			}
			// The middle of that arm.
			Vec3 middle = new Vec3(0.5 + direction.getStepX() * 0.34, 0.5 + direction.getStepY() * 0.34, 0.5 + direction.getStepZ() * 0.34);
			double distance = middle.distanceToSqr(local);
			if (distance < bestDistance) {
				bestDistance = distance;
				best = direction;
			}
		}
		return best;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		// With something in hand the click places it, as with any block.
		if (!player.getMainHandItem().isEmpty()) {
			return InteractionResult.PASS;
		}
		Direction end = endAt(level, pos, state, hit.getLocation());
		if (end == null) {
			if (!level.isClientSide()) {
				player.sendOverlayMessage(Component.translatable("easy-sort.cable.no_end"));
			}
			return InteractionResult.SUCCESS;
		}
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof ItemCableBlockEntity cable) {
			player.openMenu(new SimpleMenuProvider((id, inventory, opener) -> new ItemCableMenu(id, inventory, cable, end),
					getName()));
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (placer != null && level.getBlockEntity(pos) instanceof ItemCableBlockEntity cable) {
			cable.setOwner(placer.getUUID());
		}
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new ItemCableBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		// Most cables never tick: only one with a Pull side does any work.
		if (level.isClientSide() || !hasPull(state)) {
			return null;
		}
		return (world, pos, current, entity) -> {
			if (entity instanceof ItemCableBlockEntity cable) {
				cable.serverTick();
			}
		};
	}

	static boolean hasPull(BlockState state) {
		for (Direction direction : Direction.values()) {
			if (state.getValue(SIDES.get(direction)) == Side.PULL) {
				return true;
			}
		}
		return false;
	}
}
