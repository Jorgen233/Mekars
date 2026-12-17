# Automation

[中文](../zh/自动化.md) | **English**

## Relays

- Every machine in this mod can be used together with relays.
- When a machine acts as the input/output device of a relay, it is **not affected by its side configuration**.

## Between Machines

- Configure source in the side configuration so a machine can accept/send source on a single face.

> For example: with the right setup, *the Source Converter* can output source directly to an adjacent *Source Imbuement Machine*.

## Other Mods

- [Advanced AE](#advanced-ae)
- [Ars Énergistique](#ars-énergistique)

> Automation is not limited to the mods in this list.<br>
> For example: with a properly designed mixed belt — different ingredients laid out in order on one belt — you can automate the Enchanting Apparatus in the Create mod; we will not go into more detail here.

### Advanced AE

- *Advanced Pattern Providers* make it easy to push Source Gems, Enriched Source Gems or Source Gem Blocks into a machine through a specific face.
- Together with the locking mechanism of the Source Enchanting Room, *Advanced Pattern Providers* make the enchanting factory's automation requests very easy to fulfil.

---

### Ars Énergistique

- The Ars Énergistique mod can store source in the AE network, which in turn allows source to be written directly into patterns.
- Writing source directly no longer needs an Advanced Pattern Provider. Use the correct machine side configuration to make sure the machine properly accepts the source supplied by the pattern provider.

> **Note**: auto-filled patterns do not contain source; you need to drag source into the pattern by hand and set an appropriate amount.<br>
> Source favorited in JEI is shown as a transparent **"Wrapped Generic Stack"**; drag that one when writing a pattern.<br>
> ~~But if it has come to this, why not just let source enter the machine passively?~~
