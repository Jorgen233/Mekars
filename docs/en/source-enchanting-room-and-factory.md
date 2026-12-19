# Source Enchanting Room & Source Enchanting Factory

[中文](../zh/魔源附魔室&魔源附魔工厂.md) | **English**

## Source Enchanting Room

Go to [Source Enchanting Factory](#source-enchanting-factory)

### Introduction

- The Source Enchanting Room is a machine that runs Ars Nouveau Enchanting Apparatus recipes using FE.
- With the default configuration the machine takes **400 game ticks (20 seconds)** to finish one enchanting operation (about twice as long as Ars Nouveau). It uses 80 FE per game tick.
- Some recipes need source; when there is not enough source, the machine will not craft the corresponding enchanting recipe.

### Special Mechanics

- Apart from the output slots, every slot in the Source Enchanting Room has a capacity of **1**.
- Unlike the other machines, the Source Enchanting Room **does not accept** items such as Source Gems that can be turned into source directly; source can only be supplied through a **Source Jar**, a **relay** or another means.

#### Source Buffer Stacking

- Some recipes need far more source than the machine's source buffer holds (the Ultimate relay upgrade this mod provides, for example). Put a source jar of any tier into the machine's **source jar slot** and the machine's source buffer cap grows by the capacity of the jar you put in.
- When you take the source jar out of the source jar slot, the overflowing source is collected back into the jar, so nothing is wasted.
- Put a Creative Source Jar in and the machine's buffer is locked at **2.1G**.

> **Note**: when you replace a larger source jar with a smaller one, the overflowing source is **discarded outright**.

#### Enchanting Lock

Turn it on or off with the lock tab in the bottom-left corner of the GUI. It is **on** by default.

##### On

- Once an item is placed in the **center slot**, the whole enchanting unit locks. The word "Locked" appears.
- A locked enchanting unit **no longer accepts** any external automation input, but you can still open the UI and **move items in and out by hand**.
- When the craft finishes, or when the item in the center slot is taken out by hand, the enchanting unit unlocks.

##### Off

- The machine no longer locks the unit when an item is placed in the center slot; instead, a button to set the number of active pedestal slots appears.
- With locking off, the **center slot** moves from the *Extra* channel into the *Input* channel (its border changes from yellow to red); the *Extra* face in the side configuration stops working until the machine's locking mechanic is turned back on.

### Screenshots

#### Preview

![Source Enchanting Room](../screenshot/魔源附魔室.png)
![Source Enchanting Room at work](../screenshot/工作中的魔源附魔室.png)

> *The Source Enchanting Room* and *a source enchanting room at work*.

#### Interface Design

![Source Enchanting Room UI](../screenshot/UI_魔源附魔室_en.png)

> The UI of the Source Enchanting Room; put a source jar into the source jar slot on the left to raise the machine's source buffer cap;<br>put the pedestal items into the pedestal slots (red border);<br>put the recipe's center item into the center slot (yellow border);<br>the result is created in the output slots (blue border).

> Use the lock tab in the bottom-left corner to turn the machine's locking on or off.

#### Lock Mechanism

![Source Enchanting Room lock UI](../screenshot/UI_魔源附魔室（锁定）_en.png)

> A locked source enchanting unit; the unit no longer accepts external automation input.

![Source Enchanting Room UI at work](../screenshot/UI_工作中的附魔室_en.png)

> An enchanting unit that is crafting *Arcanist's Treads*.<br>This enchanting unit has locking turned off, and the number of active pedestal slots is limited to 4.

---

## Source Enchanting Factory

Go to [Source Enchanting Room](#source-enchanting-room)

### Introduction

- Like the other Mekanism factories, the Source Enchanting Room has 4 tiers of factory upgrade.
- Use an Installer to upgrade the machine, or upgrade it to the matching tier on a crafting table.
- Depending on its tier, a factory has 3, 5, 7 or 9 parallel enchanting units, and each enchanting unit keeps its own lock.

### Known Limitations

- In a small window or with a larger GUI scale, the GUI of **every factory tier** is cut off. (A new GUI design is **not planned** for the near future; please adjust the GUI scale for a correct display — thank you for your understanding.)
- At startup the mod scans the whole recipe list and filters it by parent class; if an addon's recipes are not built that way, the machine will not include them.
- If a recipe's pedestal items **exceed 8**, the machine will not include it either.

### Screenshots

#### Preview

![Source Enchanting Factory](../screenshot/魔源附魔工厂.png)

> The four tiers of source enchanting factories.

![Advanced Source Enchanting Factory at work](../screenshot/正在工作的附魔工厂.png)

> An Advanced Source Enchanting Factory at work.

#### Interface Design

![Advanced Source Enchanting Factory](../screenshot/UI_高级附魔工厂_en.png)

> An Advanced Source Enchanting Factory has 5 enchanting units stacked vertically.

#### Known Limitations

![Factory beyond the screen](../screenshot/UI_超出画面的终极附魔工厂_en.png)

> This is the Ultimate Source Enchanting Factory in a small window; it **overflows the screen** on all four sides.<br>Factories of the other tiers overflow at the top and bottom.

---

## Integration with Other Mods

### JEI

- The mod creates Mekanism-style JEI recipe entries for the Source Enchanting Room.
- The mod merges the 3 categories of the original Ars Nouveau Enchanting Apparatus recipes into one, and the **From** field in the bottom-right corner shows which category a recipe belongs to.
- The mod adds armor tier and enchanted book descriptions to the JEI recipe pages.

### Jade

- A count of the recipes currently in progress is added to the bottom of the Jade overlay.

### Screenshots

#### JEI

![Enchanted book recipe](../screenshot/JEI_附魔室附魔书配方_en.png)

> The recipe lookup page for the enchanted book.

![Armor upgrade recipe](../screenshot/JEI_附魔室盔甲升级_en.png)

> The recipe lookup page for magic armor upgrades.

![Addon armor upgrade recipe](../screenshot/JEI_附魔室附属模组盔甲升级_en.png)

> The recipe lookup page for *Aethermancer's Leggings* from Ars Elemental.<br>Move the mouse over the source bar to check the source cost.