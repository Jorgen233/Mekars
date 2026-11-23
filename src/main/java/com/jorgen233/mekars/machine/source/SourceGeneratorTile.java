package com.jorgen233.mekars.machine.source;

import com.hollingsworth.arsnouveau.api.source.ISourceTile;
import com.jorgen233.mekars.Config;
import com.jorgen233.mekars.machine.MekarsMachineTile;
import com.jorgen233.mekars.registry.ModBlocks;
import mekanism.api.Action;
import mekanism.api.AutomationType;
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
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 魔源发电机方块实体：{@code mekars:source_generator}。
 *
 * <ol>
 *   <li>魔源不足时节流扫描附近的 {@link ISourceTile}（源罐 / 源井 / 继电器）拉取魔源；</li>
 *   <li>每 tick 消耗 {@code Config.sourcePerTick} 点魔源，把 {@code Config.energyPerTick} FE 写进
 *       {@link MachineEnergyContainer}（容量 = {@code Config.energyCapacity}）；</li>
 *   <li>对外送电交给 {@link TileComponentEjector}（默认六面可输出 + 已开启弹出，速率 = 30 FE/t），
 *       不再自己遍历邻居推电；</li>
 *   <li>运行状态 → {@code setActive(running)}，方块状态用 Mek 的 {@code active} 属性。</li>
 * </ol>
 */
public class SourceGeneratorTile extends MekarsMachineTile {

    /** NBT 键：魔源缓存。 */
    public static final String NBT_SOURCE = "Source";

    /** 魔源缓存（Source）。 */
    private int source;

    /** 拉取扫描节流计数器（不持久化）。 */
    private int pullCooldown;

    /**
     * 能量容器：{@code internal} 语义 = 外部既不能插也不能抽，只准自发自用 + 弹出组件外送。
     */
    private MachineEnergyContainer<SourceGeneratorTile> energyContainer;

    public SourceGeneratorTile(BlockPos pos, BlockState state) {
        this(ModBlocks.SOURCE_GENERATOR, pos, state);
    }

    public SourceGeneratorTile(Holder<Block> block, BlockPos pos, BlockState state) {
        super(block, pos, state);
        // energyContainer 在 super(...) 期间由 getInitialEnergyContainers 赋值，所以配置只能写在这里
        configComponent.setupOutputConfig(TransmissionType.ENERGY, energyContainer);
        ConfigInfo energy = configComponent.getConfig(TransmissionType.ENERGY);
        if (energy != null) {
            // 六面默认都设为输出，并开启弹出：否则机器只发电不送电
            for (RelativeSide side : RelativeSide.values()) {
                energy.setDataType(DataType.OUTPUT, side);
            }
            energy.setEjecting(true);
        }
        ejectorComponent = new TileComponentEjector(this, () -> (long) Math.max(1, Config.energyPerTick), true);
        ejectorComponent.setOutputData(configComponent, TransmissionType.ENERGY);
    }

    // ------------------------------------------------------------------
    // 方块属性驱动的能量参数（withEnergyConfig(usage, storage)）
    // ------------------------------------------------------------------

    /** 基础耗电：发电机不耗电。 */
    public static long getBaseEnergyUsage() {
        return 0L;
    }

    /** 基础能量容量（FE）。 */
    public static long getBaseEnergyCapacity() {
        return Math.max(1, Config.energyCapacity);
    }

    /** 本机的能量容器（GUI 能量条与侧配置的 IO 角色都用它）。 */
    public MachineEnergyContainer<SourceGeneratorTile> getEnergyContainer() {
        return energyContainer;
    }

    // ------------------------------------------------------------------
    // Mek 初始化钩子
    // ------------------------------------------------------------------

    @Override
    protected IEnergyContainerHolder getInitialEnergyContainers(IContentsListener listener) {
        EnergyContainerHelper builder = EnergyContainerHelper.forSideWithConfig(this);
        energyContainer = MachineEnergyContainer.internal(this, listener);
        builder.addContainer(energyContainer);
        return builder.build();
    }

    // ------------------------------------------------------------------
    // 魔源缓存
    // ------------------------------------------------------------------

    @Override
    public int getSource() {
        return source;
    }

    @Override
    public int getSourceCapacity() {
        return Math.max(1, Config.sourceCapacity);
    }

