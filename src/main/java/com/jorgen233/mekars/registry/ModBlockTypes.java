package com.jorgen233.mekars.registry;

import com.jorgen233.mekars.machine.converter.SourceConverterFactoryTile;
import com.jorgen233.mekars.machine.converter.SourceConverterTile;
import com.jorgen233.mekars.machine.drygmy.DrygmySimulatorFactoryTile;
import com.jorgen233.mekars.machine.drygmy.DrygmySimulatorTile;
import com.jorgen233.mekars.machine.enchanting.SourceEnchantingFactoryTile;
import com.jorgen233.mekars.machine.enchanting.SourceEnchantingRoomTile;
import com.jorgen233.mekars.machine.imbuement.ImbuementFactoryTile;
import com.jorgen233.mekars.machine.imbuement.ImbuementMachineTile;
import com.jorgen233.mekars.machine.source.SourceGeneratorTile;
import com.jorgen233.mekars.sourcepipe.SourcePipeTile;
import com.jorgen233.mekars.sourcepipe.SourcePipeTier;
import mekanism.api.Upgrade;
import mekanism.common.block.attribute.Attribute;
import mekanism.common.block.attribute.AttributeFactoryType;
import mekanism.common.block.attribute.AttributeSound;
import mekanism.common.block.attribute.AttributeTier;
import mekanism.common.block.attribute.AttributeUpgradeable;
import mekanism.common.content.blocktype.BlockTypeTile;
import mekanism.common.content.blocktype.FactoryType;
import mekanism.common.content.blocktype.Machine;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.registration.impl.BlockRegistryObject;
import mekanism.common.registration.impl.ContainerTypeRegistryObject;
import mekanism.common.registration.impl.TileEntityTypeRegistryObject;
import mekanism.common.tier.FactoryTier;
import mekanism.common.tile.base.TileEntityMekanism;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * 机器 {@code BlockType} 注册表。
 *
 * <p>Mek 的 {@link Machine} 自带机器所需的一切属性：{@code ACTIVE_LIGHT}（{@code active} 布尔属性 +
 * 激活亮度）、朝向、背包、安全、红石、比较器、默认升级支持，所以这里只用 builder 生成实例，
 * 不新建 {@code BlockTypeTile} 子类。</p>
 *
 * <p>初始化环：本类引用 {@link ModBlockEntities}，{@code ModBlocks} 引用本类，
 * {@code ModBlockEntities} 又引用 {@code ModBlocks}。所有跨类引用都必须放在 {@code Supplier} / lambda 里，
 * 且 {@code build()} 期间不得调用 {@code getTileType()}。</p>
 */
public final class ModBlockTypes {

    /**
     * 本模组接入的四档标准工厂档位（按等级顺序）。
     *
     * <p>显式列出基础 / 高级 / 精英 / 终极，不使用 {@code FactoryTier.values()}：其他模组可能向
     * Mek 的 {@code FactoryTier} 枚举追加扩展档位，遍历 {@code values()} 会把它们一并注册进来。</p>
     */
    public static final List<FactoryTier> STANDARD_FACTORY_TIERS = List.of(
            FactoryTier.BASIC, FactoryTier.ADVANCED, FactoryTier.ELITE, FactoryTier.ULTIMATE);

    /**
     * 四档魔源管道方块类型：{@code mekars:<tier>_source_pipe}。
     *
     * <p>沿用 Mek 管道的大号模型与碰撞箱，{@code AttributeTier<SourcePipeTier>} 携带本模组自己的
     * 容量 / 抽速数值；不声明任何 {@code TransmissionType}，管道之间是否互通由 {@code SourcePipe} 自己判断。</p>
     */
    private static final Map<SourcePipeTier, BlockTypeTile<SourcePipeTile>> SOURCE_PIPE_TYPES =
            createSourcePipeTypes();

