package com.easysort.platform.common;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Put one handbook alone in a crafting grid and get the next one: Sorter's Handbook, then the handbook of each add-on,
 * then the Sorter's Handbook again. No ingredients are needed, and the order comes from the add-ons that are loaded.
 */
public final class BookCycleRecipe extends CustomRecipe {

	public static final BookCycleRecipe INSTANCE = new BookCycleRecipe();
	public static final MapCodec<BookCycleRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
	public static final StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, BookCycleRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);
	public static final RecipeSerializer<BookCycleRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

	/** The mod id of a handbook item, or null if the stack is not one. */
	public static String bookOf(ItemStack stack) {
		if (!(stack.getItem() instanceof HandbookItem) && !(stack.getItem() instanceof AddonBookItem)) {
			return null;
		}
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace();
	}

	/** The handbook after this one: the item of the next mod in the cycle. */
	public static ItemStack nextOf(String modId) {
		Item item = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(AddonBooks.next(modId), AddonBooks.ITEM_NAME));
		return new ItemStack(item);
	}

	@Override
	public boolean matches(CraftingInput input, Level level) {
		return input.ingredientCount() == 1 && input.items().stream().anyMatch(stack -> bookOf(stack) != null)
				&& AddonBooks.cycle().size() > 1;
	}

	@Override
	public ItemStack assemble(CraftingInput input) {
		for (ItemStack stack : input.items()) {
			String book = bookOf(stack);
			if (book != null) {
				return nextOf(book);
			}
		}
		return ItemStack.EMPTY;
	}

	@Override
	public RecipeSerializer<BookCycleRecipe> getSerializer() {
		return SERIALIZER;
	}
}
