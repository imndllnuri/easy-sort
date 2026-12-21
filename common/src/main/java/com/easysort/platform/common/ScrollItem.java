package com.easysort.platform.common;

import net.minecraft.world.item.component.CustomData;
import net.minecraft.core.component.DataComponents;
import com.easysort.core.talent.PlayerTalents;
import com.easysort.core.talent.Talent;
import com.easysort.core.talent.Upgrade;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** A scroll teaches one talent or one upgrade step when read, and is used up. */
public final class ScrollItem extends Item {

	private final Talent talent;
	private final Upgrade upgrade;

	private ScrollItem(Properties properties, Talent talent, Upgrade upgrade) {
		super(properties);
		this.talent = talent;
		this.upgrade = upgrade;
	}

	private static final String STEP = "easysort:step";

	/** Marks an upgrade scroll as being for one step. */
	public static void writeStep(ItemStack stack, int step) {
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(STEP, step));
	}

	/**
	 * One scroll each loader has to register, as {@code namespace:name}. The namespace is the one
	 * of the talent, so a mod's scrolls, models and names are in the mod's own files.
	 */
	public record Entry(String namespace, String name, Function<Properties, ScrollItem> factory) {
	}

	public static List<Entry> all() {
		List<Entry> entries = new ArrayList<>();
		for (Talent talent : Talent.values()) {
			entries.add(new Entry(talent.namespace(), talent.scrollName(), properties -> new ScrollItem(properties.stacksTo(16), talent, null)));
		}
		for (Upgrade upgrade : Upgrade.values()) {
			entries.add(new Entry(upgrade.namespace(), upgrade.scrollName(), properties -> new ScrollItem(properties.stacksTo(16), null, upgrade)));
		}
		return entries;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer reader) {
			read(reader, reader.getItemInHand(hand));
		}
		return InteractionResult.SUCCESS;
	}

	/** Server side. Keeps the scroll when there is nothing to learn from it. */
	public void read(ServerPlayer player, ItemStack stack) {
		LearnedTalents data = TalentRules.learned(player);
		PlayerTalents talents = data.of(player.getUUID());
		PlayerTalents.Result result = talent != null ? talents.learn(talent)
				: talents.upgrade(upgrade, stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getIntOr(STEP, 0));
		Component name = stack.getHoverName();
		Component message = switch (result) {
			case LEARNED -> talent != null && talent.needsSlot() && !talents.activeIds().contains(talent.id())
					? Component.translatable("easy-sort.scroll.learned_no_slot", name)
					: Component.translatable("easy-sort.scroll.learned", name);
			case ACTIVATED -> Component.translatable("easy-sort.scroll.activated", name);
			case ALREADY_KNOWN -> Component.translatable("easy-sort.scroll.known", name);
			case NEEDS_OTHER -> {
				Talent needed = talent != null ? talent.parent() : upgrade.needs();
				yield Component.translatable("easy-sort.scroll.needs", Component.translatable(needed.translationKey()));
			}
			case EARLIER_STEP -> Component.translatable("easy-sort.scroll.earlier_step", name);
			case NO_FREE_SLOT -> Component.empty();
		};
		player.sendOverlayMessage(message);
		if (result == PlayerTalents.Result.LEARNED) {
			stack.consume(1, player);
		}
		if (result == PlayerTalents.Result.LEARNED || result == PlayerTalents.Result.ACTIVATED) {
			data.setDirty();
		}
	}
}
