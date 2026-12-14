Easy Sort is a small, vanilla-feel sorting mod for **Fabric** and **NeoForge**. It adds a few tiny buttons to your chest and inventory screens. One click sorts everything and merges partial stacks. The rest of the game's interface stays as it is.

## Before and after

| Before | After |
|---|---|
| ![Messy chest before sorting](https://raw.githubusercontent.com/imndllnuri/easy-sort/main/media/gallery/02-chest-before.png) | ![Same chest after sorting](https://raw.githubusercontent.com/imndllnuri/easy-sort/main/media/gallery/01-chest-after.png) |
| ![Messy player inventory before sorting](https://raw.githubusercontent.com/imndllnuri/easy-sort/main/media/gallery/04-player-inventory-before.png) | ![Same player inventory after sorting](https://raw.githubusercontent.com/imndllnuri/easy-sort/main/media/gallery/03-player-inventory-after.png) |
| ![Messy shulker box before sorting](https://raw.githubusercontent.com/imndllnuri/easy-sort/main/media/gallery/06-shulker-box-before.png) | ![Same shulker box after sorting](https://raw.githubusercontent.com/imndllnuri/easy-sort/main/media/gallery/05-shulker-box-after.png) |

## What the buttons do

| Button | Name | What it does |
|---|---|---|
| `=` in the title row | Sort | Sorts the open container and merges partial stacks |
| `=` next to "Inventory" | Sort Inventory | Sorts your 27 main inventory slots. Your hotbar, armor and offhand are never touched |
| Star | Favorite Slots | Choose items that stay in their slot. See below |
| Number | Favorite Profile | Switch between five favorite setups. Right-click goes back |
| Up arrow | Quick Stack | Moves items from your inventory and hotbar into the container, but only items the container already has |
| Down arrow | Restock | Fills up the partial stacks you carry, using items from the container. It never gives you new item types |
| Gear | Settings | Choose what to sort by (mod, item ID, count or name) and turn auto-sort on or off |

**Works with:** chests, double chests, trapped chests, barrels, ender chests, placed shulker boxes, and minecarts with chests. The Sort Inventory button is on every screen that shows your inventory.

Your settings are saved on your own computer, so they follow you to every world and server.

## Favorite slots

Keep your sword, food or torches where you want them:

1. Click the **star** next to "Inventory".
2. Click the items that should stay in place. They get a green slot and a small star.
3. Click the star button again to finish.

Sort Inventory, Quick Stack and shift-click into a storage container leave these items alone. You can still pick them up with a normal click. An empty favorite slot shows a faded picture of the item that belongs there.

**They find their way back.** Sort Inventory puts a favorite that is in the wrong place back into its slot, and adds more of the same item until the stack is full. Restock also takes it out of the open container. If something else is in the slot, it moves to a free place in your inventory.

**Five profiles.** Use one for mining, one for building, one for fighting. The **number** button switches to the next one, and then one click on Sort Inventory moves your items into place.

Favorites are saved for each world and server. Needs version 1.6.0 or newer on both the server and your client.

## Auto-sort on close

Turn it on with the gear button, and Easy Sort sorts a chest or other storage **each time you close it**. It never sorts while the chest is open, and hoppers do not trigger it. It is **off** until you turn it on. You need version 1.6.0 or newer on your client.

## Hotkeys

Every button also has its own key: Sort Container, Sort Inventory, Quick Stack, Restock, Favorite Slots, Next Favorite Profile and Sort Settings. **No key is set at the start**, so Easy Sort never takes a key you already use.

Choose your keys in **Options > Controls > Key Binds > Easy Sort**. They work while an inventory or container screen is open.

Versions before 1.5.0 show letters (S, I, Q, R, G) on the buttons and only have keys for the two sort actions.

## Installation

| Loader | You also need |
|---|---|
| Fabric | [Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api) |
| NeoForge | Nothing else |

- **Multiplayer:** install Easy Sort on **both** the server and your client. The server does the sorting.
- **Single player:** just install it like any other mod.
- **Minecraft version:** Fabric and NeoForge files can support different Minecraft versions. Pick the file that matches your loader **and** your game version in the [Files tab](https://www.curseforge.com/minecraft/mc-mods/easy-sort/files/all).
- **Java:** Minecraft 26.1 and newer need Java 25. The official launcher already includes it.

Forge is not supported.

## Help and links

- [Report a bug or suggest a feature](https://github.com/imndllnuri/easy-sort/issues)
- [Source code](https://github.com/imndllnuri/easy-sort)
- [Changelog](https://github.com/imndllnuri/easy-sort/blob/main/CHANGELOG.md)
- [Roadmap](https://github.com/imndllnuri/easy-sort/blob/main/ROADMAP.md)

Easy Sort is open source under the [MIT license](https://github.com/imndllnuri/easy-sort/blob/main/LICENSE). You can use it in any modpack.
