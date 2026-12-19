# Talents plan (steps 1-5 built, not released)

Players **learn** inventory skills, step by step, like a skill tree.

```
get XP -> pick a talent -> solve a puzzle at the desk -> get a scroll -> read it -> learned
```

Marks used here: **[agreed]** = you said yes. **[proposal]** = my idea, please check.

## 1. Server setting: "Require scrolls" [proposal]

| Value | What happens |
|---|---|
| ON (default) [agreed] | Players must learn skills with scrolls |
| OFF | Every skill works, like today |

- It is a **game rule**, like `keepInventory`: one per world, only ops can change it
  (in singleplayer, cheats must be on).
- When it is turned ON, stars and "Keep full" numbers you already set are **kept but
  paused** until you learn the talent. Sort, Quick Stack and Restock ignore them.
- **Even when OFF, the new items exist.** So the server and every player need the mod.
- If someone removes the mod, the desk, scrolls and book disappear from the world.

## 2. Talent tree

Learned, not carried [agreed]. XP is normal Minecraft XP [agreed].
You must learn the talent above before the next one [agreed].

```
                  [Sort]  (free)
          +------------+------------+
       PACKING      KEEPING      HAULING
     Quick Stack   Fav slots     Take All
          |          /    \          |
       Restock  Exact item Keep full Put All
          |          |
      Auto-sort   Profiles
```

| Talent | Tier | Needs first | XP levels [proposal] |
|---|---|---|---|
| Sort container, Sort inventory, Settings | free | - | 0 |
| Quick Stack | 1 | - | 5 |
| Fav slots (with `Q` protection) | 1 | - | 5 |
| Take All | 1 | - | 5 |
| Restock | 2 | Quick Stack | 10 |
| Exact item (hidden tag) | 2 | Fav slots | 10 |
| Put All | 2 | Take All | 10 |
| Profiles | 3 | Exact item | 20 |
| Keep full [agreed place] | 4 | Fav slots | 30 |
| Auto-sort on close [agreed: a talent, place is a proposal] | 3 | Restock | 20 |

- A locked skill: its button is grey, and its tooltip says which scroll you need.
- Its hotkey does nothing while locked.
- Learned skills are saved on the server for each player. They stay after death. [proposal]
- Creative mode has every skill. [proposal]
- Admin command to give or remove a talent (also useful for testing). [proposal]

## 2b. Active talent slots [agreed: a limit, and a scroll adds slots; numbers are a proposal]

- Learning a talent is forever. Using it needs a free **slot**.
- Start with **3 slots**. Each **Slot scroll** adds one, up to **6** (there are 9 talents).
- Each talent takes one slot. Sort and Settings take none.
- Exact item and Keep full work only while Fav slots is also active.
- Swap active talents at the Scribing Desk, free.
- Slot scrolls are made at the desk: slot 4 costs 15 XP levels, slot 5 costs 25,
  slot 6 costs 35.
- A talent that is learned but not active behaves like a locked one. Saved stars and
  numbers are kept.

## 2c. Capacity upgrades [agreed: permanent, earned step by step; numbers are a proposal]

How many favorite slots and profiles you have also grows with talents.

| Upgrade | Start | Steps | XP levels | Needs |
|---|---|---|---|---|
| More favorite slots | 3 starred slots | 9, then 18, then all 36 | 10, 20, 30 | Fav slots |
| More profiles | 1 profile | 2, 3, 4, 5 (one at a time) | 10, 15, 20, 25 | Fav slots |

- Upgrades are permanent and use **no** active talent slot.
- This replaces the single "Profiles" talent in the tree.

## 3. Scribing Desk [agreed]

A new block. You craft it in a crafting table (example: planks, paper, ink sac). [proposal]

1. Open the desk. It shows the tree.
2. Pick a talent you are allowed to learn.
3. Put the materials in.
4. Solve the puzzle.
5. You get the scroll. XP and materials are taken **only when you win**. [proposal]

## 4. Puzzles (mixed [agreed])

| Order to build | Puzzle | Goal |
|---|---|---|
| 1 | Memory Pairs | Find all pairs |
| 2 | Chest Packing | Fit all shapes into a grid |
| 3 | Stack Merge | Join equal tiles until you reach the target |
| Later | Rune Swap | Put runes in order with few swaps |
| Later | Rune Path | Turn pieces until light reaches the end |

Rules [proposal]:

- The desk picks a random puzzle. Never the same one two times in a row.
- A higher tier means a bigger grid and fewer moves.
- Every try has a new layout.
- "Change puzzle" costs 1 XP level.
- A fail costs nothing.

**Anti-cheat:** the server makes the puzzle and checks every move. In Memory Pairs,
the server sends a card face only when the card is turned.

## 5. Scrolls

- Right-click to read. The scroll is used up, and the skill is learned.
- If you already know it, or miss the talent above it, the scroll is not used.
- Same paper shape, different ribbon and symbol:

