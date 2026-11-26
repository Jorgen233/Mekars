package com.jorgen233.mekars.machine.drygmy;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import com.jorgen233.mekars.Config;
import com.jorgen233.mekars.machine.MekarsMachineTile;
import com.jorgen233.mekars.machine.source.SidedSourceCap;
import com.jorgen233.mekars.machine.source.SourceFaces;
import com.jorgen233.mekars.machine.source.SourceInputSlot;
import com.jorgen233.mekars.registry.ModBlocks;
import mekanism.api.IContentsListener;
import mekanism.api.RelativeSide;
import mekanism.api.Upgrade;
import mekanism.api.inventory.IInventorySlot;
import mekanism.common.capabilities.energy.MachineEnergyContainer;
import mekanism.common.capabilities.holder.energy.EnergyContainerHelper;
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.slot.ContainerSlotType;
import mekanism.common.inventory.container.sync.SyncableInt;
import mekanism.common.inventory.slot.BasicInventorySlot;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.inventory.slot.OutputInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.registries.MekanismDataComponents;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.component.TileComponentConfig;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.component.config.slot.InventorySlotInfo;
import mekanism.common.tile.interfaces.IHasDumpButton;
import mekanism.common.util.MekanismUtils;
import mekanism.common.util.UpgradeUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 德格米模拟仓的方块实体：{@code mekars:drygmy_simulator}。
 *
 * <p><b>M2 阶段只搭骨架</b>：机器能在世界里放置、界面与侧配置全部可用、魔源槽 / DUMP / NBT 开关都能操作，
 * 但<b>不实现任何生产逻辑</b>——进度不推进、不扣电、不扣源、不产出战利品。战利品结算见
 * {@link DrygmyLootEngine} 的约定，实装在后续阶段补。</p>
 *
 * <p>槽位坐标与 {@code art/drygmy-simulator/界面坐标.md} 一一对应，界面常量直接引用本类，避免两处漂移。</p>
 *
 * <p>本类不得引用任何 {@code net.minecraft.client.*} 类型。</p>
 */
public class DrygmySimulatorTile extends MekarsMachineTile implements ISourceCap, IHasDumpButton {

    // ------------------------------------------------------------------
    // 存档键
    // ------------------------------------------------------------------

    /** NBT 键：魔源缓存。 */
    public static final String NBT_SOURCE = "Source";
    /** NBT 键：加工进度（tick）。 */
    public static final String NBT_PROGRESS = "Progress";
    /** NBT 键：产出带 NBT 战利品开关。 */
    public static final String NBT_LOOT_NBT = "LootNbt";

    // ------------------------------------------------------------------
    // 版面几何（与界面坐标表成对维护）
    // ------------------------------------------------------------------

    /** 面板宽度：灌注机 176 + 16（输出多一列）。 */
    public static final int PANEL_WIDTH = 192;
    /** 面板高度：与灌注机一致。 */
    public static final int PANEL_HEIGHT = 190;

    /** 竖直魔源条。 */
    public static final int SOURCE_BAR_X = 7;
    public static final int SOURCE_BAR_Y = 15;
    public static final int SOURCE_BAR_WIDTH = 4;
    public static final int SOURCE_BAR_HEIGHT = 52;

    /** DUMP 按钮（清空魔源缓存）。 */
    public static final int DUMP_X = 16;
    public static final int DUMP_Y = 59;

    /** 魔源槽（黄色 EXTRA 槽）。 */
    public static final int SLOT_SOURCE_X = 17;
    public static final int SLOT_SOURCE_Y = 35;

    /** 生物罐主输入槽（红色 INPUT 槽）。 */
    public static final int SLOT_INPUT_X = 51;
    public static final int SLOT_INPUT_Y = 43;

    /** 进度箭头（Mek 固定 32×8，起点与灌注机一致）。 */
    public static final int PROGRESS_X = 72;
    public static final int PROGRESS_Y = 48;

