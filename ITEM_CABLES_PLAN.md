# Item cables: plan

Status: design agreed in chat, not built yet. Pictures and a clickable mock-up are in
the "Item cables: how they look" artifact (page 1: cables, page 2: the desk screen).

**[agreed]** = you said yes. **[proposal]** = my idea, please check.

## Your choices

- Each cable end is set to **Pull** or **Push** (pump end and tap end). [agreed]
- Higher tiers are **faster** and can be **longer**. [agreed]
- Tiers are unlocked by **talent steps** at the desk. [agreed]
- The cable itself, the two modes and every extra are **talents**. Without the talent
  the player cannot make, place or use it. [agreed]
- **Pull and Push are two separate talents.** [agreed]

## Talents

| Talent | Needs first | What it unlocks | XP levels [proposal] | Materials, plus 1 paper [proposal] |
|---|---|---|---|---|
| **Item Cables** | - | make and place copper item cables | 10 | 4 copper, 2 redstone |
| **Cable Pull** | Item Cables | an end can be set to Pull | 10 | 3 copper, 1 hopper |
| **Cable Push** | Item Cables | an end can be set to Push | 10 | 3 copper, 1 hopper |
| **Cable Filter** | Item Cables | filter panel on an end: 9 boxes, only / all but, exact match | 15 | 2 copper, 1 comparator |
| **Cable Pump** | Item Cables | place a pump: it starts a new count of cables | 15 | 4 iron, 4 redstone |
| **Cable Priority** | Cable Push | a number on a Push end | 15 | 3 gold, 2 lapis |
| **Cable Split** | Cable Pull | a Pull end shares items equally | 15 | 3 gold, 2 lapis |

Upgrades (several steps, each step is one scroll):

| Upgrade | Needs first | Steps | What it does |
|---|---|---|---|
| **Cable Tier** | Item Cables | 2 (15, 30 levels) | step 1: gold cables, step 2: diamond cables |
| **Cable Speed** | Item Cables | 2 (10, 20 levels) | each step halves the time between moves |
| **Cable Stack** | Cable Speed | 1 (15 levels) | doubles the items per move |

- Upgrade steps cost 3 gold ingots + 2 lapis, like the other upgrades. [proposal]
- **None of these use an active talent slot.** A cable line never stops because you
  swapped talents. Same rule as the Organiser and Magic Tricks. [proposal]
- Item Cables and Cable Tier also let you **make a core** at the desk (see below).
- Learning each one is a puzzle at the desk, like every other talent.

### What a locked talent looks like

- In the cable end window, a locked mode or extra is **grey** and says which talent you
  need. Same as the Easy Sort buttons today.
- Without **Item Cables**, the cable block cannot be crafted, and one placed by someone
  who has the talent keeps working for everyone.
- The game rule `easysort:require_scrolls false` unlocks all of them.

## Tiers (three different blocks, you can see the difference)

| Cable | Items per move | Time between moves | Items per second | Longest line | How to unlock |
|---|---|---|---|---|---|
| Copper item cable | 4 | 1 s | 4 | 8 cables | **Item Cables** talent |
| Gold item cable | 16 | 0.5 s | 32 | 16 cables | **Cable Tier** step 1 |
| Diamond item cable | 64 | 0.25 s | 256 | 32 cables | **Cable Tier** step 2 |

- Cable Speed halves the time between moves for each step (never under 1 tick).
  Cable Stack doubles the items. Both come from what the cable owner learned, also
  in creative mode. (`/easysort talent grant @s all` gives every step.)
- The core recipe: a core in the middle and four ingots round it (copper, gold, diamond).

### The pump (like a redstone repeater)

- A line is at most as long as its Pull end's cable allows (8, 16 or 32 cables).
- A **pump** in the line starts the count again. Reaching the pump costs one cable of
  the run before it; after it the next run is counted from 0.
- It needs no power and has no settings. It joins item cables only, never a chest.
- Needs the **Cable Pump** talent. Recipe: 2 copper item cables, 2 redstone, 1 iron ingot.

### The filter panel

- The **Filter** button in the end window opens the panel in the same window; **Back**
  closes it. Nothing is sent to the server for opening or closing.
- 9 boxes, **Only these / All but these**, and **Exact match** (compares enchantments,
  names and so on, not only the kind of item). Clear empties the boxes.

- Each tier has its own **core**, made at the desk (like the Organiser Core). It costs
  XP and materials every time, with no puzzle. [proposal]
- Core + materials in the crafting table = 8 cables.
- A move happens once a second (see Cable Speed).
- The cable at the **Pull** end decides the speed and length of its line.
- Without Priority, the nearest Push end is filled first.

## How they look (see the artifact)

- Same thin shape as the power cable (a 6/16 block core with arms), so they feel related.
- Each tier has its own colour, and **collar rings** so an item cable never looks like a
  power cable: copper orange, gold yellow, diamond cyan. The power cable stays dark brown.
- A plug where the cable touches a block, like the power cable has today:
  - **Off**: drawn as a plain arm (no cap).
  - **Pull**: a blue plug, arrow pointing out of the block.
  - **Push**: an amber plug, arrow pointing into the block.
- Pull and Push also differ by arrow direction and by lightness, not only by colour.
- Open question: should the cable show small moving marks in the game? It costs more.

## Using it

- Place a cable next to a chest, furnace, barrel and so on.
- **Right-click the end** with an empty hand. A small window opens.
- Choose Off, Pull or Push. Filter, priority and split are there too.
- Furnaces keep their normal side rules (top = input, bottom = output).

## Choices I made for you (change any)

- No power needed.
- Item cables do **not** carry power. Power cables do not carry items. They never join.
- Item cables join chests, furnaces and other item blocks, and also each other.
  Different tiers can join. The cable at the **Pull** end sets the speed and length of its line.
- Blocks from other mods work too, if they accept items the standard way.
- The person who placed the cable is its owner. Creative gets everything.
- Talents belong to the player who uses the end window, not to the cable owner. [proposal]

## Build order

1. Rules and numbers, with tests.
2. The new desk screen (see TALENTS_PLAN.md, section 11). Do it first: the cable
   talents need somewhere to live.
3. The cable blocks, looks, and moving items.
4. The end window, with locked modes and extras.
5. Talents, cores, scrolls, recipes.
6. Book pages, change log, your test list.
7. Robot checks on both games, then you test.
