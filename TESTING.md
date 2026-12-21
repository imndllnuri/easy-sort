# Testing

## Unit tests

Everything under `core/` (sort engine, comparators, config model) has zero
Minecraft dependency and is tested with plain JUnit 5:

```
./gradlew test
```

These run on every CI build and should stay fast (no Minecraft runtime).

## Integration tests

`ContainerAdapter` is tested against real block entities, players, and item
registries (not the hand-built `SortableItem` test doubles `core.sort`'s unit
tests use) via Fabric's GameTest framework, in the `gametest` source set:

```
./gradlew runGameTest
```

Fabric Loom wires `runGameTest` into `check`, so it also runs as part of
`./gradlew build` / CI on every PR - the actual test execution is only ~1-2
seconds, the overhead is Minecraft's own startup, which the build already
pays for regardless.

Not covered by GameTest: the actual client→server networking round-trip and
the button/mixin UI (creative-tab visibility, positioning). Those remain
manual QA - see the checklist below.

GameTest is Fabric-only (`fabric-gametest-api-v1`) and hasn't been ported to
NeoForge, which has its own separate test framework - NeoForge relies entirely
on the shared `core/` unit tests plus the manual QA checklist below.

## Client tests (real window, real clicks)

A real Minecraft client runs inside a virtual screen (Xvfb). The tests move the mouse,
click, press keys and take screenshots, like a player. They use Fabric's client GameTest
API (`fabric-client-gametest-api-v1`), in `fabric/src/gametest/java/com/easysort/clienttest`.

```
scripts/client-tests.sh
```

- Needs `xvfb-run` (`sudo apt install xvfb`). On a desktop with a screen you can run
  `./gradlew :fabric:runClientGameTest` directly.
- It is **not** part of `./gradlew build`, because CI has no screen. Run it before a release
  and after changes to talents, the desk or the network.
- Screenshots: `fabric/build/run/clientGameTest/screenshots`. Look at them when a test fails.
- Mouse buttons are the game's own numbers: left is `1` and right is `3` in this Minecraft
  version, not `0` and `1`. Use `InputConstants.MOUSE_BUTTON_LEFT` / `_RIGHT` (see `Clicks`).
- Fabric only. NeoForge has no client test API yet.

## Manual QA checklist (pre-release)

Run before every tagged release, on every platform being released
(Fabric and/or NeoForge):

- [ ] Singleplayer: sort player inventory, verify stable/idempotent ordering
- [ ] Singleplayer: sort a chest and a double chest
- [ ] Dedicated server: same checks with two connected clients
- [ ] Auto-sort on close: off leaves a closed chest alone, on sorts it
- [ ] Favorites: mark a main and a hotbar slot (survival and creative), then Sort
      Inventory, Quick Stack and shift-click into a chest must leave them alone
- [ ] Favorites: Q and Ctrl+Q on a favorite drop nothing (survival inventory,
      chest, creative Inventory tab, hotbar on another creative tab); other items
      still drop, and so does a favorite picked up and clicked outside
- [ ] Favorites: with no screen open, Q and Ctrl+Q keep a held favorite; a
      different item in the same slot drops
- [ ] Favorites: with two identical swords, star one; Q, Sort Inventory, Quick
      Stack and Restock treat only that one as the favorite (survival and creative)
- [ ] Take All / Put All: chest, double chest and shulker box, button and key;
      favorites, armor and offhand stay; a full target keeps the rest
- [ ] Restock stops at the slot's number with auto refill off and on
- [ ] Keep full: chest, hopper, dispenser; auto refill starts off; fills on close up to the number; not
      after taking that item by hand; never removes extra; survives a restart
- [ ] Talents: fresh survival world has grey buttons and dead hotkeys; granting
      unlocks at once; creative and the rule off unlock all; kept after restart
- [ ] Scrolls: each has name and icon; reading learns and uses up one; a known or
      too-early scroll is kept; 3 stars, 1 profile until upgraded; kept after restart
- [ ] Scribing Desk: craft, place, break (drops itself); tree and slots correct; win a
      puzzle takes XP and materials and gives the scroll; losing or leaving takes nothing
- [ ] Handbook: given once; opens from hand and from the desk's `?`; search finds pages;
      long pages scroll
- [ ] Puzzles and the rest of the talent system: go through `TALENT_TESTS.md`
- [ ] Favorites: misplaced ones go back with Sort Inventory, ones in the chest with
      Restock; switching profiles changes which slots are green
- [ ] Creative inventory: sort, then pick up an item from its new slot and put it
      elsewhere. Reopen the inventory: no copies, nothing missing
- [ ] Config: change sort order, restart client, verify it persisted
- [ ] Config: corrupt/delete config file, verify the game doesn't crash on load

## Add-on tests

- `TestAddon` (in `fabric/src/gametest`) is a real add-on loaded through the `easysort` entrypoint.
- `AddonGameTests`: registry rules, scrolls, desk, and the server checks of add-on actions.
- `AddonActionClientTest`: a key bound in Controls and a click on the button, in the inventory and in a chest, with a counter that counts on the server.
- The example add-on (separate repository) has its own client test.

## NeoForge client test

`scripts/neoforge-client-test.sh` starts the real NeoForge game in a virtual screen (Xvfb), makes a Survival world through the real Create World screen, and plays the add-on's key and button in the inventory and in a chest. Keys and clicks are sent as the same events the window sends (key press, mouse move, mouse button). The test mod is in `neoforge/src/clienttest`. It mutes the game, and prints `PASSED` or the failed check.
