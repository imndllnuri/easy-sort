package com.easysort.platform.common;

import com.easysort.core.talent.PlayerTalents;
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
 * operators. Use and unuse stand in for the Scribing Desk until it exists.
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
							.then(Commands.argument("talent", StringArgumentType.word())
									.suggests((context, builder) -> SharedSuggestionProvider.suggest(
											Stream.concat(Stream.of(ALL), Arrays.stream(Talent.values()).map(Talent::id)), builder))
									.executes(context -> run(context, action)))));
		}
		dispatcher.register(Commands.literal("easysort")
				.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
				.then(talent));
	}

	private static int run(CommandContext<CommandSourceStack> context, Action action) throws CommandSyntaxException {
		Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
		String id = StringArgumentType.getString(context, "talent");
		Talent talent = Talent.byId(id);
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
