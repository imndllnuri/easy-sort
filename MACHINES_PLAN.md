# Magic chest and Organiser plan (steps 1-3 built, not released)

One difference from section 4: our cables carry our generator's power. They do not
carry power from another mod's generator. Other mods' cables can feed the Organiser.

**[agreed]** = you said yes. **[proposal]** = my idea, please check.

## The big picture

```
 coal -> [Generator] --cable-- [Organiser] ~~links~~ [chest] [chest] [chest]

 you  -> [Magic chest] ~~sends items~~> nearby chests
```

- **Magic chest** = a mail box. You drop items in, it delivers them.
- **Organiser** = a tidy helper. It puts the same item together in one chest.
- **Generator** = the engine. It burns coal and makes power (RF).

## 1. Talents and items

| Talent | What you get |
|---|---|
| Magic Tricks | You can make a **Magic Core** at the desk [agreed] |
| Organiser | You can make an **Organiser Core** at the desk [agreed] |
| Chest Size (upgrade, 2 steps) | Magic chest holds more |
| Chest Reach (upgrade, 3 steps) | Magic chest reaches more blocks [agreed] |

- A Core costs XP and materials **every time**, so you can build many. [agreed]
- Making a Core has **no puzzle**. The puzzle was for learning. [proposal]
- These talents use **no active slot**. A machine never stops because you swapped
  talents. [proposal]
- The desk tree gets a new layout with a **Magic** and a **Machines** column.

| Thing | XP levels | Materials [proposal] |
|---|---|---|
| Learn Magic Tricks | 15 | 4 gold, 2 amethyst shards, 1 paper |
| Magic Core | 5 | 1 ender pearl, 4 lapis |
| Learn Organiser | 20 | 4 iron, 4 redstone, 1 paper |
| Organiser Core | 5 | 4 iron, 2 redstone, 1 comparator |

Crafting table: **Core + chest = Magic chest**. **Core + iron + hopper =
Organiser**. [proposal]

## 2. Magic chest

- You put items in. It sends each one to a nearby chest that **already has** that
  item. [agreed: sends to nearby chests]
- Items with no home stay inside the magic chest.
- No linking and no power. It is magic. [proposal]
- Upgrades belong to the **player who placed it**. [proposal]

| Upgrade | Start | Step 1 | Step 2 | Step 3 |
|---|---|---|---|---|
| Size (slots) | 27 | 54 | 108 (two pages) | - |
| Reach (blocks) | 8 | 16 | 24 | 32 |

Server note: it can **add** items to another player's chest in range. It can never
take from it.

## 3. Organiser

- It only works with **linked chests**. [agreed]
- Link: press "Add chests" in its window, then right-click each chest. [proposal]
- Rule: the chest that already has the **most** of an item gets all of it.
- Only fully equal items are joined (same name, same enchantments).
- If that chest is full, the rest stays where it is.
- Up to 16 chests, within 16 blocks. [proposal]
- Each moved stack costs **100 RF**. No power, no work. [proposal]

```
+-- Organiser ------------------------+
| Power [########------] 6,400 / 10k  |
| Working: [ON]                       |
| Linked chests: 5 / 16  [Add] [Clear]|
| Leave alone: [ ][ ][ ][ ][ ]        |  <- ghost item filter
+-------------------------------------+
```

## 4. Power

| Part | Rule [proposal] |
|---|---|
| Generator fuel | Coal or charcoal |
| Output | 20 RF per tick for 1600 ticks = 32,000 RF per coal |
| One coal moves | 320 stacks |
| Generator storage | 10,000 RF |
| Cable | Carries up to 200 RF per tick [agreed: cables] |

- A generator or cable is crafted normally. No talent needed. [proposal]
- Power from other mods works too: NeoForge has it built in. Fabric uses Team
  Reborn Energy 5.0.0, packed inside our mod. Checked: it compiles and loads on
  26.3.

## 5. Build order

| Step | What | You can test |
|---|---|---|
| 1 | Generator, cable, power | Burn coal, see the bar fill |
| 2 | Organiser | Link 3 chests, watch items join |
| 3 | Magic Tricks, Magic chest, upgrades | Drop items, they move to chests |

Each step: Fabric and NeoForge, tested, committed. Auto-compact (TALENTS_PLAN.md,
section 7c) comes after, and can reuse the chest code.
