# Extension API plan (draft, nothing built)

Goal: other people make their own mod that adds to Easy Sort.

Marks used here: **[agreed]** = you said yes. **[proposal]** = my idea, please check.
**[verify]** = a fact I must check in the loader docs before I build.

## 1. Scope [agreed]

| Version | What addons can do |
|---|---|
| **v1** | Add talents, upgrades and desk tabs. Ask "does this player have talent X active?" |
| v2 | Add machines, cables and power. Added after v1 works on both loaders. |

Machines are v2 because `Talent` also drives the machine tabs, and `ForeignItems` /
`ForeignPower` already cover some of the talking to other mods. We look at those later.

## 2. The main problem: closed enums

`Talent`, `Upgrade`, `DeskLayout.Tab` and `EasySortAction` are Java enums.
An enum is a fixed list. Nobody can add to it after we compile.

Analogy: an enum is a printed menu. A registry is a menu board where cooks can add dishes.

| Today | Problem for addons |
|---|---|
| `Talent.values()` is used in ~12 places | Addon talents are not in the list |
| `EnumSet` / `EnumMap` of talents | Cannot hold an addon talent |
| `DeskMenu` sends learned/active as `1L << talent.ordinal()` | Ordinal = position. Position depends on load order. Client and server can disagree. |
| `ScrollItem.all()` makes one item per talent | Items must exist before the registry freezes |
| Ids like `quick_stack` have no mod name | Two addons could both add `fire` |
| `Talent.fromIds()` drops unknown ids | Remove an addon, lose the player's progress at next save |
| `isMachine()`, `worksWith()` are `switch` on the enum | Addon talents have no place in the switch |

Good news: `PlayerTalents` already saves **ids (strings)**, not enum values. Saves are ready.

## 3. Design [proposal]

### 3a. Talent becomes a class with a registry

```java
// core/ - pure Java, no Minecraft
public final class Talent {
    public static final Talent QUICK_STACK = ...;   // same names as today: 50 files still compile
    public String id();            // "easy-sort:quick_stack"
    public Talent parent();
    public int tier();
    public int xpLevels();
    public boolean needsSlot();
    public Talent worksWith();
    public Tab tab();              // now data, not a switch
}
```

- Same idea for `Upgrade`, `Tab` and `Place`.
- A `TalentRegistry` holds all of them, in a list.
- Registry is **frozen** (locked, no more adding) when loading ends.
- `core/` stays free of `net.minecraft`. [hard rule from ARCHITECTURE.md]

### 3b. Ids get a namespace

- New format: `modid:name`. Example: `my-addon:fire_sort`.
- Old saved ids with no colon (`quick_stack`) are read as `easy-sort:quick_stack`. Old worlds still load.
- Wire and save formats keep using the **id**, never the position.

### 3c. Never send ordinals

- `DeskMenu` today: bitmask by ordinal, size fixed by `Talent.values().length`.
- New: the server sends the **list of talent ids** when the player joins, once.
  Client stores it. After that, state uses the index in *that* list.
- Both sides use the same list, so load order cannot cause a mix-up.
- Note: the desk menu data must grow with the registry (16 bits per data slot).

### 3d. Unknown ids are kept [proposal]

- If a player has `my-addon:fire_sort` but the addon is gone, we **keep** the id in the save.
- It does nothing in game. If the addon comes back, the progress is back.

### 3e. Where addons register

| Loader | Hook | Status |
|---|---|---|
| Fabric | A custom entrypoint key (for example `easysort`) in `fabric.mod.json`, read with `FabricLoader.getEntrypointContainers(name, type)` | Confirmed in docs |
| NeoForge | A custom event on the mod bus (`IModBusEvent`), fired by us during load | **[verify]** exact way to fire it |

Both call the same loader-neutral interface:

```java
public interface EasySortAddon {
    void register(EasySortRegistrar registrar);   // registrar.talent(...), .upgrade(...), .tab(...)
}
```

It must run **before** items are registered, because each talent needs a scroll item.
`ScrollItem.all()` then reads the frozen registry. **[verify]** order on both loaders.

