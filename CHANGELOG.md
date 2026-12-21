# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/).

## [Unreleased]

### Added

- **Extension API (v1)**: other mods can add talents, upgrades, Scribing Desk tabs and buttons with keys, with the package `com.easysort.api`. Fabric: the `easysort` entrypoint. NeoForge: `EasySortApi.registerAddon` in the mod constructor. Add-ons can only add; they cannot change or remove Easy Sort's own talents. `EasySortApi.onTalentUsable` tells an add-on when a player gets or loses a talent. See the wiki page "Writing an add-on" and the example add-on repository.
- **Gameplay config**: `config/easy-sort-gameplay.json` and a window (Mods list on NeoForge, Mod Menu on Fabric, or the Settings button on a chest) to change cable speeds and lengths, power cable limits, generator power and storage, organiser numbers, Find range and Auto-compact speed. Wrong values are fixed to a safe range.

- **Talent key** item and `EasySortApi.issueKey(talent)`: a shiny, tradeable item that teaches one talent for free when used. For add-on rewards (games, quests).

- **Add-on check on join**: the server sends its list of talents, upgrades, tabs and actions, and the player's game leaves with a clear message (naming the mod) if they differ.

- **Extension API (v2): content.** Add-ons can add blocks, items, block entity types and menu types with `registrar.content()`, and screens and block renderers with a client add-on (Fabric entrypoint `easysort-client`, NeoForge `EasySortClientApi.registerClientAddon`). Same code on both loaders. `registrar.legacyContent()` lets the add-ons that take over cables, power and machines keep the `easysort:` ids, so old worlds still load.
- **Handbooks for add-ons (required)**: every add-on must call `registrar.book(...)` and gets its own handbook item. One handbook alone in a crafting grid turns into the next one (Sorter's Handbook, then each add-on's). Add-on talents and upgrades are listed in their own book, no longer in the Sorter's Handbook.
- **Desk cores for add-ons**: `talent.core(...)` and `upgrade.core(step, ...)` let the desk make an add-on's machine part.
- **Action keys while playing**: `action.inGame()` makes an add-on key work with no screen open.
- Test scripts to start a dedicated server of each loader (`scripts/server-boot-test.sh`).

### Fixed

- **The desk search box could not be clicked after changing the tab or filter.**
- **Pressing Use with all talent slots full now tells you why** (a red message on the desk, and in chat from the server).
- **NeoForge dedicated servers crashed at start** (a client class was checked while loading the mod). Found by the new server start-up test.

### Changed

- Talents, upgrades and desk tabs are lists you can add to, not fixed enums. Ids are now `modid:name` (older saves and the `/easysort talent` command still work with bare names like `quick_stack`; our own ids are still written bare in saves, so an older version can read a new world).
- Desk button numbers between the server and the player's game are wider (up to 1000 talents). A new version needs a new version on both sides.

### Fixed

- Cable upgrade levels (speed, stack size, tier) were never saved. They are now.

## [1.8.0-beta.1] - 2026-12-19

Beta test build. Meant for testing with other mods. Please report problems on GitHub.

### Good to know

- Buttons for talents you have not learned are grey until you learn them at the Scribing
  Desk. The game rule `easysort:require_scrolls` (set it to false) turns this off for everyone.

### Added

- **Inventory help** (key H): find an item in chests near you (they glow), put labels on
  chests (shown above the hotbar when you look at them), and a "never pick up" junk list.
  New handbook chapter.
- **Sorting extras**: sorting also puts the items inside bundles in order. With the Auto-sort
  talent, settings can sort your inventory every 30 s to 5 min while no window is open (off by default).
- **Gold and Diamond Generators**: they make 80 and 320 RF per tick and send 800 and 3,200,
  so they fill gold and diamond power cables. Fuel burns faster, so one coal still gives
  32,000 RF. Placing them needs the Gold / Diamond Power Cables talent.
- **Auto-compact talent**: a chest, barrel or shulker box turns loose items into blocks
  by itself (9 ingots to a block with 3x3, 4 items with 2x2). Sneak and right-click it
  with an empty hand to set the items, a minimum and a maximum. New handbook chapter.