    private static Map<SourcePipeTier, BlockTypeTile<SourcePipeTile>> createSourcePipeTypes() {
        Map<SourcePipeTier, BlockTypeTile<SourcePipeTile>> types = new EnumMap<>(SourcePipeTier.class);
        for (SourcePipeTier tier : SourcePipeTier.values()) {
            types.put(tier, BlockTypeTile.BlockTileBuilder
                    .<SourcePipeTile>createBlock(() -> ModBlockEntities.sourcePipe(tier), MekarsLang.DESCRIPTION_SOURCE_PIPE)
                    .with(new Attribute[]{new AttributeTier<>(tier)})
                    .build());
        }
        return types;
    }

    /** 取某一档魔源管道的方块类型。 */
    public static BlockTypeTile<SourcePipeTile> getSourcePipeType(SourcePipeTier tier) {
        return SOURCE_PIPE_TYPES.get(tier);
    }

    /**
     * 魔源发电机方块类型：{@code mekars:source_generator}。
     *
     * <ul>
     *   <li>{@code withGui}：没有 GUI 就没有升级 / 安全 / 红石页签；</li>
     *   <li>{@code withEnergyConfig(usage, storage)}：参数顺序是「先耗电、后容量」，
     *       发电机不耗电（usage = 0），容量取固定值 {@code Config.energyCapacity}；</li>
     *   <li>不声明侧配置：发电机和热力发电机一样只有正面一个出电面，界面里也没有侧配置 / 物流页签；</li>
     *   <li>升级卡：与 Mek 所有发电机一致，**只支持降噪（MUFFLING）**；速度与能量卡在此方块上不受支持；</li>
     * </ul>
     */
    public static final Machine<SourceGeneratorTile> SOURCE_GENERATOR_TYPE = Machine.MachineBuilder
            .createMachine(() -> ModBlockEntities.SOURCE_GENERATOR, MekarsLang.DESCRIPTION_SOURCE_GENERATOR)
            .withGui(() -> ModMenus.SOURCE_GENERATOR)
            .withEnergyConfig(SourceGeneratorTile::getBaseEnergyUsage, SourceGeneratorTile::getBaseEnergyCapacity)
            // 与 Mek 所有发电机一致：只吃降噪升级，不吃速度 / 能量（发电机没有加工周期，也没有可放大的容量语义）
            .withSupportedUpgrades(Upgrade.MUFFLING)
            // 运转声：音频复用 Mek 富集仓，事件是我们自己的（字幕「发电机：嗡嗡」）
            .with(new AttributeSound(ModSoundEvents.MACHINE_GENERATOR))
            .build();

    /**
     * 魔源灌注机方块类型：{@code mekars:imbuement_machine}。
     *
     * <p>能量参数同样按「先耗电、后容量」传入：耗电取 {@code Config.imbuementEnergyPerTick}（默认 200），
     * 容量取固定值 {@code Config.imbuementEnergyCapacity}（40,000）。侧配置声明物品、魔源与能量三类，
     * 顺序即界面页签顺序：物品 → 魔源 → 电力（电力在末尾）。魔源只做「接收 / 无」六面开关，
     * 由 {@code SourceFaces} 承载。</p>
     */
    public static final Machine<ImbuementMachineTile> IMBUEMENT_MACHINE_TYPE = Machine.MachineBuilder
            .createMachine(() -> ModBlockEntities.IMBUEMENT_MACHINE, MekarsLang.DESCRIPTION_IMBUEMENT_MACHINE)
            .withGui(() -> ModMenus.IMBUEMENT_MACHINE)
            .withEnergyConfig(ImbuementMachineTile::getBaseEnergyUsage, ImbuementMachineTile::getBaseEnergyCapacity)
            .withSideConfig(TransmissionType.ITEM, TransmissionType.CHEMICAL, TransmissionType.ENERGY)
            // 基础等级安装器：单方块灌注机 → 基础魔源灌注工厂
            .with(new AttributeUpgradeable(() -> ModBlocks.getImbuementFactory(FactoryTier.BASIC)))
            .with(new AttributeSound(ModSoundEvents.MACHINE_IMBUEMENT))
            .build();

