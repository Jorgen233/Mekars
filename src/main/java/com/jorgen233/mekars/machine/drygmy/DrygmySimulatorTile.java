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
 * 德格米模拟仓的方块实体：{@code mekars:drygmy_simulator}。
 *
 * <p>机器形态由 Mek 的机器框架提供（能量容器、侧配置、安全、红石、比较器、升级组件、容器追踪器、
 * 物品/能量/魔源能力），本类只负责德格米业务：</p>
 * <ol>
 *   <li>按主输入槽里的生物罐判定状态（没罐 / 空罐 / 黑名单 / 可生产）；</li>
 *   <li>可生产且有电时推进进度并扣电，进度满后攒够魔源就结算一次；</li>
 *   <li>结算交给 {@link DrygmyLootEngine}，产物写进 3×2 输出格，放不下的部分直接销毁；输出格满时
 *       机器级告警一直挂着，直到玩家清理；</li>
 *   <li>进度 / 魔源 / 罐状态 / 警告位通过容器追踪器同步给界面，不单独发包。</li>
 * </ol>
 *
 * <p>本阶段是<b>朴素实现</b>：每槽每 tick 最多结算一次，不缓存战利品表、不做亚刻、不做每刻上限、
 * 不做「输出满跳过滚表」——那些属于后续性能阶段。</p>
 *
 * <p>槽位坐标与 {@code art/drygmy-simulator/界面坐标.md} 一一对应，界面常量直接引用本类，避免两处漂移。</p>
 *
 * <p>本类不得引用任何 {@code net.minecraft.client.*} 类型。</p>
 */