- **Scribing Desk** (step 3): craft it (ink sac, paper, 4 planks). It shows the
  talent tree, switches talents on and off, and makes scrolls: win Memory Pairs to
  pay XP and materials and get the scroll.
- **More puzzles** (step 5): Chest Packing and Stack Merge join Memory Pairs. The desk
  picks one at random; another kind costs 1 XP level. Operators can pick one with
  `/easysort puzzle memory_pairs|chest_packing|stack_merge|random`.
- Items picked up from the ground move to the starred slot waiting for them.
- Shift-clicking an item sends it to the starred slot waiting for it, from a storage
  container or across the inventory and hotbar.
- **Coal Generator** and **Power Cable**: burn anything a furnace burns (coal, logs, planks, ...) for RF. Works with
  other mods' machines; on Fabric through the Team Reborn Energy library, packed
  inside the mod.
- Every Easy Sort item has a grey "Hold Shift for details" line under its name. On Shift it shows what the item does; cables show their numbers (RF per tick, items per second, how many times faster than copper, longest line).
- Item cables work with any block that holds items, also from other mods (Fabric Transfer API, NeoForge item capability).
- The cable end window shows what the line reaches, and says in red when a pump is needed (also as a message when you right-click the end).
- **Item Pump** (new talent Cable Pump): a block that starts a new count of cables in an item
  cable line, like a redstone repeater. No power, no settings.
- Item cables differ more: copper moves 4 items a second up to 8 cables, gold 16 items twice a
  second up to 16 cables, diamond 64 items four times a second up to 32 cables. Cable Speed and
  Cable Stack come from what the owner learned, also in creative mode.
- Filter panel in the cable window (Filter button, Back to close): 9 boxes and an exact match switch.
- The Sorter's Handbook has new chapters (Item Cables, Power Cables) and recipes for every cable and the pump.
- Fixed: item cable recipes asked for diamonds for every tier.
- **Item cables** (copper, gold, diamond): right-click an end with an empty hand to open its
  window: Off, Pull or Push, a filter of 5 pictures (only these / all but these),
  Priority on Push ends and Split on Pull ends. Each option needs its talent. Works with
  chests, barrels, furnaces and other vanilla containers.
- **Gold and Diamond Power Cables**: they carry 800 and 3,200 RF per tick (copper:
  200). Two new talents unlock them (Gold Power Cables, then Diamond Power Cables).
  A cable line is as fast as its slowest cable. Recipe: 8 cables around a gold ingot
  makes 8 gold cables; 8 gold cables around a diamond makes 8 diamond cables.
- Power cables now carry power **from other mods' generators and batteries** to the
  Organiser, also when they only touch it.
- **Organiser** (new talent): link up to 16 chests and it moves equal items into the
  chest that has the most, for 100 RF a stack. Items can be marked to be left alone.
- **Magic Chest** (new talent, Magic Tricks): sends what you put in it to nearby
  chests that already have it. Chest Size and Chest Reach upgrades grow it to 108
  slots and 16 blocks.
- **Scribe villager**: a jobless villager takes the Scribing Desk as its job. It
  trades paper and materials, and sells the Quick Stack, Fav Slots and Take All
  scrolls at its second level.
- The Magic Chest is drawn as a real chest with an opening lid. The Coal Generator
  faces you and glows, smokes and crackles while burning. New machine textures.
- The Magic Chest, Organiser and Coal Generator windows have an on/off button that
  outlines in the world what they work with: reach and chests, linked chests, or
  cables, machines and linked chests.
- A cable shows a plug where it is connected to a machine.
- Cables, generators and organisers drop only when broken with a pickaxe.
- Desk puzzles give more room for mistakes: Memory Pairs 16/20/24 misses, Chest
  Packing 20/16/12 spare placements, Stack Merge 60/90/160 moves.
- After a lost puzzle you can buy more tries for 2 XP levels and go on with the
  same board (+4 in Memory Pairs and Chest Packing, +20 moves in Stack Merge).