    /**
     * 魔源提炼机方块类型：{@code mekars:source_converter}。
     *
     * <p>能量参数按「先耗电、后容量」传入：耗电取 {@code Config.converterEnergyPerTick}（默认 200），
     * 容量取固定值 {@code Config.converterEnergyCapacity}（80,000）。侧配置声明物品、魔源与能量三类，
     * 顺序即界面页签顺序：物品 → 魔源 → 电力。魔源这一页是「输出 / 无」六面开关，
     * 由 {@code SourceFaces#setupOutput} 承载，自动弹出可用。</p>
     *
     * <p>安装器升级链：本机 → 基础魔源提炼工厂。</p>
     */
    public static final Machine<SourceConverterTile> SOURCE_CONVERTER_TYPE = Machine.MachineBuilder
            .createMachine(() -> ModBlockEntities.SOURCE_CONVERTER, MekarsLang.DESCRIPTION_SOURCE_CONVERTER)
            .withGui(() -> ModMenus.SOURCE_CONVERTER)
            .withEnergyConfig(SourceConverterTile::getBaseEnergyUsage, SourceConverterTile::getBaseEnergyCapacity)
            .withSideConfig(TransmissionType.ITEM, TransmissionType.CHEMICAL, TransmissionType.ENERGY)
            .with(new AttributeUpgradeable(() -> ModBlocks.getSourceConverterFactory(FactoryTier.BASIC)))
            .with(new AttributeSound(ModSoundEvents.MACHINE_REFINER))
            .build();

    /**
     * 德格米模拟仓方块类型：{@code mekars:drygmy_simulator}。
     *
     * <p>能量参数按「先耗电、后容量」传入，能量缓存取固定值 {@code Config.drygmyEnergyCapacity}；侧配置声明物品、魔源（借 CHEMICAL
     * 承载）与能量三类，顺序即界面页签顺序。魔源页只做「接收 / 无」六面开关，由 {@code SourceFaces} 承载。</p>
     *
     * <p>安装器升级链：模拟仓 → 基础德格米模拟工厂（工厂之间再逐级升到终极）。</p>
     */
    public static final Machine<DrygmySimulatorTile> DRYGMY_SIMULATOR_TYPE = Machine.MachineBuilder
            .createMachine(() -> ModBlockEntities.DRYGMY_SIMULATOR, MekarsLang.DESCRIPTION_DRYGMY_SIMULATOR)
            .withGui(() -> ModMenus.DRYGMY_SIMULATOR)
            .withEnergyConfig(DrygmySimulatorTile::getBaseEnergyUsage, DrygmySimulatorTile::getBaseEnergyCapacity)
            .withSideConfig(TransmissionType.ITEM, TransmissionType.CHEMICAL, TransmissionType.ENERGY)
            .with(new AttributeUpgradeable(() -> ModBlocks.getDrygmyFactory(FactoryTier.BASIC)))
            .with(new AttributeSound(ModSoundEvents.MACHINE_DRYGMY))
            .build();

