package com.easysort.gametest;

import com.easysort.core.talent.PlayerTalents;
import com.easysort.core.talent.Talent;
import com.easysort.core.talent.Upgrade;
import com.easysort.platform.common.LearnedTalents;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Talents are saved with the world. Worlds from before the API must load, and nothing is lost. */
public class TalentSaveGameTests {

	private static final UUID PLAYER = UUID.fromString("11111111-2222-3333-4444-555555555555");

	private static LearnedTalents load(String json) {
		return LearnedTalents.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow();
	}

	private static JsonObject save(LearnedTalents data) {
		JsonElement json = LearnedTalents.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow();
		return json.getAsJsonObject().getAsJsonObject(PLAYER.toString());
	}

	@GameTest
	public void aWorldFromBeforeTheApiLoads(GameTestHelper helper) {
		// The exact format earlier versions wrote: ids with no mod id, upgrades as five plain numbers.
		PlayerTalents player = load("{\"" + PLAYER + "\":{\"learned\":[\"quick_stack\",\"restock\",\"favorites\"],"
				+ "\"active\":[\"quick_stack\",\"restock\"],\"slots\":1,\"stars\":2,\"profiles\":0,\"chest_size\":1,"
				+ "\"chest_reach\":0,\"handbook\":true}}").of(PLAYER);
		helper.assertTrue(player.knows(Talent.QUICK_STACK) && player.knows(Talent.RESTOCK) && player.knows(Talent.FAVORITES),
				Component.literal("learned " + player.learnedIds()));
		helper.assertTrue(player.limits().talents().containsAll(List.of(Talent.QUICK_STACK, Talent.RESTOCK)),
				Component.literal("active " + player.activeIds()));
		helper.assertTrue(player.level(Upgrade.TALENT_SLOT) == 1 && player.slots() == 4, Component.literal("slots " + player.slots()));
		helper.assertTrue(player.level(Upgrade.MORE_STARS) == 2 && player.level(Upgrade.CHEST_SIZE) == 1,
				Component.literal("upgrades " + player.upgradeLevels()));
		helper.assertTrue(player.gotHandbook(), Component.literal("handbook flag"));
		helper.succeed();
	}

	@GameTest
	public void savingWritesOldStyleIdsForOurOwnAndEveryUpgrade(GameTestHelper helper) {
		LearnedTalents data = new LearnedTalents();
		PlayerTalents player = data.of(PLAYER);
		player.learn(Talent.ITEM_CABLES);
		player.upgrade(Upgrade.CABLE_SPEED);
		player.upgrade(Upgrade.CABLE_TIER);
		player.upgrade(Upgrade.CABLE_STACK);
		JsonObject saved = save(data);
		helper.assertTrue(saved.getAsJsonArray("learned").toString().equals("[\"item_cables\"]"),
				Component.literal("learned " + saved.get("learned")));
		JsonObject upgrades = saved.getAsJsonObject("upgrades");
		// The cable upgrades were never saved before: they went back to nothing when the world was reloaded.
		helper.assertTrue(upgrades.get("easysort:cable_speed").getAsInt() == 1 && upgrades.get("easysort:cable_tier").getAsInt() == 1
				&& upgrades.get("easysort:cable_stack").getAsInt() == 1, Component.literal("upgrades " + upgrades));

		PlayerTalents again = load("{\"" + PLAYER + "\":" + saved + "}").of(PLAYER);
		helper.assertTrue(again.level(Upgrade.CABLE_SPEED) == 1 && again.level(Upgrade.CABLE_TIER) == 1 && again.level(Upgrade.CABLE_STACK) == 1,
				Component.literal("after reload " + again.upgradeLevels()));
		helper.succeed();
	}

	@GameTest
	public void theOldNumbersAreStillWrittenForOlderVersions(GameTestHelper helper) {
		LearnedTalents data = new LearnedTalents();
		PlayerTalents player = data.of(PLAYER);
		player.upgrade(Upgrade.TALENT_SLOT);
		JsonObject saved = save(data);
		helper.assertTrue(saved.get("slots").getAsInt() == 1, Component.literal("slots " + saved));
		helper.succeed();
	}

	@GameTest
	public void whatThisGameDoesNotKnowSurvivesASave(GameTestHelper helper) {
		// A talent and an upgrade from a mod that is not here: written back unchanged.
		LearnedTalents data = load("{\"" + PLAYER + "\":{\"learned\":[\"gone_addon:fire\",\"quick_stack\"],\"active\":[\"gone_addon:fire\"],"
				+ "\"upgrades\":{\"gone_addon:power\":2}}}");
		JsonObject saved = save(data);
		helper.assertTrue(saved.getAsJsonArray("learned").toString().equals("[\"gone_addon:fire\",\"quick_stack\"]"),
				Component.literal("learned " + saved.get("learned")));
		helper.assertTrue(saved.getAsJsonArray("active").toString().equals("[\"gone_addon:fire\"]"), Component.literal("active " + saved.get("active")));
		helper.assertTrue(saved.getAsJsonObject("upgrades").get("gone_addon:power").getAsInt() == 2,
				Component.literal("upgrades " + saved.get("upgrades")));
		Map<String, Integer> kept = load("{\"" + PLAYER + "\":" + saved + "}").of(PLAYER).upgradeLevels();
		helper.assertTrue(kept.equals(Map.of("gone_addon:power", 2)), Component.literal("after reload " + kept));
		helper.succeed();
	}
}