- **Sorter's Handbook** (step 4): a guide drawn as Minecraft's own written book, with a contents page, search,
  page turning and a Recipes chapter with pictures. Everyone gets one; craft another from a book and paper. The desk's `?` button opens it.
- **Talent scrolls** (step 2): right-click to learn. 3 active talent slots (6 with
  Talent Slot scrolls), 3 starred slots and 1 profile, each grown by its own scroll.
  Find them in the creative Easy Sort tab or with `/give`. A talent learned with
  no free slot is switched on by the next Talent Slot scroll, or by reading its
  scroll again once a slot is free.
- **Talents, step 1** (not ready for release: scrolls do not exist yet). With the
  game rule `easysort:require_scrolls` on, which it is at first, skills other than
  sorting are locked until learned. Creative mode has them all. Operators can use
  `/easysort talent grant|revoke|use|unuse <players> <talent|all>`.
- **Keep full** for favorite slots: right-click a starred slot in star mode and set a
  number: Restock never fills above it. With **Auto refill on close** on (off at
  first), closing a chest, barrel, shulker box, hopper, dispenser or dropper also
  fills the slot from it, unless you took that item yourself. Needs this version
  on the server.
- **Take All** and **Put All** buttons (double arrows) on storage screens, each with
  its own key. Put All moves your hotbar and main inventory, but not favorites,
  armor or offhand. Both need this version on the server.
- A favorite sword, tool or piece of armor is now that exact item: starring it
  gives it a hidden tag, so another one of the same type is not protected and is
  not pulled into its slot. Other items are still matched by type.
  When a starred tool breaks, a spare is not pulled in: star the new one. Favorites
  made earlier match by type until you remove the star and add it again. Needs
  this version on the server too.
- Favorite items can no longer be dropped by accident with the drop key (Q or
  Ctrl+Q), neither on an inventory screen nor while held in the hand. Picking one up and clicking outside still drops it.

## [1.7.0] - 2026-12-14

### Changed

- Ported both loaders to Minecraft 26.3 (Fabric API `0.169.4+26.3`, NeoForge
  `26.3.0.119`), so Fabric and NeoForge target the same Minecraft version again.
  Minecraft 26.3 replaced GLFW with SDL for input; the key bindings use Minecraft's
  own `InputConstants` instead of GLFW constants. NeoForge also picks up the
  `Minecraft.setScreen` -> `setScreenAndShow` rename that Fabric already had since
  1.4.0, and the new `iconFile` setting, since the old one shows a warning screen
  at every start.
- Build tooling: Gradle 9.8.2 (Fabric Loom 1.19 needs 9.8 or newer), Fabric Loom
  1.19.7, ModDevGradle 2.0.150, Fabric Loader 0.20.1. Gradle itself now has to run
  on Java 25.

## [1.6.0] - 2026-12-14

### Added

- Auto-sort on close: a new switch in the settings screen (gear button), off by
  default. When on, every supported container is sorted each time you close it
  yourself - not while it is open, and not when hoppers move items. It uses the
  normal sort request, so servers do not need to update for it.
- Favorite slots: a star button next to the inventory's sort button turns on
  favorite mode, where clicking an item in your inventory or hotbar ties it to
  that slot. Sort Inventory and Quick Stack leave it alone, and shift-click does
  not send it into a storage container. Picking it up with a normal click always
  works. A favorite is a slot plus an item type: while the item is somewhere else,
  the slot works like any other. Favorite slots are green, and an empty one shows a
  faded hologram of its item.
- Favorites go back to their slots: Sort Inventory swaps a missing favorite from
  your main inventory into its slot, also in the hotbar (other hotbar slots are
  still never touched), and adds loose items of the same kind to a favorite stack
  that is not full. Restock also puts favorites into their slots, and then takes
  favorites you do not have out of the container. What was in the slot moves to a
  free inventory slot; without a free one, nothing moves.
- Five favorite profiles per world and server. The number button next to the star
  switches to the next one, or to the previous one with a right-click. Saved in
  `config/easy-sort-favorites.json`.
