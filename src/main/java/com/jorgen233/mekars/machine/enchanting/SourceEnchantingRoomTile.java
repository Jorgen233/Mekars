package com.jorgen233.mekars.machine.enchanting;

import com.jorgen233.mekars.Config;
import com.jorgen233.mekars.machine.ISourceMachine;
import com.jorgen233.mekars.machine.MekarsMachineTile;
import com.jorgen233.mekars.registry.ModBlocks;
import mekanism.api.IContentsListener;
import mekanism.api.RelativeSide;
import mekanism.api.inventory.IInventorySlot;
import mekanism.common.capabilities.energy.MachineEnergyContainer;
import mekanism.common.capabilities.holder.energy.EnergyContainerHelper;
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.sync.SyncableInt;
import mekanism.common.inventory.container.sync.SyncableLong;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.inventory.slot.OutputInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.component.config.slot.InventorySlotInfo;
import mekanism.common.tile.interfaces.IHasDumpButton;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * 魔源附魔室的方块实体：{@code mekars:source_enchanting_room}。
 *
 * <p>把 Ars 附魔装置的配方搬进一台 Mek 风格的电动机器：8 个红格当基座物品、1 个黄格当 reagent、
 * 1 个蓝格当产物，外带一个紫色的魔源罐槽与一条整机共享的魔源缓存。单方块机器只有 1 个单元，
 * 工厂按等级把单元数放大到 3 / 5 / 7 / 9。</p>
 *
 * <p>本机当前只提供槽位、能量与魔源读数，还没有加工逻辑；魔源罐槽的扩容、锁定与配方匹配随后接入。</p>
 *
 * <p>槽位语义（与界面坐标一一对应）：红格每格 1 件、只允许玩家手动取出；黄格是独立的
 * {@code EXTRA} 槽类型，侧配置里可以按面单独放行，这就是自动化给 reagent 走的「额外通道」；
 * 紫框罐槽整块只允许玩家手动放取，管道既不能塞罐也不能抽罐。</p>
 *
 * <p>本类不得引用任何 {@code net.minecraft.client.*} 类型。</p>
 */
public class SourceEnchantingRoomTile extends MekarsMachineTile implements ISourceMachine, IHasDumpButton {

    // ------------------------------------------------------------------
    // 槽位坐标（与 art/source-enchanting-room/界面坐标.md 一致）
    // ------------------------------------------------------------------

    /** 8 个红格的列坐标，行优先展开。 */
    public static final int[] RED_SLOT_XS = {53, 71, 89, 107};
    /** 8 个红格的行坐标。 */
    public static final int[] RED_SLOT_YS = {26, 44};
    /** 红格总数。 */
    public static final int RED_SLOT_COUNT = RED_SLOT_XS.length * RED_SLOT_YS.length;

    /** 黄框 reagent 槽。 */
    public static final int SLOT_REAGENT_X = 48;
    public static final int SLOT_REAGENT_Y = 69;
    /** 蓝框输出槽。 */
    public static final int SLOT_OUTPUT_X = 112;
    public static final int SLOT_OUTPUT_Y = 69;
    /** 魔源罐槽（槽底用普通槽位）。 */
    public static final int SLOT_JAR_X = 16;
    public static final int SLOT_JAR_Y = 40;
    /** 绿框能量槽。 */
    public static final int SLOT_ENERGY_X = 143;
    public static final int SLOT_ENERGY_Y = 40;

    /** NBT 键：魔源缓存。 */
    public static final String NBT_SOURCE = "Source";
    /** NBT 键：加工进度（tick）。 */
    public static final String NBT_PROGRESS = "Progress";

    // ------------------------------------------------------------------
    // 字段
    // ------------------------------------------------------------------

    private MachineEnergyContainer<SourceEnchantingRoomTile> energyContainer;

    /** 8 个红格：每格 1 件，只允许玩家手动取出。 */
    private List<IInventorySlot> redSlots;
    /** 黄框 reagent 槽。 */
    private IInventorySlot reagentSlot;
    /** 蓝框输出槽。 */
    private OutputInventorySlot outputSlot;
    /** 紫框魔源罐槽：只允许玩家手动放取。 */
    private IInventorySlot jarSlot;
    /** 绿框能量槽。 */
    private EnergyInventorySlot energySlot;

    /** 整机共享的魔源缓存。 */
    private int source;
    /** 加工进度（tick）；本机还没有加工逻辑，接入后由 tick 推进。 */
    private int progress;
    /** 上一 tick 的实际耗电（没在跑就是 0，界面能量页签读它）。 */
    private long lastUsage;

    public SourceEnchantingRoomTile(BlockPos pos, BlockState state) {
        this(ModBlocks.SOURCE_ENCHANTING_ROOM, pos, state);
    }

    public SourceEnchantingRoomTile(Holder<Block> block, BlockPos pos, BlockState state) {
        super(block, pos, state);
        // 槽位与能量容器在 super(...) 期间由 getInitial* 建好，侧配置只能写在这里。
        // 红格按输入、产物按输出（槽底红 / 蓝框与 IO 角色都按它来），黄格单独挂在 EXTRA 类型下，
        // 这样「额外通道」在侧配置里就是独立的一行，可以只让某几面收 reagent。
        configComponent.setupItemIOConfig(redSlots, List.of(outputSlot), energySlot, false);
        ConfigInfo itemConfig = configComponent.getConfig(TransmissionType.ITEM);
        if (itemConfig != null) {
            itemConfig.addSlotInfo(DataType.EXTRA, new InventorySlotInfo(true, false, List.of(reagentSlot)));
        }
        configComponent.setupInputConfig(TransmissionType.ENERGY, energyContainer);
        ConfigInfo energy = configComponent.getConfig(TransmissionType.ENERGY);
        if (energy != null) {
            for (RelativeSide side : RelativeSide.values()) {
                energy.setDataType(DataType.INPUT, side);
            }
        }
        // 弹出组件必须存在：TileEntityConfigurableMachine 每 tick 无条件 tickServer()，为 null 会 NPE
        ejectorComponent = new TileComponentEjector(this);
        ejectorComponent.setOutputData(configComponent, TransmissionType.ITEM);
    }

