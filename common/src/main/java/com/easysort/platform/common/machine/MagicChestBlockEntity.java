package com.easysort.platform.common.machine;

import com.easysort.core.machine.MachineRules;
import com.easysort.core.talent.PlayerTalents;
import com.easysort.core.talent.Upgrade;
import com.easysort.platform.common.LearnedTalents;
import com.easysort.platform.common.TalentRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.core.NonNullList;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.ChestLidController;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.entity.LidBlockEntity;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A chest that sends what is put in it on to chests nearby that already have the same
 * item. What has no home stays. Its size and reach are its owner's upgrades.
 */
public final class MagicChestBlockEntity extends BaseContainerBlockEntity implements LidBlockEntity, AreaShown {

	private NonNullList<ItemStack> items = NonNullList.withSize(MachineRules.CHEST_MAX_SLOTS, ItemStack.EMPTY);
	private UUID owner;
	// Only ever grows, so nothing is left in a slot that has gone.
	private int size = MachineRules.chestSlots(0);
	private int reach = MachineRules.chestReach(0);
	private int age;
	private boolean shown;
	// Ticks to wait after finding no home, so a stray item is not searched for all day.
	private int quiet;

	private final ChestLidController lid = new ChestLidController();
	private final ContainerOpenersCounter openers = new ContainerOpenersCounter() {
		@Override
		protected void onOpen(Level world, BlockPos pos, BlockState state) {
			sound(world, pos, SoundEvents.CHEST_OPEN);
		}

		@Override
		protected void onClose(Level world, BlockPos pos, BlockState state) {
			sound(world, pos, SoundEvents.CHEST_CLOSE);
		}

		@Override
		protected void openerCountChanged(Level world, BlockPos pos, BlockState state, int previous, int current) {
			world.blockEvent(pos, state.getBlock(), 1, current);
		}

		@Override
		public boolean isOwnContainer(Player player) {
			return player.containerMenu instanceof ChestMenu menu && menu.getContainer() instanceof ChestPage page
					&& page.whole() == MagicChestBlockEntity.this;
		}
	};