    /** 输出格两列的 x。 */
    public static final int[] OUTPUT_XS = {109, 127};
    /** 输出格三行的 y。 */
    public static final int[] OUTPUT_YS = {25, 43, 61};
    /** 输出格数量（3 行 × 2 列）。 */
    public static final int OUTPUT_SLOT_COUNT = 6;

    /** 能量槽（绿色 POWER 槽）。 */
    public static final int SLOT_ENERGY_X = 153;
    public static final int SLOT_ENERGY_Y = 35;

    /** 右边缘竖直能量条。 */
    public static final int POWER_BAR_X = 180;
    public static final int POWER_BAR_Y = 15;
    public static final int POWER_BAR_HEIGHT = 52;

    /** 玩家背包标题 y 与背包首行坐标（必须与容器偏移一致）。 */
    public static final int INVENTORY_LABEL_Y = 96;
    public static final int INVENTORY_X = 15;
    public static final int INVENTORY_Y = 108;

    // ------------------------------------------------------------------
    // 状态位（界面据此显示停机原因）
    // ------------------------------------------------------------------

    public static final int FLAG_NO_ENERGY = 1;
    public static final int FLAG_MISSING_SOURCE = 1 << 1;
    public static final int FLAG_OUTPUT_FULL = 1 << 2;

    // ------------------------------------------------------------------
    // 字段
    // ------------------------------------------------------------------

    private MachineEnergyContainer<DrygmySimulatorTile> energyContainer;

    /** 魔源槽（宝石 / 宝石块 / 富集宝石 / 源罐，逐 tick 自动折算）。 */
    private SourceInputSlot sourceSlot;
    /** 生物罐输入槽。 */
    private BasicInventorySlot jarSlot;
    /** 输出格，共享战利品缓存。 */
    private List<OutputInventorySlot> outputSlots;
    /** 能量槽。 */
    private EnergyInventorySlot energySlot;

    /** 魔源缓存。 */
    private int source;
    /** 加工进度（tick）；M2 不推进。 */
    private int progress;
    /** 单次结算所需 tick（随速度升级变化，取 Mek 的换算函数）。 */
    private int processTicks = Math.max(1, Config.drygmyProcessTicks);
    /** 状态位。 */
    private int flags;
    /** 是否产出带 NBT 的战利品（机器级开关，默认取配置）。 */
    private boolean lootNbt = Config.drygmyLootNbtDefault;

    public DrygmySimulatorTile(BlockPos pos, BlockState state) {
        this(ModBlocks.DRYGMY_SIMULATOR, pos, state);
    }