    /** 直接设置魔源缓存（自动夹到 [0, 容量]）。 */
    public void setSource(int value) {
        int clamped = Mth.clamp(value, 0, getSourceCapacity());
        if (clamped != source) {
            source = clamped;
            setChanged();
        }
    }

    @Override
    public int addSourceFromGem(int amount) {
        if (amount <= 0) {
            return 0;
        }
        int accepted = Math.min(amount, getSourceCapacity() - source);
        if (accepted <= 0) {
            return 0;
        }
        setSource(source + accepted);
        return accepted;
    }

    /** 每 tick 消耗的魔源量，clamp 到 [1, 缓存上限]。 */
    public int getSourcePerTick() {
        return Mth.clamp(Config.sourcePerTick, 1, getSourceCapacity());
    }

    /** 剩余扫描冷却 tick。 */
    public int getPullCooldown() {
        return pullCooldown;
    }

    // ------------------------------------------------------------------
    // 服务端 tick
    // ------------------------------------------------------------------

    @Override
    protected boolean onUpdateServer() {
        // 必须先走基类：TileEntityConfigurableMachine 在里面 tick 弹出组件
        boolean packet = super.onUpdateServer();

        boolean changed = false;
        final int capacity = getSourceCapacity();
        final int perTick = getSourcePerTick();

        // 1) 补魔源：只在「不够发电」且冷却结束时扫描一次，避免每 tick 扫一遍立方区域
        if (source < perTick && pullCooldown <= 0) {
            int want = capacity - source;
            if (want > 0) {
                int got = pullSourceFromNearby(level, want);
                if (got > 0) {
                    source += got;
                    changed = true;
                }
            }
            pullCooldown = Math.max(1, Config.sourcePullInterval);
        }
        pullCooldown = Math.max(0, pullCooldown - 1);

        // 2) 发电：魔源够且电池未满；满电即停、掉 1 FE 即续（无滞回）
        boolean running = false;
        final long energyCapacity = Math.max(1L, energyContainer.getMaxEnergy());
        final long energyPerTick = Math.max(1L, Math.min((long) Config.energyPerTick, energyCapacity));
        if (energyContainer.getEnergy() < energyCapacity && source >= perTick) {
            source -= perTick;
            energyContainer.insert(energyPerTick, Action.EXECUTE, AutomationType.INTERNAL);
            running = true;
            changed = true;
        }

        if (changed) {
            setChanged();
        }

        // 3) 主动态由基类属性管理（active 属性来自 Machine 的 ACTIVE_LIGHT）
        if (getActive() != running) {
            setActive(running);
        }
        return packet;
    }

    /**
     * 扫描以自身为中心的立方体区域，从实现 {@link ISourceTile} 的方块实体里抽取魔源。
     *
     * <p>只依赖 Ars 的公开接口，不引用任何 Ars 内部实现类。</p>
     *
     * @return 实际抽到的魔源量
     */
    protected int pullSourceFromNearby(Level level, int want) {
        if (want <= 0 || level == null) {
            return 0;
        }
        final int radius = Mth.clamp(Config.sourceSearchRadius, 1, 16);
        final BlockPos origin = getBlockPos();
        int remaining = want;
        for (BlockPos cursor : BlockPos.betweenClosed(
                origin.offset(-radius, -radius, -radius),
                origin.offset(radius, radius, radius))) {
            if (remaining <= 0) {
                break;
            }
            if (cursor.equals(origin)) {
                continue;
            }
            if (!level.isLoaded(cursor)) {
                continue;
            }
            BlockEntity target = level.getBlockEntity(cursor);
            if (!(target instanceof ISourceTile tile)) {
                continue;
            }
            int available = tile.getSource();
            if (available <= 0) {
                continue;
            }
            // removeSource(int) 返回实际移除量
            int taken = tile.removeSource(Math.min(available, remaining));
            if (taken > 0) {
                remaining -= taken;
                // Ars 的 removeSource 不保证会标脏，这里补一次，避免源罐数值在存盘重载后回滚
                target.setChanged();
            }
        }
        return want - remaining;
    }

    // ------------------------------------------------------------------
    // 存档：只加 Source（能量由 Mek 的容器负责）
    // ------------------------------------------------------------------

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(NBT_SOURCE, source);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        setSource(tag.getInt(NBT_SOURCE));
    }
}