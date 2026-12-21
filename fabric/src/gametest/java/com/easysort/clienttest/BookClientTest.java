package com.easysort.clienttest;

import com.easysort.gametest.TestAddon;
import com.easysort.platform.common.AddonBookItem;
import com.easysort.platform.common.HandbookItem;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/**
 * Handbooks of add-ons, used like a player: a crafting table turns the Sorter's Handbook into the add-on's handbook
 * (real clicks on the slots), and a right click opens the add-on's own book.
 */
public class BookClientTest implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			var server = world.getServer();
			Item ours = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("easysort", "handbook"));
			Item theirs = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("easy-sort-test", "handbook"));

			// The Sorter's Handbook in the hand, and a crafting table to look at.
			BlockPos table = server.computeOnServer(minecraft -> {
				ServerPlayer player = minecraft.getPlayerList().getPlayers().get(0);
				player.getInventory().setItem(player.getInventory().getSelectedSlot(), new ItemStack(ours));
				BlockPos pos = player.blockPosition().offset(2, 0, 0);
				player.level().setBlockAndUpdate(pos, Blocks.CRAFTING_TABLE.defaultBlockState());
				return pos;
			});
			context.waitTicks(5);
			context.getInput().lookAt(table);
			context.waitTick();
			context.getInput().pressMouse(Clicks.RIGHT);
			context.waitTicks(10);
			check(Clicks.screen(context) instanceof CraftingScreen, "the crafting table should open");
			AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) Clicks.screen(context);

			// Pick the book up from the hotbar slot (the last nine slots) and put it in the first grid slot.
			Slot book = context.computeOnClient(c -> screen.getMenu().slots.stream()
					.filter(slot -> slot.getItem().is(ours)).findFirst().orElse(null));
			check(book != null, "the handbook should be in the inventory");
			clickSlot(context, screen, book);
			clickSlot(context, screen, screen.getMenu().slots.get(1));
			context.waitTicks(3);
			ItemStack result = context.computeOnClient(c -> screen.getMenu().slots.get(0).getItem().copy());
			check(result.is(theirs), "one handbook in the grid should give the add-on's handbook, got " + result);
			context.takeScreenshot("book-crafting");

			// Take the result with a click: it lands on the cursor.
			clickSlot(context, screen, screen.getMenu().slots.get(0));
			context.waitTicks(3);
			check(context.computeOnClient(c -> screen.getMenu().getCarried().is(theirs)), "the add-on's handbook should be on the cursor");
			// Put it in the hotbar slot we took the first one from.
			clickSlot(context, screen, book);
			context.waitTicks(3);
			check(context.computeOnClient(c -> screen.getMenu().slots.stream().anyMatch(slot -> slot.getItem().is(theirs))),
					"the add-on's handbook should be in the inventory");
			context.getInput().pressKey(options -> options.keyInventory);
			context.waitTicks(5);

			// Hold the add-on's book and read it. The table goes first, or the click would open the table.
			server.computeOnServer(minecraft -> {
				ServerPlayer player = minecraft.getPlayerList().getPlayers().get(0);
				player.level().setBlockAndUpdate(table, Blocks.AIR.defaultBlockState());
				player.getInventory().setItem(player.getInventory().getSelectedSlot(), new ItemStack(theirs));
				return null;
			});
			context.waitTicks(5);
			check(context.computeOnClient(c -> c.player.getMainHandItem().getItem() instanceof AddonBookItem), "the add-on's book is in the hand");
			context.getInput().pressMouse(Clicks.RIGHT);
			context.waitTicks(10);
			Object opened = Clicks.screen(context);
			check(opened != null && opened.getClass().getSimpleName().equals("HandbookScreen"), "reading the add-on's book should open the handbook, got " + opened);
			check("easy-sort-test".equals(Clicks.field(opened, "book")), "it should be the add-on's own book");
			@SuppressWarnings("unchecked")
			java.util.List<String> chapters = (java.util.List<String>) Clicks.call(opened, "chapters");
			check(chapters.equals(java.util.List.of("basics", "talents", "slots")), "the book's chapters: " + chapters);
			context.takeScreenshot("addon-book");
			context.getInput().pressKey(options -> options.keyInventory);
			context.waitTicks(3);
			check(!(Clicks.screen(context) instanceof AbstractContainerScreen<?>), "the book closes");
			check(ours instanceof HandbookItem, "ours is the Sorter's Handbook");
		}
	}

	private static void clickSlot(ClientGameTestContext context, AbstractContainerScreen<?> screen, Slot slot) {
		int left = (Integer) Clicks.field(screen, "leftPos");
		int top = (Integer) Clicks.field(screen, "topPos");
		Clicks.clickGui(context, left + slot.x + 8, top + slot.y + 8, Clicks.LEFT);
		context.waitTicks(2);
	}

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