- Key bindings for favorite mode ("Favorite Slots") and "Next Favorite Profile",
  unbound by default.

### Fixed

- **Item duplication and loss in the creative inventory:** after Sort Inventory
  in the creative inventory screen, taking an item from its new slot could leave a
  copy behind, and an item held on the cursor was deleted. The creative inventory
  is controlled by the client, which did not notice a sort done by the server. It
  is now sorted by the client. Affected every earlier version, only in creative.

### Compatibility

- Favorite slots need this version on the server as well. With an older Easy Sort
  on the server, Sort Inventory and Quick Stack do nothing and say so in the chat
  while a favorite is in its slot, instead of moving it, and favorites do not go
  back to their slots. Everything else keeps working between old and new versions.

## [1.5.0] - 2026-12-14

### Added

- Key bindings for every button: Quick Stack, Restock and Sort Settings join
  Sort Container and Sort Inventory under Controls > Key Binds > Easy Sort.

### Fixed

- **Item loss/duplication:** sort, quick-stack and restock could replace an
  item with a copy of a different one of the same type. Items were told apart
  by a hash of their components, and different components can share a hash -
  e.g. two swords renamed "Aa" and "BB" became two "Aa" swords. Items are now
  compared by their actual components. Affected both Fabric and NeoForge; the
  fix is in `common/`.
- **Both platforms:** spectators can no longer use Sort, Quick Stack or
  Restock. Vanilla ignores every container click from a spectator (they may
  open a chest to look, not touch), but Easy Sort's server handlers had no
  such check - a spectator could take items out of a chest with Restock.
  Now all four handlers refuse requests from spectators.
- **Fabric:** typing a bound letter in the anvil rename box or the creative
  search box also triggered its action ("r" sorted the inventory by default).
  Fabric's `afterKeyPress` fires even when the screen already used the key;
  NeoForge's event does not, so NeoForge was never affected. The hotkeys are
  now ignored while an editable text box has focus.
- **NeoForge:** a key bound together with Ctrl, Shift or Alt also fired without
  that extra key being held.
- Building from a fresh checkout failed with "Toolchain download
  repositories have not been configured" on any machine without a JDK 21
  installed. `build-logic` (an included build) needs Java 21 but had no
  toolchain resolver of its own, unlike the root build. It now has the same
  foojay resolver, so Gradle downloads the JDK 21 it needs automatically.

### Known issues

- **Fabric:** typing a bound letter into the recipe book's search box (crafting
  table, inventory) still triggers its action. Vanilla keeps that box private
  and always reports it as unfocused, so it cannot be detected without a new
  mixin. Binding a key that is not a letter avoids it.

### Changed

- The buttons show icons instead of letters: `=` for both sort buttons, an up
  arrow for Quick Stack, a down arrow for Restock and a gear for settings.
- All key bindings are unbound by default. "Sort Inventory" used to be `R`.
  Players who already have the mod keep the key saved in their `options.txt`.
- `BUILDING.md` / `DEVELOPMENT.md` now say a full JDK 25 is required (not
  JDK 21, and not a JRE-only install - NeoForge's build tooling needs the
  Java compiler).

## [1.4.1] - 2026-07-20

### Changed

- **NeoForge:** bumped `neoforge_version` from `26.1.2.78` to `26.1.2.82`
  (latest stable build for the same `26.1.2` Minecraft target) and
  `moddev_version` (ModDevGradle) from `2.0.141` to `2.0.142`.

### Fixed

- **NeoForge:** `KeyMapping.Category.register(Identifier)` was deprecated by
  the `26.1.2.82` patch build in favor of the public
  `new KeyMapping.Category(Identifier)` constructor (same behavior, confirmed
  via `javap`) - switched to avoid the deprecation warning. Fabric is
  unaffected; this is specific to NeoForge's patched vanilla jar.

## [1.4.0] - 2026-07-13

### Added

