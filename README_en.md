# Mekars

[中文](README.md) | **English**

An Ars Nouveau and Mekanism addon that adds Mekanism-style machines to Ars Nouveau.

![Mod overview](docs/screenshot/模组总览.png)

## Documentation

- [Higher-tier Source Jars](docs/en/higher-tier-source-jars.md)
- [Higher-tier Source Relays](docs/en/higher-tier-source-relays.md)
- [Items Added](docs/en/items-added.md)
- [Source Generator](docs/en/source-generator.md)
- [Source Imbuement Machine & Source Imbuement Factory](docs/en/source-imbuement-machine-and-factory.md)
- [Source Refiner & Source Refiner Factory](docs/en/source-refiner-and-factory.md)
- [Source Enchanting Room & Source Enchanting Factory](docs/en/source-enchanting-room-and-factory.md)
- [Drygmy Simulator & Drygmy Simulation Factory](docs/en/drygmy-simulator-and-factory.md)
- [Automation](docs/en/automation.md)
- [Source Pipe](docs/en/source-pipe.md)
- [MekaSuit Units](docs/en/mekasuit-units.md)

## Contents

### Machines

| Machine | What it does |
| :--- | :--- |
| Source Imbuement Machine | Runs Ars Nouveau imbuement recipes using power and source. *Factory* |
| Source Refiner | Refines Source Gems, Source Gem Blocks and Enriched Source Gems into source. *Factory* |
| Source Enchanting Room | A machine that runs Ars Nouveau Enchanting Apparatus recipes using power and source. *Factory* |
| Drygmy Simulator | Insert a Containment Jar to produce loot under drygmy rules, consuming source and power. *Factory* |
| Source Generator | Generates power from source, converting it into FE |

> The four machines marked *factory* also come in **Basic / Advanced / Elite / Ultimate** factory versions.

### Storage and Transport

| Block | Notes |
| :--- | :--- |
| Source Jar (4 tiers) | 40,000 / 160,000 / 640,000 / 2,560,000 source; behaves exactly like Ars Nouveau's Source Jar |
| Source Relay (4 tiers × 5 kinds) | Relay, Splitter, Depositor, Collector and Warper; transfer rate scales with tier |
| Source Pipe (4 tiers) | 1k / 2k / 4k / 8k source; pull rate 50 / 100 / 200 / 400 per game tick |

> Machines use Mekanism's side configuration, redstone control, upgrade path and factory layout.

### MekaSuit Units

| Module | Effect |
| :--- | :--- |
| Mana Boost Unit | Each *Mana Boost Unit* increases the player's maximum mana by 40 |
| Mana Regen Unit | Each *Mana Regen Unit* increases the player's mana regeneration by 1 |
| Spell Fiber Unit | Adds thread slots to *MekaSuit* |
| Fiber Upgrade Unit | Each *Fiber Upgrade Unit* raises each *MekaSuit* thread slot's level cap by 1 |

## Requirements

| Requirement | Version |
| :--- | :--- |
| Minecraft | 1.21.1 |
| NeoForge | 21.1.x |
| Ars Nouveau | 5.13.0 or newer |
| GeckoLib | 4.9 or newer |
| Mekanism | 10.7.19 or newer |

## Building

```bash
./gradlew build
```

## License and Third-Party Assets

This project is released under the MIT license, see [LICENSE](LICENSE). The 24 block textures
recolored from Ars Nouveau are used with the author's permission and are not covered by the MIT
license; copyright remains with the Ars Nouveau authors. See
[THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md) for the file list and permission record.

This is an independent third-party addon and is not affiliated with the official Mekanism or
Ars Nouveau projects.

## Credits

- **Ars Nouveau** — Bailey Hollingsworth and contributors · [baileyholl/Ars-Nouveau](https://github.com/baileyholl/Ars-Nouveau)
- **Mekanism** — Aidan C. Brady and contributors · [mekanism/Mekanism](https://github.com/mekanism/Mekanism)
- **Mekanism texture redraw** — Leung/良 [GCores/Leung良](https://www.gcores.com/users/710628/talks)
- **Development assistance** — DeepSeek (AI), took part in implementation and code review
