# In-game tests: talents, desk, book, puzzles

Do them in order. Tick each box. If something is wrong, write what you did and what you saw.

**Setup:** a world with **Allow Commands: ON**. Type commands in the chat (`T` key).

Start clean at any time:

```
/easysort talent revoke @s all
/clear @s
```

## A. Locks and scrolls (Survival)

| # | Do | You should see | OK? |
|---|---|---|---|
| A1 | `/gamemode survival`, open a chest | Sort and Settings work, the other buttons are grey | [ ] |
| A2 | Point at a grey button | it says which talent you need | [ ] |
| A3 | `/give @s easysort:scroll_favorites`, right-click it | "Learned", the scroll is used up | [ ] |
| A4 | Put items in 4 slots (`/give @s dirt 64`, then split it), and star all 4 | the 4th is refused | [ ] |
| A5 | `/give @s easysort:scroll_more_stars`, read it, star again | up to 9 | [ ] |

## B. Scribing Desk (Survival)

Supplies:

```
/gamemode survival
/give @s easysort:scribing_desk
/give @s copper_ingot 32
/give @s paper 32
/give @s gold_ingot 32
/give @s lapis_lazuli 32
/give @s diamond 8
/experience add @s 60 levels
```

| # | Do | You should see | OK? |
|---|---|---|---|
| B1 | Place the desk, right-click it | the talent tree | [ ] |
| B2 | Pick Quick Stack, Solve, then press Back | XP and materials unchanged | [ ] |
| B3 | Solve it and win | 5 levels, 3 copper, 1 paper are taken; you get the scroll | [ ] |
| B4 | Read the scroll, open the desk again | Quick Stack is green | [ ] |
| B5 | Click it, **Stop using**, then **Use** | the chest button turns grey, then works again | [ ] |
| B6 | Make and read Take All, then Restock | Restock is blue: "All slots are full" | [ ] |
| B7 | Break the desk with an axe | you get the desk back | [ ] |

## C. Puzzles

The desk picks a random puzzle. To test one on purpose:

```
/easysort puzzle memory_pairs
/easysort puzzle chest_packing
/easysort puzzle stack_merge
/easysort puzzle random
```

Switch to Creative: the desk then takes no XP or materials.

```
/gamemode creative
```

Pick a **gold** skill (a learned one has no Solve button). If you press **Other puzzle**,
type the puzzle command again to get your chosen kind back.

| # | Do | You should see | OK? |
|---|---|---|---|
| C1 | Memory Pairs: win | "You won!", scroll in inventory | [ ] |
| C2 | Memory Pairs: miss until 0 | "You did not make it", **Try again** button | [ ] |
| C3 | Chest Packing: choose a piece, press `R`, right-click, **Turn** | the piece turns each time | [ ] |
| C4 | Chest Packing: point at the grid | white marks show where the piece goes | [ ] |
| C5 | Chest Packing: click a placed piece | it comes back | [ ] |
| C6 | Chest Packing: fill the grid | "You won!" | [ ] |
| C7 | Stack Merge: arrow keys and arrow buttons | tiles slide and equal ones join | [ ] |
| C8 | Stack Merge: reach the number | "You won!" | [ ] |

Harder sizes: `/easysort talent grant @s favorites`, then try **Keep Full** (20 cards,
5x5 grid, a 128 tile). Is it too easy or too hard? Tell me.

Now back to Survival:

```
/gamemode survival
/easysort puzzle random
```

| # | Do | You should see | OK? |
|---|---|---|---|
| C9 | Open a puzzle, Back, open again | the **same kind**, with a new layout | [ ] |
| C10 | **Other puzzle (1 XP)** | a different kind, 1 level less | [ ] |
| C11 | `/experience set @s 10 levels`, pick **Put All**, Solve | no Other puzzle button (the scroll costs all 10) | [ ] |

| C12 | Lose a puzzle with enough XP | a **+4 tries (2 XP)** button (Stack Merge: +20) | [ ] |
| C13 | Press it | 2 levels gone, same board, you can go on | [ ] |
| C14 | Stack Merge: fill the board until nothing can move | no buy button, only Try again | [ ] |
| C15 | Lose with only the XP the scroll costs | no buy button | [ ] |

