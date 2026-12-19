# Configuration

## In the game
- **NeoForge:** Mods > Easy Sort > Config.
- **Fabric:** install the optional Mod Menu mod. Then Mods > Easy Sort > the config button.
- Or open any chest, press the Easy Sort **Settings** button.

The window has your personal settings (sort key, auto-sort, timer) and a **Gameplay numbers...** button.

## Gameplay numbers
They are saved in `config/easy-sort-gameplay.json`. You can edit the file too.

| Group | What you can change |
|---|---|
| Item cables | Items per move, ticks between moves and longest line, for copper, gold and diamond |
| Power cables | RF per tick for each tier |
| Generators | Base RF per tick, burn speed and stored RF for each tier |
| Organiser | Stored RF, RF per stack, stacks per second, linked chests, link range |
| Inventory help | Find range, glow seconds |
| Auto-compact | Crafts per pass |

Every value is checked. A number that is too big or too small is moved into a safe range. A broken file falls back to the defaults.

## Servers
A dedicated server reads its own `config/easy-sort-gameplay.json`, so the server owner sets the rules. Restart the server after editing the file. In single player, Save in the window works at once.
Item tooltips show the numbers of the player's own file, so keep the files the same on server and clients.