    /**
     * 魔源附魔室的方块类型：{@code mekars:source_enchanting_room}。
     *
     * <p>能量参数按「先耗电、后容量」传入：耗电取 {@code Config.enchantEnergyPerTick}（默认 200），
     * 容量取固定值 {@code Config.enchantEnergyCapacity}（40,000）。
     * 侧配置声明物品、魔源与能量三类，顺序即界面页签顺序：物品 → 魔源 → 电力。魔源这一页是
     * 「接收 / 无」六面开关，由 {@code SourceFaces#setup} 承载（魔源借 CHEMICAL 传输类型承载）。</p>
     *
     * <p>安装器升级链：附魔室 → 基础附魔工厂，随工厂一同接入。</p>
     */
    public static final Machine<SourceEnchantingRoomTile> SOURCE_ENCHANTING_ROOM_TYPE = Machine.MachineBuilder
            .createMachine(() -> ModBlockEntities.SOURCE_ENCHANTING_ROOM, MekarsLang.DESCRIPTION_SOURCE_ENCHANTING_ROOM)
            .withGui(() -> ModMenus.SOURCE_ENCHANTING_ROOM)
            .withEnergyConfig(SourceEnchantingRoomTile::getBaseEnergyUsage, SourceEnchantingRoomTile::getBaseEnergyCapacity)
            .withSideConfig(TransmissionType.ITEM, TransmissionType.CHEMICAL, TransmissionType.ENERGY)
            .with(new AttributeUpgradeable(() -> ModBlocks.getSourceEnchantingFactory(FactoryTier.BASIC)))
            .with(new AttributeSound(ModSoundEvents.MACHINE_ENCHANTING))
            .build();

    /** 已接入的附魔工厂档位：四档全开（3 / 5 / 7 / 9 单元）。 */
    public static final List<FactoryTier> SOURCE_ENCHANTING_FACTORY_TIERS = STANDARD_FACTORY_TIERS;

    /**
     * 魔源附魔工厂方块类型：{@code mekars:<tier>_source_enchanting_factory}。
     *
     * <p>不是 Mek 的 {@code TileEntityFactory}：附魔室的每个单元要独立匹配配方、独立进度、独立锁定，
     * 所以工厂直接继承 {@link SourceEnchantingRoomTile}，单元数由档位决定。因此这里也不需要
     * {@code AttributeFactoryType} / {@code AttributeTier}，只需与单机同样的能量与侧配置声明。</p>
     *
     * <p>耗电沿用单机的「每单元 {@code Config.enchantEnergyPerTick}」——单元各自扣电，
     * 所以整机额定值不变；容量按单元数放大。</p>
     */
    private static final TierMap<Machine<SourceEnchantingFactoryTile>> SOURCE_ENCHANTING_FACTORY_TYPES =
            createSourceEnchantingFactoryTypes();

    private static TierMap<Machine<SourceEnchantingFactoryTile>> createSourceEnchantingFactoryTypes() {
        TierMap<Machine<SourceEnchantingFactoryTile>> types = TierMap.of(SOURCE_ENCHANTING_FACTORY_TIERS,
                tier -> createFactoryType(tier,
                        () -> ModBlockEntities.getSourceEnchantingFactory(tier),
                        () -> ModMenus.getSourceEnchantingFactory(tier),
                        SourceEnchantingFactoryTile::getBaseEnergyUsage,
                        () -> SourceEnchantingFactoryTile.getBaseEnergyCapacity(tier),
                        new AttributeSound(ModSoundEvents.MACHINE_ENCHANTING),
                        // 等级属性只用于物品名着色与安装器判定；本工厂不是 TileEntityFactory，不需要 AttributeFactoryType
                        null));
        linkFactoryUpgradeChain(SOURCE_ENCHANTING_FACTORY_TIERS, types, tier -> ModBlocks.getSourceEnchantingFactory(tier));
        return types;
    }

    /** 某一档的附魔工厂方块类型；未接入的档位返回 {@code null}。 */
    @Nullable
    public static Machine<SourceEnchantingFactoryTile> getSourceEnchantingFactoryType(FactoryTier tier) {
        return SOURCE_ENCHANTING_FACTORY_TYPES.get(tier);
    }