## D. Handbook

| # | Do | You should see | OK? |
|---|---|---|---|
| D1 | Join a **new** world | one Sorter's Handbook in your inventory | [ ] |
| D2 | Leave and join again | still only one | [ ] |
| D3 | Right-click the book, search `keep full` | only the matching pages and talent | [ ] |
| D4 | Press `?` in a puzzle | the page for that puzzle; `Esc` goes back | [ ] |
| D5 | Craft 1 book + 1 paper | a new handbook | [ ] |
| D6 | Right-click the book | the Minecraft book look, with a contents page and a search line | [ ] |
| D7 | Click **Recipes** | the Recipes chapter, `Page 1 of ...`, with the desk recipe | [ ] |
| D8 | Turn pages: page arrows, mouse wheel, Left and Right keys | all three turn the page | [ ] |
| D9 | Press **Contents**, then **Done** | back to the list, then the book closes | [ ] |
| D10 | Point at an item picture | its name shows | [ ] |

## E. Server setting

| # | Do | You should see | OK? |
|---|---|---|---|
| E1 | `/gamerule easysort:require_scrolls false` | every button works | [ ] |
| E2 | `/gamerule easysort:require_scrolls true` | locks are back, learned skills stay | [ ] |

## F. Machines

Get everything fast (needs cheats; "all" also opens the chest upgrades):

```
/easysort talent grant @s all
/give @s easysort:generator
/give @s easysort:cable 16
/give @s easysort:organiser
/give @s easysort:magic_chest
/give @s coal 16
/give @s chest 8
```

Creative mode makes the magic chest full size and the desk free. Use
`/gamemode survival` to test the real rules. The `revoke` and `grant` commands
start with `/easysort talent`. A Magic chest never gets smaller.

| # | Do | You should see | OK? |
|---|---|---|---|
| F1 | Generator, 3 cables, Organiser in a line. Put coal in the generator | the Organiser's power bar fills (the generator's own bar stays low while power is taken) | [ ] |
| F2 | Organiser: **Add**, right-click 3 chests, then right-click the Organiser | "Linked chests: 3 / 16" | [ ] |
| F3 | Put iron in all 3 chests, most in one | within a few seconds it is all in that one | [ ] |
| F4 | Hold iron, click a "Leave alone" box, split iron again | iron stays split | [ ] |
| F5 | **Working: OFF** | nothing moves | [ ] |
| F6 | Break a linked chest | the linked number goes down | [ ] |
| F7 | Place the Magic chest near a chest with dirt. Put dirt and a stick in it | dirt leaves, the stick stays | [ ] |
| F8 | Same, with the other chest 40 blocks away | nothing moves | [ ] |
| F9 | `revoke @s all`, then `grant @s magic_tricks`, stay in survival, place a **new** Magic chest | 27 slots | [ ] |
| F10 | `/easysort talent grant @s chest_size`, wait a second, open. Then grant it again | 54 slots, then 108 in two pages. Sneak with **both** hands empty shows page 2 | [ ] |
| F11 | Desk: pick learned **Organiser** or **Magic Tricks** | **Make the core** button, takes XP and materials | [ ] |
| F12 | Break a generator or Magic chest with items in it | the items drop | [ ] |
| F13 | Save, quit, open the world again | links, power and chest items are still there | [ ] |

## G. Looks, outlines and the Scribe

