package com.jorgen233.mekars.machine.enchanting;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import com.hollingsworth.arsnouveau.common.crafting.recipes.ApparatusRecipeInput;
import com.hollingsworth.arsnouveau.common.crafting.recipes.EnchantingApparatusRecipe;
import com.hollingsworth.arsnouveau.common.items.data.BlockFillContents;
import com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry;
import com.jorgen233.mekars.Config;
import com.jorgen233.mekars.machine.ISourceMachine;
import com.jorgen233.mekars.machine.MekarsMachineTile;
import com.jorgen233.mekars.machine.source.SidedSourceCap;
import com.jorgen233.mekars.machine.source.SourceFaces;
import com.jorgen233.mekars.machine.source.SourceJarSlot;
import com.jorgen233.mekars.machine.source.SourceJarTransferBudget;
import com.jorgen233.mekars.machine.tick.ProcessTicks;
import com.jorgen233.mekars.machine.tick.SlotOps;
import com.jorgen233.mekars.registry.ModBlocks;
import com.jorgen233.mekars.sourcejar.SourceJarTier;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.RelativeSide;
import mekanism.api.inventory.IInventorySlot;
import mekanism.common.capabilities.energy.MachineEnergyContainer;
import mekanism.common.capabilities.holder.energy.EnergyContainerHelper;
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.slot.ContainerSlotType;
import mekanism.common.inventory.container.sync.SyncableInt;
import mekanism.common.inventory.container.sync.SyncableLong;
import mekanism.common.inventory.slot.BasicInventorySlot;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.component.config.slot.InventorySlotInfo;
import mekanism.common.tile.component.ITileComponent;
import mekanism.common.tile.interfaces.IHasDumpButton;
import mekanism.common.upgrade.IUpgradeData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * 魔源附魔室的方块实体：{@code mekars:source_enchanting_room}。
 *
 * <p>把 Ars 附魔装置的配方搬进一台 Mek 风格的电动机器：8 个红格当基座物品、1 个黄格当 reagent、
 * 1 个蓝格当产物，外带一个魔源罐槽与一条整机共享的魔源缓存。单方块机器只有 1 个单元，
 * 工厂按等级把单元数放大到 3 / 5 / 7 / 9。</p>
 *
 * <p>一次加工的判定与 Ars 原版一致：红格里的非空物品作为一个<b>无序多重集</b>，必须与配方的
 * {@code pedestalItems} 一一对应（每格只算一个基座条目，数量按 1 参与匹配，0 基座的配方也支持），
 * 黄格物品必须通过配方的 {@code reagent}。结算走 {@code recipe.assemble(...)}，因此本模组那几条
 * 改写了 assemble 的附魔装置配方（魔源罐 / 中转器逐档升级）也能正确搬运内容。</p>
 *
 * <p>强制堆叠：红格与黄格的容量由堆叠档位（1 / 4 / 16 / 64）决定，按档位强制放宽而不是取物品原版上限；
 * 蓝格容量固定 64。堆叠只表示同一套合法摆放能连续重复完成多少次，不会把一个格里的多件拆成多个基座。</p>
 *
 * <p>亚刻：每单元每 tick 从 {@code SlotOps.perSlot} 领一份额度，不跨 tick 结转；速度卡把单次耗时
 * 压到 1 tick 以下时可连续推进并结算多次，由电量和材料封顶。</p>
 *
 * <p>锁定：开关默认开启；开启时黄格非空即该单元锁定，锁定期间该列红格拒绝自动化插入
 * （玩家不受影响），界面画一圈倒角框并标注「已锁定」。黄格取走即解锁。关闭开关会解除
 * 本机全部单元的锁定，但加工只看黄格是否有试剂；同时 reagent 槽并入物品输入通道，
 * 侧配置保留的「额外」通道在锁定关闭期间不再暴露该槽，重新开启后恢复。</p>
 *
 * <p>本类不得引用任何 {@code net.minecraft.client.*} 类型。</p>
 */
