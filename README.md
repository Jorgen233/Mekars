# 通用魔艺（Mekars）

**中文** | [English](README_en.md)

新生魔艺和通用机械的附属模组，为新生魔艺添加了通用机械风格的机器。

![模组总览](docs/screenshot/模组总览.png)

## 文档

- [更高级的魔源罐](docs/zh/更高级的魔源罐.md)
- [更高级的中转器](docs/zh/更高级的中转器.md)
- [添加的物品](docs/zh/添加的物品.md)
- [魔源发电机](docs/zh/魔源发电机.md)
- [魔源灌注机 & 魔源灌注工厂](docs/zh/魔源灌注机&魔源灌注工厂.md)
- [魔源提炼机 & 魔源提炼工厂](docs/zh/魔源提炼机&魔源提炼工厂.md)
- [魔源附魔室 & 魔源附魔工厂](docs/zh/魔源附魔室&魔源附魔工厂.md)
- [德格米模拟仓 & 德格米模拟工厂](docs/zh/德格米模拟仓&德格米模拟工厂.md)
- [自动化](docs/zh/自动化.md)
- [魔源管道](docs/zh/魔源管道.md)

## 内容

### 机器

- 标有*工厂*的四种机器另有 **基础 / 高级 / 精英 / 终极** 四档工厂版本。

| 机器 | 作用 |
| :--- | :--- |
| 魔源灌注机 | 消耗电力与魔源执行新生魔艺的灌注配方。*工厂* |
| 魔源提炼机 | 把魔源宝石、魔源宝石块与富集魔源宝石提炼成魔源。*工厂* |
| 魔源附魔室 | 消耗电力与魔源执行新生魔艺附魔装置配方的机器。*工厂* |
| 德格米模拟仓 | 放入收容罐，按德格米规则产出战利品，消耗魔源与电力。*工厂* |
| 魔源发电机 | 利用魔源进行发电，将魔源转成 FE |

### 存储与传输

| 方块 | 说明 |
| :--- | :--- |
| 魔源罐（四档） | 容量 40,000 / 160,000 / 640,000 / 2,560,000 魔源，行为与新生魔艺的魔源罐一致 |
| 魔源中转器（四档 × 五类） | 普通、分流型、存放型、收集型、折跃型，传输速率随档位提升 |
| 魔源管道（四档） | 容量 1k / 2k / 4k / 8k 魔源，抽取速率每游戏刻 50 / 100 / 200 / 400 |

机器沿用通用机械的侧面配置、红石控制、升级链与工厂布局。

## 前置

| 名称 | 版本 |
| :--- | :--- |
| Minecraft | 1.21.1 |
| NeoForge | 21.1.x |
| 新生魔艺 Ars Nouveau | 5.13.0 及以上 |
| GeckoLib | 4.9 及以上 |
| 通用机械 Mekanism | 10.7.19 及以上 |

## 构建

```bash
./gradlew build
```

产物在 `build/libs/`。新生魔艺与通用机械的 jar 放在 `libs/` 下，以 `compileOnly` 方式编译，
不会被打进本模组的 jar。

## 第三方素材

`src/main/resources/assets/mekars/textures/block/source_*` 下的方块贴图由新生魔艺的贴图改色而来，
**经原作者许可使用**。其著作权仍归新生魔艺作者所有，**不在**本模组 MIT 许可的覆盖范围内。

部分方块模型通过 `parent` 引用新生魔艺的模型，未复制或再分发任何模型文件。

授权范围、条款与许可原文见 [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md)。

## 许可

本项目以 MIT 许可发布 —— 见 [LICENSE](LICENSE)。

MIT 许可**不覆盖**上述第三方素材：24 张改自新生魔艺的贴图，其著作权仍归新生魔艺作者所有。
具体范围、使用条款与授权记录见 [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md)，上述文件以该声明为准。

本模组为独立第三方附属，与通用机械、新生魔艺官方无关。

## 致谢

- **新生魔艺 Ars Nouveau** —— Bailey Hollingsworth 及贡献者 · [baileyholl/Ars-Nouveau](https://github.com/baileyholl/Ars-Nouveau)
- **通用机械 Mekanism** —— Aidan C. Brady 及贡献者 · [mekanism/Mekanism](https://github.com/mekanism/Mekanism)
- **通用机械贴图改绘** —— Leung/良 [GCores/Leung良](https://www.gcores.com/users/710628/talks)
- **开发协助** —— DeepSeek（AI），参与实现与代码审查
