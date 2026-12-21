package com.easysort.platform.common;

import com.easysort.core.desk.PuzzleType;
import com.easysort.core.talent.PlayerTalents;
import com.easysort.platform.common.desk.DeskMenu;
import com.easysort.core.talent.Talent;
import com.easysort.core.talent.Upgrade;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;
import java.util.Collection;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;

/**
 * {@code /easysort talent grant|revoke|use|unuse <players> <talent|all>}, for server
 * operators. Use and unuse do what the Scribing Desk does, without one.
 */
public final class TalentCommand {

	private static final String ALL = "all";

	private enum Action {
		GRANT, REVOKE, USE, UNUSE
	}

	private TalentCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		LiteralArgumentBuilder<CommandSourceStack> talent = Commands.literal("talent");
		for (Action action : Action.values()) {
			talent.then(Commands.literal(action.name().toLowerCase(Locale.ROOT))
					.then(Commands.argument("players", EntityArgument.players())
							// Not word(): a word cannot hold the colon of an id like "myaddon:fire_sort". It is the last argument, so it can take the rest.
							.then(Commands.argument("talent", StringArgumentType.greedyString())
									.suggests((context, builder) -> SharedSuggestionProvider.suggest(
											Stream.concat(Stream.concat(Stream.of(ALL), Arrays.stream(Talent.values()).map(Talent::id)),
											Arrays.stream(Upgrade.values()).map(Upgrade::id)), builder))
									.executes(context -> run(context, action)))));
		}
		// For trying a puzzle on purpose; the desk picks one at random otherwise.
		LiteralArgumentBuilder<CommandSourceStack> puzzle = Commands.literal("puzzle");
		for (PuzzleType type : PuzzleType.values()) {
			puzzle.then(Commands.literal(type.id()).executes(context -> puzzle(context, type)));
		}
		puzzle.then(Commands.literal("random").executes(context -> puzzle(context, null)));
		dispatcher.register(Commands.literal("easysort")
				.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
				.then(talent)
				.then(puzzle));
	}

	private static int puzzle(CommandContext<CommandSourceStack> context, PuzzleType type) throws CommandSyntaxException {
		DeskMenu.force(context.getSource().getPlayerOrException().getUUID(), type);
		context.getSource().sendSuccess(() -> Component.translatable("easy-sort.command.puzzle",
				type == null ? "random" : type.id()), false);
		return 1;
	}

	private static int run(CommandContext<CommandSourceStack> context, Action action) throws CommandSyntaxException {
		Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
		String id = StringArgumentType.getString(context, "talent").trim();
		// An id with no mod id is one of ours, as it was before the API: "restock" is "easysort:restock".
		Talent talent = Talent.byId(id);
		Upgrade one = Upgrade.byId(id);
		if (one != null && action == Action.GRANT) {
			// One step, for testing.
			for (ServerPlayer player : players) {
				LearnedTalents data = TalentRules.learned(player);
				PlayerTalents talents = data.of(player.getUUID());
				if (one.needs() != null) {
					one.needs().withParents().stream().sorted().forEach(talents::learn);
				}
				talents.upgrade(one);
				data.setDirty();
				context.getSource().sendSuccess(() -> Component.translatable("easy-sort.command.upgrade", player.getDisplayName(),
						one.id(), talents.level(one), one.steps()), false);
			}
			return players.size();
		}
		if (talent == null && !id.equals(ALL)) {
			context.getSource().sendFailure(Component.translatable("easy-sort.command.unknown_talent", id));
			return 0;
		}
		for (ServerPlayer player : players) {
			LearnedTalents data = TalentRules.learned(player);
			PlayerTalents talents = data.of(player.getUUID());
			if (talent == null && action == Action.REVOKE) {
				talents.forgetAll();
			} else if (talent == null && action == Action.GRANT) {
				// Fav slots is learned first, as the upgrades need it, and the slots are
				// opened before the rest so that as many as possible become active.
				talents.learn(Talent.FAVORITES);
				talents.learn(Talent.MAGIC_TRICKS);
				talents.learn(Talent.ITEM_CABLES);
				for (Upgrade upgrade : Upgrade.values()) {
					while (talents.upgrade(upgrade) == PlayerTalents.Result.LEARNED) {
					}
				}
			}
			for (Talent each : talent == null ? Talent.values() : new Talent[] {talent}) {
				switch (action) {
					case GRANT -> each.withParents().stream().sorted().forEach(talents::learn);
					case REVOKE -> talents.forget(each);
					case USE -> {
						if (talents.activate(each) == PlayerTalents.Result.NO_FREE_SLOT) {
							context.getSource().sendFailure(Component.translatable("easy-sort.command.no_slot", each.id()));
						}
					}
					case UNUSE -> talents.deactivate(each);
				}
			}
			data.setDirty();
			Set<Talent> active = talents.limits().talents();
			context.getSource().sendSuccess(() -> Component.translatable("easy-sort.command.active",
					player.getDisplayName(), String.join(", ", active.stream().map(Talent::id).toList()), talents.slots()), false);
		}
		return players.size();
	}
}