public class SourceEnchantingRoomTile extends MekarsMachineTile
        implements ISourceMachine, ISourceCap, IHasDumpButton {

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
    /** NBT 键：各单元进度。 */
    public static final String NBT_PROGRESS = "Progress";
    /** NBT 键：锁定位图。 */
    public static final String NBT_LOCKED = "Locked";
    /** NBT 键：整机单元锁定开关。 */
    public static final String NBT_LOCK_ENABLED = "LockEnabled";
    /** NBT 键：整机共享的激活红格数量。 */
    public static final String NBT_ACTIVE_SLOTS = "ActiveSlots";
    /** NBT 键：强制堆叠档位（红格与黄格容量 1 / 4 / 16 / 64；蓝格固定 64）。 */
    public static final String NBT_STACK_LIMIT = "StackLimit";
    /** 整机共享的激活红格数量下限。 */
    public static final int MIN_ACTIVE_SLOTS = 0;
    /** 整机共享的激活红格数量上限，也是默认值。 */
    public static final int MAX_ACTIVE_SLOTS = RED_SLOT_COUNT;

    // ------------------------------------------------------------------
    // 状态位（界面据此显示停机原因）
    // ------------------------------------------------------------------

    /** 本 tick 有单元在推进。 */
    public static final int FLAG_RUNNING = 1;
    /** 有单元等着开工，但电不够扣一次。 */
    public static final int FLAG_NO_ENERGY = 1 << 1;
    /** 有单元等着开工，但魔源不足配方消耗。 */
    public static final int FLAG_MISSING_SOURCE = 1 << 2;
    /** 有单元配好了，但输出槽收不下产物。 */
    public static final int FLAG_OUTPUT_BLOCKED = 1 << 3;

    // ------------------------------------------------------------------
    // 字段
    // ------------------------------------------------------------------

    private MachineEnergyContainer<SourceEnchantingRoomTile> energyContainer;

    /** 每个单元的红格（行优先，每格 1 件）。 */
    private List<List<BasicInventorySlot>> unitRedSlots;
    /** 每个单元的黄格（reagent）。 */
    private List<BasicInventorySlot> unitReagentSlots;
    /** 每个单元的输出槽。 */
    private List<BasicInventorySlot> unitOutputSlots;
    /** 锁定开启时的输入槽清单：仅有红格。 */
    private List<IInventorySlot> lockedInputSlots;
    /** 锁定关闭时的输入槽清单：每单元红格后紧跟该单元的 reagent 槽。 */
    private List<IInventorySlot> unlockedInputSlots;
    /** 锁定开启时的输入/输出合并槽清单。 */
    private List<IInventorySlot> lockedInputOutputSlots;
    /** 锁定关闭时的输入/输出合并槽清单（输入部分含 reagent）。 */
    private List<IInventorySlot> unlockedInputOutputSlots;
    /** 全部 reagent 槽（按单元顺序）。 */
    private List<IInventorySlot> reagentSlots;
    /** 魔源罐槽：只允许玩家手动放取。 */
    private BasicInventorySlot jarSlot;
    /** 魔源罐与本机器之间的每 tick 搬运额度。 */
    private final SourceJarTransferBudget jarTransferBudget = new SourceJarTransferBudget();
    /** 绿框能量槽。 */
    private EnergyInventorySlot energySlot;

    /** 每个单元的加工进度（tick）。 */
    private int[] unitProgress;
    /** 锁定位图：第 n 位 = 第 n 个单元已锁定。 */
    private int lockedMask;
    /** 整机单元锁定开关；关闭时所有单元解锁，但加工仍按黄格是否有试剂进行。 */
    private boolean lockEnabled = true;
    /** 整机共享的激活红格数量：每个单元只使用索引小于该值的前缀红格。 */
    private int activeSlotCount = MAX_ACTIVE_SLOTS;
    /** 强制堆叠档位：红格与黄格的槽位上限等于它的容量；蓝格产物槽固定为 64。 */
    private EnchantStackMode stackMode = EnchantStackMode.ONE;
    /** 本 tick 是否有单元真正完成了一次配方（tick 末尾统一标脏一次）。 */
    private boolean finishedThisTick;
    /** 每个单元当前匹配到的配方（运行期缓存，不持久化）。 */
    private final EnchantingApparatusRecipe[] unitRecipe = new EnchantingApparatusRecipe[16];
    /**
     * 每个单元当前配方的产物（运行期缓存）。
     *
     * <p>产物在「内容变了、重新匹配」时才算一次：{@code assemble} 要拷基座栈、建配方输入，
     * 逐 tick 算等于每 tick 分配十来个物品栈。运行期间内容不会变，缓存即可。</p>
     */
    private final ItemStack[] unitResult = new ItemStack[16];
    /**
     * 需要重新解析配方的单元位图：红格 / 黄格的内容回调负责置位，初值全脏。
     *
     * <p>这样每 tick 不必比对 8 个红格的内容，只有内容真的变了才做一次匹配。</p>
     */
    private int dirtyMask = -1;
    /** 上次采用的配方索引代际；{@code /reload} 换代时把所有单元标脏。 */
    private int appliedRecipeGeneration = -1;

    /** 整机共享的魔源缓存。 */
    private int source;
    /** 界面同步用的魔源上限（服务端每 tick 刷新，客户端只读）。 */
    private int syncedCapacity = -1;
    /** 聚合后的状态位。 */
    private int flags;
    /** 上一 tick 的实际耗电（界面能量页签读它）。 */
    private long lastUsage;
    /** 单次加工耗时（随速度升级变化）。 */
    private final ProcessTicks processTicks = new ProcessTicks(Config.enchantProcessTicks);

    public SourceEnchantingRoomTile(BlockPos pos, BlockState state) {
        this(ModBlocks.SOURCE_ENCHANTING_ROOM, pos, state);
    }

    public SourceEnchantingRoomTile(Holder<Block> block, BlockPos pos, BlockState state) {
        super(block, pos, state);
        // 槽位与能量容器在 super(...) 期间由 getInitial* 建好，侧配置只能写在这里。
        // 红格按输入、产物按输出（槽底红 / 蓝框与 IO 角色都按它来），reagent 槽同时登记到
        // 输入与 EXTRA 两套槽位信息里，由 getSlots() 按锁定开关决定只从哪一边暴露。
        List<IInventorySlot> baseInputs = new ArrayList<>();
        List<IInventorySlot> bothInputs = new ArrayList<>();
        for (int unit = 0; unit < unitRedSlots.size(); unit++) {
            baseInputs.addAll(unitRedSlots.get(unit));
            bothInputs.addAll(unitRedSlots.get(unit));
            bothInputs.add(unitReagentSlots.get(unit));
        }
        List<IInventorySlot> outputs = new ArrayList<>(unitOutputSlots);
        lockedInputSlots = List.copyOf(baseInputs);
        unlockedInputSlots = List.copyOf(bothInputs);
        reagentSlots = new ArrayList<>(unitReagentSlots);
        List<IInventorySlot> lockedIO = new ArrayList<>(lockedInputSlots);
        lockedIO.addAll(outputs);
        lockedInputOutputSlots = List.copyOf(lockedIO);
        List<IInventorySlot> unlockedIO = new ArrayList<>(unlockedInputSlots);
        unlockedIO.addAll(outputs);
        unlockedInputOutputSlots = List.copyOf(unlockedIO);

        ConfigInfo itemConfig = configComponent.getConfig(TransmissionType.ITEM);
        if (itemConfig != null) {
            SwitchableSlotInfo input = new SwitchableSlotInfo(true, false, unlockedInputSlots,
                    this::currentInputSlots);
            itemConfig.addSlotInfo(DataType.INPUT, input);
            input.useDynamicSlots();
            itemConfig.addSlotInfo(DataType.OUTPUT, new InventorySlotInfo(false, true, outputs));
            SwitchableSlotInfo inputOutput = new SwitchableSlotInfo(true, true, unlockedInputOutputSlots,
                    this::currentInputOutputSlots);
            itemConfig.addSlotInfo(DataType.INPUT_OUTPUT, inputOutput);
            inputOutput.useDynamicSlots();
            SwitchableSlotInfo extra = new SwitchableSlotInfo(true, false, reagentSlots,
                    this::currentExtraSlots);
            itemConfig.addSlotInfo(DataType.EXTRA, extra);
            extra.useDynamicSlots();
            itemConfig.addSlotInfo(DataType.ENERGY, new InventorySlotInfo(true, true, List.of(energySlot)));
        }
        refreshReagentSlotTypes();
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
        // 魔源：六面「接收 / 无」，默认全接收；面被改动后要让邻居重新询问 Ars 的源能力
        SourceFaces.setup(configComponent);
        configComponent.addConfigChangeListener(SourceFaces.TYPE, side -> {
            if (level != null) {
                level.invalidateCapabilities(worldPosition);
            }
        });
    }

    // ------------------------------------------------------------------
    // 方块属性驱动的能量参数（.withEnergyConfig(usage, storage)）
    // ------------------------------------------------------------------

    /** 基础耗电（FE/t）；每个真正运行的单元各扣一次。 */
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
        int units = unitCount();
        int[] progress = new int[units];
        List<List<BasicInventorySlot>> redsByUnit = new ArrayList<>(units);
        List<BasicInventorySlot> reagents = new ArrayList<>(units);
        List<BasicInventorySlot> outputs = new ArrayList<>(units);
        for (int unit = 0; unit < units; unit++) {
            // 锁定位的谓词要捕获循环变量，先存一份 effectively-final 的副本
            final int unitIndex = unit;
            List<BasicInventorySlot> reds = new ArrayList<>(RED_SLOT_COUNT);
            for (int slot = 0; slot < RED_SLOT_COUNT; slot++) {
                final int slotIndex = slot;
                BasicInventorySlot red = builder.addSlot(EnchantSlots.input(listenerForContentChange(unit, listener),
                        redSlotX(unit, slot), redSlotY(unit, slot),
                        () -> isUnitLocked(unitIndex), () -> isRedSlotActive(unitIndex, slotIndex),
                        this::getStackLimit));
                // 侧配置窗口按槽位类型给槽位上色：红格必须标成输入，否则会画成普通槽
                red.setSlotType(ContainerSlotType.INPUT);
                reds.add(red);
            }
            redsByUnit.add(List.copyOf(reds));
            BasicInventorySlot reagent = builder.addSlot(EnchantSlots.reagent(listenerForReagent(unit, listener),
                    reagentSlotX(unit), reagentSlotY(unit), this::getStackLimit));
            reagent.setSlotType(ContainerSlotType.EXTRA);
            reagents.add(reagent);
            outputs.add(builder.addSlot(EnchantSlots.output(listener, outputSlotX(unit), outputSlotY(unit))));
        }
        unitRedSlots = List.copyOf(redsByUnit);
        unitReagentSlots = List.copyOf(reagents);
        unitOutputSlots = List.copyOf(outputs);
        unitProgress = progress;
        jarSlot = builder.addSlot(EnchantSlots.jar(listenerForJar(listener),
                jarSlotX(), jarSlotY(), this::onJarRemoved));
        energySlot = builder.addSlot(EnergyInventorySlot.fill(energyContainer, listener,
                energySlotX(), energySlotY()));
        return builder.build();
    }

    /** 罐槽的 x（工厂把它挪到左下角，覆写本方法）。 */
    protected int jarSlotX() {
        return SLOT_JAR_X;
    }

    /** 罐槽的 y。 */
    protected int jarSlotY() {
        return SLOT_JAR_Y;
    }

    /** 能量槽的 x（工厂把它挪到左上角）。 */
    protected int energySlotX() {
        return SLOT_ENERGY_X;
    }

    /** 能量槽的 y。 */
    protected int energySlotY() {
        return SLOT_ENERGY_Y;
    }

    // ------------------------------------------------------------------
    // 单元几何（工厂按单元重排时覆写这几支）
    // ------------------------------------------------------------------

    /** 本机的并行单元数：单方块 1，工厂按等级（3 / 5 / 7 / 9）。 */
    protected int unitCount() {
        return 1;
    }

    /** 单元数（界面按它遍历）。 */
    public int getUnitCount() {
        return unitCount();
    }

    /** 有效配方数量：已匹配到配方（因而会进入加工）的单元数，Jade 面板用。 */
    public int validRecipeUnits() {
        int valid = 0;
        for (int unit = 0; unit < unitCount(); unit++) {
            if (unitRecipe[unit] != null) {
                valid++;
            }
        }
        return valid;
    }

    /**
     * 黄格的内容回调：在黄格被写入 / 取空的那一次调用里同步刷新该单元的锁定位。
     *
     * <p>锁定判定不走 tick 扫描，而是挂在槽位的「内容变化」回调上：玩家或管道把 reagent 放进来的
     * 同一个调用栈里就把位标起来，因此同 tick 里后续的自动化插入立刻被红格谓词拒绝，
     * 界面也能在本次容器同步里收到新状态，没有肉眼可察的延迟。</p>
     */
    private IContentsListener listenerForReagent(int unit, IContentsListener base) {
        return () -> {
            base.onContentsChanged();
            markUnitDirty(unit);
            // 建槽期间 unitReagentSlots 还没赋值，这里必须防空
            if (unitReagentSlots == null || unit >= unitReagentSlots.size()) {
                return;
            }
            setUnitLocked(unit, lockEnabled && !unitReagentSlots.get(unit).getStack().isEmpty());
        };
    }

    /**
     * 红格的内容回调：内容一变就把该单元标脏，下一 tick 才重新匹配配方。
     *
     * <p>取代了逐 tick 比对 8 个红格内容的做法。</p>
     */
    private IContentsListener listenerForContentChange(int unit, IContentsListener base) {
        return () -> {
            base.onContentsChanged();
            markUnitDirty(unit);
        };
    }

    /** 第 {@code unit} 单元第 {@code slot} 个红格的 x。 */
    protected int redSlotX(int unit, int slot) {
        return RED_SLOT_XS[slot % RED_SLOT_XS.length];
    }

    /** 第 {@code unit} 单元第 {@code slot} 个红格的 y。 */
    protected int redSlotY(int unit, int slot) {
        return RED_SLOT_YS[slot / RED_SLOT_XS.length];
    }

    /** 第 {@code unit} 单元黄格的 x。 */
    protected int reagentSlotX(int unit) {
        return SLOT_REAGENT_X;
    }

    /** 第 {@code unit} 单元黄格的 y。 */
    protected int reagentSlotY(int unit) {
        return SLOT_REAGENT_Y;
    }

    /** 第 {@code unit} 单元输出槽的 x。 */
    protected int outputSlotX(int unit) {
        return SLOT_OUTPUT_X;
    }

    /** 第 {@code unit} 单元输出槽的 y。 */
    protected int outputSlotY(int unit) {
        return SLOT_OUTPUT_Y;
    }

    /** 上锁倒角框的左边界：内容包围盒往左留 7px。 */
    public int unitFrameX(int unit) {
        return Math.min(RED_SLOT_XS[0], SLOT_REAGENT_X) - 7;
    }

    /** 上锁倒角框的上边界：内容包围盒往上留 6px。 */
    public int unitFrameY(int unit) {
        return Math.min(RED_SLOT_YS[0], SLOT_REAGENT_Y) - 6;
    }

    /** 上锁倒角框的宽度。 */
    public int unitFrameWidth(int unit) {
        int right = Math.max(RED_SLOT_XS[RED_SLOT_XS.length - 1] + 17, SLOT_OUTPUT_X + 17);
        return right - unitFrameX(unit) + 1 + 7;
    }

    /** 上锁倒角框的高度。 */
    public int unitFrameHeight(int unit) {
        int bottom = Math.max(RED_SLOT_YS[RED_SLOT_YS.length - 1] + 17, SLOT_REAGENT_Y + 17);
        return bottom - unitFrameY(unit) + 1 + 7;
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
        // 电力槽：把物品里的电灌进机器缓存
        energySlot.fillContainer();
        // 罐槽：把罐里的魔源倒进整机缓存
        tickSourceJar();
        // 上限随罐槽变化，推给客户端供魔源条显示
        int capacity = computeCapacity();
        if (capacity != syncedCapacity) {
            syncedCapacity = capacity;
            setChanged();
        }
        // 配方索引只在 RecipeManager 换过之后重建；代际变了就把所有单元标脏重新匹配
        ApparatusRecipes.ensure(level.getRecipeManager());
        int recipeGeneration = ApparatusRecipes.generation();
        if (recipeGeneration != appliedRecipeGeneration) {
            appliedRecipeGeneration = recipeGeneration;
            dirtyMask = -1;
        }

        int newFlags = 0;
        boolean running = false;
        lastUsage = 0L;
        finishedThisTick = false;
        for (int unit = 0; unit < unitCount(); unit++) {
            int unitFlags = tickUnit(unit);
            newFlags |= unitFlags & (FLAG_NO_ENERGY | FLAG_MISSING_SOURCE | FLAG_OUTPUT_BLOCKED);
            if ((unitFlags & FLAG_RUNNING) != 0) {
                newFlags |= FLAG_RUNNING;
                running = true;
            }
        }
        if (finishedThisTick) {
            // 亚刻下可能一 tick 完成多份：统一在这里标脏一次
            setChanged();
        }
        if (newFlags != flags) {
            flags = newFlags;
            setChanged();
        }
        if (getActive() != running) {
            setActive(running);
        }
        return packet;
    }

    /** 推进一个单元；返回本单元的状态位。 */
    private int tickUnit(int unit) {
        IInventorySlot reagentSlot = unitReagentSlots.get(unit);
        boolean hasReagent = !reagentSlot.getStack().isEmpty();
        setUnitLocked(unit, lockEnabled && hasReagent);
        if (!hasReagent) {
            // 黄格空着 = 没在等料：清掉缓存与进度，安静待机
            unitRecipe[unit] = null;
            unitResult[unit] = ItemStack.EMPTY;
            if (unitProgress[unit] != 0) {
                unitProgress[unit] = 0;
                setChanged();
            }
            return 0;
        }
        EnchantingApparatusRecipe recipe = resolveRecipe(unit);
        if (recipe == null) {
            // 摆着的基座物品还对不上任何配方：待机，不报警
            if (unitProgress[unit] != 0) {
                unitProgress[unit] = 0;
                setChanged();
            }
            return 0;
        }
        ItemStack result = unitResult[unit];
        if (result == null || result.isEmpty()) {
            if (unitProgress[unit] != 0) {
                unitProgress[unit] = 0;
                setChanged();
            }
            return 0;
        }
        if (!canFunction()) {
            // 红石条件不满足：整机暂停，进度保留（红石警告由界面侧判定）
            return 0;
        }
        // 亚刻：每单元每 tick 独立领一份额度，用完即弃，不跨 tick 积累。
        // 档位为 1 时每格只有 1 件，完成一份后必需格变空，循环自然只跑一次。
        long perTick = Math.max(1L, energyContainer.getEnergyPerTick());
        int budget = SlotOps.perSlot(this, Config.enchantProcessTicks);
        int unitFlags = 0;
        boolean ran = false;
        for (int step = 0; step < budget; step++) {
            if (isUnitDirty(unit)) {
                recipe = resolveRecipe(unit);
                if (recipe == null) {
                    if (unitProgress[unit] != 0) {
                        unitProgress[unit] = 0;
                        setChanged();
                    }
                    break;
                }
                result = unitResult[unit];
                if (result == null || result.isEmpty()) {
                    if (unitProgress[unit] != 0) {
                        unitProgress[unit] = 0;
                        setChanged();
                    }
                    break;
                }
            }
            if (!canOutput(unitOutputSlots.get(unit), result)) {
                unitFlags |= FLAG_OUTPUT_BLOCKED;
                break;
            }
            int sourceCost = Math.max(0, recipe.sourceCost());
            if (source < sourceCost) {
                unitFlags |= FLAG_MISSING_SOURCE;
                break;
            }
            long drained = energyContainer.extract(perTick, Action.EXECUTE, AutomationType.INTERNAL);
            if (drained < perTick) {
                // 抽不满就回滚，绝不凭空涨进度
                energyContainer.insert(drained, Action.EXECUTE, AutomationType.INTERNAL);
                unitFlags |= FLAG_NO_ENERGY;
                break;
            }
            lastUsage += drained;
            unitProgress[unit]++;
            ran = true;
            // 进度不逐 tick setChanged：完成时统一标一次就够，否则每 tick 都会把区块标脏
            if (unitProgress[unit] >= getProcessTicks()) {
                int occupiedBefore = occupiedPedestals(unit);
                finishRecipe(unit, recipe, result);
                unitProgress[unit] = 0;
                // 每个实际占用的红格都扣了 1 件：只要有格子空出来，占用格局就变了，当前配方不再成立。
                // 没空出来时物品与组件都没变（只少了数量），缓存仍是同一配方，可直接继续吃本 tick 的剩余额度。
                if (reagentSlot.getStack().isEmpty() || occupiedPedestals(unit) != occupiedBefore) {
                    break;
                }
                dirtyMask &= ~(1 << unit);
            }
        }
        return ran ? FLAG_RUNNING | unitFlags : unitFlags;
    }

    /**
     * 解析该单元当前匹配的配方。
     *
     * <p>不逐 tick 比对内容：红格与黄格的内容回调会把该单元标脏，只有脏了才重新匹配。</p>
     */
    @Nullable
    private EnchantingApparatusRecipe resolveRecipe(int unit) {
        if (!isUnitDirty(unit)) {
            return unitRecipe[unit];
        }
        dirtyMask &= ~(1 << unit);
        ItemStack reagent = unitReagentSlots.get(unit).getStack();
        // 配方匹配只看「哪个格子里有什么」，不看该格堆了多少件：数量一律按 1 交给配方。
        // 一个格子里放 4 个纤维仍然只占 1 个基座格，不能顶 4 个基座格。
        ItemStack matchReagent = reagent.isEmpty() ? reagent : reagent.copyWithCount(1);
        EnchantingApparatusRecipe recipe = ApparatusRecipes.find(level, matchReagent, pedestalStacks(unit));
        unitRecipe[unit] = recipe;
        unitResult[unit] = recipe == null ? ItemStack.EMPTY : assemble(recipe, unit);
        return recipe;
    }

    /** 把某个单元标脏（下一次 tick 重新解析配方）。 */
    private void markUnitDirty(int unit) {
        if (unit >= 0 && unit < 32) {
            dirtyMask |= 1 << unit;
        }
    }

    /** 该单元是否需要重新解析配方。 */
    private boolean isUnitDirty(int unit) {
        return unit >= 0 && unit < 32 && (dirtyMask & (1 << unit)) != 0;
    }

    /** 该单元当前激活前缀里非空红格的数量（一个格只算一个基座条目）。 */
    private int occupiedPedestals(int unit) {
        int occupied = 0;
        List<BasicInventorySlot> slots = unitRedSlots.get(unit);
        for (int index = 0; index < activeSlotCount && index < slots.size(); index++) {
            if (!slots.get(index).getStack().isEmpty()) {
                occupied++;
            }
        }
        return occupied;
    }

    /**
     * 该单元红格里的非空物品（匹配与结算都用这份）。
     *
     * <p>每格只贡献一件：数量强制为 1，堆叠只表示同一套摆放还能重复做几次，
     * 不能把一个格里的多件拆成多个基座条目。</p>
     */
    private List<ItemStack> pedestalStacks(int unit) {
        List<ItemStack> stacks = new ArrayList<>(RED_SLOT_COUNT);
        List<BasicInventorySlot> slots = unitRedSlots.get(unit);
        for (int index = 0; index < activeSlotCount && index < slots.size(); index++) {
            ItemStack stack = slots.get(index).getStack();
            if (!stack.isEmpty()) {
                stacks.add(stack.copyWithCount(1));
            }
        }
        return stacks;
    }

    /** 用当前槽位内容拼出 Ars 的配方输入并结算产物（走 recipe.assemble，兼容自定义组装）。 */
    private ItemStack assemble(EnchantingApparatusRecipe recipe, int unit) {
        ItemStack reagent = unitReagentSlots.get(unit).getStack();
        ApparatusRecipeInput input = new ApparatusRecipeInput(
                reagent.isEmpty() ? reagent : reagent.copyWithCount(1), pedestalStacks(unit), null);
        HolderLookup.Provider registries = level == null ? null : level.registryAccess();
        if (registries == null) {
            return ItemStack.EMPTY;
        }
        return recipe.assemble(input, registries);
    }

    /** 完成一次附魔：红格各 -1、黄格 -1、扣魔源、产物入输出槽。 */
    private void finishRecipe(int unit, EnchantingApparatusRecipe recipe, ItemStack result) {
        List<BasicInventorySlot> slots = unitRedSlots.get(unit);
        for (int index = 0; index < activeSlotCount && index < slots.size(); index++) {
            BasicInventorySlot slot = slots.get(index);
            ItemStack stack = slot.getStack();
            if (!stack.isEmpty()) {
                ItemStack remaining = stack.copy();
                remaining.shrink(1);
                // 用 unchecked 写入：扣料必须真正生效，否则会变成"料没少、产物一直出"
                slot.setStackUnchecked(remaining);
            }
        }
        BasicInventorySlot reagentSlot = unitReagentSlots.get(unit);
        ItemStack reagent = reagentSlot.getStack();
        if (!reagent.isEmpty()) {
            ItemStack remaining = reagent.copy();
            remaining.shrink(1);
            reagentSlot.setStackUnchecked(remaining);
        }
        writeOutput(unitOutputSlots.get(unit), result);
        source = Math.max(0, source - Math.max(0, recipe.sourceCost()));
        finishedThisTick = true;
    }

    /** 把产物写进输出槽；输出槽谓词拒绝插入时用 unchecked 兜底，避免「已扣料扣源但产物丢失」。 */
    private static void writeOutput(BasicInventorySlot slot, ItemStack result) {
        ItemStack remainder = slot.insertItem(result, Action.EXECUTE, AutomationType.INTERNAL);
        if (remainder.isEmpty()) {
            return;
        }
        ItemStack current = slot.getStack();
        ItemStack merged = current.isEmpty() ? remainder.copy() : current.copy();
        if (!current.isEmpty()) {
            merged.setCount(Math.min(slot.getLimit(result), current.getCount() + remainder.getCount()));
        }
        slot.setStackUnchecked(merged);
    }

    /** 输出槽能否收下产物（空格，或同物品且未超槽位上限 64）。 */
    private static boolean canOutput(BasicInventorySlot slot, ItemStack result) {
        if (result.isEmpty()) {
            return false;
        }
        ItemStack current = slot.getStack();
        if (current.isEmpty()) {
            return result.getCount() <= slot.getLimit(result);
        }
        if (!ItemStack.isSameItemSameComponents(current, result)) {
            return false;
        }
        return current.getCount() + result.getCount() <= slot.getLimit(result);
    }

    /** 按已装速度卡重算单次耗时，已推进的进度按比例换算。 */
    private void refreshProcessTicks() {
        processTicks.refresh(this, () -> Config.enchantProcessTicks, (oldTicks, newTicks) -> {
            if (unitProgress == null) {
                return;
            }
            for (int unit = 0; unit < unitProgress.length; unit++) {
                double done = oldTicks <= 0 ? 0.0D : unitProgress[unit] / (double) oldTicks;
                unitProgress[unit] = Mth.clamp((int) Math.round(done * newTicks), 0, newTicks - 1);
            }
        });
    }

    // ------------------------------------------------------------------
    // 锁定
    // ------------------------------------------------------------------

    /** 当前锁定状态下对外暴露的物品输入槽（关闭时每单元红格后附带该单元的 reagent 槽）。 */
    private List<IInventorySlot> currentInputSlots() {
        return lockEnabled ? lockedInputSlots : unlockedInputSlots;
    }

    /** 当前锁定状态下对外暴露的物品输入/输出合并槽。 */
    private List<IInventorySlot> currentInputOutputSlots() {
        return lockEnabled ? lockedInputOutputSlots : unlockedInputOutputSlots;
    }

    /** 当前锁定状态下对外暴露的额外槽；关闭锁定时为空列表但通道选项仍保留。 */
    private List<IInventorySlot> currentExtraSlots() {
        return lockEnabled ? reagentSlots : List.of();
    }

    /** 按锁定开关刷新 reagent 槽在 Mek 侧的容器槽位类型。 */
    private void refreshReagentSlotTypes() {
        if (unitReagentSlots == null) {
            return;
        }
        ContainerSlotType type = lockEnabled ? ContainerSlotType.EXTRA : ContainerSlotType.INPUT;
        for (BasicInventorySlot slot : unitReagentSlots) {
            slot.setSlotType(type);
        }
    }

    /** 锁定开关变化后的统一刷新：槽位类型与邻方物品能力缓存。 */
    private void refreshLockDependentState() {
        refreshReagentSlotTypes();
        if (level != null && !level.isClientSide) {
            level.invalidateCapabilities(worldPosition);
        }
    }

    /** 整机单元锁定开关是否开启。 */
    public boolean isLockEnabled() {
        return lockEnabled;
    }

    /**
     * 切换整机单元锁定开关（服务端调用）。
     *
     * <p>关闭时立即清空全部锁定，共享激活数量保持不变；开启时先把共享激活数量恢复为 8、
     * 标脏全部单元，再按各单元黄格是否非空重建锁定。锁定只影响自动化插入、界面提示和
     * 激活数量，不改变单元是否继续加工。</p>
     */
    public void setLockEnabled(boolean enabled) {
        if (lockEnabled == enabled) {
            return;
        }
        lockEnabled = enabled;
        if (enabled) {
            activeSlotCount = MAX_ACTIVE_SLOTS;
            dirtyMask = -1;
        }
        lockedMask = computeLockedMask();
        refreshLockDependentState();
        setChanged();
    }

    /** 整机共享的激活红格数量（0～8）。 */
    public int getActiveSlotCount() {
        return activeSlotCount;
    }

    /** 第 {@code unit} 单元的第 {@code slot} 个红格是否处于激活前缀内。 */
    public boolean isRedSlotActive(int unit, int slot) {
        return unit >= 0 && unit < unitCount()
                && slot >= 0 && slot < activeSlotCount && slot < RED_SLOT_COUNT;
    }

    /** 第 {@code unit} 单元第 {@code slot} 个红格的界面 x；与槽位使用同一份几何。 */
    public int getRedSlotX(int unit, int slot) {
        return redSlotX(unit, slot);
    }

    /** 第 {@code unit} 单元第 {@code slot} 个红格的界面 y；与槽位使用同一份几何。 */
    public int getRedSlotY(int unit, int slot) {
        return redSlotY(unit, slot);
    }

    /** 当前能否朝 {@code +1} / {@code -1} 方向调整共享激活数量。 */
    public boolean canAdjustActiveSlots(int delta) {
        if (lockEnabled || (delta != 1 && delta != -1)) {
            return false;
        }
        int next = activeSlotCount + delta;
        return next >= MIN_ACTIVE_SLOTS && next <= MAX_ACTIVE_SLOTS;
    }

    /**
     * 服务端调整共享激活数量。
     *
     * <p>减少时先把新停用格中的物品交还玩家，再写入新数量并标脏全部单元；
     * 增加只扩大激活前缀。锁定开启、步长非 ±1 或到达边界时不做任何改动。</p>
     */
    public void adjustActiveSlotCount(int delta, ServerPlayer player) {
        if (!canAdjustActiveSlots(delta)) {
            return;
        }
        int next = activeSlotCount + delta;
        if (next < activeSlotCount) {
            returnSlotsFrom(next, player);
        }
        activeSlotCount = next;
        dirtyMask = -1;
        setChanged();
    }

    /** 把新停用前缀之外的物品清槽并交还玩家；全部清空后才允许调用方写入新数量。 */
    private void returnSlotsFrom(int firstInactive, ServerPlayer player) {
        if (unitRedSlots == null) {
            return;
        }
        for (int unit = 0; unit < unitCount(); unit++) {
            List<BasicInventorySlot> slots = unitRedSlots.get(unit);
            for (int index = firstInactive; index < slots.size(); index++) {
                BasicInventorySlot slot = slots.get(index);
                ItemStack stack = slot.getStack();
                if (stack.isEmpty()) {
                    continue;
                }
                ItemStack refund = stack.copy();
                slot.setStackUnchecked(ItemStack.EMPTY);
                refundStackToPlayer(refund, player);
            }
        }
    }

    /**
     * 让激活前缀覆盖实际内容：锁定开启时固定为 8；关闭时若停用格里仍有物品，
     * 就把数量提高到能覆盖最高非空红格的位置，避免读档后把物品静默隐藏。
     */
    private void ensureActiveSlotsCoverContents() {
        if (lockEnabled) {
            activeSlotCount = MAX_ACTIVE_SLOTS;
            return;
        }
        if (unitRedSlots == null) {
            return;
        }
        int required = activeSlotCount;
        for (int unit = 0; unit < unitCount(); unit++) {
            List<BasicInventorySlot> slots = unitRedSlots.get(unit);
            for (int slot = 0; slot < slots.size(); slot++) {
                if (!slots.get(slot).getStack().isEmpty()) {
                    required = Math.max(required, slot + 1);
                }
            }
        }
        activeSlotCount = required;
    }

    /** 按当前开关与各单元黄格内容计算应处于锁定态的单元位图。 */
    private int computeLockedMask() {
        if (!lockEnabled || unitReagentSlots == null) {
            return 0;
        }
        int mask = 0;
        for (int unit = 0; unit < unitCount(); unit++) {
            if (!unitReagentSlots.get(unit).getStack().isEmpty()) {
                mask |= 1 << unit;
            }
        }
        return mask;
    }

    /** 第 {@code unit} 单元是否已锁定（锁定位图已按开关与黄格内容维护）。 */
    public boolean isUnitLocked(int unit) {
        return unit >= 0 && unit < 32 && (lockedMask & (1 << unit)) != 0;
    }

    private void setUnitLocked(int unit, boolean locked) {
        if (unit < 0 || unit >= 32) {
            return;
        }
        int bit = 1 << unit;
        boolean current = (lockedMask & bit) != 0;
        if (current == locked) {
            return;
        }
        lockedMask = locked ? (lockedMask | bit) : (lockedMask & ~bit);
        setChanged();
    }

    /** 锁定位图（容器同步用）。 */
    public int getLockedMask() {
        return lockedMask;
    }

    // ------------------------------------------------------------------
    // 强制堆叠档位
    // ------------------------------------------------------------------

    /** 当前堆叠档位（界面页签按它选帧）。 */
    public EnchantStackMode getStackMode() {
        EnchantStackMode mode = stackMode;
        return mode == null ? EnchantStackMode.ONE : mode;
    }

    /** 当前堆叠上限：红格与黄格的槽位容量用它；蓝格产物槽固定 64。 */
    public int getStackLimit() {
        EnchantStackMode mode = stackMode;
        return mode == null ? 1 : mode.limit();
    }

    /**
     * 切换整机堆叠档位（服务端调用）。
     *
     * <p>升档直接生效；降档先把所有红格 / 黄格超出新上限的部分退回操作玩家，
     * 背包放不下则掉落。蓝格产物槽容量固定为 64，不参与降档退料。
     * 每个退回小份不超过物品自己的原版最大堆叠数，避免把 64 件不可堆叠装备当成一件塞进背包。
     * 加工进度与当前配方保留。</p>
     */
    public void setStackMode(@Nullable EnchantStackMode mode, ServerPlayer player) {
        if (mode == null || mode == getStackMode()) {
            return;
        }
        if (mode.limit() < getStackLimit()) {
            refundExcessItems(mode.limit(), player);
        }
        stackMode = mode;
        setChanged();
    }

    /** 把堆叠上限降到 {@code newLimit} 时，退还红格与黄格里的超额物品（产物槽固定 64，不受影响）。 */
    private void refundExcessItems(int newLimit, ServerPlayer player) {
        if (unitRedSlots != null) {
            for (List<BasicInventorySlot> slots : unitRedSlots) {
                for (BasicInventorySlot slot : slots) {
                    refundSlotExcess(slot, newLimit, player);
                }
            }
        }
        if (unitReagentSlots != null) {
            for (BasicInventorySlot slot : unitReagentSlots) {
                refundSlotExcess(slot, newLimit, player);
            }
        }
    }

    private static void refundSlotExcess(BasicInventorySlot slot, int newLimit, ServerPlayer player) {
        ItemStack stack = slot.getStack();
        if (stack.isEmpty() || stack.getCount() <= newLimit) {
            return;
        }
        int excess = stack.getCount() - newLimit;
        // 先缩槽再退料：setStackUnchecked 不经过插入谓词，扣减必定生效
        slot.setStackUnchecked(stack.copyWithCount(newLimit));
        refundStackToPlayer(stack.copyWithCount(excess), player);
    }

    /**
     * 把一堆物品退回玩家；超过物品原版最大堆叠数的部分拆成小份再退，
     * 避免 64 件不可堆叠装备被当成一份塞进背包或掉落。
     */
    private static void refundStackToPlayer(ItemStack stack, ServerPlayer player) {
        if (stack.isEmpty()) {
            return;
        }
        int remaining = stack.getCount();
        int chunk = Math.max(1, stack.getMaxStackSize());
        while (remaining > 0) {
            int amount = Math.min(remaining, chunk);
            player.getInventory().placeItemBackInInventory(stack.copyWithCount(amount));
            remaining -= amount;
        }
    }

    // ------------------------------------------------------------------
    // 界面读取
    // ------------------------------------------------------------------

    /** 单个单元一次加工所需 tick（含速度升级）。 */
    public int getProcessTicks() {
        return processTicks.get();
    }

    /** 第 {@code unit} 单元的加工进度（tick）。 */
    public int getProgress(int unit) {
        return unitProgress == null || unit >= unitProgress.length ? 0 : unitProgress[unit];
    }

    /** 第 {@code unit} 单元的进度百分比（0..1），供进度箭头使用。 */
    public double getScaledProgress(int unit) {
        return getProgress(unit) / (double) getProcessTicks();
    }

    /** 聚合状态位（FLAG_*）。 */
    public int getFlags() {
        return flags;
    }

    /** 上一 tick 的实际耗电（界面能量页签读它）。 */
    public long getLastUsage() {
        return lastUsage;
    }

    // ------------------------------------------------------------------
    // 安装器升级
    // ------------------------------------------------------------------

    @Nullable
    @Override
    public IUpgradeData getUpgradeData(HolderLookup.Provider provider) {
        List<ItemStack> pedestals = new ArrayList<>(unitCount() * EnchantItemSlots.REDS_PER_UNIT);
        List<ItemStack> reagents = new ArrayList<>(unitCount());
        List<ItemStack> outputs = new ArrayList<>(unitCount());
        for (int unit = 0; unit < unitCount(); unit++) {
            for (BasicInventorySlot slot : unitRedSlots.get(unit)) {
                pedestals.add(slot.getStack().copy());
            }
            reagents.add(unitReagentSlots.get(unit).getStack().copy());
            outputs.add(unitOutputSlots.get(unit).getStack().copy());
        }
        return new EnchantUpgradeData(provider, redstone, getControlType(), energyContainer, unitProgress.clone(),
                energySlot, List.of(), List.of(), false, getComponents(), source, lockedMask, lockEnabled, activeSlotCount,
                getStackMode(), pedestals, reagents, outputs,
                jarSlot == null ? ItemStack.EMPTY : jarSlot.getStack().copy());
    }

    @Override
    public void parseUpgradeData(HolderLookup.Provider provider, @NotNull IUpgradeData upgradeData) {
        if (!(upgradeData instanceof EnchantUpgradeData data)) {
            super.parseUpgradeData(provider, upgradeData);
            return;
        }
        redstone = data.redstone;
        setControlType(data.controlType);
        energyContainer.setEnergy(data.energyContainer.getEnergy());
        energySlot.deserializeNBT(provider, data.energySlot.serializeNBT(provider));
        for (ITileComponent component : getComponents()) {
            component.read(data.components, provider);
        }
        lockEnabled = data.lockEnabled;
        activeSlotCount = lockEnabled ? MAX_ACTIVE_SLOTS
                : Mth.clamp(data.activeSlotCount, MIN_ACTIVE_SLOTS, MAX_ACTIVE_SLOTS);
        // 先采用来源档位，再搬入可能超过原版堆叠上限的物品
        stackMode = data.stackMode == null ? EnchantStackMode.ONE : data.stackMode;
        lockedMask = 0;
        // 单元内容按角色搬：单机 1 单元 → 工厂时进第 0 单元，其余单元空着；反过来的多单元内容按单元顺序对齐
        int units = unitCount();
        int shared = Math.min(units, Math.min(data.reagents.size(), data.outputs.size()));
        for (int unit = 0; unit < units; unit++) {
            List<BasicInventorySlot> reds = unitRedSlots.get(unit);
            for (int slot = 0; slot < reds.size(); slot++) {
                int index = unit * EnchantItemSlots.REDS_PER_UNIT + slot;
                reds.get(slot).setStack(index < data.pedestals.size() ? data.pedestals.get(index) : ItemStack.EMPTY);
            }
            ItemStack reagent = unit < shared ? data.reagents.get(unit) : ItemStack.EMPTY;
            unitReagentSlots.get(unit).setStack(reagent);
            unitOutputSlots.get(unit).setStack(unit < shared ? data.outputs.get(unit) : ItemStack.EMPTY);
            setUnitLocked(unit, lockEnabled && !reagent.isEmpty());
            unitProgress[unit] = unit < data.progress.length
                    ? Mth.clamp(data.progress[unit], 0, getProcessTicks()) : 0;
        }
        if (jarSlot != null) {
            jarSlot.setStack(data.jar);
        }
        // 来源通常已满足不变量；这里防御性保证搬入内容不会落在未激活格里而不可见。
        ensureActiveSlotsCoverContents();
        setSource(data.source);
        processTicks.invalidate();
        refreshLockDependentState();
        dirtyMask = -1;
        setChanged();
    }

    // ------------------------------------------------------------------
    // 魔源
    // ------------------------------------------------------------------

    @Override
    public int getSource() {
        return source;
    }

    /**
     * 魔源缓存上限：每单元 {@code Config.enchantSourcePerUnit}，整机按单元数放大，再加罐槽里那只罐的容量；
     * 创造源罐直接把上限锁到 {@code Integer.MAX_VALUE}。
     *
     * <p>客户端读同步值：机器槽的内容不在客户端方块实体里，界面只能靠服务端每 tick 推过来的值画魔源条。</p>
     */
    @Override
    public int getSourceCapacity() {
        if (level != null && level.isClientSide) {
            return Math.max(1, syncedCapacity);
        }
        return computeCapacity();
    }

    /** 服务端实际容量。 */
    private int computeCapacity() {
        ItemStack jar = jarStack();
        if (isCreativeJar(jar)) {
            return Integer.MAX_VALUE;
        }
        long total = (long) Config.enchantSourcePerUnit * unitCount() + jarCapacity(jar);
        return (int) Math.min(Integer.MAX_VALUE, Math.max(1L, total));
    }

    /**
     * 写入魔源缓存（服务端越界自动夹紧）。
     *
     * <p>客户端只当镜像：容器同步下来的值不夹紧，避免上限还没到、余量先被压小的时序问题。</p>
     */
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

    /** 界面上的 DUMP 按钮：把魔源缓存清零。 */
    @Override
    public void dump() {
        if (source != 0) {
            source = 0;
            setChanged();
        }
    }

    // ---- ISourceCap：纯消费方，只收不放 ----

    @Override
    public int getMaxSource() {
        return getSourceCapacity();
    }

    @Override
    public void setMaxSource(int value) {
        // 容量由配置与罐槽决定，不交给调用方改写
        setSource(Math.min(source, Math.max(0, value)));
    }

    @Override
    public boolean canAcceptSource(int amount) {
        return amount > 0 && source < getSourceCapacity();
    }

    @Override
    public boolean canProvideSource(int amount) {
        return false;
    }

    @Override
    public int getMaxReceive() {
        return Math.max(1, Config.enchantSourceMaxReceive);
    }

    @Override
    public int getMaxExtract() {
        return 0;
    }

    @Override
    public boolean canReceive() {
        return true;
    }

    @Override
    public boolean canExtract() {
        return false;
    }

    @Override
    public int receiveSource(int amount, boolean simulate) {
        if (amount <= 0) {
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

    /** 按面取魔源能力：该面不是「接收」时返回 null，Ars 的中继器 / 支配之杖不区分面，始终放行。 */
    @Nullable
    public ISourceCap getSourceCapForSide(@Nullable Direction side) {
        return SourceFaces.allows(this, side) ? new SidedSourceCap(this, this, side) : null;
    }

    // ---- 罐槽 ----

    /** 罐槽当前内容（槽子还没建好时给空栈）。 */
    private ItemStack jarStack() {
        return jarSlot == null ? ItemStack.EMPTY : jarSlot.getStack();
    }

    /** 创造源罐：把上限与余量锁死在 {@code Integer.MAX_VALUE}（物品在首次用到时才查注册表）。 */
    @Nullable
    private static Item creativeJarItem;

    private static Item creativeJar() {
        Item cached = creativeJarItem;
        if (cached == null) {
            creativeJarItem = cached = BuiltInRegistries.ITEM.get(
                    ResourceLocation.fromNamespaceAndPath("ars_nouveau", "creative_source_jar"));
        }
        return cached;
    }

    private static boolean isCreativeJar(ItemStack stack) {
        return !stack.isEmpty() && stack.is(creativeJar());
    }

    /** 某只罐能提供的额外容量；创造罐按上限处理。 */
    private static int jarCapacity(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        return isCreativeJar(stack) ? Integer.MAX_VALUE : Math.max(0, SourceJarTier.capacityOf(stack));
    }

    /**
     * 罐子内容变化：只把改动转给机器本身。
     *
     * <p>这里刻意<b>不做</b>余量夹紧——拿走罐子时要先把溢出装回罐子，夹紧的动作交给
     * {@link #onJarRemoved} 在回灌之后统一处理，否则溢出会在回灌前就被丢掉。</p>
     */
    private IContentsListener listenerForJar(IContentsListener base) {
        return base::onContentsChanged;
    }

    /**
     * 罐子被拿走或换成别的罐时调用。
     *
     * <p>拿走（槽里变空）：缓存溢出的部分装回被拿走的那只罐子，装不下的丢弃；
     * 换罐（罐换罐）：按定稿规则不做溢出检测，直接截断到新上限。</p>
     *
     * @param removed 原来那只罐子的物品实例（拿走时就是玩家手里那一个）
     */
    private void onJarRemoved(ItemStack removed) {
        if (removed.isEmpty()) {
            return;
        }
        ItemStack now = jarStack();
        int capacityAfter = jarCapacity(now)
                + (int) Math.min(Integer.MAX_VALUE, (long) Config.enchantSourcePerUnit * unitCount());
        if (now.isEmpty() && !isCreativeJar(removed)) {
            int overflow = source - capacityAfter;
            if (overflow > 0) {
                int stored = SourceJarSlot.getAmount(removed);
                int moved = Math.min(overflow, Math.max(0, jarCapacity(removed) - stored));
                if (moved > 0) {
                    removed.set(DataComponentRegistry.BLOCK_FILL_CONTENTS, new BlockFillContents(stored + moved));
                    source -= moved;
                }
            }
        }
        setSource(source);
        setChanged();
    }

    /**
     * 每 tick 把罐子里的魔源倒进机器缓存，每 tick 最多
     * {@value SourceJarTransferBudget#PER_TICK} 点，直到罐子空或缓存满。
     *
     * <p>创造罐直接锁满，不需要搬运。</p>
     */
    private void tickSourceJar() {
        ItemStack jar = jarStack();
        if (jar.isEmpty()) {
            return;
        }
        if (isCreativeJar(jar)) {
            if (source != Integer.MAX_VALUE) {
                source = Integer.MAX_VALUE;
                setChanged();
            }
            return;
        }
        int space = getSourceCapacity() - source;
        if (space <= 0) {
            return;
        }
        int stored = SourceJarSlot.getAmount(jar);
        if (stored <= 0) {
            return;
        }
        int moved = Math.min(stored, space);
        moved = jarTransferBudget.take(moved, level.getGameTime());
        if (moved <= 0) {
            return;
        }
        if (moved >= stored) {
            jar.remove(DataComponentRegistry.BLOCK_FILL_CONTENTS);
        } else {
            jar.set(DataComponentRegistry.BLOCK_FILL_CONTENTS, new BlockFillContents(stored - moved));
        }
        source += moved;
        // 就地改了罐子的数据组件，通知一次让界面与容器同步跟上
        if (jarSlot != null) {
            jarSlot.onContentsChanged();
        }
        setChanged();
    }

    // ------------------------------------------------------------------
    // 容器追踪器
    // ------------------------------------------------------------------

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableInt.create(() -> syncedCapacity, value -> syncedCapacity = value));
        container.track(SyncableInt.create(this::getSource, this::setSource));
        container.track(SyncableLong.create(this::getLastUsage, value -> lastUsage = value));
        container.track(SyncableInt.create(this::getFlags, value -> flags = value));
        container.track(SyncableInt.create(() -> lockEnabled ? 1 : 0, value -> {
            lockEnabled = value != 0;
            refreshReagentSlotTypes();
        }));
        container.track(SyncableInt.create(this::getActiveSlotCount, value -> activeSlotCount = value));
        container.track(SyncableInt.create(this::getStackLimit,
                value -> stackMode = EnchantStackMode.fromLimit(value)));
        container.track(SyncableInt.create(this::getLockedMask, value -> lockedMask = value));
        container.track(SyncableInt.create(this::getProcessTicks, processTicks::setSynced));
        for (int unit = 0; unit < unitCount(); unit++) {
            final int index = unit;
            container.track(SyncableInt.create(() -> getProgress(index),
                    value -> {
                        if (unitProgress != null && index < unitProgress.length) {
                            unitProgress[index] = value;
                        }
                    }));
        }
    }

    // ------------------------------------------------------------------
    // 存档与随身状态
    // ------------------------------------------------------------------

    /**
     * 取配置卡：在 Mek 的侧配置 / 弹出 / 红石 / 频率等数据之外补上附魔机器自己的三个设置。
     * 物品、进度、魔源和派生锁定标记不属于配置，不写入卡中。
     */
    @Override
    public CompoundTag getConfigurationData(HolderLookup.Provider provider, Player player) {
        CompoundTag data = super.getConfigurationData(provider, player);
        data.putBoolean(NBT_LOCK_ENABLED, lockEnabled);
        data.putInt(NBT_ACTIVE_SLOTS, activeSlotCount);
        data.putInt(NBT_STACK_LIMIT, getStackLimit());
        return data;
    }

    /**
     * 用配置卡：先让 Mek 写回原有设置，再应用卡里的锁定开关、激活数量与堆叠档位。
     *
     * <p>缺少自定义字段的旧卡不改对应设置。新数量小于目标当前可用数量时，先把新停用格里
     * 的物品退回操作玩家；堆叠档位降低时，再把红格与黄格超出新上限的部分退回玩家。</p>
     */
    @Override
    public void setConfigurationData(HolderLookup.Provider provider, Player player, CompoundTag data) {
        super.setConfigurationData(provider, player, data);
        boolean hasLock = data.contains(NBT_LOCK_ENABLED, Tag.TAG_BYTE);
        boolean hasCount = data.contains(NBT_ACTIVE_SLOTS, Tag.TAG_INT);
        boolean hasStack = data.contains(NBT_STACK_LIMIT, Tag.TAG_INT);
        if ((!hasLock && !hasCount && !hasStack) || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        boolean desiredLock = hasLock ? data.getBoolean(NBT_LOCK_ENABLED) : lockEnabled;
        int desiredCount = hasCount
                ? Mth.clamp(data.getInt(NBT_ACTIVE_SLOTS), MIN_ACTIVE_SLOTS, MAX_ACTIVE_SLOTS)
                : activeSlotCount;
        EnchantStackMode desiredStack = hasStack
                ? EnchantStackMode.fromLimit(data.getInt(NBT_STACK_LIMIT))
                : getStackMode();
        applyConfigurationSettings(desiredLock, desiredCount, desiredStack, serverPlayer);
    }

    /** 应用卡里的三个设置：先退回新停用格物品，再按新档位退回超额，最后写设置并刷新派生状态。 */
    private void applyConfigurationSettings(boolean desiredLock, int desiredCount,
                                            EnchantStackMode desiredStack, ServerPlayer player) {
        int targetCount = desiredLock ? MAX_ACTIVE_SLOTS
                : Mth.clamp(desiredCount, MIN_ACTIVE_SLOTS, MAX_ACTIVE_SLOTS);
        if (targetCount < activeSlotCount) {
            returnSlotsFrom(targetCount, player);
        }
        if (desiredStack.limit() < getStackLimit()) {
            refundExcessItems(desiredStack.limit(), player);
        }
        boolean countChanged = activeSlotCount != targetCount;
        boolean enabledNow = desiredLock && !lockEnabled;
        lockEnabled = desiredLock;
        activeSlotCount = targetCount;
        stackMode = desiredStack;
        if (countChanged || enabledNow) {
            dirtyMask = -1;
        }
        lockedMask = computeLockedMask();
        refreshLockDependentState();
        setChanged();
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

    /** 魔源、进度与锁定位图同时进方块存档与物品组件，拆下再放下不丢。 */
    @Override
    protected void writeItemState(CompoundTag tag) {
        tag.putInt(NBT_SOURCE, source);
        tag.putIntArray(NBT_PROGRESS, unitProgress == null ? new int[0] : unitProgress);
        tag.putInt(NBT_LOCKED, lockedMask);
        tag.putBoolean(NBT_LOCK_ENABLED, lockEnabled);
        tag.putInt(NBT_ACTIVE_SLOTS, activeSlotCount);
        tag.putInt(NBT_STACK_LIMIT, getStackLimit());
    }

    @Override
    protected void readItemState(CompoundTag tag) {
        setSource(tag.getInt(NBT_SOURCE));
        // 旧数据没有开关字段，沿用原来的默认开启行为；锁定始终由开关与黄格内容重新推出。
        lockEnabled = !tag.contains(NBT_LOCK_ENABLED) || tag.getBoolean(NBT_LOCK_ENABLED);
        activeSlotCount = tag.contains(NBT_ACTIVE_SLOTS)
                ? Mth.clamp(tag.getInt(NBT_ACTIVE_SLOTS), MIN_ACTIVE_SLOTS, MAX_ACTIVE_SLOTS)
                : MAX_ACTIVE_SLOTS;
        // 旧数据没有堆叠档位字段，按 1 档处理；槽位内容已在 super 读档时按 unchecked 装回
        stackMode = tag.contains(NBT_STACK_LIMIT, Tag.TAG_INT)
                ? EnchantStackMode.fromLimit(tag.getInt(NBT_STACK_LIMIT))
                : EnchantStackMode.ONE;
        ensureActiveSlotsCoverContents();
        lockedMask = computeLockedMask();
        int[] saved = tag.getIntArray(NBT_PROGRESS);
        if (unitProgress != null) {
            for (int unit = 0; unit < unitProgress.length; unit++) {
                unitProgress[unit] = unit < saved.length ? Mth.clamp(saved[unit], 0, getProcessTicks()) : 0;
            }
        }
        processTicks.invalidate();
        refreshLockDependentState();
    }

    /**
     * 侧配置槽位信息：注册时向容器映射登记全部潜在槽位，运行期按 getSlots() 动态切换暴露清单。
     */
    private static final class SwitchableSlotInfo extends InventorySlotInfo {

        private final Supplier<List<IInventorySlot>> dynamicSlots;
        private boolean dynamic;

        private SwitchableSlotInfo(boolean canInput, boolean canOutput, List<IInventorySlot> allSlots,
                                   Supplier<List<IInventorySlot>> dynamicSlots) {
            super(canInput, canOutput, allSlots);
            this.dynamicSlots = dynamicSlots;
        }

        private void useDynamicSlots() {
            dynamic = true;
        }

        @Override
        public List<IInventorySlot> getSlots() {
            return dynamic ? dynamicSlots.get() : super.getSlots();
        }
    }
}
