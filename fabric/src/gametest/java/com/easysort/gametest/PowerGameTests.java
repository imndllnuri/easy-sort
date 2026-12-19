package com.easysort.gametest;

import com.easysort.core.machine.PowerRules;
import com.easysort.platform.common.machine.CableBlock;
import com.easysort.platform.common.machine.OrganiserBlockEntity;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import team.reborn.energy.api.EnergyStorage;

/** Power cables: each tier has its own limit, and other mods' generators feed our machines. */
public class PowerGameTests {

	/** A battery from "another mod" that never runs out. Every gold block in the test world is one. */
	private static final class Endless extends SnapshotParticipant<Long> implements EnergyStorage {
		private long given;

		@Override
		public boolean supportsInsertion() {
			return false;
		}

		@Override
		public long insert(long amount, TransactionContext transaction) {
			return 0;
		}

		@Override
		public long extract(long amount, TransactionContext transaction) {
			updateSnapshots(transaction);
			given += amount;
			return amount;
		}

		@Override
		public long getAmount() {
			return 1_000_000;
		}

		@Override
		public long getCapacity() {
			return 1_000_000;
		}

		@Override
		protected Long createSnapshot() {
			return given;
		}

		@Override
		protected void readSnapshot(Long snapshot) {
			given = snapshot;
		}
	}

	static {
		Endless endless = new Endless();
		EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> endless, Blocks.GOLD_BLOCK);
	}

	private static Block cable(PowerRules.Tier tier) {
		return MachineGameTests.block(tier == PowerRules.Tier.COPPER ? "cable" : "cable_" + tier.id());
	}

	/** Endless battery, then the cables, then an organiser. */
	private static OrganiserBlockEntity line(GameTestHelper helper, PowerRules.Tier... tiers) {
		helper.setBlock(new BlockPos(0, 1, 1), Blocks.GOLD_BLOCK);
		for (int i = 0; i < tiers.length; i++) {
			helper.setBlock(new BlockPos(1 + i, 1, 1), cable(tiers[i]));
		}
		BlockPos organiser = new BlockPos(1 + tiers.length, 1, 1);
		helper.setBlock(organiser, MachineGameTests.block("organiser"));
		return helper.getBlockEntity(organiser, OrganiserBlockEntity.class);
	}

	@GameTest(maxTicks = 100)
	public void aCopperLineCarriesAtMost200AMoment(GameTestHelper helper) {
		OrganiserBlockEntity organiser = line(helper, PowerRules.Tier.COPPER);
		helper.runAfterDelay(10, () -> {
			int power = organiser.power().amount();
			helper.assertTrue(power > 0, Component.literal("power should arrive from the other mod's battery"));
			helper.assertTrue(power <= 200 * 10, Component.literal("copper must stay under 200 a tick, got " + power));
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void aDiamondLineCarriesMore(GameTestHelper helper) {
		OrganiserBlockEntity organiser = line(helper, PowerRules.Tier.DIAMOND, PowerRules.Tier.DIAMOND);
		helper.runAfterDelay(10, () -> {
			int power = organiser.power().amount();
			helper.assertTrue(power > 200 * 10, Component.literal("diamond should beat the copper limit, got " + power));
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void oneCopperCableSlowsADiamondLine(GameTestHelper helper) {
		OrganiserBlockEntity organiser = line(helper, PowerRules.Tier.DIAMOND, PowerRules.Tier.COPPER, PowerRules.Tier.DIAMOND);
		helper.runAfterDelay(10, () -> {
			int power = organiser.power().amount();
			helper.assertTrue(power > 0 && power <= 200 * 10, Component.literal("the copper cable should cap the line, got " + power));
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void aBatteryTouchingTheMachineNeedsNoCable(GameTestHelper helper) {
		OrganiserBlockEntity organiser = line(helper);
		helper.runAfterDelay(5, () -> {
			helper.assertTrue(organiser.power().amount() > 2000, Component.literal("a touching battery is not limited by cables"));
			helper.succeed();
		});
	}

	/** The place check itself cannot be run here: test players are always in creative mode. */
	@GameTest
	public void goldAndDiamondCablesNeedTheirTalents(GameTestHelper helper) {
		helper.assertTrue(((CableBlock) cable(PowerRules.Tier.COPPER)).needed() == null, Component.literal("copper is free"));
		helper.assertTrue(((CableBlock) cable(PowerRules.Tier.GOLD)).needed() == com.easysort.core.talent.Talent.GOLD_POWER_CABLES,
				Component.literal("gold needs its talent"));
		helper.assertTrue(((CableBlock) cable(PowerRules.Tier.DIAMOND)).needed() == com.easysort.core.talent.Talent.DIAMOND_POWER_CABLES,
				Component.literal("diamond needs its talent"));
		helper.succeed();
	}

	@GameTest
	public void allTiersJoinEachOther(GameTestHelper helper) {
		helper.setBlock(new BlockPos(1, 1, 1), cable(PowerRules.Tier.GOLD));
		helper.setBlock(new BlockPos(2, 1, 1), cable(PowerRules.Tier.DIAMOND));
		helper.assertTrue(helper.getBlockState(new BlockPos(1, 1, 1)).getValue(CableBlock.EAST), Component.literal("gold and diamond should join"));
		helper.succeed();
	}

	/** Every Easy Sort item says what it is on Shift, and every line of that text exists in the language file. */
	@GameTest
	public void everyEasySortItemHasATooltip(GameTestHelper helper) throws Exception {
		com.google.gson.JsonObject lang;
		try (java.io.Reader reader = new java.io.InputStreamReader(
				PowerGameTests.class.getResourceAsStream("/assets/easy-sort/lang/en_us.json"), java.nio.charset.StandardCharsets.UTF_8)) {
			lang = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
		}
		int checked = 0;
		for (net.minecraft.world.item.Item item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
			var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item);
			if (!id.getNamespace().equals("easysort")) {
				continue;
			}
			for (String key : com.easysort.platform.common.EasySortTooltips.staticKeys(id.getPath())) {
				helper.assertTrue(lang.has(key), Component.literal(id + " needs the text " + key));
			}
			checked++;
		}
		helper.assertTrue(checked >= 40, Component.literal("only " + checked + " Easy Sort items were found"));
		helper.succeed();
	}
}