### 3f. The query API (the part addons really use)

```java
// platform.common - may use net.minecraft
EasySortApi.hasTalent(ServerPlayer player, Talent talent);   // learned AND active AND allowed
```

This is what an addon calls to lock its own feature behind a talent.

### 3g. Desk layout clashes

- Two addons may pick the same tab + column + row.
- Rule: each addon gets **its own tab** by default (name from its mod id).
- If a place is taken, registration fails with a clear message that names both mods.
- A test covers this (`DeskLayoutTest`).

## 4. Publishing the API [proposal]

Addon authors need a jar to compile against.

- New Gradle module `api/` with only the public classes (`Talent`, `Upgrade`, `Tab`, `EasySortAddon`, `EasySortRegistrar`, `EasySortApi`).
- Publish it with `maven-publish`. `build-logic` already applies it; I must check it.
- Semantic version rule (VERSIONING.md): a breaking change to the API = MAJOR version.
- Addon mods list Easy Sort as a **required dependency**.

## 5. Proof: an example addon [proposal]

- `examples/sample-addon/` adds one talent and one tab, on both Fabric and NeoForge.
- A gametest on Fabric loads it and checks:
  - the talent appears in the registry,
  - the scroll item exists,
  - learning it and `hasTalent` work,
  - an old world with bare ids still loads.
- `TalentTest` and `DeskLayoutTest` must stay green through the enum change.

## 6. Build order

1. Branch `feat/extension-api` from `main` (after the CI branch is merged). [agreed]
2. Turn enums into registry classes. Keep constant names. All tests green. **No new features.**
3. Namespaced ids + reading old ids.
4. Replace ordinals with an id list on the wire (`DeskMenu`).
5. Registration hooks on Fabric and NeoForge. [verify]
6. `EasySortApi.hasTalent` and the `api/` module.
7. Example addon + gametest.
8. Docs: wiki page "Writing an addon", `ARCHITECTURE.md`, `CHANGELOG`, `ROADMAP` tick.

Step 2 and 4 are the risky ones: they touch saves and network. We do them alone, and test each.

## 7. Your answers [agreed]

- Addon talents cost **XP levels only**, like ours.
- Addons can **add only**. They cannot change or remove Easy Sort's own talents.
- Addons **can add buttons and keybinds** in v1. This grows step 4 (see below).

### What buttons and keybinds change

`EasySortAction` is also an enum, and it is sent over the network **by position**
(its own comment says "add new actions at the end only"). It has the same problem as `Talent`.

- Make it a registry class with namespaced ids, like `Talent`.
- Send the action **id**, not the position. Old and new clients: keep a fixed order for the built-in ones.
- Each action has: id, icon, "needs container", optional talent, and a handler.
- The handler runs on the **server** (it re-checks the open menu, like our own actions do).
- Both loaders build one key binding and one button from each registered action.
- Key binding names are saved in the player's `options.txt`, so an addon action id must never change.
- Icons: `ButtonIcon` is also an enum. Addons need to give their own texture.

## 8. What was built (status)

- Registries instead of enums: `Talent`, `Upgrade`, `DeskLayout.Tab`, plus `AddonAction` for buttons and keys.
- The API is the package `com.easysort.api` inside `common` (not a separate module). It is in both loader jars.
- Ids are `modid:name`. Easy Sort's own ids are written bare in saves.
- Numbers between server and client are `wireIndex` (sorted by id), so load order does not matter.
- Add-on buttons and keys: new packet `addon_action` (id + screen number). The server checks the screen and the talent again.
- Tested: unit tests, 98 GameTests, real-window client tests (desk clicks, add-on tab, key and button of an add-on in the inventory and in a chest), and the example add-on.

Not done yet (v1 follow-ups):

- A check that the server and the client have the same add-ons (today a mismatch gives wrong desk numbers).
- NeoForge was started with an add-on (it loads, registers and logs), but there is no in-world click test on NeoForge.
- Machines, cables and power (v2).
