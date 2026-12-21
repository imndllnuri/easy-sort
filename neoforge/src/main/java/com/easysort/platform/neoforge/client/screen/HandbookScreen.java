package com.easysort.platform.neoforge.client.screen;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.gui.screens.inventory.PageButton;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import com.mojang.blaze3d.platform.InputConstants;
import com.easysort.core.desk.CoreCost;
import com.easysort.core.desk.ScrollCost;
import com.easysort.core.handbook.HandbookSearch;
import com.easysort.core.talent.Ids;
import com.easysort.platform.common.AddonBooks;
import com.easysort.core.talent.Talent;
import com.easysort.core.talent.Upgrade;
import com.easysort.platform.common.ClientTalents;
import com.easysort.platform.common.desk.DeskMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * The Sorter's Handbook, drawn as the game's written book. The first page is a
 * table of contents with a search box; each chapter is turned page by page. A
 * chapter is a list of sections, and a section a list of blocks.
 */
public final class HandbookScreen extends Screen {

	/** The first page. */
	public static final String CONTENTS = "contents";
	public static final String BASICS = "basics";
	public static final String RECIPES = "recipes";
	public static final String DESK = "desk";
	private static final List<String> CHAPTERS = List.of(BASICS, RECIPES, "machines", "item_cables", "power", "auto_compact", "inventory_help", "keys", "talents", "slots", DESK,
			"memory_pairs", "chest_packing", "stack_merge");

	// Where the game's book screen puts things on its texture.
	private static final int BOOK = 192;
	private static final int TEXT_LEFT = 36;
	private static final int TEXT_TOP = 30;
	private static final int TEXT_WIDTH = 114;
	private static final int TEXT_HEIGHT = 128;
	private static final int LINE = 9;
	private static final int SLOT = 18;
	private static final int ENTRY = 10;
	private static final int FIRST_ENTRY = 28;
	/** The contents list shows this many chapters per page; the rest are on the next page. */
	private static final int ENTRIES_PER_PAGE = 9;

	private static final int INK = 0xFF000000;
	private static final int HEADING_INK = 0xFF6B3A0E;
	private static final int LINK_INK = 0xFF2A2A8A;
	private static final int RULE = 0x66603813;
	private static final int SLOT_BACK = 0x33000000;

	private final Screen parent;
	/** Whose book this is: "easysort" for the Sorter's Handbook, or the mod id of an add-on. */
	private final String book;
	private String chapter;
	private String query = "";
	private List<List<Block>> pages = List.of();
	private int page;
	private PageButton forward;
	private EditBox searchBox;
	private PageButton back;
	// What the mouse is on while the page is drawn.
	private Component hovered;

	public HandbookScreen(Screen parent, String chapter) {
		this(parent, Ids.BUILT_IN, chapter);
	}

	public HandbookScreen(Screen parent, String book, String chapter) {
		super(Component.translatable("item." + book + ".handbook"));
		this.parent = parent;
		this.book = book;
		this.chapter = chapter;
	}

	private boolean own() {
		return book.equals(Ids.BUILT_IN);
	}

	/** The chapters of this book. An add-on's: the ones it named, then its talents and upgrades if it has any. */
	private List<String> chapters() {
		if (own()) {
			return CHAPTERS;
		}
		List<String> result = new ArrayList<>(AddonBooks.chapters(book));
		if (Talent.all().stream().anyMatch(talent -> Ids.namespace(talent.id()).equals(book))) {
			result.add("talents");
		}
		if (Upgrade.all().stream().anyMatch(upgrade -> Ids.namespace(upgrade.id()).equals(book))) {
			result.add("slots");
		}
		return result;
	}

	/** Language key start of a chapter: Easy Sort's own keep "easy-sort.book.x", an add-on's is "modid.book.x". */
	private String key(String id) {
		boolean shared = !own() && (id.equals("talents") || id.equals("slots"));
		return (shared ? Ids.BUILT_IN_LANG : Ids.langPrefix(book)) + ".book." + id;
	}

	private int left() {
		return (this.width - BOOK) / 2;
	}

	private int top() {
		return Math.max(2, (this.height - BOOK - 24) / 2);
	}

