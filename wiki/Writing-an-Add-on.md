# Writing an add-on

An add-on is a small mod that adds things to Easy Sort: talents, upgrades, pages (tabs) of the Scribing Desk, and buttons with keys.

An add-on can only **add**. It cannot change or remove what Easy Sort already has.

A full working example is in the example add-on repository. It is tested in a real game window.

## What you can add

| Thing | What it is | Like |
|---|---|---|
| Tab | A new page of the desk | "Inventory", "Machines" |
| Talent | Something to learn with a scroll | Quick Stack |
| Upgrade | A talent with steps | More stars |
| Action | A button on inventory screens, and a key | Restock button |

Machines, cables and power come in version 2 of the API.

## Step 1: add Easy Sort to your project

Easy Sort is on a Maven repository, in the [easy-sort-api](https://github.com/imndllnuri/easy-sort-api) repository. No jars to copy:

```gradle
repositories {
    maven { url = 'https://raw.githubusercontent.com/imndllnuri/easy-sort-api/main/maven' }
}

dependencies {
    implementation "com.easysort:easy-sort-fabric:1.8.0-beta.2"     // Fabric
    // implementation "com.easysort:easy-sort-neoforge:1.8.0-beta.2" // NeoForge
}
```

The API is the package `com.easysort.api`. You also use `Talent`, `Upgrade`, `DeskLayout` and `AddonAction` from `com.easysort.core`.

## Step 2: write the add-on class

```java
public class MyAddon implements EasySortAddon {
    @Override
    public void register(EasySortRegistrar registrar) {
        DeskLayout.Tab tab = registrar.tab("mytab");

        Talent spark = registrar.talent("spark")
                .tier(1).xpLevels(3)                    // costs 3 XP levels
                .material("minecraft:gold_nugget", 1)   // and a gold nugget (paper is always added)
                .place(tab, "shine", 0, 0)              // tab, branch name, column, row
                .register();

        registrar.action("spark").talent(spark)
                .icon("...##...", "...##...", "..####..", "########",
                      ".######.", "..####..", ".##..##.", "#......#")
                .handler((player, menu) -> player.sendSystemMessage(Component.literal("Spark!")))
                .register();
    }
}
```

- You write only the name. The registrar adds your mod id: the id is `yourmod:spark`.
- Your mod id must **not** be `easysort`. That name is only for Easy Sort.
- A talent can have a `parent(...)`. The parent must be on the same tab, in a row above.
- You can put a talent under one of ours: `parent(Talent.QUICK_STACK)` and `place(DeskLayout.Tab.INVENTORY, ...)`.
- The handler of an action runs on the **server**. Easy Sort checks the talent and the open screen first.
- `needsContainer()` on an action makes it work only in chests, barrels and shulker boxes.
- `inGame()` on an action makes its key work while playing too, with no screen open (the button stays on inventory screens). Use it for things like a spell. Not together with `needsContainer()`.

## Step 3: tell Easy Sort

| Loader | How |
|---|---|
| Fabric | In `fabric.mod.json`: `"entrypoints": { "easysort": ["com.you.MyAddon"] }` |
| NeoForge | In your mod constructor: `EasySortApi.registerAddon("yourmod", new MyAddon());` |

Your mod id on NeoForge can only use lower case letters, digits and `_`. Use the same id on Fabric if you share assets.

Everything must be added while the game loads. After that the lists are locked. A late add fails with a clear message.

## Step 4: assets and text

For talent `spark` of mod `yourmod` you give:

| File | What |
|---|---|
| `assets/yourmod/items/scroll_spark.json` and `models/item/scroll_spark.json` | The scroll item. Easy Sort registers it as `yourmod:scroll_spark`. |
| `lang`: `item.yourmod.scroll_spark` | Name of the scroll |
| `lang`: `yourmod.talent.spark` | Name of the talent |
| `lang`: `yourmod.desk.about.spark` | Text on the desk |
| `lang`: `yourmod.desk.tab.mytab` | Name of the tab |
| `lang`: `yourmod.desk.shine` | Heading of the branch |
| `lang`: `key.yourmod.spark` and `yourmod.button.spark` | Key name and button text of an action |

## Ask a question from your own code

```java
EasySortApi.hasTalent(serverPlayer, Talent.RESTOCK);   // learned and active (or creative)
EasySortApi.hasTalent(serverPlayer, spark);            // works for your talents too
```

## Know when a player gets or loses a talent

```java
EasySortApi.onTalentUsable((player, talent, usable) -> {
    if (talent == spark) { /* add or remove a temporary effect */ }
});
```

- Call it while the game loads (inside `register`).
- It also runs for every talent a player can use when they join or respawn. Use transient effects (for example `addTransientModifier`) and remove them when `usable` is false.
- It follows `hasTalent`: scrolls, commands, the game rule and the game mode all count.

## Give a talent as a reward: keys

```java
player.getInventory().add(EasySortApi.issueKey(spark));
```

- A key opens one talent for free (no XP). It shines like an enchanted item and is named "Key of <talent>".
- Right-click uses it up. The parent talent rules still apply: if the player lacks the parent, the key is kept.
- Anyone can use any key, so keys can be traded.

## The handbook (every add-on needs one)

Players read how an add-on works in its own book. **Every add-on must call `registrar.book(...)` once.** Without it the game stops at start-up with a message that names your add-on. Easy Sort makes the item `yourmod:handbook` for you. In a crafting table, one handbook alone turns into the next handbook (Sorter's Handbook, then each add-on's, then back), so players find every book that way. The books are also in the Easy Sort creative tab.

```java
registrar.book("basics", "keys");   // your own chapters; can be empty: registrar.book()
```

You write, in your language file:

```json
"item.yourmod.handbook": "Sparkle Handbook",
"yourmod.book.basics.title": "Basics",
"yourmod.book.basics.text": "# What it does\n- Gives you a glow.\n- Needs a talent."
```

- In a chapter text, a line starting with `# ` is a heading and a line starting with `- ` is a list point. `\n` is a new line.
- Your talents and upgrades get their own chapters by themselves, from their names, texts and prices.
- You also ship the model of the book: `assets/yourmod/items/handbook.json` with
  `{ "model": { "type": "minecraft:model", "model": "easysort:item/handbook" } }`
  (it looks like the Sorter's Handbook, or point it at your own model).

## Add blocks, items, block entities and menus

Easy Sort can register these for you, the same way on Fabric and NeoForge, so your code is shared. You ask in `register`, and you get a ticket (`Registered<T>`). The real thing exists a bit later: call `ticket.get()` when the game runs, never inside `register`.

```java
var content = registrar.content();
PEDESTAL = content.blockWithItem("pedestal", PedestalBlock::new, p -> p.strength(2).sound(SoundType.METAL));
PEDESTAL_ENTITY = content.blockEntity("pedestal", PedestalBlockEntity::new, PEDESTAL);
PEDESTAL_MENU = content.menu("pedestal", PedestalMenu::new);   // (window id, player inventory)
```

- `block`, `blockWithItem`, `item`, `blockEntity`, `menu`. Ids are `yourmod:name`. Items show in the Easy Sort creative tab.
- Easy Sort registers them in this order: blocks, items, block entity types, menu types. A block entity can use the blocks, an item can use a block.
- In your block entity, call `SparkleAddon.PEDESTAL_ENTITY.get()` (the ticket) when you make it.
- You still write blockstates, models and language entries in your own `assets/yourmod/`.

### Screens and renderers (client only)

These use client classes, so they live in a separate class that a server never loads.

```java
public class MyClient implements EasySortClientAddon {
	public void registerClient(ClientRegistrar registrar) {
		registrar.screen(MyAddon.PEDESTAL_MENU, PedestalScreen::new);   // (menu, inventory, title)
		registrar.blockEntityRenderer(MyAddon.PEDESTAL_ENTITY, MyRenderer::new);
	}
}
```

- **Fabric:** list it under the entrypoint `easysort-client` in `fabric.mod.json`.
- **NeoForge:** in your mod constructor, only on the client: `EasySortClientApi.registerClientAddon(MOD_ID, new MyClient())`. Put the call behind `FMLEnvironment.getDist() == Dist.CLIENT`, in your own constructor, so a dedicated server does not load client classes.

### Machine parts at the desk ("cores")

A talent can let the desk make an item again and again once it is learned (Easy Sort does this for the organiser and cables). Use `.noSlot()` for a talent that is on as soon as it is learned, and `.core(...)` for the part:

```java
registrar.talent("pump").noSlot().tier(2).xpLevels(10).place(TAB, "machines", 0, 0)
		.core("pump_core", 5, new ScrollCost.Material("minecraft:iron_ingot", 4)).register();
```

An upgrade does the same per step: `.core(step, "name", xp, materials...)`; a step with no part keeps the part of the step before (like Cable Tier).

### What the API does not do for you

Energy, item storage of other mods, ticking and events are different on each loader. Do them in the loader part of your add-on with the loader's own API (Fabric: Transfer API and events; NeoForge: capabilities and the event bus). A block that opens a menu, saves data and counts is plain Minecraft code and works in the shared part.

### Taking over a part of Easy Sort (old worlds)

Cables, power and machines used to be inside Easy Sort. When they move to add-ons, their blocks must keep the ids `easysort:...`, or old worlds lose them (neither Fabric nor vanilla can rename a block id). `registrar.legacyContent()` gives ids that start with `easysort:`. Only the add-ons `easy_sort_cables`, `easy_sort_power` and `easy_sort_machines` may use it; any other add-on gets an error.

## Test your add-on

- Run the client test in a virtual window and click for real (see the example add-on: `scripts/fabric-client-test.sh`, `scripts/neoforge-client-test.sh`).
- Start a dedicated server once per loader: `scripts/server-boot-test.sh fabric` and `neoforge`. It catches client classes that leak into the server.
- To try a build of Easy Sort that is not published: `EASY_SORT_LOCAL=/path/to/easy-sort/build/api-maven scripts/neoforge-client-test.sh`.

## Rules to remember

- Add-ons must be the same on the server and on the player's game. Easy Sort checks this when a player joins: the server sends its list of talents, upgrades, tabs and actions, and the game leaves with a message that names the mod that is missing or extra. A game or server without the new check (an older Easy Sort) is let in without a check.
- Your ids are saved in the world. If a player removes your add-on, the learned talents stay in the save and come back when it returns.
- Mistakes (wrong parent, two talents on the same desk cell, a talent without a place) stop the game at start with a message that names your add-on.
