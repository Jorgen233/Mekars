# Drygmy Simulator & Drygmy Simulation Factory

[中文](../zh/德格米模拟仓&德格米模拟工厂.md) | **English**

## Drygmy Simulator

Go to [Drygmy Simulation Factory](#drygmy-simulation-factory)

### Introduction

- The Drygmy Simulator is a machine that spends source and FE to try to produce the loot of the creature in a Containment Jar.
- With the default configuration the machine produces loot once every **1200 game ticks (60 seconds)**. It uses 256 FE per game tick, and each loot drop costs 1,000 source.

### Special Mechanics

- The machine still simulates while it is short of source, but it only produces loot once there is enough source.
- The machine has an **NBT toggle**: click the NBT tab at the bottom-left of the UI to **allow** or **forbid** the simulator from producing items that carry NBT.
- For an empty Containment Jar, or for a creature that Ars Nouveau marks as blacklisted for the drygmy (an Iron Golem, for example), the simulation unit will not start.

> **Note**: when the simulator's output slots cannot hold the results, the simulation **does not stop**; the machine keeps spending FE and source, and the simulated results are discarded outright.

### Screenshots

#### Preview

![Drygmy Simulator](../screenshot/德格米模拟仓.png)
![Drygmy Simulator at work](../screenshot/工作中的德格米模拟仓.png)

> *The Drygmy Simulator* and *a drygmy simulator at work*.

---

#### Interface Style

![Drygmy Simulator UI](../screenshot/UI_德格米模拟仓_en.png)

> The simulator's UI; click the NBT tab at the bottom-left to turn the machine's NBT item output on or off.

---

## Drygmy Simulation Factory

Go to [Drygmy Simulator](#drygmy-simulator)

### Introduction

- Like the other Mekanism factories, the Drygmy Simulator has 4 tiers of factory upgrade.
- Use an Installer to upgrade the machine, or upgrade it to the matching tier on a crafting table.
- Depending on its tier, a factory has 3, 5, 7 or 9 parallel simulation units, and all simulation units share one set of output slots.

> **Note**: the simulation units inside one factory are **independent of each other** — putting in several Containment Jars of the same creature only gets you the amount of loot that each simulation unit simulates independently.

### Known Limitations

- In a small window or with a larger GUI scale, the GUI of the *Ultimate Drygmy Simulation Factory* may be cut off. (A new GUI design is **not planned** for the near future; please adjust the GUI scale for a correct display — thank you for your understanding.)

### Screenshots

#### Preview

![Drygmy Simulation Factory](../screenshot/德格米模拟工厂.png)

> The four tiers of drygmy simulation factories.

![Elite Drygmy Simulation Factory at work](../screenshot/正在工作的德格米工厂.png)

> An Elite Drygmy Simulation Factory at work.

#### Interface Style

![Basic Drygmy Simulation Factory](../screenshot/UI_基础德格米工厂_en.png)
![Ultimate Drygmy Simulation Factory](../screenshot/UI_终极德格米工厂_en.png)

> *A Basic Drygmy Simulation Factory with the NBT tab closed* and *an Ultimate Drygmy Simulation Factory with the NBT tab open*.

#### Work Panel

![Ultimate Drygmy Simulation Factory with full output](../screenshot/UI_满输出的终极德格米工厂_en.png)

> Even when the output slots have no room left, the factory keeps spending source and FE to simulate. The results are discarded.

![Ultimate Drygmy Simulation Factory with NBT](../screenshot/UI_带NBT的终极德格米工厂_en.png)

> A simulation factory with NBT output enabled, producing Tidal Claws in all kinds of colors.

#### Known Limitations

![Factory beyond the screen](../screenshot/UI_小窗口下的终极德格米模拟工厂_en.png)

> This is the Ultimate Drygmy Simulation Factory in a small window; the tabs on its left and right have already gone partly off-screen.