| Branch | Ribbon | Symbol |
|---|---|---|
| Packing | Brown | Box |
| Keeping | Gold | Star |
| Hauling | Purple | Double arrow |

Question: can players trade scrolls? I suggest **yes**. A friend can make one for you,
but you still need the talent above it. [proposal]

## 6. Materials per scroll [proposal]

| Scroll | Materials (plus 1 paper) |
|---|---|
| Quick Stack, Fav slots, Take All | 3 copper ingots |
| Restock, Exact item, Put All | 3 gold ingots + 2 lapis |
| Auto-sort on close | 2 ender pearls + 1 diamond |
| Profiles | 2 ender pearls + 1 diamond |
| Keep full | 4 diamonds + 1 echo shard |
| Talent slot [proposal, built] | 2 diamonds |
| More stars, More profiles [proposal, built] | 3 gold ingots + 2 lapis |

### New villager: the Scribe [agreed: villagers trade for this]

- A new villager type. Its job block is the Scribing Desk. [proposal]
- It sells materials, and **some** finished scrolls but not all. [agreed]
- Which scrolls: the tier 1 ones (Quick Stack, Fav slots, Take All). Higher tiers
  only come from the desk. You still need the talent above to read one. [proposal]
- To check before building: how villager trades are added in 26.3 on both loaders.

## 7. Sorter's Handbook [agreed: a book with search]

- Pages: Basics, Talents, Scribing Desk, Puzzles (one page each).
- A search box shows the matching pages.
- Locked talents are shown too.
- Free on first join. Craft again with 1 book + 1 paper. [proposal]
- The desk has a `?` button that opens the page for the current puzzle.
- Our own screen, so no other mod is needed.

## 7b. Restock and the "Keep full" number [agreed]

- The Restock button never fills a slot above its number.
- The popup has a number **and** a separate "Auto refill on close", which starts
  OFF. With OFF, the number still limits Restock. [agreed, built]
- Number and auto refill are both part of the Keep full talent. [agreed]

## 7c. Auto-compact (NEW, not built, please check)

A chest turns loose items into blocks by itself. Like a helper who packs small
things into boxes.

**You agreed:** saved per container; runs all the time but must not waste server
power; min and max count the **compacted** items; any 2x2 or 3x3 recipe; you pick
items by putting their icon into a filter.

### The screen [proposal]

```
[chest screen]  ... [Compact] <- new button

+-- Compact ----------------------------+
|  2x2 [ON]      3x3 [ON]               |
|                                       |
|  Filter        becomes     min   max  |
|  [iron ingot]  [iron block]  2    64  |
|  [clay ball]   [clay]        1    --  |
|  [ empty ]                            |
+---------------------------------------+
```

- Hold an item, click an empty filter box: a **ghost** (picture only) goes in.
  Your item is not used up.
- You put in the **loose** item (ingot, not block). The screen shows the result.
- An item with no 2x2 or 3x3 recipe is refused.
- 9 filter rows.

### Min and max, with numbers

Filter: iron ingot, min 2, max 64 (both count **iron blocks**).

| Chest has | What happens |
|---|---|
| 15 ingots | can make only 1 block, below min 2: **nothing** |
| 29 ingots | makes 3 blocks, 2 ingots stay |
| 64 blocks + 90 ingots | max reached: **nothing** |
| 60 blocks + 90 ingots | makes 4 blocks, 54 ingots stay |

Empty max means no limit.

### Recipe rules

- All 4 (or 9) places must be the **same** item.
- One craft may give more than one item (example: 2x2 quartz gives 1 block, but
  4 logs give 3 wood).
- An item with both a 2x2 and a 3x3 recipe, both switches ON: 3x3 wins.
- Recipes that leave something behind (honey bottles leave glass bottles) are
  skipped.
- Items with a custom name or other data are not touched.
- Items are only taken if the result fits in the chest.

### Server power

- The server keeps a small list of containers that have compacting set.
- Every 1 second it looks only at those that are loaded **and** changed.
- Recipe answers are remembered per item, and cleared on `/reload`.
- Works with the screen closed, also when hoppers bring items.

### Which containers

Chest, trapped chest, double chest, barrel, shulker box. Not: inventory, ender
chest, hopper, dispenser, dropper. A broken container loses its settings.

### Talent [proposal]

| Thing | Value |
|---|---|
| Name | Auto-compact |
| Place in tree | Packing branch, after Restock (next to Auto-sort) |
| Tier and XP | tier 3, 20 XP levels |
| Scroll materials | 2 pistons + 1 diamond + 1 paper |
| Whose talent | you need it active to **set or change** a chest |
| After that | the chest keeps working, also when you are offline |
| Require scrolls OFF | works for everyone |

The "after that" rule means one player can set many chests, then free the talent
slot. The other choice: chests stop when the owner removes the talent.

## 8. What the server can and cannot stop

