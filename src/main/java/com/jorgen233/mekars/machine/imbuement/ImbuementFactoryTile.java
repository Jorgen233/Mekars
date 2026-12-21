package com.jorgen233.mekars.machine.imbuement;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import com.jorgen233.mekars.Config;
import com.jorgen233.mekars.client.sound.MekarsMachineSound;
import com.jorgen233.mekars.machine.ISourceMachine;
import com.jorgen233.mekars.machine.MachineItemState;
import com.jorgen233.mekars.machine.SideConfigPersistence;
import com.jorgen233.mekars.machine.slot.FixedOutputSlot;
import com.jorgen233.mekars.machine.source.CreativeSourceJar;
import com.jorgen233.mekars.machine.source.SidedSourceCap;
import com.jorgen233.mekars.machine.source.SourceFaces;
import com.jorgen233.mekars.machine.source.SourceInputSlot;
import com.jorgen233.mekars.machine.tick.ProcessTicks;
import com.jorgen233.mekars.machine.tick.SlotOps;
import com.jorgen233.mekars.recipe.ImbuementRecipes;
import com.jorgen233.mekars.registry.ModDataComponents;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.RelativeSide;
import mekanism.api.Upgrade;
import mekanism.api.inventory.IInventorySlot;
import mekanism.api.recipes.ItemStackToItemStackRecipe;
import mekanism.api.recipes.cache.CachedRecipe;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker.RecipeError;
import mekanism.common.attachments.component.AttachedSideConfig;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.slot.ContainerSlotType;
import mekanism.common.inventory.container.sync.SyncableInt;
import mekanism.common.inventory.container.sync.SyncableLong;
import mekanism.common.inventory.slot.BasicInventorySlot;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.inventory.slot.FactoryInputInventorySlot;
import mekanism.common.inventory.slot.InputInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.recipe.IMekanismRecipeTypeProvider;
import mekanism.common.recipe.MekanismRecipeType;
import mekanism.common.registries.MekanismDataComponents;
import mekanism.common.tier.FactoryTier;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.component.config.slot.InventorySlotInfo;
import mekanism.common.tile.factory.TileEntityFactory;
import mekanism.common.tile.interfaces.IHasDumpButton;
import mekanism.common.upgrade.IUpgradeData;
import mekanism.common.util.MekanismUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 魔源灌注工厂的方块实体：基础 / 高级 / 精英 / 终极四档共用本类。
 *
 * <p>等级由方块属性决定（{@code AttributeTier<FactoryTier>}），并行槽数即
 * {@link FactoryTier#processes}（3 / 5 / 7 / 9）。整机只有一个选中配方、一条魔源缓存、一组 8 格基座，
 * 所有并行槽跑同一个配方：主输入各槽独立，基座与魔源共用。</p>
 *
 * <p>继承 Mek 的 {@link TileEntityFactory} 换来：等级字段、并行槽进度数组与持久化、自动均分（分拣）、
 * 物品侧配置与弹出，以及安装器升级需要的 {@code MachineUpgradeData} 迁移骨架。
 * Mek 那套配方缓存监视器对本机无意义（本机走 Ars 灌注配方快照），所以 {@link #findRecipe} 一律返回
 * {@code null}：监视器找不到配方就什么都不做，而分拣会在最小投料量为 1 的情况下把输入平摊到各槽。</p>
 */
public class ImbuementFactoryTile extends TileEntityFactory<ItemStackToItemStackRecipe>
        implements IImbuementPedestals, ISourceCap, ISourceMachine, IHasDumpButton {

    // ------------------------------------------------------------------
    // 版面几何（界面与此处成对维护）
    // ------------------------------------------------------------------

    /** 主输入行 y（上方留出标题的高度：标题画在 y=4，8px 高）。 */
    public static final int SLOT_INPUT_Y = 18;
    /** 主输出行 y。 */
    public static final int SLOT_OUTPUT_Y = 62;
    /** 下行进度箭头 y。 */
    public static final int ARROW_Y = 38;
    /** 电力槽（绿色）坐标。 */
    public static final int SLOT_ENERGY_X = 7;
    /** 电力槽 y：**必须与 Mek `TileEntityFactory` 的 (7, 13) 对齐**，否则界面画框与物品实际位置会差 5px。 */
    public static final int SLOT_ENERGY_Y = 13;
    /** 魔源输入槽（黄色）坐标。 */
    public static final int SLOT_SOURCE_X = 7;
    public static final int SLOT_SOURCE_Y = 62;
    /** 横向魔源条：元素左上角与内圈高度。 */
    public static final int SOURCE_BAR_X = 7;
    public static final int SOURCE_BAR_Y = 82;
    public static final int SOURCE_BAR_HEIGHT = 4;
    /** DUMP 按钮 y。 */
    public static final int DUMP_Y = 82;
    /** 基座行 y。 */
    public static final int PEDESTAL_Y = 96;
    /** 基座格距与整行宽度（8 格 × 20 − 2）。 */
    public static final int PEDESTAL_STEP = 20;
    private static final int PEDESTAL_ROW_WIDTH = IImbuementPedestals.PEDESTAL_MAX * PEDESTAL_STEP - 2;
    /** 竖直能量条 x 相对面板右边缘的偏移。 */
    public static final int POWER_BAR_INSET = 12;
    /** 竖直能量条 y 与高度。 */
    public static final int POWER_BAR_Y = 21;
    public static final int POWER_BAR_HEIGHT = 52;
    /** 面板高度（四档一致）。 */
    public static final int PANEL_HEIGHT = 210;
    /** 背包标题与背包首行 y。 */
    public static final int INVENTORY_LABEL_Y = 118;
    public static final int INVENTORY_Y = 128;

    // ------------------------------------------------------------------
    // 状态位（与单方块灌注机同义，界面复用同一套警告翻译）
    // ------------------------------------------------------------------

    public static final int FLAG_RUNNING = 1;
    public static final int FLAG_NO_RECIPE = 1 << 1;
    public static final int FLAG_MISSING_INPUT = 1 << 2;
    public static final int FLAG_MISSING_PEDESTALS = 1 << 3;
    public static final int FLAG_MISSING_SOURCE = 1 << 4;
    public static final int FLAG_OUTPUT_BLOCKED = 1 << 5;
    public static final int FLAG_NO_ENERGY = 1 << 6;

    /** 存档键：魔源缓存。 */
    public static final String NBT_SOURCE = "Source";
    /** 存档键：选中配方 id（空串 = 未选择）。 */
    public static final String NBT_SELECTED = "SelectedRecipe";

    /** Mek 的分拣/错误追踪对本机没有意义，传空表即可。 */
    private static final List<RecipeError> NO_TRACKED_ERRORS = List.of();
    private static final Set<RecipeError> NO_GLOBAL_ERRORS = Set.of();

    /**
     * 每并行槽一组输入/输出。
     *
     * <p>这些数组只能在 {@link #addSlots} 里赋值：Mek 在 {@code super(...)} 期间就会调用它，
     * 而字段初始化器在 {@code super(...)} 返回之后才执行，会把这些数组覆盖成 null。</p>
     *
     * <p>电力槽不要在这里另起字段：{@link TileEntityFactory} 自己有一个 {@code energySlot}
     * （构造时要用它建侧配置），另声明一个同名字段会把它遮蔽掉，基类的那个就一直为 null。</p>
     */
    private FactoryInputInventorySlot[] inputs;
    private FixedOutputSlot[] outputs;
    private SourceInputSlot sourceSlot;
    /** 基座槽：整机共享一组，赋值点同样只在 {@link #getInitialInventory}。 */
    private List<BasicInventorySlot> pedestalSlots;

    /** 魔源缓存。 */
    private int source;
    /** 界面同步用的魔源上限（服务端每 tick 刷新，客户端只读）。 */
    private int syncedCapacity = -1;
    /** 单次加工所需 tick（随速度升级变化，换算见 {@link ProcessTicks}）。 */
    private final ProcessTicks processTicks = new ProcessTicks(Config.imbuementProcessTicks);
    /** 本 tick 从哪一槽开始发额度（每 tick 轮转一格）。 */
    private int rotation;
    /** 选中配方 id 字符串；空串 = 未选择（持久化）。 */
    private String selectedRecipeId = "";
    /** 解析后的配方快照（运行期缓存，不持久化）。 */
    @Nullable
    private SelectedImbuement selectedRecipe;
    /** 快照对应的配方代际；与 {@link ImbuementRecipes#generation()} 不一致时重新解析。 */
    private int recipeGeneration = -1;
    /** 当前配方的基座数量（服务端计算，客户端由追踪器写入）。 */
    private int pedestalCount;
    /** 选中配方在服务端排序列表中的下标（-1 = 未选择）。 */
    private int selectedIndex = -1;
    /** 配方列表代际（客户端由追踪器写入，用于判定幽灵图标是否还对得上）。 */
    private int catalogGeneration = -1;
    /** 状态位。 */
    private int flags;
    /** 上一 tick 的实际耗电（并行槽各扣一次，满载时约为槽数 × 单槽耗电）。 */
    private long lastUsage;

    public ImbuementFactoryTile(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state, NO_TRACKED_ERRORS, NO_GLOBAL_ERRORS);
        // 槽位与能量容器在 super(...) 期间由 getInitial* 建好，侧配置只能写在这里
        ConfigInfo itemConfig = configComponent.getConfig(TransmissionType.ITEM);
        if (itemConfig != null) {
            List<IInventorySlot> sourceOnly = List.of(sourceSlot);
            itemConfig.addSlotInfo(DataType.EXTRA, new InventorySlotInfo(true, false, sourceOnly));
        }
        configComponent.setupInputConfig(TransmissionType.ENERGY, energyContainer);
        ConfigInfo energy = configComponent.getConfig(TransmissionType.ENERGY);
        if (energy != null) {
            for (RelativeSide side : RelativeSide.values()) {
                energy.setDataType(DataType.INPUT, side);
            }
        }
        // 魔源：与单方块灌注机同一套六面「接收 / 无」，默认全接收；面改动后让邻居重新询问 Ars 的源能力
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

    /** 基础耗电（FE/t），与单方块灌注机同值；每个真正运行的并行槽各扣一次。 */
    public static long getBaseEnergyUsage() {
        return Math.max(1, Config.imbuementEnergyPerTick);
    }

    /**
     * 该档的能量缓存（FE）。
     *
     * <p>沿用 Mek 工厂的公式：{@code max(基础缓存 × 0.5, 单槽耗电) × 并行槽数}，
     * 也就是「耗电不随等级变化、容量随并行数放大」。能量升级会在此之上按 Mek 公式放大。</p>
     */
    public static long getBaseEnergyCapacity(FactoryTier tier) {
        long base = Math.max(1, Config.imbuementEnergyCapacity);
        return Math.max(base / 2, getBaseEnergyUsage()) * tier.processes;
    }

    // ------------------------------------------------------------------
    // 档位与版面几何
    // ------------------------------------------------------------------

    /** 面板宽度：终极档加宽 34，与 Mek 工厂一致。 */
    public static int panelWidth(FactoryTier tier) {
        return tier == FactoryTier.ULTIMATE ? 210 : 176;
    }

    /** 第 i 个并行槽的列 x。 */
    public static int columnX(FactoryTier tier, int i) {
        return switch (tier) {
            case BASIC -> 55 + i * 38;
            case ADVANCED -> 35 + i * 26;
            case ELITE -> 29 + i * 19;
            case ULTIMATE -> 27 + i * 19;
        };
    }

    /** 横向魔源条的内圈宽度（元素宽度 = 此值 + 2）。 */
    public static int sourceBarWidth(FactoryTier tier) {
        return tier == FactoryTier.ULTIMATE ? 172 : 138;
    }

    /** DUMP 按钮 x。 */
    public static int dumpX(FactoryTier tier) {
        return sourceBarWidth(tier) + 10;
    }

    /** 竖直能量条 x。 */
    public static int powerBarX(FactoryTier tier) {
        return panelWidth(tier) - POWER_BAR_INSET;
    }

    /** 背包 x：终极档面板更宽，背包跟着右移。 */
    public static int inventoryX(FactoryTier tier) {
        return tier == FactoryTier.ULTIMATE ? 26 : 8;
    }

    /** 整行基座首格的 x：按面板宽度居中（176 宽时正好是 9，与单方块灌注机同坐标）。 */
    public int pedestalX0() {
        return (panelWidth(tier) - PEDESTAL_ROW_WIDTH) / 2;
    }

    @Override
    public int pedestalX(int index) {
        return pedestalX0() + PEDESTAL_STEP * index;
    }

    @Override
    public int pedestalY(int index) {
        return PEDESTAL_Y;
    }

    // ------------------------------------------------------------------
    // Mek 初始化钩子
    // ------------------------------------------------------------------

    @Override
    protected void addSlots(InventorySlotHelper builder, IContentsListener listener, IContentsListener updateSortingListener) {
        int processes = tier.processes;
        inputs = new FactoryInputInventorySlot[processes];
        outputs = new FixedOutputSlot[processes];
        processInfoSlots = new ProcessInfo[processes];
        for (int i = 0; i < processes; i++) {
            int x = columnX(tier, i);
            FixedOutputSlot outputSlot = builder.addSlot(FixedOutputSlot.at(updateSortingListener, x, SLOT_OUTPUT_Y));
            FactoryInputInventorySlot inputSlot = builder.addSlot(FactoryInputInventorySlot.create(this, i, outputSlot, updateSortingListener, x, SLOT_INPUT_Y));
            inputs[i] = inputSlot;
            outputs[i] = outputSlot;
            processInfoSlots[i] = new ProcessInfo(i, inputSlot, outputSlot, null);
        }
        // 魔源输入槽：只收魔源材料，自动化只允许手动
        sourceSlot = builder.addSlot(SourceInputSlot.at(listener, SLOT_SOURCE_X, SLOT_SOURCE_Y, ContainerSlotType.EXTRA));
        // 基座槽：整机一组，按配方只启用前 N 格；自动化一律拒绝
        List<BasicInventorySlot> pedestals = new ArrayList<>(PEDESTAL_MAX);
        for (int i = 0; i < PEDESTAL_MAX; i++) {
            final int index = i;
            pedestals.add(builder.addSlot(new PedestalSlot(stack -> isValidPedestal(index, stack), listener, pedestalX(i), pedestalY(i))));
        }
        pedestalSlots = List.copyOf(pedestals);
    }

    @Nullable
    @Override
    protected IInventorySlot getExtraSlot() {
        return sourceSlot;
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
     * 按已装速度卡重算单次处理时间，直接取 Mek 的 {@link MekanismUtils#getTicks}，与 Mek 机器同步。
     *
     * <p>已推进的进度按比例换算，装卡与卸卡都不会把进度清零。单次耗电与缓存上限由
     * {@code MachineEnergyContainer} 自己按 Mek 公式重算。</p>
     */
    private void refreshProcessTicks() {
        processTicks.refresh(this, () -> Config.imbuementProcessTicks, (oldTicks, newTicks) -> {
            for (int i = 0; i < progress.length; i++) {
                double done = oldTicks <= 0 ? 0.0D : progress[i] / (double) oldTicks;
                progress[i] = Mth.clamp((int) Math.round(done * newTicks), 0, newTicks - 1);
            }
        });
    }

    // ------------------------------------------------------------------
    // 方块要求实现的配方查询（本机不走 Mek 的配方缓存）
    // ------------------------------------------------------------------

    @Override
    public boolean isItemValidForSlot(@NotNull ItemStack stack) {
        return isValidInputItem(stack);
    }

    @Override
    public boolean isValidInputItem(@NotNull ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return selectedRecipe == null || selectedRecipe.input().test(stack);
    }

    @Override
    protected boolean isCachedRecipeValid(@Nullable CachedRecipe<ItemStackToItemStackRecipe> cached, @NotNull ItemStack stack) {
        // 永远视为缓存无效：本机不用 Mek 的配方缓存
        return false;
    }

    @Nullable
    @Override
    protected ItemStackToItemStackRecipe findRecipe(int process, @NotNull ItemStack fallbackInput, @NotNull IInventorySlot outputSlot,
          @Nullable IInventorySlot secondaryOutputSlot) {
        return null;
    }

    @Override
    protected int getNeededInput(ItemStackToItemStackRecipe recipe, ItemStack inputStack) {
        // 分拣按 1 计算即可：本机各槽跑同一配方，均分就是按数量平摊
        return 1;
    }

    /**
     * 占位：本机不走 Mek 的配方缓存，只需要一个非 null 的配方类型满足接口约定，不会被真正查询。
     */
    @NotNull
    @Override
    public IMekanismRecipeTypeProvider<?, ItemStackToItemStackRecipe, ?> getRecipeType() {
        return MekanismRecipeType.SMELTING;
    }

    /**
     * 本机不使用 Mek 的配方缓存，恒返回 {@code null}：监视器因此永远不会创建缓存、也不会消耗能量。
     */
    @Nullable
    @Override
    public ItemStackToItemStackRecipe getRecipe(int cacheIndex) {
        return null;
    }

    /**
     * 本机不使用 Mek 的配方缓存。
     *
     * <p>监视器只有在 {@link #findRecipe} 找到配方时才会调到这里，而本机恒返回 {@code null}，
     * 所以本方法不会被调用；真的被调到说明有代码越过了这套约定，直接抛出比静默出错更容易定位。</p>
     */
    @NotNull
    @Override
    public CachedRecipe<ItemStackToItemStackRecipe> createNewCachedRecipe(@NotNull ItemStackToItemStackRecipe recipe, int cacheIndex) {
        throw new UnsupportedOperationException("Imbuement factory does not use Mekanism recipe caches");
    }

    /**
     * 输入槽能否继续收料：输出槽有空位，或已放着的就是本配方产物且还堆得下。
     *
     * <p>Mek 的默认实现要求「输入能配出一个配方」，本机不走 Mek 的配方缓存，按选中配方的产物判断。</p>
     */
    @Override
    public boolean inputProducesOutput(int process, @NotNull ItemStack fallbackInput, @NotNull IInventorySlot outputSlot,
          @Nullable IInventorySlot secondaryOutputSlot, boolean updateCache) {
        SelectedImbuement recipe = selectedRecipe;
        if (recipe == null) {
            return outputSlot.isEmpty();
        }
        return outputs[process].canAccept(recipe.output());
    }

    // ------------------------------------------------------------------
    // 配方
    // ------------------------------------------------------------------

    @Nullable
    @Override
    public SelectedImbuement getSelectedRecipe() {
        return selectedRecipe;
    }

    public String getSelectedRecipeId() {
        return selectedRecipeId;
    }

    /**
     * 换配方：先把基座物品退回玩家，再复位进度并按新配方重算基座数量。
     *
     * <p>主输入槽里的物品若不再适用于新配方，也一并退回玩家，避免它卡在永远放不进原料的槽里。</p>
     */
    @Override
    public void setSelectedRecipe(@Nullable ResourceLocation recipeId, @Nullable ServerPlayer player) {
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
        ImbuementPedestalRules.refund(pedestalSlots, refund -> giveBack(player, refund));
        selectedRecipeId = newId;
        selectedRecipe = snapshot;
        recipeGeneration = snapshot == null ? -1 : ImbuementRecipes.generation();
        pedestalCount = ImbuementPedestalRules.clampCount(snapshot);
        selectedIndex = snapshot == null ? -1 : ImbuementRecipes.indexOf(server, recipeId);
        refundMismatchedInput(player);
        for (int i = 0; i < progress.length; i++) {
            progress[i] = 0;
        }
        flags = 0;
        setChanged();
    }

    /** 主输入槽的物品不再适用于当前选中配方时退回玩家；没有配方或仍然适用则原地保留。 */
    private void refundMismatchedInput(@Nullable net.minecraft.server.level.ServerPlayer player) {
        for (InputInventorySlot slot : inputs) {
            ItemStack stack = slot.getStack();
            if (stack.isEmpty()) {
                continue;
            }
            // 无配方时输入不设限，清空选择不该把原料弹回玩家
            if (selectedRecipe == null || selectedRecipe.input().test(stack)) {
                continue;
            }
            ItemStack refund = stack.copy();
            slot.setStackUnchecked(ItemStack.EMPTY);
            giveBack(player, refund);
        }
    }

    /** 把一份物品交给玩家（背包放不下就掉在脚下）；玩家不在时直接掉在方块位置。 */
    private void giveBack(@Nullable net.minecraft.server.level.ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        if (player != null) {
            player.getInventory().placeItemBackInInventory(stack);
        } else if (level != null && !level.isClientSide) {
            Block.popResource(level, worldPosition, stack);
        }
    }

    /** 数据包重载后重新解析选中配方。 */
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

    private boolean isValidPedestal(int index, ItemStack stack) {
        return ImbuementPedestalRules.isValid(index, selectedRecipe, stack, isClientSide());
    }

    private boolean isClientSide() {
        return level != null && level.isClientSide;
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
        // 基类负责：电力槽灌电、魔源槽灌源（handleSecondaryFuel）、自动均分（分拣）、状态记账
        boolean sendUpdatePacket = super.onUpdateServer();
        if (level == null || level.isClientSide) {
            return sendUpdatePacket;
        }
        refreshProcessTicks();
        resolveRecipeIfNeeded();
        balanceInputs();
        processFactory();
        return sendUpdatePacket;
    }

    /**
     * 自动均分：开启分拣时把主输入按数量平摊到各并行槽。
     *
     * <p>Mek 的分拣器按「最小投料量」算，本机各槽跑同一配方、正常只会出现同一种物品，
     * 所以直接按数量平均分配，比走 Mek 那套按物品分组的分拣更准确；关闭分拣时保持原样（玩家手动摆放）。</p>
     *
     * <p>槽里出现不同物品（例如换配方前残留）时不做处理，避免把物品搬乱。</p>
     */
    private void balanceInputs() {
        if (!isSorting() || inputs.length < 2) {
            return;
        }
        ItemStack template = ItemStack.EMPTY;
        int total = 0;
        for (FactoryInputInventorySlot slot : inputs) {
            ItemStack stack = slot.getStack();
            if (stack.isEmpty()) {
                continue;
            }
            if (template.isEmpty()) {
                template = stack;
            } else if (!ItemStack.isSameItemSameComponents(template, stack)) {
                return;
            }
            total += stack.getCount();
        }
        if (template.isEmpty() || total < inputs.length) {
            // 不够每槽一个：保持原样，避免来回搬动
            return;
        }
        int per = total / inputs.length;
        int remainder = total - per * inputs.length;
        boolean changed = false;
        for (int i = 0; i < inputs.length; i++) {
            int target = per + (i < remainder ? 1 : 0);
            if (inputs[i].getCount() != target) {
                changed = true;
                break;
            }
        }
        if (!changed) {
            return;
        }
        for (int i = 0; i < inputs.length; i++) {
            int target = per + (i < remainder ? 1 : 0);
            inputs[i].setStackUnchecked(target <= 0 ? ItemStack.EMPTY : template.copyWithCount(target));
        }
    }

    /** 基座共用一条魔源，魔源槽的进料放在基类的「副燃料」钩子里。 */
    @Override
    protected void handleSecondaryFuel() {
        int capacity = computeSourceCapacity();
        int fed = sourceSlot.feed(source, capacity, level.getGameTime());
        if (fed != SourceInputSlot.NOTHING_FED) {
            source = fed;
            setChanged();
        }
        // 创造源罐被取走后上限回落，溢出部分直接截断
        if (source > capacity) {
            source = capacity;
            setChanged();
        }
        // 上限随魔源槽变化，推给客户端供魔源条显示
        if (capacity != syncedCapacity) {
            syncedCapacity = capacity;
            setChanged();
        }
    }

    /** 并行槽逐个推进一次；每个真正运行的槽各扣一次单槽耗电。 */
    private void processFactory() {
        SelectedImbuement recipe = selectedRecipe;
        int newFlags = 0;
        boolean anyRunning = false;
        int usedOps = 0;
        long perTick = Math.max(1L, energyContainer.getEnergyPerTick());

        if (recipe == null) {
            newFlags |= FLAG_NO_RECIPE;
            for (int i = 0; i < progress.length; i++) {
                progress[i] = 0;
                setActiveState(false, i);
            }
        } else {
            boolean pedestalsOk = ImbuementPedestalRules.match(recipe, pedestalSlots);
            if (!pedestalsOk) {
                newFlags |= FLAG_MISSING_PEDESTALS;
            }
            boolean sourceOk = source >= recipe.source();
            // 红石条件未满足时整机暂停：不推进进度、不耗电，已有进度保留
            boolean redstoneOk = canFunction();
            // 本 tick 的亚刻额度：Mek 的 operationsPerTick 是**每槽**的量，每个槽各领一份、互不抢占。
            // 额度只按本 tick 现算、不跨 tick 攒（Mek 也是这样），否则停机/缺料攒下的额度一恢复就放成一截进度
            int perSlotOps = 0;
            boolean hasWork = false;
            if (redstoneOk && pedestalsOk && sourceOk) {
                for (int i = 0; i < progress.length; i++) {
                    if (recipe.input().test(inputs[i].getStack()) && outputs[i].canAccept(recipe.output())) {
                        hasWork = true;
                        break;
                    }
                }
                if (hasWork && energyContainer.getEnergy() >= perTick) {
                    perSlotOps = SlotOps.perSlot(this, Config.imbuementProcessTicks);
                }
            }
            // 缺电是「有活干却干不了」，与缺料 / 缺源同级：缓存连一格电都付不起就直接报。
            // 不能只靠下面的抽电失败来报——额度为 0 时那个循环压根不进，永远报不出来
            boolean outOfEnergy = hasWork && energyContainer.getEnergy() < perTick;
            // 从轮转起点发额度：只影响同一 tick 内谁先扣电，各槽额度相同
            for (int n = 0; n < progress.length; n++) {
                int i = Math.floorMod(rotation + n, progress.length);
                boolean running = false;
                boolean inputOk = recipe.input().test(inputs[i].getStack());
                boolean outputOk = outputs[i].canAccept(recipe.output());
                if (!inputOk) {
                    newFlags |= FLAG_MISSING_INPUT;
                }
                // 魔源只在「有料可做、基座齐、输出收得下」时才报：空转或别的条件先卡住时，
                // 魔源低于一次消耗并不影响机器，报出来只会是噪音
                if (!sourceOk && inputOk && pedestalsOk && outputOk && redstoneOk) {
                    newFlags |= FLAG_MISSING_SOURCE;
                }
                if (inputOk && pedestalsOk && sourceOk && redstoneOk) {
                    if (!outputOk) {
                        newFlags |= FLAG_OUTPUT_BLOCKED;
                        progress[i] = 0;
                    } else {
                        // 一次 tick 内可以连续完成多次（速度卡把耗时压到 1 tick 以下时）。
                        // 每轮都要重判：输入还在、基座仍齐、魔源够、输出收得下——少判一样就会刷物品
                        int slotBudget = perSlotOps;
                        while (slotBudget > 0 && progress[i] < getProcessTicks()
                                && source >= recipe.source()
                                && recipe.input().test(inputs[i].getStack())
                                && outputs[i].canAccept(recipe.output())) {
                            if (energyContainer.getEnergy() < perTick) {
                                outOfEnergy = true;
                                break;
                            }
                            // 推进一格扣一格的电
                            long drained = energyContainer.extract(perTick, Action.EXECUTE, AutomationType.INTERNAL);
                            if (drained < perTick) {
                                energyContainer.insert(drained, Action.EXECUTE, AutomationType.INTERNAL);
                                outOfEnergy = true;
                                break;
                            }
                            slotBudget--;
                            running = true;
                            anyRunning = true;
                            usedOps++;
                            if (++progress[i] >= getProcessTicks()) {
                                finishRecipe(i, recipe);
                            }
                        }
                    }
                } else if (!inputOk) {
                    progress[i] = 0;
                }
                setActiveState(running, i);
            }
            if (outOfEnergy) {
                newFlags |= FLAG_NO_ENERGY;
            }
            rotation = (rotation + 1) % progress.length;
        }
        if (anyRunning) {
            newFlags |= FLAG_RUNNING;
        }
        lastUsage = usedOps * perTick;
        if (newFlags != flags) {
            flags = newFlags;
            setChanged();
        }
        if (getActive() != anyRunning) {
            setActive(anyRunning);
        }
    }

    /** 完成一次灌注：主输入 −1、扣魔源、产物入该槽的输出槽，基座物品原样保留。 */
    private void finishRecipe(int process, SelectedImbuement recipe) {
        SlotOps.consumeOne(inputs[process]);
        ItemStack result = recipe.output().copy();
        if (!result.isEmpty()) {
            outputs[process].accept(result);
        }
        source = Math.max(0, source - Math.max(0, recipe.source()));
        progress[process] = 0;
        setChanged();
    }

    // ------------------------------------------------------------------
    // 界面读取
    // ------------------------------------------------------------------

    /** 第 {@code process} 槽的进度百分比（0..1）。 */
    public double getScaledProgress(int process) {
        return progress[process] / (double) getProcessTicks();
    }

    /** 单次加工所需 tick（含速度升级）。 */
    public int getProcessTicks() {
        return processTicks.get();
    }

    @Override
    public int getPedestalCount() {
        return pedestalCount;
    }

    @Override
    public int getSelectedIndex() {
        return selectedIndex;
    }

    @Override
    public int getCatalogGeneration() {
        return catalogGeneration;
    }

    public int getFlags() {
        return flags;
    }

    /** 上一 tick 的实际耗电，供能量页签显示。 */
    @Override
    public long getLastUsage() {
        return lastUsage;
    }

    // ------------------------------------------------------------------
    // 容器追踪器
    // ------------------------------------------------------------------

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableInt.create(() -> syncedCapacity, value -> syncedCapacity = value));
        container.track(SyncableInt.create(this::getSource, this::setSource));
        container.track(SyncableInt.create(this::getPedestalCount, value -> pedestalCount = value));
        container.track(SyncableInt.create(this::getFlags, value -> flags = value));
        container.track(SyncableInt.create(this::getSelectedIndex, value -> selectedIndex = value));
        container.track(SyncableInt.create(ImbuementRecipes::generation, value -> catalogGeneration = value));
        container.track(SyncableInt.create(this::getProcessTicks, processTicks::setSynced));
        // 基类也注册了一个 lastUsage 追踪器，但它同步进的是基类的私有字段，读的却是本类覆写后的 getter；
        // 这里再注册一份，让客户端的 getLastUsage() 真正拿到服务端的数值
        container.track(SyncableLong.create(this::getLastUsage, value -> lastUsage = value));
    }

    // ------------------------------------------------------------------
    // 安装器升级的数据迁移
    // ------------------------------------------------------------------

    /**
     * 找到基类在 {@code getInitialInventory} 里建的那个电力槽。
     *
     * <p>电力槽由 {@link TileEntityFactory} 自己创建，字段是包级私有的、本类访问不到，
     * 所以按类型从物品槽列表里捞回来（槽位坐标仍是版面表里的 (7,13)）。</p>
     */
    @Nullable
    private EnergyInventorySlot findEnergySlot() {
        for (IInventorySlot slot : getInventorySlots(null)) {
            if (slot instanceof EnergyInventorySlot energy) {
                return energy;
            }
        }
        return null;
    }

    @Nullable
    @Override
    public IUpgradeData getUpgradeData(HolderLookup.Provider provider) {
        EnergyInventorySlot energy = findEnergySlot();
        if (energy == null) {
            // 找不到电力槽就不提供升级数据：安装器会拒绝升级，而不是把物品弄丢
            return null;
        }
        List<ItemStack> pedestals = new ArrayList<>(PEDESTAL_MAX);
        for (BasicInventorySlot slot : pedestalSlots) {
            pedestals.add(slot.getStack().copy());
        }
        return new ImbuementFactoryUpgradeData(provider, redstone, getControlType(), getEnergyContainer(), progress, energy,
                inputSlots, outputSlots, isSorting(), getComponents(), pedestals, selectedRecipeId, source);
    }

    @Override
    public void parseUpgradeData(HolderLookup.Provider provider, @NotNull IUpgradeData upgradeData) {
        // 基类只认 MachineUpgradeData，子类的额外字段要在基类迁移完之后补
        super.parseUpgradeData(provider, upgradeData);
        if (upgradeData instanceof ImbuementFactoryUpgradeData data) {
            for (int i = 0; i < pedestalSlots.size() && i < data.pedestals.size(); i++) {
                pedestalSlots.get(i).setStackUnchecked(data.pedestals.get(i).copy());
            }
            setSource(data.source);
            // 选中配方与魔源同样要跟着走：只记 id，快照交给下一 tick 的 resolveRecipeIfNeeded 重新解析，
            // 这样基座数量与选中下标也会按当前配方列表自动重算
            selectedRecipeId = data.selectedRecipeId;
            selectedRecipe = null;
            recipeGeneration = -1;
            setChanged();
        }
    }

    // ------------------------------------------------------------------
    // 魔源（ISourceCap）
    // ------------------------------------------------------------------

    @Override
    public int getSource() {
        return source;
    }

    /**
     * 魔源缓存上限。
     *
     * <p>槽里是创造源罐时锁到 {@code Integer.MAX_VALUE}；否则沿用 Mek 工厂的做法：
     * 单机容量 × 并行槽数 → 基础 30,000 / 高级 50,000 / 精英 70,000 / 终极 90,000
     * （单方块灌注机仍是配置里的单机值）。客户端读同步值，因为槽内容只在服务端。</p>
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
        int base = Math.max(1, Config.imbuementSourceCapacity);
        int processes = tier == null ? 1 : Math.max(1, tier.processes);
        return base * processes;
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
    public void setMaxSource(int value) {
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

    @Override
    public void dump() {
        setSource(0);
        setChanged();
    }

    // ------------------------------------------------------------------
    // 存档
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
     * 拆下时收集随身状态。
     *
     * <p>工厂不能继承本模组的机器基类（{@link TileEntityFactory} 在上游），所以这两个钩子在这里单独接一次，
     * 逻辑与单方块灌注机相同。</p>
     */
    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        MachineItemState.collect(builder, this::writeItemState);
    }

    /**
     * 放下时把随身状态装回方块实体（在 Mek 恢复容器 / 能量 / 升级卡之后调用）。
     *
     * <p>与单方块灌注机同样的处理：Mek 的物品侧配组件只保存「不是无」的面，而本机各面默认是
     * 「输入 / 接收」，所以先按「默认全无」重置再交给组件写回，否则「无」会被默认值吃掉。</p>
     */
    @Override
    protected void applyImplicitComponents(BlockEntity.DataComponentInput input) {
        SideConfigPersistence.resetToNoneBeforeApply(input.get(MekanismDataComponents.SIDE_CONFIG), this);
        super.applyImplicitComponents(input);
        MachineItemState.apply(input.get(ModDataComponents.MACHINE_STATE), this::readItemState);
    }

    /**
     * 魔源与选中配方同时写进方块存档与物品组件（{@code mekars:machine_state}）。
     *
     * <p>并行槽进度由 Mek 的工厂基类存在方块 NBT 里、不进物品，拆下即丢——与 Mek 自家工厂一致。</p>
     */
    private void writeItemState(CompoundTag tag) {
        tag.putInt(NBT_SOURCE, source);
        tag.putString(NBT_SELECTED, selectedRecipeId);
    }

    private void readItemState(CompoundTag tag) {
        setSource(tag.getInt(NBT_SOURCE));
        selectedRecipeId = tag.getString(NBT_SELECTED);
        selectedRecipe = null;
        recipeGeneration = -1;
        processTicks.invalidate();
        selectedIndex = -1;
        pedestalCount = 0;
    }

    // ------------------------------------------------------------------
    // 配置卡
    // ------------------------------------------------------------------

    /**
     * 取卡：在 Mek 的侧配置 / 弹出 / 红石 / 频率 / 自动均分之外补上选中配方。
     *
     * <p>选中配方不在 Mek 的 {@code writeSustainedData} 里，不补这一份的话卡片只抄六面，配方会丢。</p>
     */
    @Override
    public CompoundTag getConfigurationData(HolderLookup.Provider provider, Player player) {
        CompoundTag data = super.getConfigurationData(provider, player);
        writeConfigCardData(data);
        return data;
    }

    /**
     * 用卡：先让 Mek 写回侧配置 / 弹出 / 红石 / 频率 / 自动均分，再按卡里的 id 换配方。
     *
     * <p>换配方沿用 {@link #setSelectedRecipe(ResourceLocation, ServerPlayer)}：配方确实变化时把基座物品
     * 与不再匹配的主输入退回玩家背包；配方相同则基座保持不动。四档工厂之间的兼容判定由 Mek 的
     * {@code TileEntityFactory} 按 {@code AttributeFactoryType} 放行，本类不改。</p>
     */
    @Override
    public void setConfigurationData(HolderLookup.Provider provider, Player player, CompoundTag data) {
        super.setConfigurationData(provider, player, data);
        applyConfigCardData(data, player instanceof ServerPlayer serverPlayer ? serverPlayer : null);
    }
}