| # | Do | You should see | OK? |
|---|---|---|---|
| G1 | Break a cable, a generator and an organiser by hand (survival) | nothing drops | [ ] |
| G2 | Break them with a pickaxe | they drop | [ ] |
| G3 | Put coal in a generator that has a machine to feed | front glows, flames, smoke, crackle sound | [ ] |
| G3b | Put a log, then planks, a stick, a blaze rod and a lava bucket in a generator (one at a time) | each is accepted; the flame bar matches its burn time; the lava bucket leaves an empty bucket; a dirt block is refused | [ ] |
| G4 | Take the coal out and wait for the last piece to burn | goes dark and quiet | [ ] |
| G5 | Open a magic chest, then close it | the lid opens and shuts, with sounds | [ ] |
| G6 | Open a magic chest, press **Area: OFF**, close it | a purple box (its reach, 16 blocks at most) and one purple box per chest inside it, double chests too | [ ] |
| G7 | Open an organiser with linked chests, press **Chests: OFF** | green boxes on the linked chests only | [ ] |
| G8 | Open a generator, press **Links: OFF** | orange on cables, red on machines, **no** boxes on chests | [ ] |
| G9 | Press each button again | the boxes go away | [ ] |
| G10 | Turn one on, leave the world and join again | the boxes are still there | [ ] |

| P1 | Place a cable next to a generator or organiser | a plug shows where it joins (place old cables again) | [ ] |
| P2 | Turn on a magic chest's Area and look from high up | the ground hides the box below it; a square marks the chest's floor | [ ] |

### Item cables

Start with `/easysort talent grant @s all` and a chest on each side of a cable line.

| # | Do | You should see | OK? |
|---|---|---|---|
| I1 | Craft a copper cable core's cables and place a cable between two chests | an arm to each chest | [ ] |
| I2 | Right-click an arm with an empty hand | a window: the end you clicked, Off, Pull, Push, filter boxes, Priority, Split | [ ] |
| I3 | Set one end **Pull**, the other end of the line **Push** | items move from the Pull chest to the Push chest, 4 at a time, once a second | [ ] |
| I4 | Click a filter box with dirt on the cursor, **Only these** | only dirt moves; **All but these** moves everything else | [ ] |
| I5 | Two Push ends, one with Priority 3 | the Priority 3 chest fills first | [ ] |
| I6 | Press **Split** on the Pull end | both Push chests get equal parts | [ ] |
| I7 | Put a furnace on a Push end | items go in the top slot only | [ ] |
| I8 | `/easysort talent revoke @s all`, `grant @s item_cables` (survival) | Pull, Push, filter, priority, split are grey and name their talent | [ ] |
| I9 | Place a cable with no Item Cables talent | refused with a message | [ ] |
| I10 | Hold an item and right-click a cable | the item is placed as usual, no window | [ ] |
| I11 | Press **Filter** in the window | a filter panel with 9 boxes opens in the same window; press **Back** and it closes | [ ] |
| I12 | Fill a few boxes, close, reopen the window | the boxes are still filled; the main page says "Filter: only N listed" | [ ] |
| I13 | Exact match ON, filter an enchanted book | only the same enchanted book passes | [ ] |
| I14 | **Speeds** (survival): `revoke @s all`, then `grant @s item_cables`, `cable_pull`, `cable_push`. Copper line with 64 iron | 4 items a second, slow | [ ] |
| I15 | Make a gold line, then a diamond line (`grant @s cable_tier` once, twice; make the core at the desk) | gold about 8 times, diamond about 64 times faster than copper | [ ] |
| I16 | `grant @s cable_speed` and `cable_stack` | each speed step halves the time; stack doubles the items. In creative the same (no free max speed any more) | [ ] |
| I17 | Make a copper line 10 cables long | nothing moves (copper reaches 8) | [ ] |
| I18 | `grant @s cable_pump`, craft a pump (2 copper item cables left and right, iron ingot in the middle, redstone above and below), put it in the line | the same line works | [ ] |
| I23 | Right-click a Pull end of a line longer than the cable allows (copper 8) | red message above the hotbar "This line is too long: add a pump." and the window says how many Push ends are too far | [ ] |
| I24 | Add a pump in the line, right-click the end again | green "Reaches 1 Push end(s)."; the Push end says "A Pull end reaches this end." | [ ] |
| I19 | Place a pump next to a chest | no arm to the chest; right-click the pump shows a message | [ ] |
| I22 | Point at any Easy Sort item in the inventory or creative tab (cable, scroll, core, machine, book) | grey "Hold Shift for details" under the name; hold Shift for the details. Cables show a table with your tier marked ">" | [ ] |
| I21 | Cable from a chest into a block of another storage mod (drawers, barrels, backpacks, machines) and back | items move both ways; furnace-like machines keep their side rules | [ ] |
| I20 | Open the Sorter's Handbook | chapters Item Cables and Power Cables; Recipes has every cable and the pump | [ ] |

