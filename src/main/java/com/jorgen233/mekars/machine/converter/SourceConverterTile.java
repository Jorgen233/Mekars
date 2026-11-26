package com.jorgen233.mekars.machine.converter;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import com.jorgen233.mekars.Config;
import com.jorgen233.mekars.machine.ISourceMachine;
import com.jorgen233.mekars.machine.MekarsMachineTile;
import com.jorgen233.mekars.machine.source.SidedSourceCap;
import com.jorgen233.mekars.machine.source.SourceEjector;
import com.jorgen233.mekars.machine.source.SourceFaces;
import com.jorgen233.mekars.machine.source.SourceInputSlot;
import com.jorgen233.mekars.machine.source.SourceJarSlot;
import com.jorgen233.mekars.machine.tick.OpsBudget;
import com.jorgen233.mekars.machine.tick.ProcessTicks;
import com.jorgen233.mekars.registry.ModBlocks;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.RelativeSide;
import mekanism.api.Upgrade;
import mekanism.common.capabilities.energy.MachineEnergyContainer;
import mekanism.common.capabilities.holder.energy.EnergyContainerHelper;
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.sync.SyncableInt;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.inventory.slot.InputInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.ITileComponent;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.component.config.slot.InventorySlotInfo;
import mekanism.common.tile.interfaces.IHasDumpButton;
import mekanism.common.upgrade.IUpgradeData;
import mekanism.common.util.MekanismUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 魔源转化机的方块实体：{@code mekars:source_converter}。
 *
 * <p>把「能折算成魔源的物品」加工成魔源，灌进自己的缓存再按需推出。物品到魔源的折算值由
 * {@link SourceInputSlot#getConversionValue} 给出（宝石 1 倍、宝石块 4 倍、富集宝石 8 倍），
 * 因此本机没有配方表，只有一条固定的「一件 = 一份」的加工流程。</p>
 *
 * <p>机器形态照 Mek 的化学氧化机：单输入槽 + 单电力槽 + 内部缓存 + 进度条，耗时取
 * {@code Config.converterProcessTicks}（默认 100 tick，与氧化机一致）。产物不进物品槽，
 * 而是进魔源缓存；缓存由侧配置里的「魔源」页按「输出 / 无」六面控制，自动弹出发开时每 tick
 * 用 {@link SourceEjector} 推给相邻方块。</p>
 *
 * <p>本机是纯产出方：对外不接收魔源（{@link #receiveSource} 恒 0），只允许按面抽取。</p>
 *
 * <p>本类不得引用任何 {@code net.minecraft.client.*} 类型。</p>
 */
public class SourceConverterTile extends MekarsMachineTile
        implements ISourceCap, ISourceMachine, IHasDumpButton {

    // ------------------------------------------------------------------
    // 存档键
    // ------------------------------------------------------------------

    /** NBT 键：魔源缓存。 */
    public static final String NBT_SOURCE = "Source";
    /** NBT 键：加工进度（tick）。 */
    public static final String NBT_PROGRESS = "Progress";

    // ------------------------------------------------------------------
    // 槽位坐标（与界面一致，照化学氧化机）
    // ------------------------------------------------------------------

    /** 输入槽坐标（红色 INPUT 槽）。 */
    public static final int SLOT_INPUT_X = 26;
    public static final int SLOT_INPUT_Y = 36;
    /** 电力槽坐标（绿色 POWER 槽）。 */
    public static final int SLOT_ENERGY_X = 152;
    public static final int SLOT_ENERGY_Y = 14;
    /** 魔源罐槽坐标（蓝色 OUTPUT 槽，照化学氧化机的化学品输出槽）。 */
    public static final int SLOT_JAR_X = 152;
    public static final int SLOT_JAR_Y = 55;

    // ------------------------------------------------------------------
    // 状态位（界面据此显示停机原因）
    // ------------------------------------------------------------------

    public static final int FLAG_RUNNING = 1;
    /** 缓存装不下这一件的产出：不开工、进度原地保留。 */
    public static final int FLAG_SOURCE_FULL = 1 << 1;
    public static final int FLAG_NO_ENERGY = 1 << 2;

    // ------------------------------------------------------------------
    // 字段
    // ------------------------------------------------------------------

    private MachineEnergyContainer<SourceConverterTile> energyContainer;

    private InputInventorySlot inputSlot;
    private EnergyInventorySlot energySlot;
    /** 魔源罐输出槽：把缓存灌进槽里的 Ars 源罐。 */
    private SourceJarSlot jarSlot;

    /** 魔源缓存。 */
    private int source;
    /** 加工进度（tick）。 */
    private int progress;
    /** 单件转化所需 tick（随速度升级变化，换算见 {@link ProcessTicks}）。 */
    private final ProcessTicks processTicks = new ProcessTicks(Config.converterProcessTicks);
    /** 亚刻额度（Mek 的 getOperationsPerTick + 跨 tick 顺延）。 */
    private final OpsBudget opsBudget = new OpsBudget(1024);
    /** 状态位。 */
    private int flags;

    public SourceConverterTile(BlockPos pos, BlockState state) {
        this(ModBlocks.SOURCE_CONVERTER, pos, state);
    }

    public SourceConverterTile(Holder<Block> block, BlockPos pos, BlockState state) {
        super(block, pos, state);
        // 槽位与能量容器在 super(...) 期间由 getInitial* 建好，侧配置只能写在这里
        ConfigInfo itemConfig = configComponent.getConfig(TransmissionType.ITEM);
        if (itemConfig != null) {
            // 罐子槽只登记在「输出」里：槽底纹（蓝框）与侧配置的 IO 角色都按它来，
            // 玩家手动放空罐、管道抽走装满的罐；输入槽只进不出
            itemConfig.addSlotInfo(DataType.INPUT, new InventorySlotInfo(true, false, inputSlot));
            itemConfig.addSlotInfo(DataType.OUTPUT, new InventorySlotInfo(false, true, jarSlot));
            itemConfig.addSlotInfo(DataType.INPUT_OUTPUT, new InventorySlotInfo(true, true, List.of(inputSlot, jarSlot)));
        }
        configComponent.setupInputConfig(TransmissionType.ENERGY, energyContainer);
        ConfigInfo energy = configComponent.getConfig(TransmissionType.ENERGY);
        if (energy != null) {
            for (RelativeSide side : RelativeSide.values()) {
                energy.setDataType(DataType.INPUT, side);
            }
        }
        // 魔源：六面「输出 / 无」，默认全无、自动弹出默认关
        SourceFaces.setupOutput(configComponent);
        configComponent.addConfigChangeListener(SourceFaces.TYPE, side -> {
            if (level != null) {
                level.invalidateCapabilities(worldPosition);
            }
        });
        // 弹出组件必须存在：TileEntityConfigurableMachine 每 tick 无条件 tickServer()，为 null 会 NPE。
        // 本机没有物品产物，所以不设置 output data；魔源弹出另由 SourceEjector 处理。
        ejectorComponent = new TileComponentEjector(this);
    }

    // ------------------------------------------------------------------
    // 方块属性驱动的能量参数（.withEnergyConfig(usage, storage)）
    // ------------------------------------------------------------------

    /** 基础耗电（FE/t）：能量升级会在此基础上按 Mek 公式下调。 */
    public static long getBaseEnergyUsage() {
        return Math.max(1, Config.converterEnergyPerTick);
    }

    /** 基础能量缓存（FE）：能量升级会在此基础上按 Mek 公式放大。 */
    public static long getBaseEnergyCapacity() {
        return Math.max(1, Config.converterEnergyCapacity);
    }

    /** 能量容器（界面能量条与侧配置的 IO 角色都用它）。 */
    public MachineEnergyContainer<SourceConverterTile> getEnergyContainer() {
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
        inputSlot = builder.addSlot(InputInventorySlot.at(SourceConverterTile::isConvertible, listener,
                SLOT_INPUT_X, SLOT_INPUT_Y));
        energySlot = builder.addSlot(EnergyInventorySlot.fill(energyContainer, listener,
                SLOT_ENERGY_X, SLOT_ENERGY_Y));
        jarSlot = builder.addSlot(SourceJarSlot.at(listener, SLOT_JAR_X, SLOT_JAR_Y));
        return builder.build();
    }

    /** 这个物品能被转化吗（折算值大于 0）。 */
    public static boolean isConvertible(ItemStack stack) {
        return SourceInputSlot.getConversionValue(stack) > 0;
    }

    // ------------------------------------------------------------------
    // 升级
    // ------------------------------------------------------------------

    @Override
    public void recalculateUpgrades(Upgrade upgrade) {
        super.recalculateUpgrades(upgrade);
        refreshProcessTicks();
    }

    /**
     * 按已装速度卡重算单件耗时，直接取 Mek 的 {@link MekanismUtils#getTicks}，与 Mek 机器同步。
     *
     * <p>已推进的进度按比例换算，装卸卡都不清零。</p>
     */
    private void refreshProcessTicks() {
        processTicks.refresh(this, () -> Config.converterProcessTicks, (oldTicks, newTicks) -> {
            double done = oldTicks <= 0 ? 0.0D : progress / (double) oldTicks;
            progress = Mth.clamp((int) Math.round(done * newTicks), 0, newTicks - 1);
        });
    }

    // ------------------------------------------------------------------
    // 服务端 tick
    // ------------------------------------------------------------------

    @Override
    protected boolean onUpdateServer() {
        boolean packet = super.onUpdateServer();
        if (level == null || level.isClientSide) {
            return packet;
        }
        refreshProcessTicks();

        int newFlags = 0;
        boolean running = false;
        boolean changed = false;

        // 电力槽：把物品里的电灌进机器缓存
        energySlot.fillContainer();

        int value = SourceInputSlot.getConversionValue(inputSlot.getStack());
        boolean hasInput = value > 0;
        int capacity = getSourceCapacity();
        boolean spaceOk = hasInput && source + value <= capacity;
        if (hasInput && !spaceOk) {
            newFlags |= FLAG_SOURCE_FULL;
        }

        if (hasInput && spaceOk && canFunction()) {
            long perTick = Math.max(1L, energyContainer.getEnergyPerTick());
            // 亚刻额度：速度卡把耗时压到 1 tick 以下时，一次 tick 内连续转化多件
            int work = opsBudget.take(this, Config.converterProcessTicks);
            boolean outOfEnergy = false;
            while (work > 0 && progress < getProcessTicks()) {
                int current = SourceInputSlot.getConversionValue(inputSlot.getStack());
                if (current <= 0 || source + current > capacity) {
                    break;
                }
                if (energyContainer.getEnergy() < perTick) {
                    outOfEnergy = true;
                    break;
                }
                // 推进一格扣一格的电
                energyContainer.extract(perTick, Action.EXECUTE, AutomationType.INTERNAL);
                work--;
                progress++;
                running = true;
                changed = true;
                if (progress >= getProcessTicks()) {
                    finishConversion(current);
                }
            }
            if (outOfEnergy) {
                newFlags |= FLAG_NO_ENERGY;
            }
            opsBudget.carry(work);
        } else if (progress != 0 && (!hasInput || !spaceOk)) {
            // 缺料或缓存装不下：进度归零；红石条件不满足时原地暂停
            progress = 0;
            opsBudget.reset();
            changed = true;
        }

        // 罐子槽优先：槽里有源罐就先把魔源灌进罐子，剩下的再按输出面推出去
        if (source > 0) {
            int left = jarSlot.fillFrom(source);
            if (left != source) {
                source = left;
                changed = true;
            }
        }

        // 自动弹出：把缓存推进输出面相邻的方块（一 tick 内推完，受目标容量限制）
        if (source > 0) {
            int left = SourceEjector.push(level, worldPosition, this, source);
            if (left != source) {
                source = left;
                changed = true;
            }
        }

        if (running) {
            newFlags |= FLAG_RUNNING;
        }
        if (newFlags != flags) {
            flags = newFlags;
            changed = true;
        }
        if (changed) {
            setChanged();
        }
        if (getActive() != running) {
            setActive(running);
        }
        return packet;
    }

    /** 完成一件转化：扣 1 个输入、把折算值写进魔源缓存。 */
    private void finishConversion(int value) {
        ItemStack input = inputSlot.getStack();
        if (!input.isEmpty()) {
            ItemStack remaining = input.copy();
            remaining.shrink(1);
            // 用 unchecked 写入：扣料必须真正生效，否则会变成「料没少、魔源一直涨」
            inputSlot.setStackUnchecked(remaining);
        }
        source = Math.min(getSourceCapacity(), source + Math.max(0, value));
        progress = 0;
        setChanged();
    }

    // ------------------------------------------------------------------
    // 界面读取
    // ------------------------------------------------------------------

    /** 加工进度（tick）。 */
    public int getProgress() {
        return progress;
    }

    /** 单件转化所需 tick（含速度升级）。 */
    public int getProcessTicks() {
        return processTicks.get();
    }

    /** 进度百分比（0..1），供进度箭头使用。 */
    public double getScaledProgress() {
        return progress / (double) getProcessTicks();
    }

    /** 状态位（FLAG_*）。 */
    public int getFlags() {
        return flags;
    }

    // ------------------------------------------------------------------
    // 容器追踪器
    // ------------------------------------------------------------------

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableInt.create(this::getProgress, value -> progress = value));
        container.track(SyncableInt.create(this::getSource, this::setSource));
        container.track(SyncableInt.create(this::getFlags, value -> flags = value));
        container.track(SyncableInt.create(this::getProcessTicks, processTicks::setSynced));
    }

    // ------------------------------------------------------------------
    // 魔源（ISourceCap）
    // ------------------------------------------------------------------

    @Override
    public int getSource() {
        return source;
    }

    @Override
    public int getSourceCapacity() {
        return Math.max(1, Config.converterSourceCapacity);
    }

    /**
     * 按面取魔源能力：该面不是「输出」时返回 {@code null}，NeoForge 便认为这一面没有源能力。
     *
     * <p>不区分面的查询一律返回能力：Ars 的中继器 / 分流器就是这么取能力的，它们不受六面配置约束。</p>
     */
    @Nullable
    public ISourceCap getSourceCapForSide(@Nullable Direction side) {
        return SourceFaces.allowsOutput(this, side) ? SidedSourceCap.output(this, this, side) : null;
    }

    @Override
    public int getMaxSource() {
        // 容量由配置决定，不交给调用方改写
        return getSourceCapacity();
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
    public void setMaxSource(int value) {
        // 只夹紧当前值，不改容量
        setSource(Math.min(source, Math.max(0, value)));
    }

    @Override
    public boolean canAcceptSource(int amount) {
        // 纯产出方：不接受外部灌源
        return false;
    }

    @Override
    public boolean canProvideSource(int amount) {
        return amount > 0 && source > 0;
    }

    @Override
    public int getMaxExtract() {
        return Math.max(1, Config.converterSourceMaxEmit);
    }

    @Override
    public int getMaxReceive() {
        return 0;
    }

    @Override
    public boolean canExtract() {
        return true;
    }

    @Override
    public boolean canReceive() {
        return false;
    }

    @Override
    public int receiveSource(int amount, boolean simulate) {
        return 0;
    }

    @Override
    public int extractSource(int amount, boolean simulate) {
        if (amount <= 0) {
            return 0;
        }
        int taken = Math.min(amount, source);
        if (taken <= 0) {
            return 0;
        }
        if (!simulate) {
            source -= taken;
            setChanged();
        }
        return taken;
    }

    /** 界面的 DUMP 按钮：把魔源缓存直接清零。 */
    @Override
    public void dump() {
        setSource(0);
        setChanged();
    }

    // ------------------------------------------------------------------
    // 安装器升级的数据迁移
    // ------------------------------------------------------------------

    /**
     * 安装器升级时把能量、进度、槽位内容、侧配置与魔源一起交出去。
     *
     * <p>基类的 {@code MachineUpgradeData} 不含魔源，所以用 {@link ConverterUpgradeData} 多带一份；
     * 目标机器（转化工厂）也是按这个类型取回魔源。</p>
     */
    @Nullable
    @Override
    public IUpgradeData getUpgradeData(HolderLookup.Provider provider) {
        return new ConverterUpgradeData(provider, redstone, getControlType(), energyContainer, new int[]{progress},
                energySlot, List.of(inputSlot), List.of(jarSlot), false, getComponents(), new int[]{source});
    }

    @Override
    public void parseUpgradeData(HolderLookup.Provider provider, @NotNull IUpgradeData upgradeData) {
        if (upgradeData instanceof ConverterUpgradeData data) {
            redstone = data.redstone;
            setControlType(data.controlType);
            energyContainer.setEnergy(data.energyContainer.getEnergy());
            if (data.progress.length > 0) {
                progress = Mth.clamp(data.progress[0], 0, getProcessTicks());
            }
            energySlot.deserializeNBT(provider, data.energySlot.serializeNBT(provider));
            if (!data.inputSlots.isEmpty()) {
                inputSlot.deserializeNBT(provider, data.inputSlots.getFirst().serializeNBT(provider));
            }
            if (!data.outputSlots.isEmpty()) {
                jarSlot.setStack(data.outputSlots.getFirst().getStack());
            }
            for (ITileComponent component : getComponents()) {
                component.read(data.components, provider);
            }
            setSource(data.source.length > 0 ? data.source[0] : 0);
            processTicks.invalidate();
            setChanged();
        } else {
            super.parseUpgradeData(provider, upgradeData);
        }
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

    /**
     * 魔源与进度同时写进方块存档与物品组件（{@code mekars:machine_state}），拆下再放下不丢。
     */
    @Override
    protected void writeItemState(CompoundTag tag) {
        tag.putInt(NBT_SOURCE, source);
        tag.putInt(NBT_PROGRESS, progress);
    }

    @Override
    protected void readItemState(CompoundTag tag) {
        setSource(tag.getInt(NBT_SOURCE));
        progress = Mth.clamp(tag.getInt(NBT_PROGRESS), 0, getProcessTicks());
        processTicks.invalidate();
    }
}