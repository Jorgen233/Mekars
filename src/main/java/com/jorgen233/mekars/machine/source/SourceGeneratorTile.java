package com.jorgen233.mekars.machine.source;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import com.jorgen233.mekars.Config;
import com.jorgen233.mekars.client.sound.MekarsMachineSound;
import com.jorgen233.mekars.machine.ISourceMachine;
import com.jorgen233.mekars.machine.MachineItemState;
import com.jorgen233.mekars.registry.ModBlocks;
import com.jorgen233.mekars.registry.ModDataComponents;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.RelativeSide;
import mekanism.common.capabilities.energy.BasicEnergyContainer;
import mekanism.common.capabilities.energy.MachineEnergyContainer;
import mekanism.common.capabilities.holder.energy.EnergyContainerHelper;
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.integration.energy.BlockEnergyCapabilityCache;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.sync.SyncableInt;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.util.CableUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 魔源发电机方块实体：{@code mekars:source_generator}。
 *
 * <p>结构照 Mek 的热力发电机：</p>
 * <ul>
 *   <li>能量只从<b>正面</b>（机器朝向那一面）输出，{@link BasicEnergyContainer#output} 只挂在
 *       {@link RelativeSide#FRONT} 上，每 tick 由 {@link CableUtils#emit} 主动推给正面的邻居；</li>
 *   <li>没有侧配置组件与弹出组件，界面也不再有侧配置 / 物流页签；</li>
 *   <li>物品槽两格：魔源输入槽 {@code (17,35)} 与充电槽 {@code (143,35)}；</li>
 *   <li>魔源来自输入槽（宝石 500、宝石块 2000、富集魔源宝石 4000、源罐逐 tick 抽干）与 Ars 中继器推送
 *       （实现 {@link ISourceCap}，能力注册见 {@code ModCapabilities}）。</li>
 * </ul>
 *
 * <p>数值（默认配置）：发电 640 J/t（界面 256 FE/t，恰好等于 1 台德格米模拟仓的每槽耗电），
 * 每 tick 消耗 4 点魔源，即每 1 点魔源发 160 J（界面 64 FE）——是灌注一颗魔源宝石生产成本
 * （32 FE/源）的 2 倍；内部能量缓存 128,000 J（51.2 kFE），魔源缓存 20,000。</p>
 */
public class SourceGeneratorTile extends TileEntityMekanism implements ISourceCap, ISourceMachine {

    /** NBT 键：魔源缓存。 */
    public static final String NBT_SOURCE = "Source";

    /** 能量的唯一输出面：机器正面。 */
    private static final RelativeSide[] ENERGY_SIDES = {RelativeSide.FRONT};

    /** 魔源输入槽坐标（与界面一致）。 */
    public static final int SOURCE_SLOT_X = 17;
    public static final int SOURCE_SLOT_Y = 35;

    /** 充电槽坐标（与界面一致）。 */
    public static final int CHARGE_SLOT_X = 143;
    public static final int CHARGE_SLOT_Y = 35;

    /** 魔源缓存（Source）。 */
    private int source;

    private BasicEnergyContainer energyContainer;
    private SourceInputSlot sourceSlot;
    private EnergyInventorySlot energySlot;

    /** 正面对外送电的目标缓存，朝向变化时置空重建。 */
    @Nullable
    private List<BlockEnergyCapabilityCache> outputCaches;

    public SourceGeneratorTile(BlockPos pos, BlockState state) {
        this(ModBlocks.SOURCE_GENERATOR, pos, state);
    }

    public SourceGeneratorTile(Holder<Block> block, BlockPos pos, BlockState state) {
        super(block, pos, state);
    }

    // ------------------------------------------------------------------
    // Mek 初始化钩子（在 super(...) 期间调用，字段不要在声明处初始化）
    // ------------------------------------------------------------------

    @Override
    protected IEnergyContainerHolder getInitialEnergyContainers(IContentsListener listener) {
        EnergyContainerHelper builder = EnergyContainerHelper.forSide(facingSupplier);
        // 容量与方块属性里声明的能量配置保持一致；output 语义 = 外部只能取、插入只允许机器自己
        energyContainer = builder.addContainer(
                BasicEnergyContainer.output(MachineEnergyContainer.validateBlock(this).getStorage(), listener),
                ENERGY_SIDES);
        return builder.build();
    }

    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener) {
        // 这里依赖 energyContainer：Mek 先建能量容器、后建物品槽
        InventorySlotHelper builder = InventorySlotHelper.forSide(facingSupplier);
        sourceSlot = builder.addSlot(SourceInputSlot.at(listener, SOURCE_SLOT_X, SOURCE_SLOT_Y));
        energySlot = builder.addSlot(EnergyInventorySlot.drain(energyContainer, listener, CHARGE_SLOT_X, CHARGE_SLOT_Y));
        return builder.build();
    }

    // ------------------------------------------------------------------
    // 方块属性驱动的能量参数（withEnergyConfig(usage, storage)）
    // ------------------------------------------------------------------

    /** 发电机不耗电。 */
    public static long getBaseEnergyUsage() {
        return 0L;
    }

    /** 内部能量缓存（FE）。 */
    public static long getBaseEnergyCapacity() {
        return Math.max(1, Config.energyCapacity);
    }

    /** 本机的能量容器（界面能量条与充电槽都用它）。 */
    public BasicEnergyContainer getEnergyContainer() {
        return energyContainer;
    }

    /** 单 tick 最多往外送多少 FE：发电量的两倍，避免满电时被单 tick 速率卡住。 */
    public long getMaxOutput() {
        return Math.max(1L, Config.energyPerTick) * 2L;
    }

    // ------------------------------------------------------------------
    // 服务端 tick
    // ------------------------------------------------------------------

    /** 运转声由本模组统一调度（见 {@code MekarsMachineSound}），关掉 Mek 那条会重复创建实例的路径。 */
    @Override
    protected void onUpdateClient() {
        super.onUpdateClient();
        if (level != null && level.isClientSide) {
            MekarsMachineSound.tick(this);
        }
    }

    @Override
    protected boolean canPlaySound() {
        return false;
    }

    @Override
    protected boolean onUpdateServer() {
        boolean sendUpdatePacket = super.onUpdateServer();

        // 1) 充电槽：把机器内部 FE 灌进可充能物品
        energySlot.drainContainer();

        // 2) 输入槽：源罐逐 tick 抽，宝石 / 宝石块按整件折算
        boolean changed = absorbSourceFromSlot();

        // 3) 发电：红石条件不满足（canFunction 为 false）就不发电；魔源够且电池没满时每 tick 产电
        final int perTick = getSourcePerTick();
        final long needed = energyContainer.getMaxEnergy() - energyContainer.getEnergy();
        boolean running = false;
        if (canFunction() && needed > 0L && source >= perTick) {
            source -= perTick;
            long produced = Math.min(Math.max(1L, Config.energyPerTick), needed);
            energyContainer.insert(produced, Action.EXECUTE, AutomationType.INTERNAL);
            running = true;
            changed = true;
        }

        if (changed) {
            setChanged();
        }
        if (getActive() != running) {
            setActive(running);
        }

        // 4) 正面对外送电
        emitEnergy();
        return sendUpdatePacket;
    }

    /**
     * 从输入槽吸收魔源（罐逐 tick 抽干、宝石 / 宝石块整件折算，逻辑见 {@link SourceInputSlot#feed(int, int, long)}）。
     *
     * @return 是否真的发生了搬运（调用方据此标脏）
     */
    private boolean absorbSourceFromSlot() {
        if (sourceSlot == null || level == null) {
            return false;
        }
        int fed = sourceSlot.feed(source, getSourceCapacity(), level.getGameTime());
        if (fed == SourceInputSlot.NOTHING_FED) {
            return false;
        }
        source = fed;
        return true;
    }

    /** 把内部能量推给正面相邻的方块 / 电缆。 */
    private void emitEnergy() {
        if (!canFunction()) {
            return;
        }
        if (outputCaches == null) {
            Direction facing = getDirection();
            outputCaches = new ArrayList<>(ENERGY_SIDES.length);
            for (RelativeSide side : ENERGY_SIDES) {
                Direction direction = side.getDirection(facing);
                outputCaches.add(BlockEnergyCapabilityCache.create(
                        (ServerLevel) level, worldPosition.relative(direction), direction.getOpposite()));
            }
        }
        CableUtils.emit(outputCaches, energyContainer, getMaxOutput());
    }

    @Override
    protected void invalidateDirectionCaches(Direction newDirection) {
        super.invalidateDirectionCaches(newDirection);
        outputCaches = null;
    }

    /** 每 tick 消耗的魔源量，clamp 到 [1, 缓存上限]。 */
    public int getSourcePerTick() {
        return Mth.clamp(Config.sourcePerTick, 1, getSourceCapacity());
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
        return Math.max(1, Config.sourceCapacity);
    }

    /**
     * 按面查询魔源能力。
     *
     * <p>发电机没有接受魔源的面：带方向查询一律返回 {@code null}，按面取能力的管道等自动化不会与它连接。
     * 不带方向的查询仍返回自身，Ars 中继器等不看方向的外部来源可以继续灌源。</p>
     */
    @Nullable
    public ISourceCap getSourceCapForSide(@Nullable Direction side) {
        return side == null ? this : null;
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
        return amount > 0 && source < getSourceCapacity();
    }

    @Override
    public boolean canProvideSource(int amount) {
        // 本机是魔源消耗方，不对外供源
        return false;
    }

    @Override
    public int getMaxExtract() {
        return 0;
    }

    @Override
    public int getMaxReceive() {
        return Math.max(1, Config.sourceMaxReceive);
    }

    @Override
    public boolean canExtract() {
        return false;
    }

    @Override
    public boolean canReceive() {
        return true;
    }

    @Override
    public int receiveSource(int amount, boolean simulate) {
        if (amount <= 0 || !canReceive()) {
            return 0;
        }
        int accepted = Math.min(Math.min(amount, getMaxReceive()), getSourceCapacity() - source);
        if (accepted <= 0) {
            return 0;
        }
        if (!simulate) {
            source += accepted;
            setChanged();
        }
        return accepted;
    }

    @Override
    public int extractSource(int amount, boolean simulate) {
        return 0;
    }

    // ------------------------------------------------------------------
    // 同步与存档
    // ------------------------------------------------------------------

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableInt.create(this::getSource, this::setSource));
    }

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
     * 拆下时把魔源缓存写进物品组件（{@code mekars:machine_state}），放下时再装回来。
     *
     * <p>本机不继承本模组的机器基类（直接是 {@link TileEntityMekanism}），所以自己接这两个钩子。</p>
     */
    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        MachineItemState.collect(builder, this::writeItemState);
    }

    @Override
    protected void applyImplicitComponents(BlockEntity.DataComponentInput input) {
        super.applyImplicitComponents(input);
        MachineItemState.apply(input.get(ModDataComponents.MACHINE_STATE), this::readItemState);
    }

    /** 魔源缓存同时写进方块存档与物品组件，拆下再放下不丢。 */
    private void writeItemState(CompoundTag tag) {
        tag.putInt(NBT_SOURCE, source);
    }

    private void readItemState(CompoundTag tag) {
        setSource(tag.getInt(NBT_SOURCE));
    }
}