    public DrygmySimulatorTile(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state);
        // 槽位与能量容器在 super(...) 期间建好，侧配置只能写在这里
        List<IInventorySlot> outputs = new ArrayList<>(outputSlots.size());
        outputs.addAll(outputSlots);
        configComponent.setupItemIOConfig(List.<IInventorySlot>of(jarSlot), outputs, energySlot, false);
        ConfigInfo itemConfig = configComponent.getConfig(TransmissionType.ITEM);
        if (itemConfig != null) {
            // 魔源槽是 EXTRA：手动放取，自动化不碰
            itemConfig.addSlotInfo(DataType.EXTRA, new InventorySlotInfo(true, false, List.<IInventorySlot>of(sourceSlot)));
            // 默认面配置照 Mek 的机器（参考 ref/mek默认物品配置槽位设置.png，格子布局为上 / 左·前·右 / 后·底）：
            // 右面 = 输出、后面 = 能量槽（充电槽）、底面 = 额外槽（本机的魔源槽），其余三面 = 输入。
            for (RelativeSide side : RelativeSide.values()) {
                itemConfig.setDataType(DataType.INPUT, side);
            }
            itemConfig.setDataType(DataType.OUTPUT, RelativeSide.RIGHT);
            itemConfig.setDataType(DataType.ENERGY, RelativeSide.BACK);
            itemConfig.setDataType(DataType.EXTRA, RelativeSide.BOTTOM);
        }
        configComponent.setupInputConfig(TransmissionType.ENERGY, energyContainer);
        ConfigInfo energy = configComponent.getConfig(TransmissionType.ENERGY);
        if (energy != null) {
            for (RelativeSide side : RelativeSide.values()) {
                energy.setDataType(DataType.INPUT, side);
            }
        }
        // 魔源：六面「接收 / 无」，默认全接收，不可弹出
        SourceFaces.setup(configComponent);
        configComponent.addConfigChangeListener(SourceFaces.TYPE, side -> {
            if (level != null) {
                level.invalidateCapabilities(worldPosition);
            }
        });
        // 只把产物弹出
        ejectorComponent = new TileComponentEjector(this);
        ejectorComponent.setOutputData(configComponent, TransmissionType.ITEM);
    }

    // ------------------------------------------------------------------
    // 方块属性驱动的能量参数
    // ------------------------------------------------------------------

    /** 基础耗电（FE/t）：能量升级会在此基础上按 Mek 公式下调。 */
    public static long getBaseEnergyUsage() {
        return Math.max(1, Config.drygmyEnergyPerTick);
    }

    /** 基础能量缓存（FE）。 */
    public static long getBaseEnergyCapacity() {
        return Math.max(1, Config.drygmyEnergyCapacity);
    }

    /** 本机的能量容器（界面能量条与能量页签要用）。 */
    public MachineEnergyContainer<DrygmySimulatorTile> getEnergyContainer() {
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

    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener) {
        InventorySlotHelper builder = InventorySlotHelper.forSideWithConfig(this);
        sourceSlot = builder.addSlot(SourceInputSlot.at(listener, SLOT_SOURCE_X, SLOT_SOURCE_Y, ContainerSlotType.EXTRA));
        jarSlot = builder.addSlot(DrygmyJarSlot.create(listener, SLOT_INPUT_X, SLOT_INPUT_Y));
        List<OutputInventorySlot> outputs = new ArrayList<>(OUTPUT_SLOT_COUNT);
        for (int row = 0; row < OUTPUT_YS.length; row++) {
            for (int col = 0; col < OUTPUT_XS.length; col++) {
                outputs.add(builder.addSlot(OutputInventorySlot.at(listener, OUTPUT_XS[col], OUTPUT_YS[row])));
            }
        }
        outputSlots = List.copyOf(outputs);
        energySlot = builder.addSlot(EnergyInventorySlot.fill(energyContainer, listener, SLOT_ENERGY_X, SLOT_ENERGY_Y));
        return builder.build();
    }

    /**
     * 服务端每 tick。
     *
     * <p>M2 骨架上只做电力槽回灌与状态位清零：<b>不推进进度、不扣电、不扣源、不产出</b>。</p>
     */
    @Override
    protected boolean onUpdateServer() {
        boolean packet = super.onUpdateServer();
        if (level == null || level.isClientSide) {
            return packet;
        }
        energySlot.fillContainer();
        return packet;
    }

    // ------------------------------------------------------------------
    // 读数（界面与追踪器用）
    // ------------------------------------------------------------------

    /** 当前状态位。 */
    public int getFlags() {
        return flags;
    }

    /** 加工进度（tick）。 */
    public int getProgress() {
        return progress;
    }

    /** 一次结算所需 tick。 */
    public int getProcessTicks() {
        return Math.max(1, processTicks);
    }

    /**
     * 速度升级换算：**直接调用 Mek 的 {@link MekanismUtils#getTicks}**，不自己抄公式，
     * 保证与 Mek 机器同一套换算（含 {@code maxUpgradeMultiplier} 配置与下限 1 tick）。
     */
    @Override
    public void recalculateUpgrades(Upgrade upgrade) {
        super.recalculateUpgrades(upgrade);
        processTicks = MekanismUtils.getTicks(this, Math.max(1, Config.drygmyProcessTicks));
    }

    /**
     * 升级窗口里的效果行。
     *
     * <p>默认实现（{@code ITileUpgradable#getInfo}）对速度用的是**指数**显示（2^卡数），
     * 而 Mek 自己的进度机器（{@code TileEntityProgressMachine}）与工厂都覆写成
     * {@link UpgradeUtils#getMultScaledInfo}，显示的是 {@code maxUpgradeMultiplier^(卡数/上限)}
     * ——也就是 8 张 = 10 倍、32 张 = 10000 倍。本机照 Mek 机器的做法覆写，避免出现 2^n 的读数。</p>
     */
    @Override
    public List<Component> getInfo(Upgrade upgrade) {
        return UpgradeUtils.getMultScaledInfo(this, upgrade);
    }

    /** 进度比例（0..1），进度箭头用。 */
    public double getScaledProgress() {
        return Mth.clamp(progress / (double) getProcessTicks(), 0.0D, 1.0D);
    }

    /** 是否产出带 NBT 的战利品。 */
    public boolean isLootNbtEnabled() {
        return lootNbt;
    }

    /** 设置 NBT 战利品开关（C→S 包调用）。 */
    public void setLootNbt(boolean value) {
        if (lootNbt != value) {
            lootNbt = value;
            setChanged();
        }
    }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableInt.create(this::getProgress, value -> progress = value));
        container.track(SyncableInt.create(this::getSource, this::setSource));
        container.track(SyncableInt.create(this::getFlags, value -> flags = value));
        container.track(SyncableInt.create(() -> lootNbt ? 1 : 0, value -> lootNbt = value != 0));
    }

    // ------------------------------------------------------------------
    // 魔源（ISourceCap）
    // ------------------------------------------------------------------

    /** 按面取魔源能力（面配置为「无」时返回 null）。 */
    @Nullable
    public ISourceCap getSourceCapForSide(@Nullable Direction side) {
        return SourceFaces.allows(this, side) ? new SidedSourceCap(this, this, side) : null;
    }

    @Override
    public int getSource() {
        return source;
    }

    @Override
    public int getSourceCapacity() {
        return Math.max(1, Config.drygmySourceCapacity);
    }

    @Override
    public int getMaxSource() {
        return getSourceCapacity();
    }

    @Override
    public void setMaxSource(int value) {
        // 容量由配置决定，不交给调用方改写
    }

    @Override
    public int getMaxReceive() {
        return Math.max(1, Config.drygmySourceMaxReceive);
    }

    @Override
    public int getMaxExtract() {
        // 吃魔源的机器不往外放
        return 0;
    }

    @Override
    public void setSource(int value) {
        int clamped = Mth.clamp(value, 0, getSourceCapacity());
        if (clamped != source) {
            source = clamped;
            setChanged();
        }
    }

    @Override
    public int receiveSource(int amount, boolean simulate) {
        if (amount <= 0) {
            return 0;
        }
        int accepted = Math.min(amount, getSourceCapacity() - source);
        if (!simulate && accepted > 0) {
            setSource(source + accepted);
        }
        return Math.max(0, accepted);
    }

    @Override
    public int extractSource(int amount, boolean simulate) {
        return 0;
    }

    @Override
    public boolean canAcceptSource(int amount) {
        return getSourceCapacity() - source >= amount;
    }

    @Override
    public boolean canProvideSource(int amount) {
        return false;
    }

    @Override
    public void dump() {
        setSource(0);
        setChanged();
    }

    // ------------------------------------------------------------------
    // 存档：物品与能量由 Mek 基类负责，这里只存业务字段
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

    /** 魔源 / 进度 / NBT 开关同时写进方块存档与物品组件（{@code mekars:machine_state}）。 */
    @Override
    protected void writeItemState(CompoundTag tag) {
        tag.putInt(NBT_SOURCE, source);
        tag.putInt(NBT_PROGRESS, progress);
        tag.putBoolean(NBT_LOOT_NBT, lootNbt);
    }

    @Override
    protected void readItemState(CompoundTag tag) {
        setSource(tag.getInt(NBT_SOURCE));
        progress = Math.max(0, tag.getInt(NBT_PROGRESS));
        if (tag.contains(NBT_LOOT_NBT)) {
            lootNbt = tag.getBoolean(NBT_LOOT_NBT);
        }
    }
}