    // ------------------------------------------------------------------
    // 方块属性驱动的能量参数（.withEnergyConfig(usage, storage)）
    // ------------------------------------------------------------------

    /** 基础耗电（FE/t）；工厂里每个真正运行的单元各扣一次。 */
    public static long getBaseEnergyUsage() {
        return Math.max(1, Config.enchantEnergyPerTick);
    }

    /** 基础能量缓存（FE）；工厂按 Mek 工厂公式随单元数放大。 */
    public static long getBaseEnergyCapacity() {
        return Math.max(1, Config.enchantEnergyCapacity);
    }

    /** 能量容器（界面能量条与侧配置的 IO 角色都用它）。 */
    public MachineEnergyContainer<SourceEnchantingRoomTile> getEnergyContainer() {
        return energyContainer;
    }

    // ------------------------------------------------------------------
    // Mek 初始化钩子
    // ------------------------------------------------------------------

    @Override
    protected IEnergyContainerHolder getInitialEnergyContainers(IContentsListener listener) {
        EnergyContainerHelper builder = EnergyContainerHelper.forSideWithConfig(this);
        // 耗电机器：外部可输入，不可抽取
        energyContainer = MachineEnergyContainer.input(this, listener);
        builder.addContainer(energyContainer);
        return builder.build();
    }

    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener) {
        InventorySlotHelper builder = InventorySlotHelper.forSideWithConfig(this);
        List<IInventorySlot> reds = new ArrayList<>(RED_SLOT_COUNT);
        for (int y : RED_SLOT_YS) {
            for (int x : RED_SLOT_XS) {
                reds.add(builder.addSlot(EnchantSlots.single(listener, x, y)));
            }
        }
        redSlots = List.copyOf(reds);
        reagentSlot = builder.addSlot(EnchantSlots.single(listener, SLOT_REAGENT_X, SLOT_REAGENT_Y));
        outputSlot = builder.addSlot(OutputInventorySlot.at(listener, SLOT_OUTPUT_X, SLOT_OUTPUT_Y));
        jarSlot = builder.addSlot(EnchantSlots.jar(listener, SLOT_JAR_X, SLOT_JAR_Y));
        energySlot = builder.addSlot(EnergyInventorySlot.fill(energyContainer, listener,
                SLOT_ENERGY_X, SLOT_ENERGY_Y));
        return builder.build();
    }

    // ------------------------------------------------------------------
    // 单元数与界面读取
    // ------------------------------------------------------------------

    /** 本机的并行单元数：单方块 1，工厂按等级（3 / 5 / 7 / 9）。 */
    protected int unitCount() {
        return 1;
    }

    /** 加工进度（tick）。 */
    public int getProgress() {
        return progress;
    }

    /** 单个单元一次加工所需 tick。 */
    public int getProcessTicks() {
        return Math.max(1, Config.enchantProcessTicks);
    }

    /** 进度百分比（0..1），供进度箭头使用。 */
    public double getScaledProgress() {
        return progress / (double) getProcessTicks();
    }

    /** 上一 tick 的实际耗电（界面能量页签读它）。 */
    public long getLastUsage() {
        return lastUsage;
    }

    // ------------------------------------------------------------------
    // 魔源
    // ------------------------------------------------------------------

    @Override
    public int getSource() {
        return source;
    }

    /**
     * 魔源缓存上限：每单元 {@code Config.enchantSourcePerUnit}，整机按单元数放大；
     * 魔源罐槽提供的额外容量随后接入。
     */
    @Override
    public int getSourceCapacity() {
        return Math.max(1, Config.enchantSourcePerUnit * unitCount());
    }

    /** 写入魔源缓存（越界自动夹紧）。 */
    public void setSource(int value) {
        int clamped = Mth.clamp(value, 0, getSourceCapacity());
        if (clamped != source) {
            source = clamped;
            setChanged();
        }
    }

    /** 界面上的 DUMP 按钮：把魔源缓存清零。 */
    @Override
    public void dump() {
        if (source != 0) {
            source = 0;
            setChanged();
        }
    }

    // ------------------------------------------------------------------
    // 容器追踪器
    // ------------------------------------------------------------------

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableInt.create(this::getSource, this::setSource));
        container.track(SyncableInt.create(this::getProgress, value -> progress = value));
        container.track(SyncableLong.create(this::getLastUsage, value -> lastUsage = value));
    }

    // ------------------------------------------------------------------
    // 存档与随身状态
    // ------------------------------------------------------------------

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        writeItemState(tag);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        readItemState(tag);
    }

    /** 魔源与进度同时进方块存档与物品组件，拆下再放下不丢。 */
    @Override
    protected void writeItemState(CompoundTag tag) {
        tag.putInt(NBT_SOURCE, source);
        tag.putInt(NBT_PROGRESS, progress);
    }

    @Override
    protected void readItemState(CompoundTag tag) {
        setSource(tag.getInt(NBT_SOURCE));
        progress = Mth.clamp(tag.getInt(NBT_PROGRESS), 0, getProcessTicks());
    }
}