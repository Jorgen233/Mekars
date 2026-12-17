# Source Converter & Source Converter Factory

[中文](../zh/魔源转化机&魔源转化工厂.md) | **English**

## Source Converter

Go to [Source Converter Factory](#source-converter-factory)

### Introduction

- The Source Converter consumes FE to convert *Source Gems*, *Source Gem Blocks* and *Enriched Source Gems* into source.
- With the default configuration the machine takes **100 game ticks (5 seconds)** to finish one conversion operation. It uses 80 FE per game tick.

### Special Mechanics

- The Source Converter integrates the methods the *Volcanic Sourcelink* and the *Mycelial Sourcelink* use to produce source, so it can convert burnable items and food into source.
- If the converted item leaves something behind (for example *Lava Bucket* -> *Empty Bucket*), the leftover stays in the input slot. (**Note**: if an item yields 2 or more leftover items, there is nowhere to put them, so the machine **will not work**)

> Source calculations strictly follow the Ars Nouveau logic. If Ars Nouveau updates its source calculation method, this mod's results may lag behind.

### Screenshots

#### Preview

![Source Converter](../screenshot/魔源转化机.png)
![Source Converter at work](../screenshot/工作中的魔源转化机.png)

> *The Source Converter* and *a source converter at work*.

#### Interface Design

![Source Converter UI](../screenshot/UI_魔源转化机.png)

> A converter turning *Enriched Source Gems* into source.

### JEI

![Volcanic Sourcelink recipes merged](../screenshot/JEI_火山魔源整合.png)

> Recipes from the *Volcanic Sourcelink*. Items with the same tag have been collapsed to keep the recipe page from getting too large.

![Mycelial Sourcelink recipes merged](../screenshot/JEI_菌丝魔源整合.png)

> Recipes from the *Mycelial Sourcelink*.

## Source Converter Factory

Go to [Source Converter](#source-converter)

### Introduction

- Like the other Mekanism factories, the Source Converter has 4 tiers of factory upgrade.
- Use an Installer to upgrade the machine, or upgrade it to the matching tier on a crafting table.
- Depending on its tier, a factory has 3, 5, 7 or 9 parallel conversion units, and each tier gives a single conversion unit an output buffer 10k larger than the tier below it.

### Screenshots

#### Preview

![Source Converter Factory](../screenshot/魔源转化工厂.png)

> The four tiers of source converter factories.

![Source Converter Factory at work](../screenshot/工作中的终极魔源转化工厂.png)

> An Ultimate Source Converter Factory at work.