    /**
     * 四档魔源灌注工厂方块类型：{@code mekars:<tier>_imbuement_factory}。
     *
     * <p>工厂沿用普通机器的一切（朝向、激活状态、安全、红石、比较器、默认升级支持），
     * 额外挂三样 Mek 工厂需要的东西：</p>
     * <ul>
     *   <li>{@code AttributeFactoryType}：{@code TileEntityFactory} 构造时必需，语义上就是「灌注」这一族；</li>
     *   <li>{@code AttributeTier<FactoryTier>}：等级，{@code FactoryTier#processes} 决定并行槽数；</li>
     *   <li>{@code AttributeEnergy}：耗电沿用单槽值，容量按 Mek 工厂公式随并行数放大。</li>
     * </ul>
     *
     * <p>安装器升级链：单方块灌注机 → 基础 → 高级 → 精英 → 终极，终极档不挂 {@code AttributeUpgradeable}。</p>
     */
    private static final TierMap<Machine<ImbuementFactoryTile>> IMBUEMENT_FACTORY_TYPES = createImbuementFactoryTypes();

    private static TierMap<Machine<ImbuementFactoryTile>> createImbuementFactoryTypes() {
        TierMap<Machine<ImbuementFactoryTile>> types = TierMap.of(STANDARD_FACTORY_TIERS,
                tier -> createFactoryType(tier,
                        () -> ModBlockEntities.getImbuementFactory(tier),
                        () -> ModMenus.getImbuementFactory(tier),
                        ImbuementFactoryTile::getBaseEnergyUsage,
                        () -> ImbuementFactoryTile.getBaseEnergyCapacity(tier),
                        new AttributeSound(ModSoundEvents.MACHINE_IMBUEMENT),
                        new AttributeFactoryType(FactoryType.INFUSING)));
        linkFactoryUpgradeChain(STANDARD_FACTORY_TIERS, types, tier -> ModBlocks.getImbuementFactory(tier));
        return types;
    }

    /** 取某一档的工厂方块类型。 */
    public static Machine<ImbuementFactoryTile> getImbuementFactoryType(FactoryTier tier) {
        return IMBUEMENT_FACTORY_TYPES.get(tier);
    }

    /**
     * 四档魔源提炼工厂方块类型：{@code mekars:<tier>_source_converter_factory}。
     *
     * <p>工厂沿用普通机器的一切（朝向、激活状态、安全、红石、比较器、默认升级支持），
     * 额外挂三样 Mek 工厂需要的东西：{@code AttributeFactoryType}（构造 {@code TileEntityFactory} 时必需）、
     * {@code AttributeTier<FactoryTier>}（并行槽数）与 {@code AttributeEnergy}（耗电按单列值、容量随并行数放大）。</p>
     *
     * <p>安装器升级链：单方块提炼机 → 基础 → 高级 → 精英 → 终极，终极档不挂 {@code AttributeUpgradeable}。</p>
     */
    private static final TierMap<Machine<SourceConverterFactoryTile>> SOURCE_CONVERTER_FACTORY_TYPES =
            createSourceConverterFactoryTypes();

    private static TierMap<Machine<SourceConverterFactoryTile>> createSourceConverterFactoryTypes() {
        TierMap<Machine<SourceConverterFactoryTile>> types = TierMap.of(STANDARD_FACTORY_TIERS,
                tier -> createFactoryType(tier,
                        () -> ModBlockEntities.getSourceConverterFactory(tier),
                        () -> ModMenus.getSourceConverterFactory(tier),
                        SourceConverterFactoryTile::getBaseEnergyUsage,
                        () -> SourceConverterFactoryTile.getBaseEnergyCapacity(tier),
                        new AttributeSound(ModSoundEvents.MACHINE_REFINER),
                        new AttributeFactoryType(FactoryType.SMELTING)));
        linkFactoryUpgradeChain(STANDARD_FACTORY_TIERS, types, tier -> ModBlocks.getSourceConverterFactory(tier));
        return types;
    }

    /** 取某一档的魔源提炼工厂方块类型。 */
    public static Machine<SourceConverterFactoryTile> getSourceConverterFactoryType(FactoryTier tier) {
        return SOURCE_CONVERTER_FACTORY_TYPES.get(tier);
    }

