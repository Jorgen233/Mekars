package com.jorgen233.mekars.machine.debug;

import com.jorgen233.mekars.machine.MekarsMachineTile;
import com.jorgen233.mekars.registry.ModBlocks;
import mekanism.api.IContentsListener;
import mekanism.api.RelativeSide;
import mekanism.common.capabilities.energy.MachineEnergyContainer;
import mekanism.common.capabilities.holder.energy.EnergyContainerHelper;
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 调试机器的方块实体：{@code mekars:debug_machine}。
 *
 * <p>魔源灌注机的空副本：外壳、面板尺寸、侧栏页签全部沿用同一套 Mek 框架，但**没有任何加工逻辑**——
 * 不读配方、不推进进度、没有物品槽。它存在的唯一目的是提供一块可放置的界面画布，
 * 用来验证侧栏页签与 Mek 悬浮窗的绘制与交互。</p>
 *
 * <p>唯一保留的「状态」是一份惰性的魔源缓存：{@link MekarsMachineTile} 要求子类实现三个魔源方法，
 * 且方块外壳会拦截手持魔源宝石的右键；给一个不会消耗的缓存，右键宝石时才不会出现误导性的「缓存已满」。
 * 该数值不落盘、不参与任何处理。</p>
 *
 * <p>必须注册至少一种传输配置：Mek 的侧配置窗口构造时直接取 {@code getConfig().getTransmissions()} 的第一项，
 * 空列表会抛异常。这里只注册能量，六面默认输入。</p>
 *
 * <p>本类不得引用任何 {@code net.minecraft.client.*} 类型。</p>
 */
public class DebugMachineTile extends MekarsMachineTile {

    /** 惰性魔源缓存：满格 1000，不与任何处理逻辑相连。 */
    public static final int SOURCE_CAPACITY = 1000;

    /** 基础能量缓存（FE）：仅用于让侧配置窗口有可配置的传输类型。 */
    public static final long ENERGY_CAPACITY = 40_000L;

    private MachineEnergyContainer<DebugMachineTile> energyContainer;

    /** 惰性魔源缓存（不落盘）。 */
    private int source;

    public DebugMachineTile(BlockPos pos, BlockState state) {
        this(ModBlocks.DEBUG_MACHINE, pos, state);
    }

    public DebugMachineTile(Holder<Block> block, BlockPos pos, BlockState state) {
        super(block, pos, state);
        // energyContainer 在 super(...) 期间由 getInitialEnergyContainers 赋值，所以配置只能写在这里
        configComponent.setupInputConfig(TransmissionType.ENERGY, energyContainer);
        ConfigInfo energy = configComponent.getConfig(TransmissionType.ENERGY);
        if (energy != null) {
            for (RelativeSide side : RelativeSide.values()) {
                energy.setDataType(DataType.INPUT, side);
            }
        }
        // 弹出组件必须存在：TileEntityConfigurableMachine 每 tick 无条件 tickServer()，为 null 会 NPE。
        // 本机没有任何可弹出的输出，因此不设置 output data。
        ejectorComponent = new TileComponentEjector(this);
    }

    // ------------------------------------------------------------------
    // 方块属性驱动的能量参数（.withEnergyConfig(usage, storage)）
    // ------------------------------------------------------------------

    /** 基础耗电：调试机器不耗电。 */
    public static long getBaseEnergyUsage() {
        return 0L;
    }

    /** 基础能量缓存（FE）。 */
    public static long getBaseEnergyCapacity() {
        return Math.max(1L, ENERGY_CAPACITY);
    }

    /** 能量容器（侧配置的 IO 角色用它）。 */
    public MachineEnergyContainer<DebugMachineTile> getEnergyContainer() {
        return energyContainer;
    }

    // ------------------------------------------------------------------
    // Mek 初始化钩子
    // ------------------------------------------------------------------

    @Override
    protected IEnergyContainerHolder getInitialEnergyContainers(IContentsListener listener) {
        EnergyContainerHelper builder = EnergyContainerHelper.forSideWithConfig(this);
        energyContainer = MachineEnergyContainer.input(this, listener);
        builder.addContainer(energyContainer);
        return builder.build();
    }

    // 物品槽：继承 MekarsMachineTile 的 getInitialInventory 返回 null，本机没有机器槽

    // ------------------------------------------------------------------
    // 惰性魔源缓存（不参与任何处理）
    // ------------------------------------------------------------------

    @Override
    public int getSource() {
        return source;
    }

    @Override
    public int getSourceCapacity() {
        return SOURCE_CAPACITY;
    }

    @Override
    public int addSourceFromGem(int amount) {
        if (amount <= 0) {
            return 0;
        }
        int accepted = Math.min(amount, SOURCE_CAPACITY - source);
        if (accepted <= 0) {
            return 0;
        }
        source += accepted;
        setChanged();
        return accepted;
    }

    /** 直接设置惰性魔源缓存（自动夹到 [0, 容量]）。 */
    public void setSource(int value) {
        int clamped = Mth.clamp(value, 0, SOURCE_CAPACITY);
        if (clamped != source) {
            source = clamped;
            setChanged();
        }
    }
}