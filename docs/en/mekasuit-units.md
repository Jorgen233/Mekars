# MekaSuit Units

[中文](../zh/MekaSuit单元.md) | **English**

## Introduction

- This mod adds **4** module units that can be installed in the *MekaSuit*: the *Mana Boost Unit*, *Mana Regen Unit*, *Spell Fiber Unit* and *Fiber Upgrade Unit*.
- Once the *Spell Fiber Unit* is installed, you can use the *Alteration Table* to apply threads to the *MekaSuit*.
- Installing the *Fiber Upgrade Unit* raises the suit's thread slot level caps.

| Module | Effect | Max per Piece | Notes |
| :--- | :--- | :--- | :--- |
| Mana Boost Unit | Each *Mana Boost Unit* increases the player's maximum mana by 40 | 3 | Configurable, range 1-8 |
| Mana Regen Unit | Each *Mana Regen Unit* increases the player's mana regeneration by 1 | 4 | Configurable, range 1-8 |
| Spell Fiber Unit | Adds thread slots to *MekaSuit* | 1 | Each armor piece's thread slot levels and count can be configured independently |
| Fiber Upgrade Unit | Each *Fiber Upgrade Unit* raises the level cap of each *MekaSuit* thread slot by 1 | ~ | Limited by the current piece's maximum thread slot level |

### Examples

#### MekaSuit Bodyarmor

| Fiber Upgrade Units Installed | Thread Slot Levels |
| :--- | :--- |
| 0 | 1/1/1 |
| 1 | 2/2/1 |
| 2 | 3/2/1 |

#### MekaSuit Boots

| Fiber Upgrade Units Installed | Thread Slot Levels |
| :--- | :--- |
| 0 | 1/1/1 |
| 1 | 2/2/1 |
| - (Boots have a maximum thread slot level of 2, so at most 1 can be installed) | - |

> The default *MekaSuit* configuration is taken from the thread slot configuration of the **Arcanist's set**.

### Configuration

- **Cannot be configured**: the mana increase per *Mana Boost Unit* and the regeneration increase per *Mana Regen Unit*.
- The install limit of the two units above can be configured freely (range 1-8).
- Each armor piece's thread slot count and level cap can be configured freely (count 1-3, level 1-10).

> **Note**: Each armor piece's thread slot configuration is a list of integers, so the values can be set to anything and in any order.<br>The mod **discards** entries with a level of 0 or lower when reading the configuration, and entries above 10 are clamped to 10. Finally, the list is sorted in descending order and the three largest values are taken as the final levels.<br>If the list is empty or set entirely to 0, that armor piece will not provide any thread slots even with the *Spell Fiber Unit* installed.

## Screenshots

### Module Units

![4 module units](../screenshot/UI_4个模块单元.png)

> The 4 module units added by this mod.

### Armor Modification

![MekaSuit Bodyarmor on an Alteration Table](../screenshot/改衣台上的meka胸甲.png)

> *MekaSuit Bodyarmor* placed on an *Alteration Table*, with the *Undying* and *Magic Capacity* threads applied.

![MekaSuit Pants in a Modification Station](../screenshot/UI_改造站内的Meka护腿.png)

> *MekaSuit Pants* placed inside a *Modification Station*, with all four modules installed.

---

### Thread of Kindling

![Cow ignited by Thread of Kindling](../screenshot/薪火之纤维.png)

> The poor cow, set on fire by *Thread of Kindling*.