public class DrygmySimulatorTile extends MekarsMachineTile implements ISourceCap, IHasDumpButton,
        IDrygmyLootNbt {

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
    /** 面板高度：内容（输出格底边 79）到背包标题留 7px，不再像灌注机那样多留一截空白。 */
    public static final int PANEL_HEIGHT = 180;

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
    public static final int INVENTORY_LABEL_Y = 86;
    public static final int INVENTORY_X = 15;
    public static final int INVENTORY_Y = 98;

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
    /** 界面同步用的魔源上限（服务端每 tick 刷新，客户端只读）。 */
    private int syncedCapacity = -1;
    /** 加工进度（tick）。 */
    private int progress;
    /** 单次结算所需 tick（随速度升级变化，换算见 {@link ProcessTicks}）。 */
    private final ProcessTicks processTicks = new ProcessTicks(Config.drygmyProcessTicks);
    /** 每槽一次结算的物资预算（配置折叠后的常数，随配置刷新）。 */
    private int itemsPerCycle = Math.max(1, Config.drygmyLootPerCycle);
    /** 生物罐档案；槽里那堆物品不变就一直复用（不缓存滚表结果本身）。 */
    @Nullable
    private DrygmyLootEngine.Profile profile;
    /** 档案对应的生物罐内容快照。 */
    private ItemStack profileKey = ItemStack.EMPTY;
    /** 罐里是否没有能复原的生物（同步给界面；小模型生物肉眼难分辨，界面要说一句）。 */
    private boolean emptyJar;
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
     * <p>顺序：对齐处理时间 → 电力槽回灌 → 魔源槽折算 → 按罐状态推进 / 结算 → 汇总状态位。</p>
     *
     * <p>没罐、空罐与黑名单罐都<b>不推进、不耗电、不耗源</b>，也不产生任何告警（只在悬停槽时说明原因）。</p>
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
        DrygmyLootEngine.Profile jar = currentProfile(serverLevel);
        emptyJar = jar.status() == DrygmyLootEngine.JarStatus.EMPTY;

        if (!jar.isRunnable()) {
            // 没罐 / 空罐 / 黑名单：停机且清零进度，罐子换回来直接从头跑
            if (progress != 0) {
                progress = 0;
                changed = true;
            }
        } else if (canFunction()) {
            long perTick = Math.max(1L, energyContainer.getEnergyPerTick());
            int sourcePerCycle = Math.max(0, Config.drygmySourcePerCycle);

            // 上一 tick 停在「进度已满、只差魔源」的槽先补这次结算：结算本身不再吃额度、不吃电
            if (progress >= getProcessTicks()) {
                if (source >= sourcePerCycle) {
                    settle(serverLevel, jar);
                    running = true;
                    changed = true;
                } else {
                    newFlags |= FLAG_MISSING_SOURCE;
                }
            }
            // 亚刻额度只按本 tick 现算，不跨 tick 攒：攒下来的额度一通电就放成一截进度
            int budget = progress < getProcessTicks() ? SlotOps.perSlot(this, Config.drygmyProcessTicks) : 0;
            boolean outOfEnergy = false;
            while (budget > 0 && progress < getProcessTicks()) {
                long drained = energyContainer.extract(perTick, Action.EXECUTE, AutomationType.INTERNAL);
                if (drained < perTick) {
                    energyContainer.insert(drained, Action.EXECUTE, AutomationType.INTERNAL);
                    outOfEnergy = true;
                    break;
                }
                progress++;
                budget--;
                running = true;
                changed = true;
                if (progress >= getProcessTicks()) {
                    if (source >= sourcePerCycle) {
                        settle(serverLevel, jar);
                    } else {
                        // 进度已满，只差魔源：停在满进度等源，下一步不吃电
                        newFlags |= FLAG_MISSING_SOURCE;
                        break;
                    }
                }
            }
            if (outOfEnergy) {
                newFlags |= FLAG_NO_ENERGY;
            }
        }

        if (isOutputFull()) {
            // 「输出槽已满」是**当前状态**而不是某次结算的残留：输出格一直满着就一直挂着，
            // 玩家清理后自动消失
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

    /**
     * 按槽里的生物罐取档案；生物罐内容不变就复用上一份，避免每 tick 复原一次实体。
     *
     * <p>内容判定用「物品 + 组件」，所以玩家把罐子换成另一只生物会立刻重建。</p>
     */
    private DrygmyLootEngine.Profile currentProfile(ServerLevel serverLevel) {
        ItemStack jar = jarSlot.getStack();
        if (profile != null && ItemStack.isSameItemSameComponents(profileKey, jar)) {
            return profile;
        }
        profileKey = jar.isEmpty() ? ItemStack.EMPTY : jar.copy();
        profile = DrygmyLootEngine.profileOf(serverLevel, Vec3.atCenterOf(worldPosition), jar);
        return profile;
    }

    /**
     * 结算一次：滚表 → 写输出格 → 扣魔源 → 进度清零。
     *
     * <p>写不下（或同类已满）的产物<b>直接销毁</b>；输出格是否已满由 {@link #isOutputFull()} 每 tick
     * 反映成机器级告警，所以玩家清空输出后告警会自己消失。</p>
     */
    private void settle(ServerLevel serverLevel, DrygmyLootEngine.Profile jar) {
        List<ItemStack> drops = DrygmyLootEngine.collectDrops(serverLevel, jar, lootNbt, itemsPerCycle,
                serverLevel.random);
        for (ItemStack stack : drops) {
            if (stack.isEmpty()) {
                continue;
            }
            insertIntoOutputs(stack);
        }
        source = Math.max(0, source - Math.max(0, Config.drygmySourcePerCycle));
        progress = 0;
        setChanged();
    }

    /**
     * 输出格是否已经放不下新东西。
     *
     * <p>判据是「每一格都非空」，不是「都堆满」：产物可能是机器里还没有的新类型，
     * 那种情况下哪怕有空余堆叠空间也塞不进去，所以只要六格全占满就算满。</p>
     */
    private boolean isOutputFull() {
        for (IInventorySlot slot : outputSlots) {
            if (slot.getStack().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /**
     * 把一份产物塞进输出格：**先找同类堆叠，再找空位**，返回放不下的部分。
     *
     * <p>两遍扫描是有意的：单遍按顺序插会把新物品塞进更靠前的空格，留下后面半满的同类格子，
     * 与 Mek 机器的观感不一致。</p>
     */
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

    /** 主输入槽（生物罐）。 */
    public BasicInventorySlot getJarSlot() {
        return jarSlot;
    }

    /**
     * 罐里是否没有能复原的生物。
     *
     * <p>界面据此在生物罐槽的悬停提示里说一句「收容罐里没有生物」：罐子本身很小，装了体型极小的
     * 生物（比如蜘蛛眼大小的模型）时肉眼分辨不出来，机器又安静地不工作，玩家会以为机器坏了。</p>
     */
    public boolean isEmptyJar() {
        return emptyJar;
    }

    /** 一次结算所需 tick。 */
    public int getProcessTicks() {
        return processTicks.get();
    }

    /**
     * 速度升级换算：装 / 卸卡时进度按比例换算，不会把已经跑的时间抹掉；实际换算放在每 tick 开头
     * （{@link #refreshProcessTicks()}），存档重载后也会在下一 tick 自动对齐。
     */
    @Override
    public void recalculateUpgrades(Upgrade upgrade) {
        super.recalculateUpgrades(upgrade);
        processTicks.invalidate();
    }

    /** 按已装速度卡重算单次所需 tick，并顺带刷新产量常数（配置重载后立刻生效）。 */
    private void refreshProcessTicks() {
        itemsPerCycle = Math.max(1, Config.drygmyLootPerCycle);
        processTicks.refresh(this, () -> Config.drygmyProcessTicks, (oldTicks, newTicks) -> {
            double done = oldTicks <= 0 ? 0.0D : progress / (double) oldTicks;
            // 上界取 newTicks - 1：正好等于满进度会卡在「等结算」状态，下一次换卡也进不去推进分支
            progress = Mth.clamp((int) Math.round(done * newTicks), 0, newTicks - 1);
        });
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
        container.track(SyncableInt.create(this::getProcessTicks, processTicks::setSynced));
        container.track(SyncableInt.create(() -> syncedCapacity, value -> syncedCapacity = value));
        container.track(SyncableInt.create(this::getSource, this::setSource));
        container.track(SyncableInt.create(this::getFlags, value -> flags = value));
        container.track(SyncableInt.create(() -> emptyJar ? 1 : 0, value -> emptyJar = value != 0));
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

    /**
     * 魔源缓存上限：槽里是创造源罐时锁到 {@code Integer.MAX_VALUE}，否则为配置的单槽值。
     *
     * <p>客户端读同步值：机器槽的内容不在客户端方块实体里，界面只能靠服务端每 tick 推过来的值画魔源条。</p>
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
        return Math.max(1, Config.drygmySourceCapacity);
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
        return new DrygmyUpgradeData(provider, redstone, getControlType(), energyContainer, new int[]{progress},
                energySlot, List.of(jarSlot), List.copyOf(outputSlots), getComponents(), source, lootNbt);
    }

    @Override
    public void parseUpgradeData(HolderLookup.Provider provider, IUpgradeData upgradeData) {
        if (!(upgradeData instanceof MachineUpgradeData data)) {
            return;
        }
        setControlType(data.controlType);
        energyContainer.setEnergy(data.energyContainer.getEnergy());
        // 迁移助手按下标写数组，所以先包一层临时数组再把进度取回来
        int[] migrated = new int[]{progress};
        DrygmyUpgradeMigration.apply(provider, data, migrated, List.of(jarSlot), outputSlots, energySlot);
        progress = migrated[0];
        if (upgradeData instanceof DrygmyUpgradeData drygmy) {
            setSource(drygmy.source);
            lootNbt = drygmy.lootNbt;
        }
        for (ITileComponent component : getComponents()) {
            component.read(data.components, provider);
        }
        // 罐子换了位置，档案缓存一并失效
        profile = null;
        setChanged();
    }

    // ------------------------------------------------------------------
    // 存档：物品与能量由 Mek 基类负责，这里只存业务字段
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