    /**
     * 德格米模拟工厂的全部档位。
     *
     * <p>方块 / 方块实体 / 容器 / 屏幕 / 资源都按本列表循环，加档只改这一行。</p>
     */
    public static final List<FactoryTier> DRYGMY_FACTORY_TIERS = STANDARD_FACTORY_TIERS;

    /**
     * 德格米模拟工厂的方块类型：{@code mekars:<tier>_drygmy_simulator_factory}。
     *
     * <p>工厂沿用普通机器的一切（朝向、激活状态、安全、红石、比较器、默认升级支持），只多挂
     * {@code AttributeTier<FactoryTier>}：并行槽数由它给出，物品名也按它着色。
     * 本机不进 Mek 配方系统，所以<b>不挂</b> {@code AttributeFactoryType}（那是
     * {@code TileEntityFactory} 构造时要求的，本机不继承它）。</p>
     */
    private static final TierMap<Machine<DrygmySimulatorFactoryTile>> DRYGMY_FACTORY_TYPES =
            createDrygmyFactoryTypes();

    private static TierMap<Machine<DrygmySimulatorFactoryTile>> createDrygmyFactoryTypes() {
        TierMap<Machine<DrygmySimulatorFactoryTile>> types = TierMap.of(DRYGMY_FACTORY_TIERS,
                tier -> createFactoryType(tier,
                        () -> ModBlockEntities.getDrygmyFactory(tier),
                        () -> ModMenus.getDrygmyFactory(tier),
                        DrygmySimulatorFactoryTile::getBaseEnergyUsage,
                        () -> DrygmySimulatorFactoryTile.getBaseEnergyCapacity(tier),
                        new AttributeSound(ModSoundEvents.MACHINE_DRYGMY),
                        null));
        linkFactoryUpgradeChain(DRYGMY_FACTORY_TIERS, types, tier -> ModBlocks.getDrygmyFactory(tier));
        return types;
    }

    /** 取某一档的德格米模拟工厂方块类型。 */
    public static Machine<DrygmySimulatorFactoryTile> getDrygmyFactoryType(FactoryTier tier) {
        return DRYGMY_FACTORY_TYPES.get(tier);
    }

    /** 创建一档工厂方块类型的公共骨架；{@code factoryType} 只作为额外属性传入。 */
    private static <T extends TileEntityMekanism> Machine<T> createFactoryType(
            FactoryTier tier,
            Supplier<TileEntityTypeRegistryObject<T>> tileType,
            Supplier<ContainerTypeRegistryObject<? extends MekanismContainer>> gui,
            LongSupplier energyUsage,
            LongSupplier energyCapacity,
            AttributeSound sound,
            @Nullable AttributeFactoryType factoryType) {
        var builder = Machine.MachineBuilder
                .<T>createMachine(tileType, MekarsLang.DESCRIPTION_FACTORY)
                .withGui(gui)
                .withEnergyConfig(energyUsage, energyCapacity)
                .withSideConfig(TransmissionType.ITEM, TransmissionType.CHEMICAL, TransmissionType.ENERGY);
        if (factoryType != null) {
            builder.with(factoryType);
        }
        return builder
                .with(new AttributeTier<>(tier))
                .with(sound)
                .build();
    }

    /** 按档位列表顺序把相邻两档的工厂类型串成安装器升级链。 */
    private static <T extends TileEntityMekanism> void linkFactoryUpgradeChain(
            List<FactoryTier> tiers, TierMap<Machine<T>> types,
            Function<FactoryTier, BlockRegistryObject<?, ?>> nextBlock) {
        for (int i = 0; i < tiers.size() - 1; i++) {
            FactoryTier current = tiers.get(i);
            FactoryTier next = tiers.get(i + 1);
            Machine<T> type = types.get(current);
            if (type != null && types.get(next) != null) {
                type.add(new AttributeUpgradeable(() -> nextBlock.apply(next)));
            }
        }
    }

    private ModBlockTypes() {
    }
}
