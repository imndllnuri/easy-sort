# Easy Sort

A lightweight, vanilla-feel inventory and chest sorting mod for Minecraft,
for both Fabric and NeoForge.

One click sorts a container using a stable, configurable ordering and merges
partial stacks — no inventory-management suite bloat, no forced GUI overhaul.

## Features

- **Sort** (`=` in the container's title row) any chest-type container — chest,
  double chest, barrel, trapped chest, ender chest, minecart with chest, and
  shulker box
- **Sort your inventory** (`=` next to "Inventory", on any container screen) —
  only ever touches your 27 main storage slots, never your hotbar, equipped
  armor or your offhand item
- **Quick Stack** (up arrow) — moves everything in your inventory that the open
  container already has into it
- **Restock** (down arrow) — tops up your existing partial stacks from the open
  container, without handing you item types you weren't already carrying
- **Settings** (gear) — choose your sort order (mod / item ID / count / name);
  persisted per-player, follows you across servers
- **Auto-sort on close** (off by default, in Settings) — sorts a container each
  time you close it, never while it is open or when hoppers move items
- **Favorite slots** (star) — turn it on and click the items that should stay
  where they are. Sorting, Quick Stack and shift-click into a container leave
  them alone, and the drop key (Q) does not throw them out; you can still pick them up by hand. A favorite sword, tool or armor piece means that exact item; other items mean any item of that type. Sorting your inventory puts a
  misplaced favorite back into its slot and fills up its stack, and Restock also gets it from the container
- **Keep full** — right-click a starred slot and set a number; Restock stops there,
  and with auto refill on, closing a storage container fills the slot up to it
- **Take All / Put All** (double arrows) — moves everything out of the container,
  or your hotbar and main inventory into it. Favorites stay with you
- **Favorite profiles** (number) — five separate favorite setups per world; click
  for the next one, right-click for the previous one

Every button also has its own key binding under Controls > Key Binds > Easy
Sort. All of them start unbound, so the mod never takes a key you already use.
They work while a container or inventory screen is open.

## In development (not released yet)

- **Talents** — the buttons above are learned first. A game rule
  (`easysort:require_scrolls`) turns this off
- **Scribing Desk** — win small puzzles for scrolls and machine cores
- **Sorter's Handbook** — an in-game book with every talent, recipe and machine
- **Scribe** — a villager job that uses the Scribing Desk
- **Magic Chest** — sends what you put in to nearby chests that already have it
- **Organiser** — moves equal items in linked chests together, for power
- **Coal Generator and Power Cable** — make and carry RF power

See [ROADMAP.md](ROADMAP.md) for the next plans.

## Status

Stable (`1.7.0`). MVP and all post-MVP-so-far features (Restock, Quick
Stack, shulker boxes) are complete on both Fabric and NeoForge; see
[ROADMAP.md](ROADMAP.md) for what's shipped and what's next.

## Screenshots

| Before | After |
|---|---|
| ![Chest before sorting](media/gallery/02-chest-before.png) | ![Chest after sorting](media/gallery/01-chest-after.png) |
| ![Player inventory before sorting](media/gallery/04-player-inventory-before.png) | ![Player inventory after sorting](media/gallery/03-player-inventory-after.png) |
| ![Shulker box before sorting](media/gallery/06-shulker-box-before.png) | ![Shulker box after sorting](media/gallery/05-shulker-box-after.png) |
| ![Barrel before sorting](media/gallery/08-barrel-before.png) | ![Barrel after sorting](media/gallery/07-barrel-after.png) |

Settings screen, choosing a sort order:

![Settings screen: Sort by Mod](media/gallery/10-settings-sort-by-mod.png)
![Settings screen: Sort by Item ID](media/gallery/11-settings-sort-by-item-id.png)

## Supported versions

Fabric and NeoForge can target different Minecraft versions independently -
each uses its own native toolchain, so one platform isn't held back waiting
for the other to catch up.

| Minecraft | Loader | Status |
|---|---|---|
| 26.3 | Fabric | Release |
| 26.3 | NeoForge | Release |
| 26.2 | Fabric | Frozen on [`mc/26.2.x`](https://github.com/imndllnuri/easy-sort/tree/mc/26.2.x) (last release: `v1.6.0`) |
| 26.1.2 | NeoForge | Frozen on [`mc/26.2.x`](https://github.com/imndllnuri/easy-sort/tree/mc/26.2.x) (last release: `v1.6.0`) |
| 26.1, 26.1.1, 26.1.2 | Fabric | Frozen on [`mc/26.1.x-fabric`](https://github.com/imndllnuri/easy-sort/tree/mc/26.1.x-fabric) (last release: `v1.3.3`) |
| 1.21.11 | Fabric | Frozen on [`mc/1.21.11`](https://github.com/imndllnuri/easy-sort/tree/mc/1.21.11) (last release: `v1.2.2`) |
| 1.21.11 | NeoForge | Frozen on [`mc/1.21.11`](https://github.com/imndllnuri/easy-sort/tree/mc/1.21.11) (last release: `v1.2.2`) |
| 1.21.10 | Fabric | Frozen on [`mc/1.21.x`](https://github.com/imndllnuri/easy-sort/tree/mc/1.21.x) (last release: `v1.1.2`) |
| 1.21.10 | NeoForge | Frozen on [`mc/1.21.x`](https://github.com/imndllnuri/easy-sort/tree/mc/1.21.x) (last release: `v1.1.2`) |

Forge support is not currently planned (see [ROADMAP.md](ROADMAP.md)).

## Installation

Published on [Modrinth](https://modrinth.com/mod/easy-sort) and
[CurseForge](https://www.curseforge.com/minecraft/mc-mods/easy-sort). See
[GitHub Releases](https://github.com/imndllnuri/easy-sort/releases) for
built jars directly.

Requires [Fabric Loader](https://fabricmc.net/) and
[Fabric API](https://modrinth.com/mod/fabric-api) on Fabric; just
[NeoForge](https://neoforged.net/) itself on NeoForge, no extra API mod
needed. Minecraft 26.1 requires Java 25 - this follows the same requirement.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md) to report bugs, suggest features, or
submit pull requests, and [DEVELOPMENT.md](DEVELOPMENT.md) to set up a local
development environment.

## License

[MIT](LICENSE)
