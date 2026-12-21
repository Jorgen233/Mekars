package com.jorgen233.mekars.machine.drygmy;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import com.jorgen233.mekars.Config;
import com.jorgen233.mekars.machine.MekarsMachineTile;
import com.jorgen233.mekars.machine.source.CreativeSourceJar;
import com.jorgen233.mekars.machine.source.SidedSourceCap;
import com.jorgen233.mekars.machine.source.SourceFaces;
import com.jorgen233.mekars.machine.source.SourceInputSlot;
import com.jorgen233.mekars.machine.tick.ProcessTicks;
import com.jorgen233.mekars.machine.tick.SlotOps;
import com.jorgen233.mekars.registry.ModBlocks;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.RelativeSide;
import mekanism.api.Upgrade;
import mekanism.api.inventory.IInventorySlot;
import mekanism.common.block.attribute.Attribute;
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
import mekanism.common.registration.impl.BlockRegistryObject;
import mekanism.common.tier.FactoryTier;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.component.config.slot.InventorySlotInfo;
import mekanism.common.tile.component.ITileComponent;
import mekanism.common.tile.interfaces.IHasDumpButton;
import mekanism.common.upgrade.IUpgradeData;
import mekanism.common.upgrade.MachineUpgradeData;
import mekanism.common.util.MekanismUtils;
import mekanism.common.util.UpgradeUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 德格米模拟工厂的方块实体，四档共用本类：{@code mekars:<tier>_drygmy_simulator_factory}。
 *
 * <p>与单方块模拟仓的差别只有「并行」：每个输入罐各自一份进度与生物罐档案，产物写进**整机共享**的
 * 输出网格（每槽 2 列 × 3 行 = 6 格），魔源缓存也整机共享（配置值 × 槽数）。其余语义（不耗源不推进、
 * 输出满当场销毁、罐子换回来从头跑）与模拟仓完全一致。</p>
 *
 * <p>本类<b>不继承</b> Mek 的 {@code TileEntityFactory}：那套框架把每个并行槽假定成「一进一出 + 配方缓存」，
 * 而本机不进 Mek 配方系统、输出格数是槽数的 6 倍。工厂需要的东西（按档位区分的几何、安装器升级所需的
 * {@code MachineUpgradeData} 迁移）都能在普通机器上做到，少一层别扭的适配。</p>
 *
 * <p>版面常量与 {@code art/drygmy-simulator/工厂界面坐标.md} 一一对应，界面直接引用本类，避免两处漂移。</p>
 *
 * <p>本类不得引用任何 {@code net.minecraft.client.*} 类型。</p>
 */