### Power cables (tiers)

| # | Do | You should see | OK? |
|---|---|---|---|
| P3 | `/easysort talent revoke @s all`, survival, try to place a gold power cable | refused, message names Gold Power Cables | [ ] |
| P4 | `/easysort talent grant @s gold_power_cables` | gold cable places; diamond is still refused | [ ] |
| P5 | `/easysort talent grant @s diamond_power_cables` | diamond places too | [ ] |
| P6 | Desk, Machines tab | a **Power** column with Gold then Diamond power cables | [ ] |
| P7 | Craft 8 copper cables around a gold ingot, then 8 gold cables around a diamond | 8 gold cables, then 8 diamond cables | [ ] |
| P8 | Join copper, gold and diamond cables in one line | they join each other, and never join item cables | [ ] |
| P9 | Break gold and diamond cables with a pickaxe | they drop | [ ] |
| P10 | Another mod's generator or battery next to a cable that leads to an Organiser (or touching it) | the Organiser's power bar fills | [ ] |

### Scribe villager

1. Place a **new** Scribing Desk near a villager that has no job (not a green
   "nitwit"). Or summon one:

```
/summon villager ~2 ~ ~
/setblock ~3 ~ ~ easysort:scribing_desk
```

2. Wait up to 30 seconds. Its clothes change.

To jump straight to the scroll trades:

```
/summon villager ~ ~ ~2 {VillagerData:{profession:"easysort:scribe",level:2,type:"minecraft:plains"},Xp:10}
```

| # | Do | You should see | OK? |
|---|---|---|---|
| G11 | A jobless villager near a desk | it becomes a **Scribe** | [ ] |
| G12 | Trade with a new Scribe | two of: paper for emerald, emerald for paper, emerald for copper | [ ] |
| G13 | Trade with a level 2 Scribe | the three scrolls, 8 emeralds each | [ ] |


## H. New desk screen

Open the desk in survival, then try the same in creative. Do it on both loaders.

| # | Do | You should see | OK? |
|---|---|---|---|
| H1 | Open the desk | a bigger window with tabs **Inventory** and **Machines** (no Cables tab yet), a search box, four filter buttons, a side panel | [ ] |
| H2 | Click the two tabs | the tree changes; each tab shows learned/total, like `Inventory 0/11` | [ ] |
| H3 | Hover a talent | its name and its state in a tooltip | [ ] |
| H4 | Look at the corner badge of each box | check = in use, two bars = learned but not in use, plus = you can learn it, lock = locked | [ ] |
| H5 | Look at the lines | grey between talents; green when both ends are learned | [ ] |
| H6 | Upgrades (More stars, Profiles, Chest size, Chest reach) | they sit under their talent, with `0/3` style steps under the box | [ ] |
| H7 | Click **All**, **Can learn**, **Learned**, **Locked** | boxes that do not match fade | [ ] |
| H8 | Type `res` in the search box | only Restock stays bright. Clear it and all return | [ ] |
| H9 | Click **+ Slot (15)** at the top (give yourself XP first) | a puzzle starts for the slot scroll; after you win, "Active talents" goes up by one | [ ] |
| H10 | Open a puzzle from the tree and play it | the puzzle window is the old size, centred. Cards, grid, arrows, buttons and `?` all work | [ ] |
| H11 | Press **Back** from a puzzle | the big window comes back with the same tab | [ ] |
| H12 | Window size 854x480 (or GUI scale 4) | the window shrinks to fit, nothing is outside it | [ ] |
| H13 | Click the `?` button | the handbook opens at the desk page | [ ] |
| H14 | Make a core (Organiser) | the **Make the core** button works as before | [ ] |