| Skill | Can the server block it? |
|---|---|
| Sort, Quick Stack, Restock, Take All, Put All, Keep full, Exact item | Yes |
| Auto-compact (not built) | Yes, the server does all the work |
| `Q` protection, favorite slot drawing, profiles | Only the player's own game checks it |
| Sort Inventory in the creative screen | Only the player's own game (it is free anyway) |
| Auto-sort on close | Only the player's own game: it sends the same request as the free Sort button |

For the second group, a changed game client could skip the lock. The harm is small:
these only protect the player's own items.

## 9. Build order

| Step | What | You can test |
|---|---|---|
| 1 | Setting, tree, saving learned talents, telling each player's game the rule and their talents, locked buttons, admin command | Lock and unlock by command |
| 2 | Scroll items | Read a scroll, learn a skill |
| 3 | Scribing Desk with Memory Pairs (built) | The full flow |
| 4 | Handbook (built) | Search and read |
| 5 | Chest Packing, Stack Merge (built) | Variety |
| 6 | Art, sounds, store text and pictures | Final look |

Each step is built for Fabric and NeoForge, tested, and committed before the next one.

## 10. Decided and still open

- Talents live inside Easy Sort: one mod. [agreed] So every server and player needs
  the new items, also when the rule is OFF.
- Note: with the rule ON by default, people who update will find their buttons locked
  until they learn them. The update notes and store pages must say this clearly.

Still open:

1. Are the materials right?
2. Which scrolls should the Scribe sell?
3. Can players trade scrolls?

## 11. Scribing Desk talent screen: rework (NEW, not built, please check)

Why: the screen is a fixed 320 x 196 window with a 5 column grid. Talents now come
from the inventory, the machines and the item cables, with about 25 talents and
upgrades in all. It will not fit, and one big tree is hard to read.

A clickable picture is in the "Item cables: how they look" artifact, page 2.

```
+-- Scribing Desk ---- XP levels: 42 --- Active 3/3 [+ Slot] --- ? --+
| [Inventory 4/11] [Machines 0/4] [Cables 0/9]                         |
| Search [______]              [All][Can learn][Learned][Locked]       |
| +-- tree (scrolls) -------------------+ +-- details --------------+ |
| | PACKING   KEEPING       HAULING     | | Fav slots   [Learned]   | |
| |  [QS]      [Fv]-[+*]-[+P]    [TA]   | | text                    | |
| |   |         |                 |     | | Needs first: none       | |
| |  [Re]      [=]  [KF]         [PA]   | | XP levels      42 / 5   | |
| |   |                                 | | Copper ingot  12 / 3    | |
| |  [As]-[Ac]                          | | [ Learn it ]            | |
| +-------------------------------------+ +-------------------------+ |
+----------------------------------------------------------------------+
```

### What changes

| Today | New [proposal] |
|---|---|
| One tree, fixed 5 columns | **Tabs**: Inventory, Machines, Cables. A new group gets a new tab |
| 320 x 196 | about **440 x 250**, the tree scrolls when the GUI scale is large |
| Upgrades in a separate "More" column | Upgrades are **in the tree**, under their talent, with steps like 1/3 |
| Cost shown in a small panel | **Details panel**: talent above, XP, each material with how many you have (green) or miss (red), and the reason a button is grey |
| No search | **Search box** and filters (Can learn, Learned, Locked) dim what does not match |
| Slots hard to see | **Active talents 3 / 3** always on top, and a button for the next slot |
| Colour only | State colour **and** a badge: check (in use), II (learned, not in use), + (can learn), lock, "soon" (planned) |

- Colours stay the same as today: green = in use, blue = learned but waiting,
  gold = open, grey = locked.
- Item icons go on the nodes in the game (the picture uses letters).
- Machine and cable talents use no active slot, so they show "Learned" and never "II".
- Tabs can be added later without changing the others (Auto-compact is already drawn
  in the Packing branch as "planned").
- Same screen on Fabric and NeoForge. The layout and the rules go in `common`, so the
  two loaders only draw it. [proposal]

### Where each talent lives

| Tab | Branches | Talents |
|---|---|---|
| Inventory | Packing, Keeping, Hauling | Quick Stack, Restock, Auto-sort, Auto-compact (planned), Fav slots, More stars, Profiles, Exact item, Keep full, Take All, Put All |
| Machines | Machines | Organiser, Magic Tricks, Chest size, Chest reach |
| Cables | Cables | Item Cables, Cable Pull, Cable Push, Cable Filter, Cable Priority, Cable Split, Cable Tier, Cable Speed, Cable Stack |

### Build steps

| Step | What | You can test |
|---|---|---|
| 1 | Move the tree layout out of the screen into `common` (list of nodes: tab, column, row, parent) | Unit test: every talent has one place, no two share a cell |
| 2 | New window with tabs, details panel and scrolling, on both loaders | Open the desk, click through the tabs |
| 3 | Search and filters | Type a name, press Can learn |
| 4 | Icons, sounds, handbook page | Final look |

Open questions:

1. Is 440 x 250 too big? At GUI scale 4 on a 1080p screen the game is only 480 x 270.
2. Should the three tabs stay, or should Machines and Cables share one tab?
