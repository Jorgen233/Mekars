# Source Refiner & Source Refiner Factory

[中文](../zh/魔源提炼机&魔源提炼工厂.md) | **English**

## Source Refiner

Go to [Source Refiner Factory](#source-refiner-factory)

### Introduction

- The Source Refiner consumes FE to extract the source out of *Source Gems*, *Source Gem Blocks* and *Enriched Source Gems*.
- With the default configuration the machine takes **100 game ticks (5 seconds)** to finish one refining operation. It uses 80 FE per game tick.

### Special Mechanics

- The Source Refiner integrates the methods the *Volcanic Sourcelink* and the *Mycelial Sourcelink* use to produce source, so it can extract source from burnable items and food.
- If the refined item leaves something behind (for example *Lava Bucket* -> *Empty Bucket*), the leftover stays in the main input slot. (**Note**: if an item yields 2 or more leftover items, there is nowhere to put them, so the machine **will not work**)

> Source calculations strictly follow the Ars Nouveau logic. If Ars Nouveau updates its source calculation method, this mod's results may lag behind.

### Screenshots

#### Preview

![Source Refiner](../screenshot/魔源提炼机.png)
![Source Refiner at work](../screenshot/工作中的魔源提炼机.png)

> *The Source Refiner* and *a source refiner at work*.

#### Interface Design

![Source Refiner UI](../screenshot/UI_魔源提炼机_en.png)

> A refiner that is extracting source from *Enriched Source Gems*.

### JEI

![Volcanic Sourcelink recipes merged](../screenshot/JEI_火山魔源整合_en.png)

> Recipes from the *Volcanic Sourcelink*. Items with the same tag have been collapsed to keep the recipe page from getting too large.

![Mycelial Sourcelink recipes merged](../screenshot/JEI_菌丝魔源整合_en.png)

> Recipes from the *Mycelial Sourcelink*.

## Source Refiner Factory

Go to [Source Refiner](#source-refiner)

### Introduction

- Like the other Mekanism factories, the Source Refiner has 4 tiers of factory upgrade.
- Use an Installer to upgrade the machine, or upgrade it to the matching tier on a crafting table.
- Depending on its tier, a factory has 3, 5, 7 or 9 parallel refining units, and each tier gives a single refining unit an output buffer 10k larger than the tier below it.

### Screenshots

#### Preview

![Source Refiner Factory](../screenshot/魔源提炼工厂.png)

> The four tiers of source refiner factories.

![Source Refiner Factory at work](../screenshot/工作中的终极魔源提炼工厂.png)

> An Ultimate Source Refiner Factory at work.