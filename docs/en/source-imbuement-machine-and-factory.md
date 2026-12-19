# Source Imbuement Machine & Source Imbuement Factory

[中文](../zh/魔源灌注机&魔源灌注工厂.md) | **English**

## Source Imbuement Machine

Go to [Source Imbuement Factory](#source-imbuement-factory)

### Introduction

- The Source Imbuement Machine is a machine that runs Ars Nouveau Imbuement Chamber recipes using source and FE.
- With the default configuration the machine takes **200 game ticks (10 seconds)** to finish one imbuement operation (about twice as long as Ars Nouveau). It uses 80 FE per game tick.

### Special Mechanics

- To use the Source Imbuement Machine you must first pick the current imbuement recipe. The machine cannot work unless a recipe has been set in advance.
- You pick a recipe from a second-level window that opens when you click the recipe-selection tab. Once a recipe is chosen, the machine opens the pedestal slots needed for the recipe's pedestal items. Place the pedestal items correctly and the machine starts working. Pedestal slots take no part in automation input or output.

### Screenshots

#### Preview

![Source Imbuement Machine](../screenshot/魔源灌注机.png)
![Source Imbuement Machine at work](../screenshot/工作中的魔源灌注机.png)

> *The Source Imbuement Machine* and *a source imbuement machine at work*.

#### Interface Design

![Imbuement machine with no recipe selected](../screenshot/UI_未选择配方的灌注机_en.png)

> The imbuement machine has no recipe selected, so the machine shows a warning.

![Recipe selection window](../screenshot/UI_选择配方窗口_en.png)

> A recipe-selection window that includes *Ars Elemental* recipes.<br>Because some recipes share the same output (for example *Lapis Lazuli* and *Amethyst* can both make *Source Gems*), we draw the ingredients in the bottom-right corner of the output to make picking easier.<br>Hover the mouse over the output to see the recipe's full details.

![Conjuration Essence recipe](../screenshot/UI_召唤之精华_en.png)

> After a recipe is selected (here *Conjuration Essence*), the matching pedestal slots appear; a Starbuncle Charm has already been placed in the image.

![Huge recipe list](../screenshot/UI_灌注机配方测试_en.png)

> 200 recipes generated in bulk through the *KubeJS* mod. Recipes beyond a single page can be reached with the paging buttons below.

> **Note**: a recipe search feature will not be added, because normal play should never produce this many recipes.

---

## Source Imbuement Factory

Go to [Source Imbuement Machine](#source-imbuement-machine)

### Introduction

- Like the other Mekanism factories, the Source Imbuement Machine has 4 tiers of factory upgrade.
- Use an Installer to upgrade the machine, or upgrade it to the matching tier on a crafting table.
- Depending on its tier, a factory has 3, 5, 7 or 9 parallel imbuement units, and all imbuement units share one recipe.

> **Note**: sharing one recipe means you **cannot** upgrade the factory to handle several recipes at once; upgrading the machine only increases how many copies of the same recipe it handles in parallel.

### Known Limitations

- If an imbuement recipe needs **more than 8** pedestal slots, the machine will not include that recipe.

### Screenshots

#### Preview

![Source Imbuement Factory](../screenshot/魔源灌注工厂.png)

> The four tiers of source imbuement factories.

![Basic Source Imbuement Factory at work](../screenshot/正在工作的灌注工厂.png)

> A Basic Source Imbuement Factory at work.

![Source Imbuement Factory producing Manipulation Essence](../screenshot/UI_生产操纵之精华的灌注工厂_en.png)

> An Ultimate Source Imbuement Factory imbuing Manipulation Essence in bulk.

---

## Integration with Other Mods

### JEI

- The mod adds Mekanism-style JEI recipe entries for the Source Imbuement Machine.

![Air Essence example in JEI](../screenshot/JEI_气之精华_en.png)

> A recipe example in JEI (Air Essence).