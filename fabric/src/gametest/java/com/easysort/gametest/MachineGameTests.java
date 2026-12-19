package com.easysort.gametest;

import com.easysort.core.talent.PlayerTalents;
import com.easysort.core.talent.Talent;
import com.easysort.core.talent.Upgrade;
import com.easysort.platform.common.LearnedTalents;
import com.easysort.platform.common.machine.GeneratorBlockEntity;
import java.util.UUID;
import com.easysort.platform.common.machine.MagicChestBlockEntity;
import com.easysort.platform.common.machine.OrganiserBlockEntity;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import com.easysort.platform.common.Scribe;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.PoiTypeTags;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

public class MachineGameTests {

	static Block block(String name) {
		return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("easysort", name));
	}

	@GameTest(maxTicks = 300)
	public void betterGeneratorsMakeMoreAndBurnFaster(GameTestHelper helper) {
		BlockPos gold = new BlockPos(1, 1, 1);
		BlockPos diamond = new BlockPos(3, 1, 1);
		helper.setBlock(gold, block("generator_gold"));
		helper.setBlock(diamond, block("generator_diamond"));
		GeneratorBlockEntity goldEntity = helper.getBlockEntity(gold, GeneratorBlockEntity.class);
		GeneratorBlockEntity diamondEntity = helper.getBlockEntity(diamond, GeneratorBlockEntity.class);
		goldEntity.setItem(0, new ItemStack(Items.COAL, 1));
		diamondEntity.setItem(0, new ItemStack(Items.COAL, 1));
		helper.runAfterDelay(10, () -> {
			helper.assertTrue(goldEntity.power().capacity() == 40_000 && diamondEntity.power().capacity() == 60_000,
					Component.literal("capacity"));
			helper.assertTrue(goldEntity.power().amount() >= 9 * 80, Component.literal("gold " + goldEntity.power().amount()));
			helper.assertTrue(diamondEntity.power().amount() >= 9 * 320, Component.literal("diamond " + diamondEntity.power().amount()));
		});
		// One coal is 1600 ticks of burning: 400 at 4x and 100 at 16x, and 32,000 RF either way.
		helper.runAfterDelay(120, () -> {
			helper.assertTrue(diamondEntity.power().amount() == 32_000, Component.literal("diamond total " + diamondEntity.power().amount()));
			helper.succeed();
		});
	}

	@GameTest
	public void theGeneratorBurnsCoalIntoPower(GameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 1, 1);
		helper.setBlock(pos, block("generator"));
		GeneratorBlockEntity generator = helper.getBlockEntity(pos, GeneratorBlockEntity.class);
		generator.setItem(0, new ItemStack(Items.COAL, 2));
		helper.runAfterDelay(10, () -> {
			helper.assertTrue(generator.power().amount() >= 9 * GeneratorBlockEntity.PER_TICK,
					Component.literal("power " + generator.power().amount()));
			helper.assertTrue(generator.getItem(0).getCount() == 1, Component.literal("one coal is burning"));
			helper.succeed();
		});
	}

	@GameTest
	public void theOrganiserBringsEqualItemsTogetherForPower(GameTestHelper helper) {
		BlockPos organiserPos = new BlockPos(1, 1, 1);
		helper.setBlock(organiserPos, block("organiser"));
		BlockPos[] chests = {new BlockPos(3, 1, 1), new BlockPos(1, 1, 3), new BlockPos(3, 1, 3)};
		for (BlockPos chest : chests) {
			helper.setBlock(chest, Blocks.BARREL);
		}
		fill(helper, chests[0], new ItemStack(Items.IRON_INGOT, 10), new ItemStack(Items.DIRT, 5));
		fill(helper, chests[1], new ItemStack(Items.IRON_INGOT, 40));
		fill(helper, chests[2], new ItemStack(Items.IRON_INGOT, 20), new ItemStack(Items.DIRT, 30));
		OrganiserBlockEntity organiser = helper.getBlockEntity(organiserPos, OrganiserBlockEntity.class);
		for (BlockPos chest : chests) {
			helper.assertTrue(organiser.link(helper.absolutePos(chest)) == OrganiserBlockEntity.Linked.ADDED,
					Component.literal("not linked"));
		}
		organiser.organise();
		helper.assertTrue(count(helper, chests[1], Items.IRON_INGOT) == 40, Component.literal("moved without power"));
		organiser.power().set(1000);
		organiser.organise();
		helper.assertTrue(count(helper, chests[1], Items.IRON_INGOT) == 70, Component.literal("iron did not gather"));
		helper.assertTrue(count(helper, chests[2], Items.DIRT) == 35, Component.literal("dirt did not gather"));
		helper.assertTrue(organiser.power().amount() == 700, Component.literal("power " + organiser.power().amount()));
		helper.succeed();
	}

	@GameTest
	public void powerTravelsFromTheGeneratorThroughCables(GameTestHelper helper) {
		helper.setBlock(new BlockPos(1, 1, 1), block("generator"));
		helper.setBlock(new BlockPos(2, 1, 1), block("cable"));
		helper.setBlock(new BlockPos(3, 1, 1), block("cable"));
		helper.setBlock(new BlockPos(4, 1, 1), block("organiser"));
		helper.getBlockEntity(new BlockPos(1, 1, 1), GeneratorBlockEntity.class).setItem(0, new ItemStack(Items.COAL));
		OrganiserBlockEntity organiser = helper.getBlockEntity(new BlockPos(4, 1, 1), OrganiserBlockEntity.class);
		helper.runAfterDelay(15, () -> {
			helper.assertTrue(organiser.power().amount() > 0, Component.literal("no power arrived"));
			helper.succeed();
		});
	}

	@GameTest
	public void theMagicChestSendsItemsToChestsThatHaveThem(GameTestHelper helper) {
		BlockPos magic = new BlockPos(1, 1, 1);
		BlockPos home = new BlockPos(3, 1, 1);
		helper.setBlock(magic, block("magic_chest"));
		helper.setBlock(home, Blocks.BARREL);
		fill(helper, home, new ItemStack(Items.IRON_INGOT, 10));
		MagicChestBlockEntity chest = helper.getBlockEntity(magic, MagicChestBlockEntity.class);
		chest.setItem(0, new ItemStack(Items.IRON_INGOT, 60));
		chest.setItem(1, new ItemStack(Items.DIRT, 5));
		chest.deliver(helper.getLevel());
		helper.assertTrue(count(helper, home, Items.IRON_INGOT) == 70, Component.literal("iron did not arrive"));
		helper.assertTrue(chest.getItem(0).isEmpty(), Component.literal("iron stayed"));
		helper.assertTrue(chest.getItem(1).getCount() == 5, Component.literal("dirt has no home and should stay"));
		helper.succeed();
	}

	@GameTest
	public void aMagicChestGrowsWithItsOwnersUpgrades(GameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 1, 1);
		helper.setBlock(pos, block("magic_chest"));
		MagicChestBlockEntity chest = helper.getBlockEntity(pos, MagicChestBlockEntity.class);
		// An owner who is not online, so no creative mode gets in the way.
		UUID owner = UUID.randomUUID();
		chest.setOwner(owner);
		helper.assertTrue(chest.getContainerSize() == 27 && chest.reach() == 4, Component.literal("starts small"));
		PlayerTalents talents = helper.getLevel().getServer().getDataStorage().computeIfAbsent(LearnedTalents.TYPE).of(owner);
		talents.learn(Talent.MAGIC_TRICKS);
		talents.upgrade(Upgrade.CHEST_SIZE);
		talents.upgrade(Upgrade.CHEST_REACH);
		chest.setOwner(owner);
		helper.assertTrue(chest.getContainerSize() == 54 && chest.reach() == 8, Component.literal("did not grow"));
		helper.succeed();
	}

	@GameTest
	public void theScribeTakesTheDeskAsItsJobAndHasTrades(GameTestHelper helper) {
		var desk = PoiTypes.forState(block("scribing_desk").defaultBlockState());
		helper.assertTrue(desk.isPresent() && desk.get().is(Scribe.JOB_SITE), Component.literal("the desk is no job site"));
		helper.assertTrue(desk.get().is(PoiTypeTags.ACQUIRABLE_JOB_SITE), Component.literal("villagers will not look for it"));
		var profession = helper.getLevel().registryAccess().lookupOrThrow(Registries.VILLAGER_PROFESSION)
				.getOrThrow(ResourceKey.create(Registries.VILLAGER_PROFESSION, Scribe.JOB_SITE.identifier()));
		for (int level = 1; level <= 5; level++) {
			Villager villager = helper.spawn(EntityTypes.VILLAGER, new BlockPos(1, 1, 1));
			villager.setVillagerData(villager.getVillagerData().withProfession(profession).withLevel(level));
			int offers = villager.getOffers().size();
			helper.assertTrue(offers > 0, Component.literal("no trades at level " + level));
			if (level == 2) {
				helper.assertTrue(offers == 3, Component.literal("three scrolls expected, got " + offers));
			}
			villager.discard();
		}
		helper.succeed();
	}

	private static void fill(GameTestHelper helper, BlockPos pos, ItemStack... stacks) {
		Container chest = helper.getBlockEntity(pos, BarrelBlockEntity.class);
		for (int slot = 0; slot < stacks.length; slot++) {
			chest.setItem(slot, stacks[slot]);
		}
	}

	private static int count(GameTestHelper helper, BlockPos pos, Item item) {
		return helper.getBlockEntity(pos, BarrelBlockEntity.class).countItem(item);
	}
}
