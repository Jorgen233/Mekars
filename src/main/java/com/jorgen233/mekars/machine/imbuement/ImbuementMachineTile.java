package com.jorgen233.mekars.machine.imbuement;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import com.jorgen233.mekars.Config;
import com.jorgen233.mekars.machine.MekarsMachineTile;
import com.jorgen233.mekars.machine.source.SidedSourceCap;
import com.jorgen233.mekars.machine.source.SourceFaces;
import com.jorgen233.mekars.machine.source.SourceInputSlot;
import com.jorgen233.mekars.recipe.ImbuementRecipes;
import com.jorgen233.mekars.registry.ModBlocks;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.RelativeSide;
import mekanism.api.Upgrade;
import mekanism.api.inventory.IInventorySlot;
import mekanism.common.attachments.component.AttachedSideConfig;
import mekanism.common.capabilities.energy.MachineEnergyContainer;
import mekanism.common.capabilities.holder.energy.EnergyContainerHelper;
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.config.MekanismConfig;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.slot.ContainerSlotType;
import mekanism.common.inventory.container.sync.SyncableInt;
import mekanism.common.inventory.slot.BasicInventorySlot;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.inventory.slot.InputInventorySlot;
import mekanism.common.inventory.slot.OutputInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.registries.MekanismDataComponents;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.component.config.slot.InventorySlotInfo;
import mekanism.common.tile.interfaces.IHasDumpButton;
import mekanism.common.upgrade.IUpgradeData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 魔源灌注机的方块实体：{@code mekars:imbuement_machine}。
 *
 * <p>机器形态由 Mek 的机器框架提供（能量容器、侧配置、安全、红石、比较器、升级组件、容器追踪器、
 * 物品/能量能力），本类只负责灌注业务：</p>
 * <ol>
 *   <li>按玩家选中的配方校验主输入、基座原料与魔源；</li>
 *   <li>有电时推进进度，完成时扣 1 个主输入、扣配方的魔源、产物进输出槽，基座物品不消耗；</li>
 *   <li>换配方时把基座物品、以及不再适用于新配方的主输入一并退回玩家；</li>
 *   <li>进度/魔源/基座数/状态位/选中索引/配方代际通过容器追踪器同步给界面，不再单独发包。</li>
 * </ol>
 *
 * <p>升级卡按 Mek 的语义生效：速度升级缩短加工时间（{@code baseTicks × 倍率^(-速度档位比例)}），
 * 能量升级降低单次耗电并抬高缓存上限（由 {@link MachineEnergyContainer} 在
 * {@link #recalculateUpgrades(Upgrade)} 里重算）。</p>
 *
 * <p>本类不得引用任何 {@code net.minecraft.client.*} 类型。</p>
 */
public class ImbuementMachineTile extends MekarsMachineTile implements ISourceCap, IHasDumpButton, IImbuementPedestals {

    // ------------------------------------------------------------------
    // 存档键
    // ------------------------------------------------------------------

    /** NBT 键：魔源缓存。 */
    public static final String NBT_SOURCE = "Source";
    /** NBT 键：加工进度（tick）。 */
    public static final String NBT_PROGRESS = "Progress";
    /** NBT 键：选中配方 id（空串 = 未选择）。 */
    public static final String NBT_SELECTED = "SelectedRecipe";

    // ------------------------------------------------------------------
    // 槽位坐标（容器基类按 BE 的槽位自动建槽，界面用同一组常量画槽底）
    // ------------------------------------------------------------------

    /** 基座槽上限（与 {@link IImbuementPedestals#PEDESTAL_MAX} 同值，供本机既有调用点使用）。 */
    public static final int PEDESTAL_MAX = IImbuementPedestals.PEDESTAL_MAX;
    /** 魔源输入槽坐标（黄色 EXTRA 槽）。 */
    public static final int SLOT_SOURCE_X = 17;
    public static final int SLOT_SOURCE_Y = 35;
    /** 主输入槽坐标（红色 INPUT 槽）。 */
    public static final int SLOT_INPUT_X = 51;
    public static final int SLOT_INPUT_Y = 43;
    /** 输出槽坐标（蓝色 OUTPUT 槽）。 */
    public static final int SLOT_OUTPUT_X = 109;
    public static final int SLOT_OUTPUT_Y = 43;
    /** 电力槽坐标（绿色 POWER 槽）：只收能往外放电的物品。 */
    public static final int SLOT_ENERGY_X = 143;
    public static final int SLOT_ENERGY_Y = 35;
    /** 基座槽：一排 {@link #PEDESTAL_MAX} 格放在面板底部，格距 20。 */
    public static final int SLOT_PEDESTAL_X = 9;
    public static final int SLOT_PEDESTAL_Y = 72;
    public static final int SLOT_PEDESTAL_STEP = 20;

    // ------------------------------------------------------------------
    // 状态位（界面据此显示停机原因）
    // ------------------------------------------------------------------

    public static final int FLAG_RUNNING = 1;
    public static final int FLAG_NO_RECIPE = 1 << 1;
    public static final int FLAG_MISSING_INPUT = 1 << 2;
    public static final int FLAG_MISSING_PEDESTALS = 1 << 3;
    public static final int FLAG_MISSING_SOURCE = 1 << 4;
    public static final int FLAG_OUTPUT_BLOCKED = 1 << 5;
    public static final int FLAG_NO_ENERGY = 1 << 6;

    // ------------------------------------------------------------------
    // 字段
    // ------------------------------------------------------------------

    private MachineEnergyContainer<ImbuementMachineTile> energyContainer;

    private InputInventorySlot inputSlot;
    private OutputInventorySlot outputSlot;
    /** 魔源输入槽（宝石 / 宝石块 / 源罐）。 */
    private SourceInputSlot sourceSlot;
    /** 电力槽：只接受自身带能量、能往外放电的物品。 */
    private EnergyInventorySlot energySlot;
    /**
     * 基座槽，唯一赋值点是 {@link #getInitialInventory(IContentsListener)}。
     *
     * <p>本字段<b>不得</b>写实例初始化器（例如 {@code = List.of()}）：Mek 在 {@code super(...)} 期间
     * 就会调用 {@link #getInitialInventory(IContentsListener)}，而实例初始化器在 {@code super(...)}
     * 返回之后才执行，会把刚赋好的槽位列表整条覆盖成空表——表现为放对基座仍报「基座不齐」、
     * 换配方不退物。</p>
     */
    private List<BasicInventorySlot> pedestalSlots;

    /** 魔源缓存。 */
    private int source;
    /** 加工进度（tick）。 */
    private int progress;
    /** 单次加工所需 tick（随速度升级变化）。 */
    private int processTicks = Math.max(1, Config.imbuementProcessTicks);
    /** 选中配方 id 字符串；空串 = 未选择（持久化）。 */
    private String selectedRecipeId = "";
    /** 解析后的配方快照（运行期缓存，不持久化）。 */
    @Nullable
    private SelectedImbuement selectedRecipe;
    /** 快照对应的配方代际；与 {@link ImbuementRecipes#generation()} 不一致时重新解析。 */
    private int recipeGeneration = -1;
    /** 已参与处理时间换算的速度卡数量（-1 = 尚未换算）。 */
    private int appliedSpeedUpgrades = -1;
    /** 当前配方的基座数量（服务端计算，客户端由追踪器写入）。 */
    private int pedestalCount;
    /** 选中配方在服务端排序列表中的下标（-1 = 未选择）。 */
    private int selectedIndex = -1;
    /** 配方列表代际（客户端由追踪器写入，用于判定幽灵图标是否还对得上）。 */
    private int catalogGeneration = -1;
    /** 状态位。 */
    private int flags;

    public ImbuementMachineTile(BlockPos pos, BlockState state) {
        this(ModBlocks.IMBUEMENT_MACHINE, pos, state);
    }

    public ImbuementMachineTile(Holder<Block> block, BlockPos pos, BlockState state) {
        super(block, pos, state);
        // 槽位与能量容器在 super(...) 期间由 getInitial* 建好，侧配置只能写在这里
        // 物品：主输入与魔源输入只进、输出只出，另外提供一个「输入/输出」模式，让一面能同时推料与抽产物
        ConfigInfo itemConfig = configComponent.getConfig(TransmissionType.ITEM);
        if (itemConfig != null) {
            List<IInventorySlot> inputSlots = List.of(sourceSlot, inputSlot);
            itemConfig.addSlotInfo(DataType.INPUT, new InventorySlotInfo(true, false, inputSlots));
            itemConfig.addSlotInfo(DataType.OUTPUT, new InventorySlotInfo(false, true, outputSlot));
            List<IInventorySlot> ioSlots = new ArrayList<>(inputSlots);
            ioSlots.add(outputSlot);
            itemConfig.addSlotInfo(DataType.INPUT_OUTPUT, new InventorySlotInfo(true, true, ioSlots));
        }
        configComponent.setupInputConfig(TransmissionType.ENERGY, energyContainer);
        ConfigInfo energy = configComponent.getConfig(TransmissionType.ENERGY);
        if (energy != null) {
            for (RelativeSide side : RelativeSide.values()) {
                energy.setDataType(DataType.INPUT, side);
            }
        }
        // 魔源：六面「接收 / 无」，默认全接收；面被改动后要让邻居重新询问 Ars 的源能力
        SourceFaces.setup(configComponent);
        configComponent.addConfigChangeListener(SourceFaces.TYPE, side -> {
            if (level != null) {
                level.invalidateCapabilities(worldPosition);
            }
        });
        // 只把产物弹出，输入与基座槽的 MANUAL 谓词已经挡住自动化抽取
        ejectorComponent = new TileComponentEjector(this);
        ejectorComponent.setOutputData(configComponent, TransmissionType.ITEM);
    }

    /**
     * 装回物品上的侧配置。
     *
     * <p>Mek 的物品组件 {@code AttachedSideConfig} 只保存「不是无」的面（{@code AttachedSideConfig.create}
     * 会跳过 {@code DataType.NONE}）；而本机的魔源六面在构造里默认全「接收」。若直接套用组件，
     * 组件里缺的那些面会保留默认的「接收」，「无」就被吃掉了。所以先确定物品确实带了本类型的配置，
     * 再把这六面清成「无」，由组件把存下来的面写回去——与 Mek 自身机器「默认全是无」的前提对齐。</p>
     */
    @Override
    protected void applyImplicitComponents(BlockEntity.DataComponentInput input) {
        AttachedSideConfig attached = input.get(MekanismDataComponents.SIDE_CONFIG);
        ConfigInfo info = configComponent.getConfig(SourceFaces.TYPE);
        if (attached != null && attached.getConfig(SourceFaces.TYPE) != null && info != null) {
            for (RelativeSide side : RelativeSide.values()) {
                info.setDataType(DataType.NONE, side);
            }
        }
        super.applyImplicitComponents(input);
    }

    // ------------------------------------------------------------------
    // 方块属性驱动的能量参数（.withEnergyConfig(usage, storage)）
    // ------------------------------------------------------------------

    /** 基础耗电（FE/t）：能量升级会在此基础上按 Mek 公式下调。 */
    public static long getBaseEnergyUsage() {
        return Math.max(1, Config.imbuementEnergyPerTick);
    }

    /** 基础能量缓存（FE）：能量升级会在此基础上按 Mek 公式放大。 */
    public static long getBaseEnergyCapacity() {
        return Math.max(1, Config.imbuementEnergyCapacity);
    }

    /** 能量容器（界面能量条与侧配置的 IO 角色都用它）。 */
    public MachineEnergyContainer<ImbuementMachineTile> getEnergyContainer() {
        return energyContainer;
    }

    // ------------------------------------------------------------------
    // Mek 初始化钩子
    // ------------------------------------------------------------------

    @Override
    protected IEnergyContainerHolder getInitialEnergyContainers(IContentsListener listener) {
        EnergyContainerHelper builder = EnergyContainerHelper.forSideWithConfig(this);
        // 耗电机器：外部可输入，不可抽取（否则线缆会把缓存抽干）
        energyContainer = MachineEnergyContainer.input(this, listener);
        builder.addContainer(energyContainer);
        return builder.build();
    }

    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener) {
        InventorySlotHelper builder = InventorySlotHelper.forSideWithConfig(this);
        sourceSlot = builder.addSlot(SourceInputSlot.at(listener, SLOT_SOURCE_X, SLOT_SOURCE_Y, ContainerSlotType.EXTRA));
        inputSlot = builder.addSlot(InputInventorySlot.at(this::isValidInput, listener, SLOT_INPUT_X, SLOT_INPUT_Y));
        List<BasicInventorySlot> pedestals = new ArrayList<>(PEDESTAL_MAX);
        for (int i = 0; i < PEDESTAL_MAX; i++) {
            final int index = i;
            PedestalSlot slot = builder.addSlot(
                    new PedestalSlot(stack -> isValidPedestal(index, stack), listener, pedestalX(i), pedestalY(i)));
            pedestals.add(slot);
        }
        pedestalSlots = List.copyOf(pedestals);
        outputSlot = builder.addSlot(OutputInventorySlot.at(listener, SLOT_OUTPUT_X, SLOT_OUTPUT_Y));
        energySlot = builder.addSlot(EnergyInventorySlot.fill(energyContainer, listener, SLOT_ENERGY_X, SLOT_ENERGY_Y));
        return builder.build();
    }

    /**
     * 基座槽 {@code index} 的界面 x 坐标：一排从左到右。
     *
     * <p>自动化规则见 {@link PedestalSlot}：每格最多 1 个、只允许玩家手动放取。</p>
     */
    @Override
    public int pedestalX(int index) {
        return SLOT_PEDESTAL_X + SLOT_PEDESTAL_STEP * index;
    }

    /** 基座槽 {@code index} 的界面 y 坐标：整排同一行。 */
    @Override
    public int pedestalY(int index) {
        return SLOT_PEDESTAL_Y;
    }

    // ------------------------------------------------------------------
    // 槽位合法性
    // ------------------------------------------------------------------

    private boolean isValidInput(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return selectedRecipe == null || selectedRecipe.input().test(stack);
    }

    private boolean isValidPedestal(int index, ItemStack stack) {
        return ImbuementPedestalRules.isValid(index, selectedRecipe, stack, isClientSide());
    }

    /** 当前是否运行在客户端（方块实体构建期间 level 还是 null，按服务端处理）。 */
    private boolean isClientSide() {
        return level != null && level.isClientSide;
    }

    // ------------------------------------------------------------------
    // 升级
    // ------------------------------------------------------------------

    @Override
    public void recalculateUpgrades(Upgrade upgrade) {
        super.recalculateUpgrades(upgrade);
        // 耗电与容量由 Mek 的能量容器按升级自己重算，这里只跟随速度卡重算处理时间
        refreshProcessTicks();
    }

    /**
     * 按已装速度卡重算单次处理时间。
     *
     * <p>处理时间 = {@code max(1, round(基础时间 × 倍率^(-速度比例)))}，倍率取
     * {@code MekanismConfig.general.maxUpgradeMultiplier}（默认 10）。已推进的进度按比例换算，
     * 装卡与卸卡都不会把进度清零。</p>
     *
     * <p>每 tick 都会比对一次已装数量，所以即使升级组件没有回调（例如存档重载后），
     * 处理时间也会在下一 tick 自动对齐。</p>
     *
     * <p>单次耗电与缓存上限不在本类处理：{@link MachineEnergyContainer} 自己按
     * {@code 耗电 = 基础 × 倍率^(2×速度比例 - 能量比例)}、{@code 上限 = 基础 × 倍率^能量比例} 重算。</p>
     */
    private void refreshProcessTicks() {
        int speed = getComponent().getUpgrades(Upgrade.SPEED);
        if (speed == appliedSpeedUpgrades) {
            return;
        }
        appliedSpeedUpgrades = speed;
        int baseTicks = Math.max(1, Config.imbuementProcessTicks);
        double speedFraction = speed / (double) Upgrade.SPEED.getMax();
        double multiplier = Math.max(1.0D, MekanismConfig.general.maxUpgradeMultiplier.get());
        int newTicks = Math.max(1, (int) Math.round(baseTicks * Math.pow(multiplier, -speedFraction)));
        if (newTicks == processTicks) {
            return;
        }
        double done = processTicks <= 0 ? 0.0D : progress / (double) processTicks;
        processTicks = newTicks;
        progress = Mth.clamp((int) Math.round(done * newTicks), 0, newTicks - 1);
    }

    // ------------------------------------------------------------------
    // 配方
    // ------------------------------------------------------------------

    /** 当前解析到的配方快照（可能为 null）。 */
    @Nullable
    public SelectedImbuement getSelectedRecipe() {
        return selectedRecipe;
    }

    /** 选中配方 id 字符串（空串 = 未选择）。 */
    public String getSelectedRecipeId() {
        return selectedRecipeId;
    }

    /**
     * 换配方：先把基座物品退回玩家，再复位进度并按新配方重算基座数量。
     *
     * <p>若主输入槽里的物品不适用于新配方（例如从「金锭」换成「紫水晶」这类输入不同的配方），
     * 也把输入槽的物品一并退回玩家，避免它卡在一个永远放不进新配方原料的槽里。</p>
     */
    @Override
    public void setSelectedRecipe(@Nullable ResourceLocation recipeId, @Nullable net.minecraft.server.level.ServerPlayer player) {
        String newId = recipeId == null ? "" : recipeId.toString();
        if (newId.equals(selectedRecipeId)) {
            return;
        }
        MinecraftServer server = level == null ? null : level.getServer();
        SelectedImbuement snapshot = ImbuementRecipes.resolve(server, recipeId);
        if (recipeId != null && snapshot == null) {
            // id 不存在或不是灌注配方：忽略，保持原选择
            return;
        }
        refundPedestals(player);
        selectedRecipeId = newId;
        selectedRecipe = snapshot;
        recipeGeneration = snapshot == null ? -1 : ImbuementRecipes.generation();
        pedestalCount = ImbuementPedestalRules.clampCount(snapshot);
        selectedIndex = snapshot == null ? -1 : ImbuementRecipes.indexOf(server, recipeId);
        // 用新快照判断输入槽是否还适用；清空选择（无配方）时输入不设限，保持原物
        refundMismatchedInput(player);
        progress = 0;
        flags = 0;
        setChanged();
    }

    /** 把基座槽里的物品退回玩家背包；玩家不在时掉在方块位置。 */
    private void refundPedestals(@Nullable net.minecraft.server.level.ServerPlayer player) {
        ImbuementPedestalRules.refund(pedestalSlots, refund -> giveBack(player, refund));
    }

    /** 主输入槽的物品不适用于当前选中配方时退回玩家；没有配方或仍然适用则原地保留。 */
    private void refundMismatchedInput(@Nullable net.minecraft.server.level.ServerPlayer player) {
        ItemStack stack = inputSlot.getStack();
        if (stack.isEmpty()) {
            return;
        }
        if (selectedRecipe != null && selectedRecipe.input().test(stack)) {
            return;
        }
        // 新配方确实不认这堆原料：同样先清槽再退还，顺序不能反
        ItemStack refund = stack.copy();
        inputSlot.setStackUnchecked(ItemStack.EMPTY);
        giveBack(player, refund);
    }

    /** 把一份物品交给玩家（背包放不下就掉在脚下）；玩家不在时直接掉在方块位置。 */
    private void giveBack(@Nullable net.minecraft.server.level.ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        if (player != null) {
            // 背包放不下的部分由 placeItemBackInInventory 掉在玩家脚下，不会丢失
            player.getInventory().placeItemBackInInventory(stack);
        } else if (level != null && !level.isClientSide) {
            Block.popResource(level, worldPosition, stack);
        }
    }

    /** 数据包重载后重新解析选中配方；返回是否解析过。 */
    private void resolveRecipeIfNeeded() {
        if (selectedRecipeId.isEmpty()) {
            selectedRecipe = null;
            pedestalCount = 0;
            selectedIndex = -1;
            return;
        }
        int generation = ImbuementRecipes.generation();
        if (selectedRecipe != null && recipeGeneration == generation) {
            return;
        }
        MinecraftServer server = level == null ? null : level.getServer();
        ResourceLocation id = ResourceLocation.tryParse(selectedRecipeId);
        selectedRecipe = ImbuementRecipes.resolve(server, id);
        recipeGeneration = generation;
        pedestalCount = ImbuementPedestalRules.clampCount(selectedRecipe);
        selectedIndex = selectedRecipe == null ? -1 : ImbuementRecipes.indexOf(server, id);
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
        // 升级卡可能在本 tick 之前装 / 卸，处理时间先对齐再判进度
        refreshProcessTicks();
        resolveRecipeIfNeeded();

        int newFlags = 0;
        boolean running = false;
        boolean changed = false;
        SelectedImbuement recipe = selectedRecipe;

        // 电力槽：把物品里的电灌进机器缓存
        energySlot.fillContainer();
        // 魔源输入槽：源罐逐 tick 抽干、宝石 / 宝石块整件折算
        int fed = sourceSlot.feed(source, getSourceCapacity());
        if (fed != SourceInputSlot.NOTHING_FED) {
            source = fed;
            changed = true;
        }

        if (recipe == null) {
            newFlags |= FLAG_NO_RECIPE;
            if (progress != 0) {
                progress = 0;
                changed = true;
            }
        } else {
            boolean inputOk = recipe.input().test(inputSlot.getStack());
            boolean pedestalsOk = pedestalsMatch(recipe);
            boolean outputOk = canOutput(recipe.output());
            boolean sourceOk = source >= recipe.source();
            if (!inputOk) {
                newFlags |= FLAG_MISSING_INPUT;
            }
            if (!pedestalsOk) {
                newFlags |= FLAG_MISSING_PEDESTALS;
            }
            // 魔源只在「有料可做、基座齐、输出收得下、红石允许」时才报：
            // 空转或别的条件先卡住时，魔源低于一次消耗并不影响机器，报出来只会是噪音
            if (!sourceOk && inputOk && pedestalsOk && outputOk && canFunction()) {
                newFlags |= FLAG_MISSING_SOURCE;
            }
            if (!outputOk) {
                newFlags |= FLAG_OUTPUT_BLOCKED;
            }
            boolean materialOk = inputOk && pedestalsOk && sourceOk;
            if (materialOk && canFunction()) {
                if (outputOk) {
                    long perTick = Math.max(1L, energyContainer.getEnergyPerTick());
                    if (energyContainer.getEnergy() >= perTick) {
                        energyContainer.extract(perTick, Action.EXECUTE, AutomationType.INTERNAL);
                        progress++;
                        running = true;
                        changed = true;
                        if (progress >= processTicks) {
                            finishRecipe(recipe);
                        }
                    } else {
                        // 没电：保留进度，等来电后接着跑
                        newFlags |= FLAG_NO_ENERGY;
                    }
                }
            } else if (!materialOk && progress != 0) {
                // 物料/魔源条件破裂：进度归零；输出被挡时停在原地，不倒退
                progress = 0;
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

    /** 完成一次灌注：主输入 -1、扣魔源、产物入输出槽，基座物品原样保留。 */
    private void finishRecipe(SelectedImbuement recipe) {
        ItemStack input = inputSlot.getStack();
        if (!input.isEmpty()) {
            ItemStack remaining = input.copy();
            remaining.shrink(1);
            // 用 unchecked 写入：扣料必须真正生效，否则会变成"料没少、产物一直出"
            inputSlot.setStackUnchecked(remaining);
        }
        ItemStack result = recipe.output().copy();
        if (!result.isEmpty()) {
            writeOutput(result);
        }
        source = Math.max(0, source - Math.max(0, recipe.source()));
        progress = 0;
        setChanged();
    }

    /**
     * 把产物写进输出槽。
     *
     * <p>优先走 {@code insertItem}（正常的输出槽语义）；若输出槽的谓词拒绝插入，
     * 再用 {@code setStackUnchecked} 兜底，避免"已扣料扣源但产物丢失"。</p>
     */
    private void writeOutput(ItemStack result) {
        ItemStack remainder = outputSlot.insertItem(result, Action.EXECUTE, AutomationType.INTERNAL);
        if (remainder.isEmpty()) {
            return;
        }
        ItemStack current = outputSlot.getStack();
        ItemStack merged = current.isEmpty() ? remainder.copy() : current.copy();
        if (!current.isEmpty()) {
            merged.setCount(Math.min(merged.getMaxStackSize(), current.getCount() + remainder.getCount()));
        }
        outputSlot.setStackUnchecked(merged);
    }

    /** 基座槽里的物品是否与配方的基座原料一一对应（不消耗，但必须齐备）。 */
    private boolean pedestalsMatch(SelectedImbuement recipe) {
        return ImbuementPedestalRules.match(recipe, pedestalSlots);
    }

    /** 输出槽能否收下产物（空格，或同物品且未超上限）。 */
    private boolean canOutput(ItemStack result) {
        if (result.isEmpty()) {
            return false;
        }
        ItemStack current = outputSlot.getStack();
        if (current.isEmpty()) {
            return true;
        }
        if (!ItemStack.isSameItemSameComponents(current, result)) {
            return false;
        }
        return current.getCount() + result.getCount() <= current.getMaxStackSize();
    }

    // ------------------------------------------------------------------
    // 界面读取
    // ------------------------------------------------------------------

    /** 加工进度（tick）。 */
    public int getProgress() {
        return progress;
    }

    /** 单次加工所需 tick（含速度升级）。 */
    public int getProcessTicks() {
        return Math.max(1, processTicks);
    }

    /** 进度百分比（0..1），供进度箭头使用。 */
    public double getScaledProgress() {
        return progress / (double) getProcessTicks();
    }

    /** 当前配方需要的基座数量（0..8）。 */
    public int getPedestalCount() {
        return pedestalCount;
    }

    /** 选中配方在服务端排序列表中的下标（-1 = 未选择）。 */
    public int getSelectedIndex() {
        return selectedIndex;
    }

    /** 配方列表代际（客户端用它判断幽灵图标是否对得上）。 */
    public int getCatalogGeneration() {
        return catalogGeneration;
    }

    /** 状态位（FLAG_*）。 */
    public int getFlags() {
        return flags;
    }

    // ------------------------------------------------------------------
    // 容器追踪器：替代旧的 ContainerData 与状态包
    // ------------------------------------------------------------------

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableInt.create(this::getProgress, value -> progress = value));
        container.track(SyncableInt.create(this::getSource, this::setSource));
        container.track(SyncableInt.create(this::getPedestalCount, value -> pedestalCount = value));
        container.track(SyncableInt.create(this::getFlags, value -> flags = value));
        container.track(SyncableInt.create(this::getSelectedIndex, value -> selectedIndex = value));
        container.track(SyncableInt.create(ImbuementRecipes::generation, value -> catalogGeneration = value));
        container.track(SyncableInt.create(this::getProcessTicks, value -> processTicks = Math.max(1, value)));
    }

    // ------------------------------------------------------------------
    // 安装器升级的数据迁移
    // ------------------------------------------------------------------

    /**
     * 供安装器升级到灌注工厂时搬运内容。
     *
     * <p>基座槽不在 {@code MachineUpgradeData} 的搬运范围内，所以用带基座的子类；
     * 目标机器（工厂）的 {@code parseUpgradeData} 会按槽位下标把基座放回。</p>
     */
    @Nullable
    @Override
    public IUpgradeData getUpgradeData(HolderLookup.Provider provider) {
        List<ItemStack> pedestals = new ArrayList<>(PEDESTAL_MAX);
        for (BasicInventorySlot slot : pedestalSlots) {
            pedestals.add(slot.getStack().copy());
        }
        return new ImbuementFactoryUpgradeData(provider, redstone, getControlType(), energyContainer, new int[]{progress}, energySlot,
                List.of(inputSlot), List.of(outputSlot), false, getComponents(), pedestals, selectedRecipeId, source);
    }

    // ------------------------------------------------------------------
    // 魔源（ISourceCap 13 个方法）
    // ------------------------------------------------------------------

    @Override
    public int getSource() {
        return source;
    }

    @Override
    public int getSourceCapacity() {
        return Math.max(1, Config.imbuementSourceCapacity);
    }

    /**
     * 按面取魔源能力：该面被设为「无」时返回 {@code null}，NeoForge 便认为这一面没有源能力。
     *
     * <p>不区分面的查询（{@code side == null}）一律返回能力：Ars 的中继器 / 分流器就是这么取能力的，
     * 它们不受六面配置约束。</p>
     */
    @Nullable
    public ISourceCap getSourceCapForSide(@Nullable Direction side) {
        return SourceFaces.allows(this, side) ? new SidedSourceCap(this, this, side) : null;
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
        return Math.max(1, Config.imbuementSourceMaxReceive);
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
        int accepted = Math.min(amount, getSourceCapacity() - source);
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

    /** 界面的 DUMP 按钮：把魔源缓存直接清零。 */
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

    /**
     * 魔源 / 进度 / 选中配方同时写进方块存档与物品组件（{@code mekars:machine_state}）。
     *
     * <p>三者都不在 Mek 的容器模型里，不这样写的话机器被拆下再放下就会丢：玩家选好的配方要重选、
     * 灌进去的魔源归零。</p>
     */
    @Override
    protected void writeItemState(CompoundTag tag) {
        tag.putInt(NBT_SOURCE, source);
        tag.putInt(NBT_PROGRESS, progress);
        tag.putString(NBT_SELECTED, selectedRecipeId);
    }

    @Override
    protected void readItemState(CompoundTag tag) {
        setSource(tag.getInt(NBT_SOURCE));
        progress = Mth.clamp(tag.getInt(NBT_PROGRESS), 0, getProcessTicks());
        // 空串在旧存档里表示「未选择」，与缺失键同义
        selectedRecipeId = tag.getString(NBT_SELECTED);
        // 运行期缓存全部失效，交给下一次 tick 重新解析
        selectedRecipe = null;
        recipeGeneration = -1;
        appliedSpeedUpgrades = -1;
        selectedIndex = -1;
        pedestalCount = 0;
    }
}