- Fabric build now also targets Minecraft 26.2. Only one real API break
  between 26.1.2 and 26.2 (much smaller jump than 1.21.11 -> 26.1.2):
  `Minecraft.setScreen(Screen)` was renamed to `setScreenAndShow(Screen)`,
  confirmed via `javap` to be the same behavior (sets the screen and forces
  a render frame), not a real semantic change. Pinned to exactly `26.2` in
  `fabric.mod.json` rather than a range, since - unlike 26.1's patches -
  this hasn't been verified compatible with any other single version.

### Changed

- Fabric and NeoForge can now target different Minecraft versions within
  the same build (`fabric_minecraft_version` / `neoforge_minecraft_version`
  in `gradle.properties`, previously one shared `minecraft_version`) - a
  direct consequence of dropping Architectury Loom for native per-platform
  tooling in v1.3.0. NeoForge stays on `26.1.2`: NeoForge has no stable
  (non-beta) build for 26.2 yet.

## [1.3.1] - 2026-07-13

### Fixed

- **Fabric:** the shipped jar's `fabric.mod.json` only declared compatibility
  with `26.1.2` and later (`~26.1.2`), even though Fabric API itself
  publishes identical builds across `26.1`, `26.1.1`, and `26.1.2` - a user
  on `26.1`/`26.1.1` would have Fabric Loader refuse to load the mod outright.
  Widened to `26.1.x` (any patch of the 26.1 line). NeoForge stays pinned to
  exactly `26.1.2` - NeoForge's own builds for `26.1`/`26.1.1` never left
  beta, so those aren't genuinely supported targets regardless of what this
  mod declares.

## [1.3.0] - 2026-07-13

### Changed

- Ported to Minecraft 26.1.2, Mojang's first fully unobfuscated release under
  the new year-based versioning scheme. Requires Java 25 at runtime (up from
  21) - Mojang bumped this for 26.1 itself. No user-facing behavior changes.
- Dropped Architectury Loom in favor of talking to each platform's own
  official tooling directly: `net.fabricmc.fabric-loom` for Fabric,
  `net.neoforged.moddev` (ModDevGradle) for NeoForge. Minecraft ships
  unobfuscated from 26.1 onward, so Mojang/Parchment mappings no longer
  exist at all - Architectury (a third-party wrapper) hadn't shipped support
  for the new build model at the time of this release, but Fabric and
  NeoForge's own tooling already had. `common/` never used Architectury's
  runtime API, so this was a toolchain swap, not a rewrite: a `build-logic`
  composite build now provides shared Gradle conventions, and `common/`
  exposes its source directly to `fabric/`/`neoforge/` instead of a
  compiled jar dependency.
- 1.21.11 (the previous target) is frozen on the `mc/1.21.11` branch; `main`
  no longer builds against it.

### Fixed (internal, source-only)

- Ported every real API break the 26.1.2 upgrade surfaced, confirmed via
  `javap`/decompiled sources against the actual jars rather than guessed:
  Fabric API renames (`PayloadTypeRegistry.playC2S()` ->
  `serverboundPlay()`, `KeyBindingHelper` -> `KeyMappingHelper`,
  `ScreenEvents.beforeRender()` -> `beforeExtract()`), and a genuine
  rendering-pipeline rewrite (`GuiGraphics` -> `GuiGraphicsExtractor`,
  `AbstractButton.renderContents()` -> `extractContents()`,
  `Screen.render()` -> `extractRenderState()`; `fill()`/`pose()` unchanged).
  Mixin `compatibilityLevel` bumped `JAVA_21` -> `JAVA_25`.

## [1.2.0] - 2026-07-13

### Changed

- Ported to Minecraft 1.21.11 (Fabric API `0.141.4+1.21.11`, NeoForge
  `21.11.42`, Parchment `2025.12.20`, Architectury API `19.0.1`). No user-
  facing behavior changes - this release only exists to track the new
  Minecraft version. `main` no longer builds against 1.21.10; that line is
  frozen on the `mc/1.21.x` branch (last released as `v1.1.0`).

### Fixed (internal, source-only)

