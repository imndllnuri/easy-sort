package com.easysort.platform.common.machine;

import com.easysort.core.machine.CompactRules;
import com.easysort.core.talent.Talent;
import com.easysort.platform.common.TalentRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Auto-compact: a chest turns loose items into blocks (9 ingots to a block, 4 to a small block) by itself. */
public final class Compacting {

	private static final int INTERVAL = 20;

	private record Key(Item item, int cells) {
	}

	/** What one craft of this many equal items gives. Forgotten whenever recipes reload. */
	private static final Map<Key, Optional<ItemStack>> RECIPES = new HashMap<>();
	private static RecipeManager cachedFor;

	private Compacting() {
	}

	/**
	 * Sneak and click a chest with an empty hand to open its Auto-compact window.
	 *
	 * @return true when the window opened, so the chest itself must not open
	 */
	public static boolean onUseBlock(ServerPlayer player, InteractionHand hand, BlockPos pos) {
		if (hand != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || !player.getMainHandItem().isEmpty()
				|| player.isSpectator() || !(player.level() instanceof ServerLevel level)
				|| !Stores.isStore(level, pos) || !level.mayInteract(player, pos)
				|| !TalentRules.allows(player, Talent.AUTO_COMPACT)) {
			return false;
		}
		BlockPos chest = Stores.canonical(level, pos);
		player.openMenu(new SimpleMenuProvider((id, inventory, opener) -> new CompactMenu(id, inventory, level, chest),
				Component.translatable("easy-sort.compact.title")));
		return true;
	}

	/** Called for every dimension on every server tick. */
	public static void tick(ServerLevel level) {
		if (level.getGameTime() % INTERVAL != 0) {
			return;
		}
		CompactSettings settings = CompactSettings.of(level);
		for (BlockPos pos : settings.positions()) {
			if (!level.isLoaded(pos)) {
				continue;
			}
			if (!Stores.isStore(level, pos)) {
				settings.remove(pos);
				continue;
			}
			CompactSetting setting = settings.get(pos);
			Container container = setting.active() ? Stores.open(level, pos) : null;
			if (container != null) {
				pass(level, container, setting);
			}
		}
	}

	/** One pass over one chest. */
	public static void pass(ServerLevel level, Container container, CompactSetting setting) {
		for (Item item : candidates(container, setting)) {
			if (setting.big()) {
				craft(level, container, setting, item, 9);
			}
			if (setting.small()) {
				craft(level, container, setting, item, 4);
			}
		}
	}

	private static Set<Item> candidates(Container container, CompactSetting setting) {
		Set<Item> items = new LinkedHashSet<>();
		for (String id : setting.items()) {
			Identifier identifier = Identifier.tryParse(id);
			if (identifier != null) {
				BuiltInRegistries.ITEM.getOptional(identifier).ifPresent(items::add);
			}
		}
		return items;
	}

	private static boolean plain(ItemStack stack) {
		return stack.getComponentsPatch().isEmpty();
	}

	/**
	 * What one craft gives from {@code cells} equal items, or empty when there is no clean recipe: one with
	 * leftovers (honey bottles) is skipped, and so is a result that is not a plain item.
	 */
	public static Optional<ItemStack> result(ServerLevel level, Item item, int cells) {
		RecipeManager manager = level.recipeAccess();
		if (manager != cachedFor) {
			RECIPES.clear();
			cachedFor = manager;
		}
		return RECIPES.computeIfAbsent(new Key(item, cells), key -> find(level, manager, key));
	}

	private static Optional<ItemStack> find(ServerLevel level, RecipeManager manager, Key key) {
		int side = key.cells() == 4 ? 2 : 3;
		List<ItemStack> grid = new ArrayList<>();
		for (int cell = 0; cell < key.cells(); cell++) {
			grid.add(new ItemStack(key.item()));
		}
		CraftingInput input = CraftingInput.of(side, side, grid);
		Optional<RecipeHolder<CraftingRecipe>> holder = manager.getRecipeFor(RecipeType.CRAFTING, input, level);
		if (holder.isEmpty()) {
			return Optional.empty();
		}
		CraftingRecipe recipe = holder.get().value();
		for (ItemStack left : recipe.getRemainingItems(input)) {
			if (!left.isEmpty()) {
				return Optional.empty();
			}
		}
		ItemStack made = recipe.assemble(input);
		return made.isEmpty() || !plain(made) || made.getItem() == key.item() ? Optional.empty() : Optional.of(made);
	}

	private static void craft(ServerLevel level, Container container, CompactSetting setting, Item item, int cells) {
		Optional<ItemStack> result = result(level, item, cells);
		if (result.isEmpty()) {
			return;
		}
		ItemStack made = result.get();
		int loose = count(container, item);
		int crafts = CompactRules.crafts(loose, cells, made.getCount(), count(container, made.getItem()), setting.min(), setting.max());
		if (crafts <= 0) {
			return;
		}
		List<ItemStack> before = new ArrayList<>();
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			before.add(container.getItem(slot).copy());
		}
		take(container, item, crafts * cells);
		if (!give(container, made.getItem(), crafts * made.getCount())) {
			for (int slot = 0; slot < before.size(); slot++) {
				container.setItem(slot, before.get(slot));
			}
			return;
		}
		container.setChanged();
	}

	private static int count(Container container, Item item) {
		int total = 0;
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			ItemStack stack = container.getItem(slot);
			if (stack.is(item) && plain(stack)) {
				total += stack.getCount();
			}
		}
		return total;
	}

	private static void take(Container container, Item item, int amount) {
		for (int slot = 0; slot < container.getContainerSize() && amount > 0; slot++) {
			ItemStack stack = container.getItem(slot);
			if (stack.is(item) && plain(stack)) {
				int taken = Math.min(amount, stack.getCount());
				stack.shrink(taken);
				amount -= taken;
				if (stack.isEmpty()) {
					container.setItem(slot, ItemStack.EMPTY);
				}
			}
		}
	}

	/** @return false when it did not all fit; the caller then undoes the pass */
	private static boolean give(Container container, Item item, int amount) {
		for (int pass = 0; pass < 2 && amount > 0; pass++) {
			for (int slot = 0; slot < container.getContainerSize() && amount > 0; slot++) {
				ItemStack there = container.getItem(slot);
				ItemStack like = new ItemStack(item);
				boolean fits = pass == 0 ? there.is(item) && plain(there) : there.isEmpty();
				if (!fits || !container.canPlaceItem(slot, like)) {
					continue;
				}
				int room = container.getMaxStackSize(like) - there.getCount();
				room = Math.min(room, like.getMaxStackSize() - there.getCount());
				int added = Math.min(room, amount);
				if (added <= 0) {
					continue;
				}
				if (there.isEmpty()) {
					container.setItem(slot, new ItemStack(item, added));
				} else {
					there.grow(added);
				}
				amount -= added;
			}
		}
		return amount == 0;
	}
}
