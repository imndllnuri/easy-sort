package com.easysort.platform.common;

import com.easysort.core.talent.PlayerTalents;
import com.easysort.core.talent.Talent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

/**
 * A key opens one talent, with no XP and no puzzle: a reward for something an add-on asked the player to
 * do (a game, a quest). It shines like an enchanted item. Using it teaches the talent and uses it up.
 * Anyone can use a key, also somebody else's, so keys can be traded.
 */
public final class TalentKeyItem extends Item {

	public static final String NAME = "talent_key";
	private static final String TALENT = "easysort:key_talent";

	public TalentKeyItem(Properties properties) {
		super(properties.stacksTo(16).component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true));
	}

	/** A key for the talent, named "Key of <talent>". */
	public static ItemStack create(Talent talent) {
		Item item = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("easysort", NAME));
		ItemStack stack = new ItemStack(item);
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(TALENT, talent.id()));
		stack.set(DataComponents.ITEM_NAME, Component.translatable("easy-sort.key.name", Component.translatable(talent.translationKey())));
		return stack;
	}

	/** The talent this key opens, or null for a plain key or a talent that is not installed. */
	public static Talent talentOf(ItemStack stack) {
		if (!(stack.getItem() instanceof TalentKeyItem)) {
			return null;
		}
		String id = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr(TALENT, "");
		return id.isEmpty() ? null : Talent.byId(id);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer user) {
			open(user, user.getItemInHand(hand));
		}
		return InteractionResult.SUCCESS;
	}

	/** Server side. Keeps the key when there is nothing to learn from it. */
	public static PlayerTalents.Result open(ServerPlayer player, ItemStack stack) {
		Talent talent = talentOf(stack);
		if (talent == null) {
			player.sendOverlayMessage(Component.translatable("easy-sort.key.unknown"));
			return null;
		}
		LearnedTalents data = TalentRules.learned(player);
		PlayerTalents talents = data.of(player.getUUID());
		PlayerTalents.Result result = talents.learn(talent);
		Component name = Component.translatable(talent.translationKey());
		player.sendOverlayMessage(switch (result) {
			case LEARNED -> talent.needsSlot() && !talents.activeIds().contains(talent.id())
					? Component.translatable("easy-sort.scroll.learned_no_slot", name)
					: Component.translatable("easy-sort.scroll.learned", name);
			case ACTIVATED -> Component.translatable("easy-sort.scroll.activated", name);
			case ALREADY_KNOWN -> Component.translatable("easy-sort.scroll.known", name);
			case NEEDS_OTHER -> Component.translatable("easy-sort.scroll.needs", Component.translatable(talent.parent().translationKey()));
			default -> Component.empty();
		});
		if (result == PlayerTalents.Result.LEARNED) {
			stack.consume(1, player);
		}
		if (result == PlayerTalents.Result.LEARNED || result == PlayerTalents.Result.ACTIVATED) {
			data.setDirty();
		}
		return result;
	}
}
