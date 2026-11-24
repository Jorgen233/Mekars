package com.jorgen233.mekars.registry;

import com.jorgen233.mekars.machine.debug.DebugMachineTile;
import com.jorgen233.mekars.machine.imbuement.ImbuementMachineTile;
import com.jorgen233.mekars.machine.source.SourceGeneratorTile;
import mekanism.common.content.blocktype.Machine;
import mekanism.common.lib.transmitter.TransmissionType;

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
     * 魔源发电机方块类型：{@code mekars:source_generator}。
     *
     * <ul>
     *   <li>{@code withGui}：没有 GUI 就没有侧配置页签与升级页签；</li>
     *   <li>{@code withEnergyConfig(usage, storage)}：参数顺序是「先耗电、后容量」，
     *       发电机不耗电（usage = 0），容量取 {@code Config.energyCapacity}；</li>
     *   <li>{@code withSideConfig(ENERGY)}：{@code TileEntityConfigurableMachine} 的硬前置；</li>
     *   <li>升级卡走 {@code Machine} 自带的默认升级支持，不额外调 {@code withSupportedUpgrades}。</li>
     * </ul>
     */
    public static final Machine<SourceGeneratorTile> SOURCE_GENERATOR_TYPE = Machine.MachineBuilder
            .createMachine(() -> ModBlockEntities.SOURCE_GENERATOR, MekarsLang.DESCRIPTION_SOURCE_GENERATOR)
            .withGui(() -> ModMenus.SOURCE_GENERATOR)
            .withEnergyConfig(SourceGeneratorTile::getBaseEnergyUsage, SourceGeneratorTile::getBaseEnergyCapacity)
            .withSideConfig(TransmissionType.ENERGY)
            .build();

    /**
     * 魔源灌注机方块类型：{@code mekars:imbuement_machine}。
     *
     * <p>能量参数同样按「先耗电、后容量」传入：耗电取 {@code Config.imbuementEnergyPerTick}（默认 200），
     * 容量取 {@code Config.imbuementEnergyCapacity}（默认 40,000）。侧配置同时声明物品与能量，
     * 这样界面里会出现物品 / 能量的六面配置页。</p>
     */
    public static final Machine<ImbuementMachineTile> IMBUEMENT_MACHINE_TYPE = Machine.MachineBuilder
            .createMachine(() -> ModBlockEntities.IMBUEMENT_MACHINE, MekarsLang.DESCRIPTION_IMBUEMENT_MACHINE)
            .withGui(() -> ModMenus.IMBUEMENT_MACHINE)
            .withEnergyConfig(ImbuementMachineTile::getBaseEnergyUsage, ImbuementMachineTile::getBaseEnergyCapacity)
            .withSideConfig(TransmissionType.ITEM, TransmissionType.ENERGY)
            .build();

    /**
     * 调试机器方块类型：{@code mekars:debug_machine}。
     *
     * <p>魔源灌注机的空副本：机械框架照旧（{@code withGui} 提供界面与侧栏页签），但不耗电、没有物品槽，
     * 也不参与任何配方。侧配置只声明能量——Mek 的侧配置窗口要求至少一种传输类型存在。</p>
     */
    public static final Machine<DebugMachineTile> DEBUG_MACHINE_TYPE = Machine.MachineBuilder
            .createMachine(() -> ModBlockEntities.DEBUG_MACHINE, MekarsLang.DESCRIPTION_DEBUG_MACHINE)
            .withGui(() -> ModMenus.DEBUG_MACHINE)
            .withEnergyConfig(DebugMachineTile::getBaseEnergyUsage, DebugMachineTile::getBaseEnergyCapacity)
            .withSideConfig(TransmissionType.ENERGY)
            .build();

    private ModBlockTypes() {
    }
}