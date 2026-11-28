# Third-Party Notices

Except for the assets listed in section 2, everything in this project — source code,
original textures, models and data files — is licensed under the MIT License (see
[`LICENSE`](LICENSE)).

**Exception:** the 24 textures in section 2 are recolored from Ars Nouveau. Copyright in them
remains with the Ars Nouveau authors, and they are used here under explicit permission. They
are **not** covered by this project's MIT license.

## 1. Permission

| Field | Details |
|:---|:---|
| Asset author | Bailey Hollingsworth ([GitHub `baileyholl`](https://github.com/baileyholl)) and Ars Nouveau contributors |
| Original project | [Ars Nouveau](https://github.com/baileyholl/Ars-Nouveau) — all assets, including textures and models, are [All Rights Reserved](https://github.com/baileyholl/Ars-Nouveau/blob/main/license.txt); redistribution or modification requires the author's explicit permission |
| Date granted | 2026-11-28 |
| Reply | "yep not a problem" |
| Location | Ars Nouveau Discord — `addonchats` / `General & Development Help` ([message](https://discord.com/channels/743298050222587978/1019655534900678737/1576061424093102081)) |
| Scope | The 24 recolored textures listed in section 2, used only in this mod (`mekars`) |

The scope above is the scope of the request summarized in the appendix. The reply accepted that
request as written.

## 2. Assets covered

Each file below is a recolor of the corresponding Ars Nouveau block texture, taken from
Ars Nouveau 1.21.1 / 5.13.5. Paths are relative to
`src/main/resources/assets/mekars/textures/`.

| File | Derived from |
|:---|:---|
| `block/source_jar/{basic,advanced,elite,ultimate}_source_jar.png` | `ars_nouveau:block/source_jar` |
| `block/source_relay/{basic,advanced,elite,ultimate}_source_relay.png` | `ars_nouveau:block/source_relay` |
| `block/source_collector/{basic,advanced,elite,ultimate}_source_collector.png` | `ars_nouveau:block/source_collector` |
| `block/source_deposit/{basic,advanced,elite,ultimate}_source_deposit.png` | `ars_nouveau:block/source_deposit` |
| `block/source_splitter/{basic,advanced,elite,ultimate}_source_splitter.png` | `ars_nouveau:block/source_splitter` |
| `block/source_warp/{basic,advanced,elite,ultimate}_source_warp.png` | `ars_nouveau:block/source_warp` |

The tier suffixes are exactly `basic`, `advanced`, `elite` and `ultimate` — six block types
in four tiers, 24 files in total.

## 3. What this project does not contain

No other Ars Nouveau texture, model, sound or data file is included. This project does not
reimplement, repackage or redistribute the Ars Nouveau mod.

Its code is not copied or bundled either: this project compiles against the Ars Nouveau API and
loads the original mod at runtime, and it references Ars Nouveau models through `parent` instead
of shipping copies.

## 4. Runtime model references

Some block models reference Ars Nouveau models at runtime, for example
`"parent": "ars_nouveau:block/source_jar/source_jar0"`. Those model files stay inside the
Ars Nouveau jar; this project neither copies nor redistributes them.

## 5. Terms and limitations

- **Attribution.** Ars Nouveau and its authors are credited in this file, and must be credited
  wherever this mod is distributed — including the mod metadata `credits` field and the
  CurseForge / Modrinth pages.
- **Ownership.** Copyright in the assets listed in section 2 remains with the original
  authors. This project claims no rights over them and does not relicense them.
- **Scope.** The permission covers only the 24 files listed in section 2. Any additional
  Ars-derived asset requires a separate permission before release.
- **No sublicensing.** This permission was granted to this project only. It does not carry
  over to forks or derivative mods, which must obtain their own permission if they keep the
  assets listed in section 2.
- **No endorsement.** This is an independent third-party addon. It is not affiliated with,
  approved by, or endorsed by the Mekanism or Ars Nouveau teams.
- **Revocation.** If the original author withdraws this permission, the assets listed in
  section 2 will be removed in the next release.

## Appendix

The permission was requested on the Ars Nouveau Discord (linked in section 1). The request was:
this addon recolors 24 Ars Nouveau block textures and uses a few Ars Nouveau models as `parent`
for its own models — would it be OK to ship those recolored textures with credit to Ars Nouveau?

**Reply:**

> yep not a problem