public class DrygmySimulatorFactoryTile extends MekarsMachineTile implements ISourceCap, IHasDumpButton,
        IDrygmyLootNbt {

    // ------------------------------------------------------------------
    // 存档键
    // ------------------------------------------------------------------

    /** NBT 键：魔源缓存。 */
    public static final String NBT_SOURCE = "Source";
    /** NBT 键：各槽进度（int 数组，长度 = 槽数）。 */
    public static final String NBT_PROGRESS = "Progress";
    /** NBT 键：产出带 NBT 战利品开关。 */
    public static final String NBT_LOOT_NBT = "LootNbt";

    // ------------------------------------------------------------------
    // 版面几何（与工厂界面坐标表成对维护）
    // ------------------------------------------------------------------

    /** 面板高度（四档相同）。 */
    public static final int PANEL_HEIGHT = 222;

    /** 产物网格：每槽 2 列，行数固定 3，列距 18（连续，不留空隙）。 */
    public static final int OUTPUT_ROWS = 3;
    public static final int OUTPUT_STEP = 18;
    public static final int OUTPUT_X0 = 46;
    public static final int OUTPUT_Y0 = 62;

    /** 输入罐行与下行箭头。 */
    public static final int INPUT_Y = 18;
    public static final int ARROW_Y = 38;
    public static final int ARROW_X_OFFSET = 4;

    /** 左上角能量槽 + 右边缘竖直能量条。 */
    public static final int SLOT_ENERGY_X = 7;
    public static final int SLOT_ENERGY_Y = 18;
    public static final int POWER_BAR_Y = 18;
    public static final int POWER_BAR_HEIGHT = 91;

    /** 左下角魔源槽 + 底部横向魔源条 + DUMP：魔源槽底边与魔源条之间 2px，魔源条顶边在产物网格下方 2px。 */
    public static final int SLOT_SOURCE_X = 7;
    public static final int SLOT_SOURCE_Y = 98;
    public static final int SOURCE_BAR_X = 7;
    public static final int SOURCE_BAR_Y = 118;
    public static final int SOURCE_BAR_HEIGHT = 4;
    public static final int DUMP_Y = 118;

    /** 玩家背包标题 y（背包 9 列在面板内居中，见 {@link #inventoryX(FactoryTier)}）。 */
    public static final int INVENTORY_LABEL_Y = 128;
    public static final int INVENTORY_Y = 140;
    /** 背包 9 列的总宽度。 */
    private static final int INVENTORY_WIDTH = 162;

    /** 背包 x：面板宽减 9 列总宽后均分两侧（基础档 7，与设计图一致）。 */
    public static int inventoryX(FactoryTier tier) {
        return (panelWidth(tier) - INVENTORY_WIDTH) / 2;
    }

    // ------------------------------------------------------------------
    // 状态位
    // ------------------------------------------------------------------

    public static final int FLAG_NO_ENERGY = 1;
    public static final int FLAG_MISSING_SOURCE = 1 << 1;
    public static final int FLAG_OUTPUT_FULL = 1 << 2;

    // ------------------------------------------------------------------
    // 字段
    // ------------------------------------------------------------------

    /** 档位（槽数 = {@link FactoryTier#processes}）：从方块属性读，构造期（{@code getInitialInventory}）就能用。 */
    public FactoryTier getTier() {
        FactoryTier tier = Attribute.getTier(getBlockState().getBlock(), FactoryTier.class);
        return tier == null ? FactoryTier.BASIC : tier;
    }

    /**
     * 四档德格米模拟工厂属于同一类配置卡来源，允许跨档复制设置。
     *
     * <p>本类不继承 Mek 的工厂方块实体，没有 {@code AttributeFactoryType}，不能直接用
     * {@code MekanismUtils.isSameTypeFactory}；改用本模组已注册的四档工厂方块判断。
     * 单方块模拟仓不在这个集合里，因此模拟仓与工厂仍不互通。</p>
     */
    @Override
    public boolean isConfigurationDataCompatible(Block sourceBlock) {
        for (BlockRegistryObject<?, ?> factory : ModBlocks.getDrygmyFactories()) {
            if (factory.get() == sourceBlock) {
                return true;
            }
        }
        return false;
    }

    private MachineEnergyContainer<DrygmySimulatorFactoryTile> energyContainer;

    /** 各并行槽的生物罐输入槽。 */
    private List<BasicInventorySlot> jarSlots;
    /** 共享产物格（每槽 6 格，行优先连续排布）。 */
    private List<OutputInventorySlot> outputSlots;
    /** 魔源槽。 */
    private SourceInputSlot sourceSlot;
    /** 能量槽。 */
    private EnergyInventorySlot energySlot;

    /** 魔源缓存（整机共享）。 */
    private int source;
    /** 界面同步用的魔源上限（服务端每 tick 刷新，客户端只读）。 */
    private int syncedCapacity = -1;
    /** 各槽进度（tick）。 */
    private int[] progress;
    /** 单槽一次结算所需 tick（随速度升级变化，换算见 {@link ProcessTicks}）。 */
    private final ProcessTicks processTicks = new ProcessTicks(Config.drygmyProcessTicks);
    /** 每槽一次结算的物资预算。 */
    private int itemsPerCycle = Math.max(1, Config.drygmyLootPerCycle);
    /** 本 tick 从哪一槽开始发额度（每 tick 轮转一格，保证各槽均沾）。 */
    private int rotation;
    /** 各槽的生物罐档案。 */
    @Nullable
    private DrygmyLootEngine.Profile[] profiles;
    /** 各槽档案对应的生物罐内容快照。 */
    private ItemStack[] profileKeys;
    /** 各槽「罐里没有生物」位掩码（同步给界面做悬停提示）。 */
    private int emptyJarMask;
    /** 状态位。 */
    private int flags;
    /** 是否产出带 NBT 的战利品（机器级开关）。 */
    private boolean lootNbt = Config.drygmyLootNbtDefault;

    public DrygmySimulatorFactoryTile(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state);
        int processes = getProcesses();
        progress = new int[processes];
        profileKeys = new ItemStack[processes];
        for (int i = 0; i < processes; i++) {
            profileKeys[i] = ItemStack.EMPTY;
        }
        // 槽位与能量容器在 super(...) 期间建好，侧配置只能写在这里
        configComponent.setupItemIOConfig(List.<IInventorySlot>copyOf(jarSlots), List.<IInventorySlot>copyOf(outputSlots),
                energySlot, false);
        ConfigInfo itemConfig = configComponent.getConfig(TransmissionType.ITEM);
        if (itemConfig != null) {
            // 魔源槽是 EXTRA：手动放取，自动化不碰
            itemConfig.addSlotInfo(DataType.EXTRA, new InventorySlotInfo(true, false, List.<IInventorySlot>of(sourceSlot)));
            // 默认面配置照 Mek 工厂：右面 = 输出、后面 = 能量槽、底面 = 魔源槽，其余三面 = 输入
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
        SourceFaces.setup(configComponent);
        configComponent.addConfigChangeListener(SourceFaces.TYPE, side -> {
            if (level != null) {
                level.invalidateCapabilities(worldPosition);
            }
        });
        ejectorComponent = new TileComponentEjector(this);
        ejectorComponent.setOutputData(configComponent, TransmissionType.ITEM);
    }

    // ------------------------------------------------------------------
    // 档位与几何（界面与容器共用）
    // ------------------------------------------------------------------

    /** 并行槽数（= 输入罐数量）。 */
    public int getProcesses() {
        return getTier().processes;
    }

    /** 产物网格列数：每槽 2 列。 */
    public static int outputColumns(FactoryTier tier) {
        return tier.processes * 2;
    }

    /** 产物格数量：列数 × 3 行。 */
    public static int outputCount(FactoryTier tier) {
        return outputColumns(tier) * OUTPUT_ROWS;
    }

    /** 产物格第 {@code col} 列的 x。 */
    public static int outputX(int col) {
        return OUTPUT_X0 + col * OUTPUT_STEP;
    }

    /** 产物格第 {@code row} 行的 y。 */
    public static int outputY(int row) {
        return OUTPUT_Y0 + row * OUTPUT_STEP;
    }

    /** 第 {@code i} 个输入罐的 x：正对第 2i / 2i+1 两列的接缝。 */
    public static int inputX(int i) {
        return OUTPUT_X0 + OUTPUT_STEP * 2 * i + OUTPUT_STEP / 2;
    }

    /** 面板宽度：产物网格右侧留 22（能量条 12 + 边距）。 */
    public static int panelWidth(FactoryTier tier) {
        return OUTPUT_X0 + outputColumns(tier) * OUTPUT_STEP + 22;
    }

    /** 右边缘竖直能量条 x。 */
    public static int powerBarX(FactoryTier tier) {
        return panelWidth(tier) - 12;
    }

    /** 底部横向魔源条宽度：右端与 DUMP 之间留 4px。 */
    public static int sourceBarWidth(FactoryTier tier) {
        return panelWidth(tier) - 39;
    }

    /** DUMP 按钮 x：魔源条右端再往右 4px。 */
    public static int dumpX(FactoryTier tier) {
        return SOURCE_BAR_X + sourceBarWidth(tier) + 4;
    }

    // ------------------------------------------------------------------
    // 方块属性驱动的能量与魔源参数
    // ------------------------------------------------------------------

    /** 基础耗电（FE/t，每个运行中的槽各扣一次）。 */
    public static long getBaseEnergyUsage() {
        return Math.max(1, Config.drygmyEnergyPerTick);
    }

    /** 基础能量缓存（FE）：按 Mek 工厂公式随并行数放大。 */
    public static long getBaseEnergyCapacity(FactoryTier tier) {
        long base = Math.max(1, Config.drygmyEnergyCapacity);
        return Math.max(base / 2, getBaseEnergyUsage()) * tier.processes;
    }

    /** 本机的能量容器（界面能量条与能量页签要用）。 */
    public MachineEnergyContainer<DrygmySimulatorFactoryTile> getEnergyContainer() {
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
        int processes = getProcesses();
        List<BasicInventorySlot> jars = new ArrayList<>(processes);
        for (int i = 0; i < processes; i++) {
            jars.add(builder.addSlot(DrygmyJarSlot.create(listener, inputX(i), INPUT_Y)));
        }
        jarSlots = List.copyOf(jars);
        List<OutputInventorySlot> outputs = new ArrayList<>(outputCount(getTier()));
        for (int row = 0; row < OUTPUT_ROWS; row++) {
            for (int col = 0; col < outputColumns(getTier()); col++) {
                outputs.add(builder.addSlot(OutputInventorySlot.at(listener, outputX(col), outputY(row))));
            }
        }
        outputSlots = List.copyOf(outputs);
        sourceSlot = builder.addSlot(SourceInputSlot.at(listener, SLOT_SOURCE_X, SLOT_SOURCE_Y, ContainerSlotType.EXTRA));
        energySlot = builder.addSlot(EnergyInventorySlot.fill(energyContainer, listener, SLOT_ENERGY_X, SLOT_ENERGY_Y));
        return builder.build();
    }

    // ------------------------------------------------------------------
    // 服务端 tick
    // ------------------------------------------------------------------

    /**
     * 每个并行槽独立推进：有罐 + 有电就涨进度、扣一次单槽耗电；进度满且整机魔源够就结算一次。
     *
     * <p>任一槽结算都往**同一片**输出格写，所以六列网格是整机共享的缓存。</p>
     */
    @Override
    protected boolean onUpdateServer() {
        boolean packet = super.onUpdateServer();
        if (!(level instanceof ServerLevel serverLevel)) {
            return packet;
        }
        refreshProcessTicks();

        boolean changed = false;
        energySlot.fillContainer();
        // 魔源输入槽：创造源罐锁满缓存，其余物品逐 tick 折算
        int capacity = computeSourceCapacity();
        int fed = sourceSlot.feed(source, capacity, level.getGameTime());
        if (fed != SourceInputSlot.NOTHING_FED) {
            source = fed;
            changed = true;
        }
        // 创造源罐被取走后上限回落，溢出部分直接截断
        if (source > capacity) {
            source = capacity;
            changed = true;
        }
        // 上限随魔源槽变化，推给客户端供魔源条显示
        if (capacity != syncedCapacity) {
            syncedCapacity = capacity;
            changed = true;
        }

        int newFlags = 0;
        boolean running = false;
        int emptyMask = 0;
        long perTick = Math.max(1L, energyContainer.getEnergyPerTick());
        int sourcePerCycle = Math.max(0, Config.drygmySourcePerCycle);
        boolean canFunction = canFunction();

        // 先摸一遍各槽状态：空罐打位、停机槽清零；顺带判断整机还有没有能跑的槽
        boolean anyRunnable = false;
        for (int i = 0; i < progress.length; i++) {
            DrygmyLootEngine.Profile profile = currentProfile(serverLevel, i);
            if (profile.status() == DrygmyLootEngine.JarStatus.EMPTY) {
                emptyMask |= 1 << i;
            }
            if (!profile.isRunnable()) {
                // 没罐 / 空罐 / 黑名单：本槽停机且清零进度，罐子换回来直接从头跑
                if (progress[i] != 0) {
                    progress[i] = 0;
                    changed = true;
                }
                continue;
            }
            anyRunnable = true;
        }

        if (!anyRunnable || !canFunction) {
            // 没槽可跑或红石条件不满足：什么都不做，进度原样保留
        } else {
            // 1) 上一 tick 停在「进度已满、只差魔源」的槽先补这次结算：结算不再吃额度、不吃电
            for (int i = 0; i < progress.length; i++) {
                if (progress[i] < getProcessTicks()) {
                    continue;
                }
                DrygmyLootEngine.Profile profile = currentProfile(serverLevel, i);
                if (!profile.isRunnable()) {
                    continue;
                }
                if (source >= sourcePerCycle) {
                    settle(serverLevel, i, profile);
                    running = true;
                    changed = true;
                } else {
                    newFlags |= FLAG_MISSING_SOURCE;
                }
            }

            // 2) 还有槽能推进才领额度；全都卡在等魔源时不领，免得白攒电量
            boolean anyAdvanceable = false;
            for (int i = 0; i < progress.length; i++) {
                if (progress[i] < getProcessTicks() && currentProfile(serverLevel, i).isRunnable()) {
                    anyAdvanceable = true;
                    break;
                }
            }
            // 亚刻额度只按本 tick 现算（每槽一份），不跨 tick 攒：攒下来的额度一恢复就放成一截进度
            int perSlotOps = anyAdvanceable ? SlotOps.perSlot(this, Config.drygmyProcessTicks) : 0;
            boolean outOfEnergy = false;
            // 从轮转起点发额度：只影响同一 tick 内谁先扣电，各槽额度相同
            for (int n = 0; n < progress.length && !outOfEnergy; n++) {
                int i = Math.floorMod(rotation + n, progress.length);
                DrygmyLootEngine.Profile profile = currentProfile(serverLevel, i);
                if (!profile.isRunnable()) {
                    continue;
                }
                int slotBudget = perSlotOps;
                boolean spent = false;
                while (slotBudget > 0 && progress[i] < getProcessTicks()) {
                    long drained = energyContainer.extract(perTick, Action.EXECUTE, AutomationType.INTERNAL);
                    if (drained < perTick) {
                        energyContainer.insert(drained, Action.EXECUTE, AutomationType.INTERNAL);
                        outOfEnergy = true;
                        break;
                    }
                    progress[i]++;
                    slotBudget--;
                    spent = true;
                    if (progress[i] >= getProcessTicks()) {
                        if (source >= sourcePerCycle) {
                            settle(serverLevel, i, profile);
                        } else {
                            // 进度已满，只差魔源：停在满进度等源，下一步不吃电
                            newFlags |= FLAG_MISSING_SOURCE;
                            break;
                        }
                    }
                }
                if (spent) {
                    running = true;
                    changed = true;
                }
            }
            if (outOfEnergy) {
                newFlags |= FLAG_NO_ENERGY;
            }
            rotation = (rotation + 1) % progress.length;
        }

        if (emptyMask != emptyJarMask) {
            emptyJarMask = emptyMask;
            changed = true;
        }
        if (isOutputFull()) {
            newFlags |= FLAG_OUTPUT_FULL;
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

    /** 第 {@code index} 槽的生物罐档案；内容不变就复用上一份。 */
    private DrygmyLootEngine.Profile currentProfile(ServerLevel serverLevel, int index) {
        ItemStack jar = jarSlots.get(index).getStack();
        DrygmyLootEngine.Profile cached = profiles == null ? null : profiles[index];
        if (cached != null && ItemStack.isSameItemSameComponents(profileKeys[index], jar)) {
            return cached;
        }
        if (profiles == null) {
            profiles = new DrygmyLootEngine.Profile[progress.length];
        }
        profileKeys[index] = jar.isEmpty() ? ItemStack.EMPTY : jar.copy();
        profiles[index] = DrygmyLootEngine.profileOf(serverLevel, Vec3.atCenterOf(worldPosition), jar);
        return profiles[index];
    }

    /** 结算第 {@code index} 槽一次：滚表 → 写共享输出格 → 扣魔源 → 该槽进度清零。 */
    private void settle(ServerLevel serverLevel, int index, DrygmyLootEngine.Profile profile) {
        List<ItemStack> drops = DrygmyLootEngine.collectDrops(serverLevel, profile, lootNbt, itemsPerCycle,
                serverLevel.random);
        for (ItemStack stack : drops) {
            if (!stack.isEmpty()) {
                insertIntoOutputs(stack);
            }
        }
        source = Math.max(0, source - Math.max(0, Config.drygmySourcePerCycle));
        progress[index] = 0;
        setChanged();
    }

    /** 把一份产物塞进共享输出格：先找同类堆叠、再找空位，返回放不下的部分。 */
    private ItemStack insertIntoOutputs(ItemStack stack) {
        ItemStack remaining = stack;
        for (IInventorySlot slot : outputSlots) {
            ItemStack current = slot.getStack();
            if (current.isEmpty() || !ItemStack.isSameItemSameComponents(current, remaining)) {
                continue;
            }
            remaining = slot.insertItem(remaining, Action.EXECUTE, AutomationType.INTERNAL);
            if (remaining.isEmpty()) {
                return ItemStack.EMPTY;
            }
        }
        for (IInventorySlot slot : outputSlots) {
            if (!slot.getStack().isEmpty()) {
                continue;
            }
            remaining = slot.insertItem(remaining, Action.EXECUTE, AutomationType.INTERNAL);
            if (remaining.isEmpty()) {
                return ItemStack.EMPTY;
            }
        }
        return remaining;
    }

    /** 输出格是否已经一个都放不下（每一格都有物品）。 */
    private boolean isOutputFull() {
        for (IInventorySlot slot : outputSlots) {
            if (slot.getStack().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------
    // 升级与读数
    // ------------------------------------------------------------------

    @Override
    public void recalculateUpgrades(Upgrade upgrade) {
        super.recalculateUpgrades(upgrade);
        processTicks.invalidate();
    }

    /** 按已装速度卡重算单槽所需 tick，并顺带刷新产量常数。 */
    private void refreshProcessTicks() {
        itemsPerCycle = Math.max(1, Config.drygmyLootPerCycle);
        processTicks.refresh(this, () -> Config.drygmyProcessTicks, (oldTicks, newTicks) -> {
            // 各槽按比例换算，装卡不会把已经跑的时间抹掉
            for (int i = 0; i < progress.length; i++) {
                double done = oldTicks <= 0 ? 0.0D : progress[i] / (double) oldTicks;
                // 上界取 newTicks - 1：正好等于满进度会卡在「等结算」状态
                progress[i] = Mth.clamp((int) Math.round(done * newTicks), 0, newTicks - 1);
            }
        });
    }

    /** 第 {@code index} 槽的加工进度（tick）。 */
    public int getProgress(int index) {
        return progress[Mth.clamp(index, 0, progress.length - 1)];
    }

    /** 单槽一次结算所需 tick。 */
    public int getProcessTicks() {
        return processTicks.get();
    }

    /** 第 {@code index} 槽的进度比例（0..1），界面箭头用。 */
    public double getScaledProgress(int index) {
        return Mth.clamp(getProgress(index) / (double) getProcessTicks(), 0.0D, 1.0D);
    }

    /** 第 {@code index} 槽的输入槽（界面靠它判断悬停的是不是罐槽）。 */
    public BasicInventorySlot getJarSlot(int index) {
        return jarSlots.get(Mth.clamp(index, 0, jarSlots.size() - 1));
    }

    /** 第 {@code index} 槽的罐里是否没有生物。 */
    public boolean isEmptyJar(int index) {
        return (emptyJarMask & (1 << index)) != 0;
    }

    /** 全部槽的「空罐」位掩码（同步字段）。 */
    public int getEmptyJarMask() {
        return emptyJarMask;
    }

    /** 当前状态位。 */
    public int getFlags() {
        return flags;
    }

    @Override
    public boolean isLootNbtEnabled() {
        return lootNbt;
    }

    @Override
    public void setLootNbt(boolean value) {
        if (lootNbt != value) {
            lootNbt = value;
            setChanged();
        }
    }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        for (int i = 0; i < progress.length; i++) {
            final int index = i;
            container.track(SyncableInt.create(() -> getProgress(index), value -> progress[index] = value));
        }
        container.track(SyncableInt.create(this::getProcessTicks, processTicks::setSynced));
        container.track(SyncableInt.create(() -> syncedCapacity, value -> syncedCapacity = value));
        container.track(SyncableInt.create(this::getSource, this::setSource));
        container.track(SyncableInt.create(this::getFlags, value -> flags = value));
        container.track(SyncableInt.create(this::getEmptyJarMask, value -> emptyJarMask = value));
        container.track(SyncableInt.create(() -> lootNbt ? 1 : 0, value -> lootNbt = value != 0));
    }

    // ------------------------------------------------------------------
    // 魔源（ISourceCap）
    // ------------------------------------------------------------------

    @Nullable
    public ISourceCap getSourceCapForSide(@Nullable Direction side) {
        return SourceFaces.allows(this, side) ? new SidedSourceCap(this, this, side) : null;
    }

    @Override
    public int getSource() {
        return source;
    }

    /**
     * 整机魔源上限：槽里是创造源罐时锁到 {@code Integer.MAX_VALUE}，否则为配置的单槽额度 × 槽数。
     *
     * <p>客户端读同步值，因为槽内容只在服务端。</p>
     */
    @Override
    public int getSourceCapacity() {
        if (level != null && level.isClientSide) {
            return Math.max(1, syncedCapacity);
        }
        return computeSourceCapacity();
    }

    /** 没有创造源罐时的普通魔源上限。 */
    private int baseSourceCapacity() {
        return Math.max(1, Config.drygmySourceCapacity) * getProcesses();
    }

    /** 服务端实际魔源上限：创造源罐把上限锁到 {@code Integer.MAX_VALUE}。 */
    private int computeSourceCapacity() {
        ItemStack stack = sourceSlot == null ? ItemStack.EMPTY : sourceSlot.getStack();
        return CreativeSourceJar.lockedCapacity(stack, baseSourceCapacity());
    }

    @Override
    public int getMaxSource() {
        return getSourceCapacity();
    }

    @Override
    public void setMaxSource(int value) {
        // 容量由配置与档位决定，不交给调用方改写
    }

    @Override
    public int getMaxReceive() {
        return Math.max(1, Config.drygmySourceMaxReceive);
    }

    @Override
    public int getMaxExtract() {
        return 0;
    }

    /**
     * 写入魔源缓存（服务端越界自动夹紧）。
     *
     * <p>客户端只当镜像：容器同步下来的值不夹紧，避免上限还没到、余量先被压小的时序问题。</p>
     */
    @Override
    public void setSource(int value) {
        if (level != null && level.isClientSide) {
            source = Math.max(0, value);
            return;
        }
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
        int accepted = Math.min(Math.min(amount, getMaxReceive()), getSourceCapacity() - source);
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
    // 安装器升级的数据迁移
    // ------------------------------------------------------------------

    @Nullable
    @Override
    public IUpgradeData getUpgradeData(HolderLookup.Provider provider) {
        return new DrygmyUpgradeData(provider, redstone, getControlType(), energyContainer, progress.clone(),
                energySlot, List.copyOf(jarSlots), List.copyOf(outputSlots), getComponents(), source, lootNbt);
    }

    @Override
    public void parseUpgradeData(HolderLookup.Provider provider, IUpgradeData upgradeData) {
        if (!(upgradeData instanceof MachineUpgradeData data)) {
            return;
        }
        setControlType(data.controlType);
        energyContainer.setEnergy(data.energyContainer.getEnergy());
        DrygmyUpgradeMigration.apply(provider, data, progress, jarSlots, outputSlots, energySlot);
        if (upgradeData instanceof DrygmyUpgradeData drygmy) {
            setSource(drygmy.source);
            lootNbt = drygmy.lootNbt;
        }
        for (ITileComponent component : getComponents()) {
            component.read(data.components, provider);
        }
        // 罐子换了位置，档案缓存一并失效，交给下一次 tick 重建
        profiles = null;
        setChanged();
    }

    // ------------------------------------------------------------------
    // 存档
    // ------------------------------------------------------------------

    /** 取配置卡：在 Mek 原有设置之外补上「产出带 NBT 战利品」开关。 */
    @Override
    public CompoundTag getConfigurationData(HolderLookup.Provider provider, Player player) {
        CompoundTag data = super.getConfigurationData(provider, player);
        data.putBoolean(NBT_LOOT_NBT, lootNbt);
        return data;
    }

    /** 用配置卡：先写回 Mek 原有设置，再应用 NBT 开关；旧卡没有该字段时保持目标不变。 */
    @Override
    public void setConfigurationData(HolderLookup.Provider provider, Player player, CompoundTag data) {
        super.setConfigurationData(provider, player, data);
        if (data.contains(NBT_LOOT_NBT, Tag.TAG_BYTE)) {
            setLootNbt(data.getBoolean(NBT_LOOT_NBT));
        }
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

    @Override
    protected void writeItemState(CompoundTag tag) {
        tag.putInt(NBT_SOURCE, source);
        tag.putIntArray(NBT_PROGRESS, progress);
        tag.putBoolean(NBT_LOOT_NBT, lootNbt);
    }

    @Override
    protected void readItemState(CompoundTag tag) {
        setSource(tag.getInt(NBT_SOURCE));
        int[] stored = tag.getIntArray(NBT_PROGRESS);
        for (int i = 0; i < progress.length; i++) {
            progress[i] = i < stored.length ? Mth.clamp(stored[i], 0, getProcessTicks()) : 0;
        }
        if (tag.contains(NBT_LOOT_NBT)) {
            lootNbt = tag.getBoolean(NBT_LOOT_NBT);
        }
        // 运行期缓存全部失效，交给下一次 tick 重新解析
        profiles = null;
        processTicks.invalidate();
    }
}
