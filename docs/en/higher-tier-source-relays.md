# Higher-tier Source Relays

[中文](../zh/更高级的中转器.md) | **English**

## Introduction

- This mod adds *4* Mekanism tiers of upgrade to each of the *5* Ars Nouveau Source Relays.
- Every tier's relay has **2×** the buffer and transfer rate of the previous tier.
- To get a higher-tier relay, you craft it with an Ars Nouveau Enchanting Apparatus from **4 Source Gems** + **4 matching-tier Mekanism alloys**; crafting the higher tiers costs more source.
- A Source Relay can be converted into the other 4 relays of the same tier without spending any source.

> The **relays added by this mod** can be dismantled by sneak-right-clicking them with any wrench.<br>Mekanism only has three alloys, so the basic relay is upgraded with *Source Gems* and *Archwood Planks*.

> Check the **Tattered Tome** for information on the different relays.

### Values

| Base relay type | Transfer rate | Buffer |
| :--- | :--- | :--- |
| Source Relay | 2k/s | 2k |
| Source Relay: Splitter | 5k/s | - |
| Source Relay: Depositor | 2k/s | 2k |
| Source Relay: Collector | 2k/s | 2k |
| Source Relay: Warper | 5k/s | - |

> Only the values of the basic tier are listed here.

## Integration with Other Mods

### Jade

- The **relays added by this mod** support Jade: the Jade panel clearly shows each relay's transfer rate and buffer capacity.

> **Note**: you may find that *Splitter* relays and *Warper* relays show no internal buffer bar. That is because both of those Ars Nouveau relays take and send source on the spot, so source never enters a buffer. The relays in this mod **fully inherit** the Ars Nouveau logic: for these two relay types source does not enter a buffer. That is why Jade does not draw a source buffer for them.

## Screenshots

### Relay Overview

![Overview of relays](../screenshot/更高等级的中转器.png)

> Relays of different tiers; every tier's stats are *2×* those of the previous tier.

![Relays at work](../screenshot/正在工作的中转器.png)

> Different relays at work.

---

### Jade

![Jade: Source Relay](../screenshot/Jade_精英魔源中转器_en.png)

> A source relay that shows both its buffer and its transfer rate.

![Jade: Warper Source Relay](../screenshot/Jade_终极折跃型魔源中转器_en.png)

> A source relay that shows only its transfer rate: the Warper.

---

### JEI

![Source Relay upgrade](../screenshot/JEI_魔源中转器升级_en.png)

> The Elite Source Relay recipe in JEI.

![Depositor Source Relay upgrade](../screenshot/JEI_存放型魔源中转器_en.png)

> An Advanced Source Relay: Depositor can be upgraded from a lower-tier Depositor relay, or converted from a Source Relay of the same tier.