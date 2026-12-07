# Mekars

[中文](README.md) | **English**

An Ars Nouveau and Mekanism addon that adds Mekanism-style machines to Ars Nouveau.

## Documentation

- [Higher-tier Source Jars](docs/zh/更高级的魔源罐.md)
- [Higher-tier Source Relays](docs/zh/更高级的中转器.md)
- [Source Generator](docs/zh/魔源发电机.md)
- [Source Imbuement Machine](docs/zh/魔源灌注机&魔源灌注工厂.md)
- [Source Refiner](docs/zh/魔源提炼机&魔源提炼工厂.md)
- [Source Enchanting Room](docs/zh/魔源附魔室&魔源附魔工厂.md)
- [Drygmy Simulator](docs/zh/德格米模拟仓&德格米模拟工厂.md)

The documentation is currently available in Chinese only.

## Contents

### Machines

- The four machines marked *factory* also come in **basic / advanced / elite / ultimate** factory versions.

| Machine | What it does |
| :--- | :--- |
| Source Imbuement Machine | Runs Ars Nouveau imbuement recipes using power and Source. *Factory* |
| Source Refiner | Refines Source Gems, Source Gem Blocks and Enriched Source Gems into Source. *Factory* |
| Source Enchanting Room | A machine that runs Ars Nouveau Enchanting Apparatus recipes using power and Source. *Factory* |
| Drygmy Simulator | Insert a mob jar to produce loot under Drygmy rules, consuming Source and power. *Factory* |
| Source Generator | Generates power from Source, converting it into FE |

### Storage and transport

| Block | Notes |
| :--- | :--- |
| Source Jar (4 tiers) | 40,000 / 160,000 / 640,000 / 2,560,000 Source; behaves exactly like Ars Nouveau's Source Jar |
| Source Relay (4 tiers × 5 kinds) | Relay, Splitter, Depositor, Collector and Warper; transfer rate scales with tier |

Machines use Mekanism's side configuration, redstone control, upgrade path and factory layout.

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

The jar lands in `build/libs/`. The Ars Nouveau and Mekanism jars go into `libs/` and are compiled
against with `compileOnly`; they are never bundled into this mod's jar.

## Third-party assets

The block textures under `src/main/resources/assets/mekars/textures/block/source_*` are recolored
from Ars Nouveau textures and are used **with the author's permission**. Copyright in them remains
with the Ars Nouveau authors; they are **not** covered by this project's MIT license.

Some block models reference Ars Nouveau models as a `parent`; no model files are copied or
redistributed.

See [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md) for the exact scope, the terms, and a copy of
the permission itself.

## License

This project is released under the MIT license — see [LICENSE](LICENSE).

The MIT license does **not** cover the third-party assets described above: the 24 Ars
Nouveau-derived textures remain the property of the Ars Nouveau authors. The exact scope, the
terms of use and the permission itself are recorded in
[THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md), which governs those files.

This is an independent third-party addon and is not affiliated with the official Mekanism or
Ars Nouveau projects.

## Credits

- **Ars Nouveau** — Bailey Hollingsworth and contributors · [baileyholl/Ars-Nouveau](https://github.com/baileyholl/Ars-Nouveau)
- **Mekanism** — Aidan C. Brady and contributors · [mekanism/Mekanism](https://github.com/mekanism/Mekanism)
- **Development assistance** — DeepSeek (AI), used for implementation and code review

> Most of this mod was implemented by AI, so it **will not** be published on CurseForge or Modrinth.