## J. Auto-compact

Give yourself the scroll: `/easysort talent grant @s auto_compact` (or `all`).

| # | Do | You should see | OK? |
|---|---|---|---|
| J1 | Sneak + right-click a chest with an empty hand | the Auto-compact window opens, not the chest | [ ] |
| J2 | Without the talent, do the same | the chest opens as usual | [ ] |
| J3 | Switch 3x3 on, hold iron ingots and click the first box | the box shows an ingot; the row below shows an iron block | [ ] |
| J4 | Put 29 ingots in the chest and wait a second | 3 iron blocks and 2 ingots | [ ] |
| J5 | Set Make at least to 2, then use 15 ingots | nothing happens | [ ] |
| J6 | Set Keep at most to 64 with 60 blocks and 90 ingots | the chest ends with 64 blocks | [ ] |
| J7 | Leave the chest, come back later, add ingots | it still works | [ ] |
| J8 | Break the chest, place a new one | the new chest does nothing | [ ] |
| J9 | Try a double chest (click either half) | works for both halves | [ ] |
| J10 | Open the desk Inventory tab | Auto-compact sits under Auto-sort | [ ] |

## K. Better generators

| # | Do | You should see | OK? |
|---|---|---|---|
| K1 | Craft a Gold Generator (generator in the middle, 4 gold ingots in corners, 4 redstone on sides) | it appears with a golden look | [ ] |
| K2 | Place it without the Gold Power Cables talent | it does not place; a red message names the talent | [ ] |
| K3 | Learn the talent, place it, add coal | it burns about 4 times faster; the window shows up to 40,000 RF | [ ] |
| K4 | Join it to an organiser with a gold cable | the organiser fills faster than with the Coal Generator | [ ] |
| K5 | Craft and place a Diamond Generator | stores 60,000 RF; one coal lasts about 5 seconds | [ ] |
| K6 | Hold each generator, press Shift | numbers for RF per tick, output and storage | [ ] |
| K7 | Open the handbook, Machines chapter | both generators have pages with recipes | [ ] |

## L. Sorting extras

| # | Do | You should see | OK? |
|---|---|---|---|
| L1 | Put a bundle with mixed items in your inventory and press Sort | the items inside the bundle are in order and merged | [ ] |
| L2 | Sort a chest that holds a bundle | same for the bundle inside it | [ ] |
| L3 | Settings (gear) with Auto-sort learned: press "Auto-sort inventory every" | cycles Off, 30 s, 60 s, 120 s, 300 s | [ ] |
| L4 | Set 30 s, mess up your inventory, walk around for 30 s | the inventory sorts by itself; the hotbar does not change | [ ] |
| L5 | Open any window (chest, inventory) | nothing sorts while it is open | [ ] |
| L6 | Without the talent | the button is grey | [ ] |

## M. Inventory help

Press H with no window open. On NeoForge and Fabric.

| # | Do | You should see | OK? |
|---|---|---|---|
| M1 | Put iron ingots in a chest, type `iron` in Find, press Find or Enter | the chest glows through walls for about 15 seconds; the window says "Found in 1 chests" | [ ] |
| M2 | Search for something that is nowhere | "Nothing found within 24 blocks." | [ ] |
| M3 | Search twice fast | no crash; the second may be ignored | [ ] |
| M4 | Look at a chest, press H, type `Iron`, press Set label | after closing, looking at the chest shows "Iron" above the hotbar | [ ] |
| M5 | Label a double chest from one half, look at the other half | the same label | [ ] |
| M6 | Press H while looking at the sky | "Look at a chest..." and Set label is grey | [ ] |
| M7 | Hold dirt, press "Add the item in my hand" | Dirt appears in the list | [ ] |
| M8 | Drop dirt and walk over it | it is not picked up. Other items are | [ ] |
| M9 | Press x next to Dirt | you pick it up again | [ ] |
| M10 | Leave the world and come back | the junk list and labels are still there | [ ] |
| M11 | Break the labelled chest and place a new one | no label | [ ] |