	@Override
	protected void init() {
		if (chapter.equals(CONTENTS)) {
			EditBox search = new EditBox(this.font, left() + TEXT_LEFT, top() + TEXT_TOP + 14, TEXT_WIDTH, 10,
					Component.translatable("easy-sort.book.search"));
			search.setBordered(false);
			search.setTextShadow(false);
			search.setTextColor(INK);
			search.setValue(query);
			search.setResponder(value -> {
				query = value;
				page = 0;
				turn(0);
			});
			this.searchBox = this.addRenderableWidget(search);
		} else {
			this.addRenderableWidget(Button.builder(Component.translatable("easy-sort.book.contents"), button -> open(CONTENTS))
					.bounds(this.width / 2 - 100, top() + BOOK + 2, 98, 20)
					.build());
		}
		int doneLeft = chapter.equals(CONTENTS) ? this.width / 2 - 49 : this.width / 2 + 2;
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose())
				.bounds(doneLeft, top() + BOOK + 2, 98, 20)
				.build());
		forward = this.addRenderableWidget(new PageButton(left() + 116, top() + 157, true, button -> turn(1), true));
		back = this.addRenderableWidget(new PageButton(left() + 43, top() + 157, false, button -> turn(-1), true));
		pages = chapter.equals(CONTENTS) ? List.of() : paginate(layout(chapter));
		turn(0);
	}

	// The game calls this after init. Typing goes to the search box, not to a button.
	@Override
	protected void setInitialFocus() {
		if (chapter.equals(CONTENTS)) {
			this.setInitialFocus(searchBox);
		}
	}

	private void open(String next) {
		chapter = next;
		page = 0;
		this.rebuildWidgets();
	}

	private void turn(int steps) {
		int count = chapter.equals(CONTENTS) ? Math.max(1, (found().size() + ENTRIES_PER_PAGE - 1) / ENTRIES_PER_PAGE) : pages.size();
		page = Math.clamp(page + steps, 0, Math.max(0, count - 1));
		forward.visible = page < count - 1;
		back.visible = page > 0;
	}

	/** The chapters the search finds. */
	private List<String> found() {
		return chapters().stream()
				.filter(id -> HandbookSearch.matches(query, title(id).getString() + " " + words(id)))
				.toList();
	}

	private Component title(String id) {
		return Component.translatable(key(id) + ".title");
	}

	/** Fills pages from the top, never cutting a block, nor leaving a heading behind. */
	private static List<List<Block>> paginate(List<Block> blocks) {
		List<List<Block>> pages = new ArrayList<>();
		List<Block> page = new ArrayList<>();
		int used = 0;
		for (int i = 0; i < blocks.size(); i++) {
			Block block = blocks.get(i);
			if (block instanceof PageBreak) {
				if (!page.isEmpty()) {
					pages.add(page);
					page = new ArrayList<>();
					used = 0;
				}
				continue;
			}
			int needed = block.height();
			for (int next = i + 1; next < blocks.size() && blocks.get(next - 1).keepsWithNext(); next++) {
				needed += blocks.get(next).height();
			}
			if (used + needed > TEXT_HEIGHT && !page.isEmpty()) {
				pages.add(page);
				page = new ArrayList<>();
				used = 0;
			}
			if (page.isEmpty() && block instanceof Gap) {
				continue;
			}
			page.add(block);
			used += block.height();
		}
		if (!page.isEmpty()) {
			pages.add(page);
		}
		return pages;
	}

	// The page as blocks. While searching, only the sections that match, so the wanted
	// one is on top.
	private List<Block> layout(String id) {
		List<Section> sections = sections(id);
		List<Section> wanted = query.isBlank() ? sections
				: sections.stream().filter(section -> HandbookSearch.matches(query, section.words())).toList();
		boolean everything = wanted.isEmpty() || wanted.size() == sections.size();
		List<Block> result = new ArrayList<>();
		result.add(new PageTitle(this.font.split(title(id).copy().withStyle(ChatFormatting.BOLD), TEXT_WIDTH)));
		if (everything) {
			result.addAll(intro(id));
			wanted = sections;
		}
		wanted.forEach(section -> result.addAll(section.blocks()));
		return result;
	}

	private String words(String id) {
		StringBuilder words = new StringBuilder(Component.translatable(key(id) + ".text").getString());
		sections(id).forEach(section -> words.append(' ').append(section.words()));
		return words.toString();
	}

	/**
	 * The page's own text. A line starting with "# " is a heading, and one starting
	 * with "- " a point in a list.
	 */
	private List<Block> intro(String id) {
		if (!own() && id.equals("slots")) {
			return written(Component.translatable("easy-sort.book.addon_upgrades.text").getString());
		}
		return written(Component.translatable(key(id) + ".text").getString());
	}

	private List<Block> written(String text) {
		List<Block> result = new ArrayList<>();
		for (String line : text.split("\n", -1)) {
			if (line.startsWith("# ")) {
				result.add(heading(null, Component.literal(line.substring(2))));
			} else if (line.startsWith("- ")) {
				List<FormattedCharSequence> parts = this.font.split(Component.literal(line.substring(2)), TEXT_WIDTH - 10);
				for (int i = 0; i < parts.size(); i++) {
					result.add(new Text(parts.get(i), 10, i == 0));
				}
			} else if (line.isEmpty()) {
				result.add(new Gap(4));
			} else {
				result.addAll(paragraph(Component.literal(line)));
			}
		}
		return result;
	}

	private Heading heading(ItemStack icon, Component text) {
		return new Heading(icon, this.font.split(text.copy().withStyle(ChatFormatting.BOLD), icon == null ? TEXT_WIDTH : TEXT_WIDTH - 20));
	}

	private List<Block> paragraph(Component text) {
		return this.font.split(text, TEXT_WIDTH).stream().<Block>map(line -> new Text(line, 0, false)).toList();
	}

	/** The entries of the pages that list things, built from the numbers the desk uses. */
	private List<Section> sections(String id) {
		List<Section> result = new ArrayList<>();
		switch (id) {
			case "talents" -> {
				for (Talent talent : Talent.values()) {
					if (!Ids.namespace(talent.id()).equals(book)) {
						continue;
					}
					List<Block> body = new ArrayList<>();
					Component name = Component.translatable(talent.translationKey());
					body.add(heading(new ItemStack(DeskMenu.scrollItem(talent.wireIndex())), name));
					if (ClientTalents.has(talent)) {
						body.add(new Text(Component.translatable("easy-sort.book.yours")
								.withStyle(ChatFormatting.DARK_GREEN).getVisualOrderText(), 0, false));
					}
					body.addAll(paragraph(Component.translatable(talent.aboutKey())));
					String words = name.getString() + " " + Component.translatable(talent.aboutKey()).getString();
					if (talent.parent() != null) {
						Component needs = Component.translatable("easy-sort.book.needs",
								Component.translatable(talent.parent().translationKey()));
						body.addAll(paragraph(needs));
					}
					body.add(price(ScrollCost.of(talent)));
					result.add(new Section(words + " " + price(ScrollCost.of(talent)).words(), body));
				}
			}
			case "slots" -> {
				for (Upgrade upgrade : Upgrade.values()) {
					if (!Ids.namespace(upgrade.id()).equals(book)) {
						continue;
					}
					ItemStack scrollItem = new ItemStack(DeskMenu.scrollItem(Talent.wireCount() + upgrade.wireIndex()));
					Component about = Component.translatable(upgrade.aboutKey());
					List<Block> body = new ArrayList<>();
					body.add(heading(scrollItem, scrollItem.getHoverName()));
					body.addAll(paragraph(about));
					for (int level = 0; level < upgrade.steps(); level++) {
						body.addAll(paragraph(Component.translatable("easy-sort.desk.step", level + 1, upgrade.steps())));
						body.add(price(ScrollCost.of(upgrade, level)));
					}
					result.add(new Section(scrollItem.getHoverName().getString() + " " + about.getString(), body));
				}
			}
			case "machines" -> machines(result);
			case RECIPES -> recipes(result);
			default -> {
			}
		}
		return result;
	}

	/** Each machine with what it does, how to craft it and, if it has one, the price of its core. */
	private void machines(List<Section> result) {
		for (String name : MACHINES) {
			ItemStack made = stack("easysort:" + name, made(name));
			String text = Component.translatable("easy-sort.book.machine." + name).getString();
			List<Block> body = new ArrayList<>();
			body.add(new PageBreak());
			body.add(heading(made, made.getHoverName()));
			body.add(new Grid(machineGrid(name), made));
			body.add(new Gap(4));
			body.addAll(written(text));
			Talent talent = switch (name) {
				case "organiser" -> Talent.ORGANISER;
				case "magic_chest" -> Talent.MAGIC_TRICKS;
				case "item_cable_copper" -> Talent.ITEM_CABLES;
				default -> null;
			};
			CoreCost core = talent != null ? CoreCost.of(talent) : switch (name) {
				case "item_cable_gold" -> CoreCost.of(Upgrade.CABLE_TIER, 1);
				case "item_cable_diamond" -> CoreCost.of(Upgrade.CABLE_TIER, 2);
				default -> null;
			};
			if (core != null) {
				// A heading, so that the price does not land on the next page.
				body.add(heading(null, Component.translatable("easy-sort.book.core",
						Component.translatable(core.langKey()))));
				body.add(price(new ScrollCost(core.xpLevels(), core.materials(), 1)));
			}
			result.add(new Section(made.getHoverName().getString() + " " + text, body));
		}
	}

	private void recipes(List<Section> result) {
		ItemStack none = ItemStack.EMPTY;
		ItemStack paper = stack("minecraft:paper", 1);
		// Any planks work; oak stands for them.
		ItemStack planks = stack("minecraft:oak_planks", 1);
		result.add(craft(Component.translatable("easy-sort.book.crafting"), stack("easysort:scribing_desk", 1),
				List.of(stack("minecraft:ink_sac", 1), paper, none, planks, planks, none, planks, planks, none)));
		result.add(craft(null, stack("easysort:handbook", 1),
				List.of(stack("minecraft:book", 1), paper, none, none, none, none, none, none, none)));
		for (String name : MACHINES) {
			ItemStack made = stack("easysort:" + name, made(name));
			result.add(craft(null, made, machineGrid(name)));
		}
		boolean first = true;
		for (Talent talent : Talent.values()) {
			CoreCost core = CoreCost.of(talent);
			if (core != null) {
				result.add(atDesk(false, stack(core.itemId(), 1), null,
						new ScrollCost(core.xpLevels(), core.materials(), 1)));
			}
			result.add(atDesk(first, new ItemStack(DeskMenu.scrollItem(talent.wireIndex())), null, ScrollCost.of(talent)));
			first = false;
		}
		for (Upgrade upgrade : Upgrade.values()) {
			for (int level = 0; level < upgrade.steps(); level++) {
				CoreCost part = CoreCost.of(upgrade, level + 1);
				if (part != null) {
					result.add(atDesk(false, stack(part.itemId(), 1), null, new ScrollCost(part.xpLevels(), part.materials(), 1)));
				}
				result.add(atDesk(false, new ItemStack(DeskMenu.scrollItem(Talent.wireCount() + upgrade.wireIndex())),
						Component.translatable("easy-sort.desk.step", level + 1, upgrade.steps()), ScrollCost.of(upgrade, level)));
			}
		}
	}

	/** The machines and cables with a page, in the order of the book. */
	private static final List<String> MACHINES = List.of("generator", "generator_gold", "generator_diamond", "cable", "cable_gold", "cable_diamond", "organiser", "magic_chest",
			"item_cable_copper", "item_cable_gold", "item_cable_diamond", "item_pump");

	/** How many one crafting makes. */
	private static int made(String name) {
		return switch (name) {
			case "cable" -> 6;
			case "cable_gold", "cable_diamond", "item_cable_copper", "item_cable_gold", "item_cable_diamond" -> 8;
			default -> 1;
		};
	}

	private static List<ItemStack> machineGrid(String name) {
		ItemStack none = ItemStack.EMPTY;
		ItemStack iron = stack("minecraft:iron_ingot", 1);
		ItemStack copper = stack("minecraft:copper_ingot", 1);
		return switch (name) {
			case "generator" -> List.of(iron, copper, iron, iron, stack("minecraft:furnace", 1), iron, iron, copper, iron);
			case "generator_gold" -> List.of(stack("minecraft:gold_ingot", 1), stack("minecraft:redstone", 1), stack("minecraft:gold_ingot", 1),
					stack("minecraft:redstone", 1), stack("easysort:generator", 1), stack("minecraft:redstone", 1),
					stack("minecraft:gold_ingot", 1), stack("minecraft:redstone", 1), stack("minecraft:gold_ingot", 1));
			case "generator_diamond" -> List.of(stack("minecraft:diamond", 1), stack("minecraft:redstone_block", 1), stack("minecraft:diamond", 1),
					stack("minecraft:redstone_block", 1), stack("easysort:generator_gold", 1), stack("minecraft:redstone_block", 1),
					stack("minecraft:diamond", 1), stack("minecraft:redstone_block", 1), stack("minecraft:diamond", 1));
			case "cable" -> List.of(copper, stack("minecraft:redstone", 1), copper, none, none, none, none, none, none);
			case "organiser" -> List.of(none, iron, none, iron, stack("easysort:organiser_core", 1), iron, none,
					stack("minecraft:hopper", 1), none);
			case "cable_gold" -> ring(stack("easysort:cable", 1), stack("minecraft:gold_ingot", 1));
			case "cable_diamond" -> ring(stack("easysort:cable_gold", 1), stack("minecraft:diamond", 1));
			case "item_cable_copper" -> core("copper_cable_core", copper);
			case "item_cable_gold" -> core("gold_cable_core", stack("minecraft:gold_ingot", 1));
			case "item_cable_diamond" -> core("diamond_cable_core", stack("minecraft:diamond", 1));
			case "item_pump" -> List.of(none, stack("minecraft:redstone", 1), none, stack("easysort:item_cable_copper", 1), iron,
					stack("easysort:item_cable_copper", 1), none, stack("minecraft:redstone", 1), none);
			default -> List.of(stack("easysort:magic_core", 1), stack("minecraft:chest", 1), none, none, none, none, none, none, none);
		};
	}

	/** Eight of one item around one other. */
	private static List<ItemStack> ring(ItemStack around, ItemStack middle) {
		return List.of(around, around, around, around, middle, around, around, around, around);
	}

	/** The shape of the item cables: a core with four ingots round it. */
	private static List<ItemStack> core(String core, ItemStack ingot) {
		ItemStack none = ItemStack.EMPTY;
		return List.of(none, ingot, none, ingot, stack("easysort:" + core, 1), ingot, none, ingot, none);
	}

	private Section craft(Component group, ItemStack made, List<ItemStack> grid) {
		List<Block> body = new ArrayList<>();
		if (group != null) {
			body.add(new Banner(group));
		}
		body.add(heading(made, made.getHoverName()));
		body.add(new Grid(grid, made));
		StringBuilder words = new StringBuilder(made.getHoverName().getString());
		grid.stream().filter(each -> !each.isEmpty()).forEach(each -> words.append(' ').append(each.getHoverName().getString()));
		return new Section(words.toString(), body);
	}

	private Section atDesk(boolean first, ItemStack scroll, Component step, ScrollCost cost) {
		Component name = step == null ? scroll.getHoverName()
				: Component.empty().append(scroll.getHoverName()).append(" - ").append(step);
		List<Block> body = new ArrayList<>();
		if (first) {
			body.add(new Banner(Component.translatable("easy-sort.book.at_desk")));
		}
		body.add(heading(scroll, name));
		Price price = price(cost);
		body.add(price);
		return new Section(name.getString() + " " + price.words(), body);
	}

	private static ItemStack stack(String id, int count) {
		return new ItemStack(DeskMenu.item(id), count);
	}

	/** The XP bottle stands for levels; its number is how many. */
	private static Price price(ScrollCost cost) {
		List<ItemStack> icons = new ArrayList<>();
		List<Component> names = new ArrayList<>();
		icons.add(new ItemStack(Items.EXPERIENCE_BOTTLE, cost.xpLevels()));
		names.add(Component.translatable("easy-sort.desk.xp", cost.xpLevels()));
		for (ScrollCost.Material material : cost.materials()) {
			ItemStack stack = stack(material.itemId(), material.count());
			icons.add(stack);
			names.add(Component.literal(material.count() + " ").append(stack.getHoverName()));
		}
		return new Price(icons, names);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		turn(scrollY < 0 ? 1 : -1);
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (!chapter.equals(CONTENTS) && (event.key() == InputConstants.KEY_LEFT || event.key() == InputConstants.KEY_RIGHT)) {
			turn(event.key() == InputConstants.KEY_LEFT ? -1 : 1);
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (chapter.equals(CONTENTS) && event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			List<String> found = found();
			for (int i = page * ENTRIES_PER_PAGE; i < Math.min(found.size(), (page + 1) * ENTRIES_PER_PAGE); i++) {
				if (onEntry(event.x(), event.y(), i - page * ENTRIES_PER_PAGE)) {
					this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
					open(found.get(i));
					return true;
				}
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	private boolean onEntry(double x, double y, int entry) {
		int entryTop = top() + TEXT_TOP + FIRST_ENTRY + entry * ENTRY;
		return x >= left() + TEXT_LEFT && x < left() + TEXT_LEFT + TEXT_WIDTH && y >= entryTop && y < entryTop + ENTRY;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
		super.extractBackground(graphics, mouseX, mouseY, partial);
		graphics.blit(RenderPipelines.GUI_TEXTURED, BookViewScreen.BOOK_LOCATION, left(), top(), 0.0F, 0.0F, BOOK, BOOK, 256, 256);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
		super.extractRenderState(graphics, mouseX, mouseY, partial);
		int x = left() + TEXT_LEFT;
		int y = top() + TEXT_TOP;
		hovered = null;
		if (chapter.equals(CONTENTS)) {
			extractContentsPage(graphics, x, y, mouseX, mouseY);
		} else if (!pages.isEmpty()) {
			Component number = Component.translatable("book.pageIndicator", page + 1, pages.size());
			graphics.text(this.font, number, left() + 148 - this.font.width(number), top() + 16, INK, false);
			int at = y;
			for (Block block : pages.get(page)) {
				block.draw(this, graphics, x, at, mouseX, mouseY);
				at += block.height();
			}
		}
		if (hovered != null) {
			graphics.setTooltipForNextFrame(hovered, mouseX, mouseY);
		}
	}

	private void extractContentsPage(GuiGraphicsExtractor graphics, int x, int y, int mouseX, int mouseY) {
		Component heading = Component.translatable("easy-sort.book.contents").withStyle(ChatFormatting.BOLD);
		graphics.text(this.font, heading, x + (TEXT_WIDTH - this.font.width(heading)) / 2, y, INK, false);
		graphics.fill(x, y + 24, x + TEXT_WIDTH, y + 25, RULE);
		if (query.isEmpty()) {
			// Drawn here: the box's own hint has a shadow, which smears on paper.
			graphics.text(this.font, Component.translatable("easy-sort.book.search"), x + 6, y + 14, 0x88000000, false);
		}
		List<String> found = found();
		if (found.isEmpty()) {
			int at = y + FIRST_ENTRY;
			for (FormattedCharSequence line : this.font.split(Component.translatable("easy-sort.book.nothing"), TEXT_WIDTH)) {
				graphics.text(this.font, line, x, at, INK, false);
				at += LINE;
			}
		}
		int first = page * ENTRIES_PER_PAGE;
		for (int i = first; i < Math.min(found.size(), first + ENTRIES_PER_PAGE); i++) {
			Component name = title(found.get(i));
			if (onEntry(mouseX, mouseY, i - first)) {
				name = name.copy().withStyle(ChatFormatting.UNDERLINE);
			}
			graphics.text(this.font, name, x, y + FIRST_ENTRY + (i - first) * ENTRY + 1, LINK_INK, false);
		}
		int total = Math.max(1, (found.size() + ENTRIES_PER_PAGE - 1) / ENTRIES_PER_PAGE);
		if (total > 1) {
			Component number = Component.translatable("book.pageIndicator", page + 1, total);
			graphics.text(this.font, number, left() + 148 - this.font.width(number), top() + 16, INK, false);
		}
	}

	/** An item on a slot background, with its count, and its name under the mouse. */
	private void icon(GuiGraphicsExtractor graphics, ItemStack stack, Component name, int x, int y, int mouseX, int mouseY) {
		graphics.fill(x, y, x + 16, y + 16, SLOT_BACK);
		if (stack.isEmpty()) {
			return;
		}
		graphics.item(stack, x, y);
		graphics.itemDecorations(this.font, stack, x, y);
		if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) {
			hovered = name;
		}
	}

	@Override
	public void onClose() {
		this.minecraft.setScreenAndShow(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	/** One searchable entry of a chapter. */
	private record Section(String words, List<Block> blocks) {
	}

	private interface Block {

		int height();

		/** Whether a page must not end right after it. */
		default boolean keepsWithNext() {
			return false;
		}

		void draw(HandbookScreen screen, GuiGraphicsExtractor graphics, int x, int y, int mouseX, int mouseY);
	}

	/** Starts the next page. */
	private record PageBreak() implements Block {

		@Override
		public int height() {
			return 0;
		}

		@Override
		public void draw(HandbookScreen screen, GuiGraphicsExtractor graphics, int x, int y, int mouseX, int mouseY) {
		}
	}

	private record Gap(int height) implements Block {

		@Override
		public void draw(HandbookScreen screen, GuiGraphicsExtractor graphics, int x, int y, int mouseX, int mouseY) {
		}
	}

	private record Text(FormattedCharSequence line, int indent, boolean bullet) implements Block {

		@Override
		public int height() {
			return LINE;
		}

		@Override
		public void draw(HandbookScreen screen, GuiGraphicsExtractor graphics, int x, int y, int mouseX, int mouseY) {
			if (bullet) {
				graphics.fill(x + 2, y + 3, x + 5, y + 6, HEADING_INK);
			}
			graphics.text(screen.font, line, x + indent, y, INK, false);
		}
	}

	private record PageTitle(List<FormattedCharSequence> lines) implements Block {

		@Override
		public int height() {
			return lines.size() * LINE + 6;
		}

		@Override
		public boolean keepsWithNext() {
			return true;
		}

		@Override
		public void draw(HandbookScreen screen, GuiGraphicsExtractor graphics, int x, int y, int mouseX, int mouseY) {
			for (int i = 0; i < lines.size(); i++) {
				graphics.text(screen.font, lines.get(i), x + (TEXT_WIDTH - screen.font.width(lines.get(i))) / 2, y + i * LINE, INK,
						false);
			}
			graphics.fill(x + 20, y + lines.size() * LINE + 1, x + TEXT_WIDTH - 20, y + lines.size() * LINE + 2, RULE);
		}
	}

	/** Splits a chapter into its larger parts. */
	private record Banner(Component text) implements Block {

		@Override
		public int height() {
			return 13;
		}

		@Override
		public boolean keepsWithNext() {
			return true;
		}

		@Override
		public void draw(HandbookScreen screen, GuiGraphicsExtractor graphics, int x, int y, int mouseX, int mouseY) {
			Component bold = text.copy().withStyle(ChatFormatting.UNDERLINE);
			graphics.text(screen.font, bold, x + (TEXT_WIDTH - screen.font.width(bold)) / 2, y + 1, INK, false);
		}
	}

	/** A heading, with the icon of what it is about when there is one. */
	private record Heading(ItemStack icon, List<FormattedCharSequence> lines) implements Block {

		@Override
		public int height() {
			return Math.max(icon == null ? 0 : SLOT, lines.size() * LINE) + 4;
		}

		@Override
		public boolean keepsWithNext() {
			return true;
		}

		@Override
		public void draw(HandbookScreen screen, GuiGraphicsExtractor graphics, int x, int y, int mouseX, int mouseY) {
			int textLeft = x;
			if (icon != null) {
				screen.icon(graphics, icon, icon.getHoverName(), x, y + 2, mouseX, mouseY);
				textLeft += 20;
			}
			int textTop = y + 2 + (icon != null && lines.size() == 1 ? 4 : 0);
			for (int i = 0; i < lines.size(); i++) {
				graphics.text(screen.font, lines.get(i), textLeft, textTop + i * LINE, HEADING_INK, false);
			}
		}
	}

	/** What the desk takes: XP first, then the items. */
	private record Price(List<ItemStack> icons, List<Component> names) implements Block {

		String words() {
			StringBuilder words = new StringBuilder();
			names.forEach(name -> words.append(name.getString()).append(' '));
			return words.toString();
		}

		@Override
		public int height() {
			return SLOT + 4;
		}

		@Override
		public void draw(HandbookScreen screen, GuiGraphicsExtractor graphics, int x, int y, int mouseX, int mouseY) {
			for (int i = 0; i < icons.size(); i++) {
				screen.icon(graphics, icons.get(i), names.get(i), x + 20 + i * (SLOT + 2), y + 1, mouseX, mouseY);
			}
		}
	}

	/** A crafting table recipe: 3x3 squares and what they make. */
	private record Grid(List<ItemStack> squares, ItemStack made) implements Block {

		@Override
		public int height() {
			return 3 * SLOT + 6;
		}

		@Override
		public void draw(HandbookScreen screen, GuiGraphicsExtractor graphics, int x, int y, int mouseX, int mouseY) {
			for (int i = 0; i < squares.size(); i++) {
				ItemStack stack = squares.get(i);
				screen.icon(graphics, stack, stack.getHoverName(), x + 1 + i % 3 * SLOT, y + 2 + i / 3 * SLOT, mouseX, mouseY);
			}
			graphics.text(screen.font, "->", x + 66, y + 2 + SLOT + 4, INK, false);
			screen.icon(graphics, made, made.getHoverName(), x + 88, y + 2 + SLOT, mouseX, mouseY);
		}
	}
}