- `net.minecraft.resources.ResourceLocation` was renamed to
  `net.minecraft.resources.Identifier` in 1.21.11 - updated every reference
  on both platforms (network payload channel IDs, the "Easy Sort" keybind
  category, the mod ID lookups).
- `AbstractButton.renderWidget(...)` became `final` in 1.21.11; the abstract
  method to implement is now `renderContents(...)` (identical signature).
  Renamed the override in `MiniButton` on both platforms - no behavior
  change, this is the same rename vanilla made internally.

## [1.1.0] - 2026-07-10

### Added

- A dedicated "Easy Sort" category in the vanilla Controls > Key Binds
  screen, and a new, separately configurable "Sort Container" keybind
  (unbound by default - "S" is movement, so there's no safe default). The
  existing "Sort Inventory" keybind (default `R`) now lives in the same
  category instead of being lumped into vanilla's "Inventory" section.

### Fixed

- **Both platforms:** the sort keybinds never actually fired while a
  container or inventory screen was open - the one situation they're meant
  to work in. Root cause: vanilla only calls `KeyMapping.click()` (which
  backs `KeyMapping.consumeClick()`) when `Minecraft.screen == null`; it's
  never called while any screen is displayed, so the previous per-tick
  `consumeClick()` poll could never detect the keypress. Fixed by hooking the
  per-screen keyboard event directly instead: Fabric's
  `ScreenKeyboardEvents.afterKeyPress`, NeoForge's
  `ScreenEvent.KeyPressed.Post`. Both keybinds keep their existing scoping -
  Sort Inventory on any container screen, Sort Container only on a supported
  one (chest, shulker box).

### Changed

- The `S`/`Q`/`R`/`G`/`I` in-screen button glyphs now render at 0.75x scale
  instead of full font size, reading less cramped inside the 10px buttons.

## [1.0.1] - 2026-07-10

### Fixed

- **Critical (Fabric):** the published jar was missing every class from the
  Fabric `client` source set - the client entrypoint, config screen, button
  widget, and both mixins (`AbstractContainerScreenMixin`,
  `CreativeModeInventoryScreenAccessor`) never made it into the shipped jar.
  Mixin's config-prepare pass failed on startup as soon as any class was
  transformed (visible as an `InvalidMixinException` crash, often blamed on
  whatever other mod happened to trigger the first mixin transform, e.g.
  Axiom's `preLaunch`), and even without that crash, none of the client-side
  UI ever actually shipped. Root cause: `fabric/build.gradle`'s `shadowJar`
  task only packaged `sourceSets.main.output`, never
  `sourceSets.client.output`. Fixed by adding `from sourceSets.client.output`
  to `shadowJar`. Affected every Fabric release since the `common`/`fabric`
  module split (`0.4.0-alpha` onward); NeoForge was never affected (it
  doesn't use split source sets).

## [1.0.0] - 2026-07-08

First stable release. No functional changes from 0.4.1-beta - every MVP and
post-MVP-so-far feature (sort, player inventory sort, Restock, Quick Stack,
shulker boxes, settings screen) is complete and working on both Fabric and
NeoForge. This release marks that milestone: Easy Sort is no longer alpha/
beta, it's a stable tool safe to depend on. Bundles, locked/ignored slots,
favorites, and auto-sort remain planned as post-1.0 minor releases (see
[ROADMAP.md](ROADMAP.md)).

## [0.4.1-beta] - 2026-07-04

First beta: MVP + all planned post-MVP features (Restock, Quick Stack,
shulker boxes) are done on both Fabric and NeoForge. No functional changes
from 0.4.0-alpha - this release marks a shift in confidence, not new
features, ahead of real dedicated-server testing.

### Changed

- Replaced the placeholder "ES" icon with a real one (chest + sparkle) on
  both Fabric and NeoForge.

## [0.4.0-alpha] - 2026-07-04

### Added

- NeoForge support (1.21.10): full feature parity with Fabric - Sort, Settings,
  Restock, Quick Stack, the "I" inventory-sort button/hotkey, and shulker box
  support all work identically. Built as a new `neoforge/` Gradle module via
  Architectury Loom, implemented directly against NeoForge's own networking,
  event, and keybind APIs. Manually verified in-game on both platforms.

### Fixed

- Inventory sort ("I" button/hotkey) no longer reorders the hotbar - only the
  27 main storage slots get sorted now, on both Fabric and NeoForge. Reordering
  the hotbar mid-use was jarring (e.g. your currently-held tool could jump to
  a different slot).

## [0.3.1-alpha] - 2026-07-04

### Fixed

- Corrected the "I" (inventory sort) button's vertical position on shulker
  box screens - it was off by a pixel relative to chest-type containers due
  to `ShulkerBoxScreen` adjusting `imageHeight` after the base class had
  already computed the label position from it.

### Changed

- Shrunk the button row from 12x12 to 10x10 and reordered it to read
  left-to-right as S, Q, R, G.

## [0.3.0-alpha] - 2026-07-03

### Added

- Shulker box support: Sort, Settings, Restock, and Quick Stack all now work
  on placed shulker boxes, not just chest-type containers.

### Changed

- Generalized how the mod finds a menu's backing `Container`: `ShulkerBoxMenu`
  has no public getter for it (unlike `ChestMenu`), so `MenuContainers` reads
  it off the menu's own slot list instead - a technique that works for any
  vanilla container-backed menu, not just the two handled today, so adding
  more container types later shouldn't need new per-type plumbing.

## [0.2.0-alpha] - 2026-07-03

First post-MVP feature release: Restock and Quick Stack.

### Added

- Restock ("R" button): tops up the player's existing partial stacks from
  the open container - never creates a new stack in an empty inventory slot.
- Quick Stack ("Q" button): moves everything in the player's inventory that
  the open container already contains into it, filling existing stacks
  first and then the container's empty slots.
- New `core.transfer.TransferEngine`, tested independently of Minecraft
  (unit tests) and against real containers/players (GameTest), including
  confirming neither operation can ever touch equipped armor/offhand.

## [0.1.1-alpha] - 2026-07-03

No functional changes from 0.1.0-alpha. Republished to activate Modrinth and
CurseForge publishing in the release workflow, now that both projects exist.

## [0.1.0-alpha] - 2026-07-03

First public alpha. Chest-type and player inventory sorting work end to end;
config/settings and shulker box support are still in progress.

### Added

- Core sort engine: merges partial stacks (capped at each item's max stack
  size) and sorts deterministically via a configurable order (mod ID / item
  ID / count / display name).
- Sort button ("S") on chest-type containers: chest, double chest, barrel,
  trapped chest, ender chest, and minecart with chest - all share vanilla's
  `ChestMenu`. Server re-validates the player's currently open menu before
  touching anything.
- Player inventory sorting via an "I" button (available on any container
  screen) and a rebindable hotkey (default `R`, Controls > Inventory) - only
  ever touches the 36 hotbar+storage slots, never equipped armor/offhand.
- Sort settings screen (Settings/"G" button): choose the primary sort key,
  persisted per-player to `config/easy-sort.json` and sent with every sort
  request, so it follows you across servers rather than being a per-server
  setting.
- Compact flat button row (custom `MiniButton` widget, no vanilla bevel
  texture) positioned inline with the container title / "Inventory" label.

### Fixed

- The inventory-sort button no longer appears on Creative mode's
  item-browsing tabs (Building Blocks, Natural Blocks, etc.) - only on
  Creative's actual Inventory tab.

### Known limitations

- Shulker boxes are not supported yet (separate `ShulkerBoxMenu` class) -
  planned post-MVP.
- The Restock and Quick Stack buttons are visible but not yet functional
  (disabled placeholders).
- The config screen lets you choose one primary sort key, not a full
  drag-and-drop multi-key ordering.

### Testing

- GameTest integration coverage (`gametest` source set) for
  `ContainerAdapter` against real block entities/players/registries: chest
  merge+sort, max-stack-size capping, and confirming an inventory sort can
  never touch equipped armor/offhand. Runs automatically as part of
  `./gradlew build`/CI.