	private static void sound(Level world, BlockPos pos, SoundEvent sound) {
		world.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, sound, SoundSource.BLOCKS, 0.5F,
				world.getRandom().nextFloat() * 0.1F + 0.9F);
	}

	@Override
	public void startOpen(ContainerUser user) {
		if (!isRemoved() && !user.getLivingEntity().isSpectator()) {
			openers.incrementOpeners(user.getLivingEntity(), level, worldPosition, getBlockState(), user.getContainerInteractionRange());
		}
	}

	@Override
	public void stopOpen(ContainerUser user) {
		if (!isRemoved() && !user.getLivingEntity().isSpectator()) {
			openers.decrementOpeners(user.getLivingEntity(), level, worldPosition, getBlockState());
		}
	}

	void recheckOpen() {
		if (!isRemoved()) {
			openers.recheckOpeners(level, worldPosition, getBlockState());
		}
	}

	@Override
	public boolean triggerEvent(int id, int value) {
		if (id == 1) {
			lid.shouldBeOpen(value > 0);
			return true;
		}
		return super.triggerEvent(id, value);
	}

	void lidTick() {
		lid.tickLid();
	}

	@Override
	public float getOpenNess(float partial) {
		return lid.getOpenness(partial);
	}

	public MagicChestBlockEntity(BlockPos pos, BlockState state) {
		super(MachineContent.magicChestType, pos, state);
	}

	public void setOwner(UUID owner) {
		this.owner = owner;
		setChanged();
		if (level instanceof ServerLevel server) {
			readUpgrades(server);
		}
	}

	public int reach() {
		return reach;
	}

	/** With scrolls not required, and for an owner in creative, everything is unlocked. */
	private void readUpgrades(ServerLevel server) {
		int sizeLevel = 0;
		int reachLevel = 0;
		ServerPlayer online = owner == null ? null : server.getServer().getPlayerList().getPlayer(owner);
		if (!server.getServer().getGameRules().get(TalentRules.REQUIRE_SCROLLS) || online != null && online.isCreative()) {
			sizeLevel = Upgrade.CHEST_SIZE.steps();
			reachLevel = Upgrade.CHEST_REACH.steps();
		} else if (owner != null) {
			PlayerTalents talents = server.getServer().getDataStorage().computeIfAbsent(LearnedTalents.TYPE).of(owner);
			sizeLevel = talents.level(Upgrade.CHEST_SIZE);
			reachLevel = talents.level(Upgrade.CHEST_REACH);
		}
		int grown = Math.max(size, MachineRules.chestSlots(sizeLevel));
		if (grown != size) {
			size = grown;
			setChanged();
		}
		reach = MachineRules.chestReach(reachLevel);
		if (getBlockState().getValue(MagicChestBlock.REACH) != reachLevel) {
			server.setBlock(worldPosition, getBlockState().setValue(MagicChestBlock.REACH, reachLevel), 3);
		}
	}

	public void serverTick() {
		if (age++ % 10 != 0 || !(level instanceof ServerLevel server)) {
			return;
		}
		readUpgrades(server);
		if (quiet > 0) {
			quiet -= 10;
		} else if (!isEmpty() && !deliver(server)) {
			quiet = 100;
		}
	}

	/** New contents are looked at straight away. */
	@Override
	public void setChanged() {
		super.setChanged();
		quiet = 0;
	}

	/** Sends on everything that has a home in reach. */
	public boolean deliver(ServerLevel server) {
		List<Container> homes = null;
		boolean moved = false;
		for (int slot = 0; slot < getContainerSize(); slot++) {
			if (getItem(slot).isEmpty()) {
				continue;
			}
			if (homes == null) {
				homes = homes(server);
			}
			for (Container home : homes) {
				if (Stores.holds(home, getItem(slot))) {
					moved |= Stores.move(this, slot, home) > 0;
					if (getItem(slot).isEmpty()) {
						break;
					}
				}
			}
		}
		return moved;
	}

	/** The chests in reach that are loaded, nearest first. */
	private List<Container> homes(ServerLevel server) {
		Set<BlockPos> found = new LinkedHashSet<>();
		for (int x = worldPosition.getX() - reach >> 4; x <= worldPosition.getX() + reach >> 4; x++) {
			for (int z = worldPosition.getZ() - reach >> 4; z <= worldPosition.getZ() + reach >> 4; z++) {
				LevelChunk chunk = server.getChunkSource().getChunkNow(x, z);
				if (chunk == null) {
					continue;
				}
				for (BlockPos pos : chunk.getBlockEntities().keySet()) {
					if (pos.distChessboard(worldPosition) <= reach && Stores.isStore(server, pos)) {
						found.add(Stores.canonical(server, pos));
					}
				}
			}
		}
		List<BlockPos> nearest = new ArrayList<>(found);
		nearest.sort(Comparator.comparingDouble((BlockPos pos) -> pos.distSqr(worldPosition)));
		return nearest.stream().map(pos -> Stores.open(server, pos)).filter(java.util.Objects::nonNull).toList();
	}

	@Override
	public int getContainerSize() {
		return size;
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return items;
	}

	@Override
	protected void setItems(NonNullList<ItemStack> items) {
		this.items = items;
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("block.easysort.magic_chest");
	}

	/** One screen of up to 54 slots. */
	public AbstractContainerMenu openPage(int id, Inventory inventory, int page) {
		ChestPage shownPage = size <= 27 ? new ChestPage(this, 0, 27) : new ChestPage(this, page * 54, 54);
		return MagicChestMenu.server(id, inventory, shownPage, this);
	}

	@Override
	protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
		return openPage(id, inventory, 0);
	}

	@Override
	public boolean shown() {
		return shown;
	}

	@Override
	public void toggleShown() {
		shown = !shown;
		sync();
	}

	private void sync() {
		setChanged();
		if (level != null) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
		}
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		CompoundTag tag = new CompoundTag();
		tag.putBoolean("shown", shown);
		return tag;
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putBoolean("shown", shown);
		ContainerHelper.saveAllItems(output, items);
		output.putInt("size", size);
		output.storeNullable("owner", UUIDUtil.CODEC, owner);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		shown = input.getBooleanOr("shown", false);
		items = NonNullList.withSize(MachineRules.CHEST_MAX_SLOTS, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		size = Math.clamp(input.getIntOr("size", MachineRules.chestSlots(0)), 27, MachineRules.CHEST_MAX_SLOTS);
		owner = input.read("owner", UUIDUtil.CODEC).orElse(null);
	}
}
