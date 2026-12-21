# Roadmap

## MVP (targeting v1.0)

- [x] Player inventory sorting (hotkey + in-screen button, available on
      any container screen - only touches the 27 main storage slots, never the
      hotbar or equipped armor/offhand)
- [x] Chest sorting, including double chests (button only - also works on
      barrels and ender chests for free, since they share vanilla's `ChestMenu`)
- [x] Configurable hotkeys - one for every button (sort container, sort
      inventory, quick stack, restock, settings), all unbound by default and
      rebindable under their own "Easy Sort" category in vanilla's Controls
      menu, each only firing while the relevant screen is open
- [x] Partial-stack merging
- [x] Stable, deterministic sort algorithm
- [x] Configurable sort order (config screen + file) - a "Sort by" preference
      (mod / item ID / count / name) persisted client-side, sent with every
      sort request. No drag-and-drop multi-key reordering yet, just choosing
      the primary key (see ROADMAP note below).

## Post-MVP (v1.x)

- [x] Restock: tops up existing partial stacks in the player's
      inventory from the open container - never creates a new stack in an
      empty slot, so it can't hand you item types you weren't already
      carrying.
- [x] Quick Stack: moves everything in the player's inventory that the
      open container already has at least one stack of into it, filling
      existing stacks first then the container's empty slots. Won't dump a
      brand-new item type into the container.
- [x] Shulker boxes: all four buttons (S/G/R/Q) now work on placed shulker
      boxes. Scoped to placed boxes only - vanilla has no way to open an
      unplaced shulker box item directly, so "nested inside player
      inventory" from the original wording here didn't correspond to a real
      vanilla interaction.
- [x] Bundles (data-component sort, not slot sort)
- [x] Favorite slots: a star button marks inventory/hotbar slots whose item sort,
      quick stack and shift-click into storage leave alone. Sort and restock put a
      misplaced favorite back. Five profiles, saved per world/server.
- [x] Opt-in auto-sort on container close: a switch in the settings screen, off
      by default. Only when the player closes the container themselves.
- [x] Opt-in auto-sort on an interval

## Next plans (after 1.7.0)

Built on the feature branch, waiting for in-game testing and a release: talents,
the Scribing Desk and scrolls, the handbook, the Scribe villager, the Coal
Generator and power cables, the Organiser and the Magic Chest.

### 1. Finish testing what is built

- [ ] Run the whole manual test list on NeoForge and on Fabric.
- [ ] Save and reload: chest settings, links and the "show area" buttons.
- [ ] Power to and from another mod's blocks, and a land-claim mod.

#### Test feedback, to fix

- [x] Generator **Links: ON** also marked the organiser's linked chests. It should
      mark only the cables and the machines it powers, either touching its sides
      or joined by cable. The organiser's own **Chests** button shows its chests.

### 2. Item cables (built, waiting for in-game testing)

See [ITEM_CABLES_PLAN.md](ITEM_CABLES_PLAN.md). Each cable end is set to Pull or Push
by right-clicking it. No power needed. Separate from power cables.

The cable, each mode and each extra are **talents**: Item Cables, Cable Pull, Cable
Push, Cable Filter, Cable Priority, Cable Split, plus the upgrades Cable Tier, Cable
Speed and Cable Stack. They use no active slot.

| Cable | Items per move | Every | Longest line | Unlock |
|---|---|---|---|---|
| Copper | 4 | 1 s | 8 cables | Item Cables talent |
| Gold | 16 | 0.5 s | 16 cables | Cable Tier step 1 |
| Diamond | 64 | 0.25 s | 32 cables | Cable Tier step 2 |

- A **pump** (Cable Pump talent) starts a new count of cables, like a redstone repeater.
- The end window has a Filter panel (9 boxes, exact match), priority and split.
- [x] Rework the Scribing Desk talent screen (tabs, details panel, search).
- [x] Item cables work with every block that holds items, also from other mods (vanilla
      containers directly, the rest through Fabric's Transfer API or NeoForge's item capability).
- Moving marks on the cable: not wanted for now.

### 3. Tiered power cables (RF)

Built, waiting for in-game testing.

| Cable | RF per tick | Longest line | Unlock |
|---|---|---|---|
| Copper (today's cable) | 200 | 256 cables | free recipe, as now |
| Gold | 800 | 256 cables | Gold Power Cables talent (Machines tab) |
| Diamond | 3,200 | 256 cables | Diamond Power Cables talent (needs the gold one) |

- The slowest cable on the best way to a machine sets the limit for that machine.
  Two generators that share one cable can go over that cable's limit together
  (each one is counted alone).
- The copper limit stays 200, as the saved worlds already had it.
- Recipes: 8 copper cables around 1 gold ingot make 8 gold cables; 8 gold cables around
  1 diamond make 8 diamond cables. The talents are learned from scrolls, like the others.
- Placing gold or diamond cables is refused without the talent (checked on the server).
- Other mods' generators and batteries feed our **Organiser**: it draws their power
  through the cables, or when they touch it. Works on Fabric (Team Reborn Energy)
  and NeoForge.
- Our own generator pushes power out at 200 RF per tick, so on its own it cannot use
  more than a copper cable. Faster tiers pay off with other mods' power.
- [x] Better generators: Gold (80 RF/tick, 800 out, 40,000 stored) and Diamond (320, 3,200, 60,000). Fuel burns 4x / 16x faster, so one coal is still 32,000 RF. They need the Gold / Diamond Power Cables talents.
- [ ] Other mods' machines get power from our generator only; other mods' generators
      do not push into our cables (our Organiser pulls instead).

### 4. Auto-compact talent

Chosen features, built one at a time: Auto-compact, Better generators, Sorting extras,
Inventory help (junk filter = "never pick up", chest labels = text on the screen).

- [x] Auto-compact: sneak + empty hand on a chest opens its window (2x2 and 3x3
      switches, 9 picture boxes with a "becomes" row, make-at-least and keep-at-most).
      Talent Auto-compact (Packing, after Auto-sort). Empty list does nothing, so 4
      planks never turn into tables by surprise. Chosen: opened by sneak-click, not by a button.
- [x] Better generators (gold and diamond, same talents as the cables)
- [x] Sorting extras: sorting also orders the items inside bundles; Auto-sort can sort the inventory on a timer (settings, off by default; only with no window open).
- [x] Inventory help (find item, chest labels, junk filter)

### 5. Inventory help

No talent: these are small helpers for everyone. Key H opens the window (changeable).

- [x] Find an item: chests within 24 blocks that hold it glow for 15 seconds. Only loaded
      chunks. Ignores claim protection, so it can show where an item is (not what else is inside).
- [x] Chest labels: text above the hotbar while you look at a labelled chest.
- [x] Junk filter: "never pick up". Junk stays on the ground, nothing is deleted.

### 6. Release

- [ ] Screenshots and store text.
- [x] Release notes must say (see CHANGELOG, "Good to know") that the buttons are locked until learned (the game
      rule `easysort:require_scrolls` turns that off).

## v2 / stretch

- [ ] Inventory profiles
- [ ] Custom sorting rule builder
- [ ] In-container search
- [ ] Additional sort keys: durability, enchantments, rarity, tags, custom comparator
- [x] Public extension API for other mods (v1: talents, upgrades, desk tabs, buttons and keys; machines and cables come in v2)

## Milestones

| Milestone | Scope | Status |
|---|---|---|
| M0 | Project scaffold, CI, empty mod loads in dev client | Done |
| M1 | Core sort engine, unit-tested, no Minecraft dependency | Done |
| M2 | Chest-type container sorting (sort button, no hotkey yet) | Done |
| M3 | Player inventory sorting (hotkey + button) | Done |
| M4 | Config screen + persisted config (wires up the Settings/"G" placeholder) | Done |
| M5 | v1.0 public release (Modrinth + CurseForge) | Done (`v1.0.0`) |
| M6+ | Post-MVP features | In progress - Restock/Quick Stack/Shulker boxes done, Bundles next |
| — | NeoForge support (module split + full feature port, see [ARCHITECTURE.md](ARCHITECTURE.md)) | Done - merged, manually QA'd, released alongside Fabric since `v0.4.0-alpha` |
| v2 | Extensibility | Not started |

**Done, not previously tracked here:**
- GameTest integration coverage for `ContainerAdapter` (chest merge/sort,
  max-stack-size capping, and - the one that mattered most - proving an
  inventory sort can never touch equipped armor/offhand). Runs automatically
  as part of `./gradlew build`/CI. Does not cover the networking round-trip
  or button/mixin UI - those remain manual QA, see [TESTING.md](TESTING.md).

**Also done, not previously tracked here:**
- Release automation (`.github/workflows/release.yml`): tag push builds the
  jar, creates a GitHub Release, and publishes to Modrinth + CurseForge.
  Confirmed working end to end on `v0.1.1-alpha`. Real project icon (Sparkle
  Chest) shipped in `v0.4.1-beta`, replacing the placeholder.

Full rationale and trade-offs behind this roadmap live in the original project
planning doc; this file is the living, updated summary.
