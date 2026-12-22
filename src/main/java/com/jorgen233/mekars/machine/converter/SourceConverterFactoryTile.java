package com.jorgen233.mekars.machine.converter;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import com.jorgen233.mekars.Config;
import com.jorgen233.mekars.client.sound.MekarsMachineSound;
import com.jorgen233.mekars.machine.ISourceMachine;
import com.jorgen233.mekars.machine.MachineItemState;
import com.jorgen233.mekars.machine.SideConfigPersistence;
import com.jorgen233.mekars.machine.source.SidedSourceCap;
import com.jorgen233.mekars.machine.source.SourceEjector;
import com.jorgen233.mekars.machine.source.SourceFaces;
import com.jorgen233.mekars.machine.source.SourceJarSlot;
import com.jorgen233.mekars.machine.tick.ProcessTicks;
import com.jorgen233.mekars.machine.tick.SlotOps;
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
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.registries.MekanismDataComponents;
import mekanism.common.inventory.container.sync.SyncableInt;
import mekanism.common.inventory.container.sync.SyncableLong;
import mekanism.common.inventory.slot.BasicInventorySlot;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.inventory.slot.FactoryInputInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.recipe.IMekanismRecipeTypeProvider;
import mekanism.common.recipe.MekanismRecipeType;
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
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 魔源提炼工厂的方块实体：基础 / 高级 / 精英 / 终极共用本类。
 *
 * <p>等级由方块属性决定（{@code AttributeTier<FactoryTier>}），并行列数即
 * {@link FactoryTier#processes}（3 / 5 / 7 / 9）。每列一条独立的魔源缓存与独立进度：
 * 某列装满只停该列、进度原地保留，其余列照跑。整机缓存 = 各列之和。</p>
 *
 * <p>本机没有物品产物（产物是魔源），所以第三排是魔源表而不是输出槽。Mek 的
 * {@link TileEntityFactory} 要求每个 {@code ProcessInfo} 带一个输出槽，这里给的是一个既不收也不放的
 * 占位槽：不加入容器（不会画出格子）、不进侧配置，只用于满足基类的数据结构。</p>
 *
 * <p>Mek 那套配方缓存监视器对本机无意义（没有配方表，物品折算值由 {@link ConverterSourceValues}
 * 预先算好），所以 {@link #findRecipe} 恒返回 {@code null}：监视器找不到配方就什么都不做，
 * 分拣与进度都自己管。</p>
 *
 * <p>各列取值与单方块一样走 {@link ConverterSourceCache}；带余料的物品在输入槽里多于 1 件时
 * 该列不加工，避免销毁余料。</p>
 *
 * <p>本类不得引用任何 {@code net.minecraft.client.*} 类型。</p>
 */
public class SourceConverterFactoryTile extends TileEntityFactory<ItemStackToItemStackRecipe>
        implements ISourceCap, ISourceMachine, IHasDumpButton {

    // ------------------------------------------------------------------
    // 版面几何（界面与此处成对维护）
    // ------------------------------------------------------------------

    /** 输入行 y（标题画在 y=4，8px 高）。 */
    public static final int SLOT_INPUT_Y = 18;
    /** 魔源罐槽坐标（蓝框，底边与魔源表底边齐平）。 */
    public static final int SLOT_JAR_X = 7;
    public static final int SLOT_JAR_Y = 74;
    /** 魔源表 y 与高度（元素尺寸 18×30，即 {@code GaugeType.SMALL}，表上 5 道刻度）。 */
    public static final int GAUGE_Y = 62;
    public static final int GAUGE_HEIGHT = 30;
    /** 下行进度箭头 y 与列内 x 偏移。 */
    public static final int ARROW_Y = 38;
    public static final int ARROW_OFFSET_X = 4;
    /** DUMP 按钮坐标（罐槽正上方；按钮本体 21×10）。 */
    public static final int DUMP_X = 5;
    public static final int DUMP_Y = 60;
    /** 竖直能量条：x 相对面板右边缘的偏移、y 与高度。 */
    public static final int POWER_BAR_INSET = 12;
    public static final int POWER_BAR_Y = 21;
    public static final int POWER_BAR_HEIGHT = 52;
    /** 面板高度（四档一致，按内容收到最紧）。 */
    public static final int PANEL_HEIGHT = 190;
    /** 背包标题与背包首行 y。 */
    public static final int INVENTORY_LABEL_Y = 96;
    public static final int INVENTORY_Y = 108;

    // ------------------------------------------------------------------
    // 存档键
    // ------------------------------------------------------------------

    /** NBT 键：各列魔源缓存（int 数组，长度 = 列数）。 */
    public static final String NBT_SOURCE = "Source";

    // ------------------------------------------------------------------
    // 状态位（界面据此显示停机原因）
    // ------------------------------------------------------------------

    public static final int FLAG_RUNNING = 1;
    /** 有列装不下下一件的产出：该列不开工、进度原地保留。 */
    public static final int FLAG_SOURCE_FULL = 1 << 1;
    public static final int FLAG_NO_ENERGY = 1 << 2;

    /** Mek 的分拣/错误追踪对本机没有意义，传空表即可。 */
    private static final List<RecipeError> NO_TRACKED_ERRORS = List.of();
    private static final Set<RecipeError> NO_GLOBAL_ERRORS = Set.of();

    // ------------------------------------------------------------------
    // 字段
    // ------------------------------------------------------------------

    /**
     * 每列一个输入槽。
     *
     * <p>只能在 {@link #addSlots} 里赋值：Mek 在 {@code super(...)} 期间就会调用它，
     * 而字段初始化器在 {@code super(...)} 返回之后才执行，会把这个数组覆盖成 null。</p>
     */
    private FactoryInputInventorySlot[] inputs;
    /** 魔源罐输出槽：整机一个，灌罐时按列顺序取源。 */
    private SourceJarSlot jarSlot;

    /** 各列魔源缓存。 */
    private int[] laneSource;
    /** 单件加工所需 tick（随速度升级变化，换算见 {@link ProcessTicks}）。 */
    private final ProcessTicks processTicks = new ProcessTicks(Config.converterProcessTicks);
    /** 本 tick 从哪一列开始发额度（每 tick 轮转一格）。 */
    private int rotation;
    /** 状态位。 */
    private int flags;
    /** 上一 tick 的实际耗电（运行列数 × 单列耗电）。 */
    private long lastUsage;

    public SourceConverterFactoryTile(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state, NO_TRACKED_ERRORS, NO_GLOBAL_ERRORS);
        // 槽位与能量容器在 super(...) 期间由 getInitial* 建好，侧配置只能写在这里：
        // 物品页只留「输入 / 无」，自动弹出按钮一并禁用（本机没有物品产物，罐槽是纯玩家位）
        ConfigInfo itemConfig = configComponent.getConfig(TransmissionType.ITEM);
        if (itemConfig != null) {
            restrictItemConfig(itemConfig);
        }
        // 能量：电力默认六个面都收（放下机器即可接电），能量升级在此之上按 Mek 公式放大
        configComponent.setupInputConfig(TransmissionType.ENERGY, energyContainer);
        ConfigInfo energyConfig = configComponent.getConfig(TransmissionType.ENERGY);
        if (energyConfig != null) {
            for (RelativeSide side : RelativeSide.values()) {
                energyConfig.setDataType(DataType.INPUT, side);
            }
        }
        // 魔源：六面「输出 / 无」，默认全输出、自动弹出默认关
        SourceFaces.setupOutput(configComponent);
        configComponent.addConfigChangeListener(SourceFaces.TYPE, side -> {
            if (level != null) {
                level.invalidateCapabilities(worldPosition);
            }
        });
    }

    // ------------------------------------------------------------------
    // 方块属性驱动的能量参数（.withEnergyConfig(usage, capacity)）
    // ------------------------------------------------------------------

    /** 单列耗电（FE/t）：能量升级会在此基础上按 Mek 公式下调。 */
    public static long getBaseEnergyUsage() {
        return Math.max(1, Config.converterEnergyPerTick);
    }

    /**
     * 该档的能量缓存：{@code max(基础缓存 × 0.5, 单列耗电) × 并行列数}。
     *
     * <p>与 Mek 工厂的口径一致：耗电不随等级变化，容量随并行数放大。能量升级会在此之上按 Mek 公式再放大。</p>
     */
    public static long getBaseEnergyCapacity(FactoryTier tier) {
        long base = Math.max(1, Config.converterEnergyCapacity);
        int processes = tier == null ? 1 : Math.max(1, tier.processes);
        return Math.max(base / 2, getBaseEnergyUsage()) * processes;
    }

    /**
     * 单列魔源缓存上限：随档位递增（单机 10,000 起，每档 +10,000）。
     *
     * <p>基础 20,000 / 高级 30,000 / 精英 40,000 / 终极 50,000；整机缓存 = 此值 × 列数。
     * 客户端从方块属性拿得到档位，算出来与服务端一致，不需要额外同步。</p>
     */
    public static int laneCapacity(FactoryTier tier) {
        int base = Math.max(1, Config.converterSourceCapacity);
        int step = tier == null ? 2 : tier.ordinal() + 2;
        return base * step;
    }

    // ------------------------------------------------------------------
    // 档位与版面几何
    // ------------------------------------------------------------------

    /** 面板宽度：终极档加宽 34，与 Mek 工厂一致。 */
    public static int panelWidth(FactoryTier tier) {
        return tier == FactoryTier.ULTIMATE ? 210 : 176;
    }

    /** 第 i 列的列 x（Mek 工厂公式）。 */
    public static int columnX(FactoryTier tier, int i) {
        return switch (tier) {
            case BASIC -> 55 + i * 38;
            case ADVANCED -> 35 + i * 26;
            case ELITE -> 29 + i * 19;
            case ULTIMATE -> 27 + i * 19;
        };
    }

    /** 背包 x：终极档面板更宽，背包跟着右移。 */
    public static int inventoryX(FactoryTier tier) {
        return tier == FactoryTier.ULTIMATE ? 26 : 8;
    }

    /** 竖直能量条 x。 */
    public static int powerBarX(FactoryTier tier) {
        return panelWidth(tier) - POWER_BAR_INSET;
    }

    // ------------------------------------------------------------------
    // Mek 初始化钩子
    // ------------------------------------------------------------------

    @Override
    protected void addSlots(InventorySlotHelper builder, IContentsListener listener, IContentsListener updateSortingListener) {
        int processes = Math.max(1, tier.processes);
        inputs = new FactoryInputInventorySlot[processes];
        processInfoSlots = new ProcessInfo[processes];
        for (int i = 0; i < processes; i++) {
            int x = columnX(tier, i);
            // 本列没有物品产物，但 ProcessInfo 要求一个非 null 的输出槽：给个既不收也不放的占位槽，
            // 不加入容器（不会被画成格子）、也不进侧配置
            BasicInventorySlot placeholder = new InertSlot(listener, x, SLOT_INPUT_Y);
            FactoryInputInventorySlot inputSlot = builder.addSlot(FactoryInputInventorySlot.create(
                    this, i, placeholder, updateSortingListener, x, SLOT_INPUT_Y));
            inputs[i] = inputSlot;
            processInfoSlots[i] = new ProcessInfo(i, inputSlot, placeholder, null);
        }
        jarSlot = builder.addSlot(SourceJarSlot.at(listener, SLOT_JAR_X, SLOT_JAR_Y));
    }

    /**
     * 占位输出槽：满足 {@code ProcessInfo} 的非空输出要求，但不收、不放、不加入容器。
     *
     * <p>Mek 的物品槽构造器是 protected，所以只能靠继承取用。</p>
     */
    private static final class InertSlot extends BasicInventorySlot {

        private InertSlot(IContentsListener listener, int x, int y) {
            super((stack, automationType) -> false, (stack, automationType) -> false, stack -> false, listener, x, y);
        }
    }

    /**
     * 物品页只留「输入 / 无」，并关掉自动弹出。
     *
     * <p>Mek 的工厂基类会往物品配置里塞 INPUT / OUTPUT / INPUT_OUTPUT / ENERGY 四类，而
     * {@link ConfigInfo} 没有移除 DataType 的公开方法（{@code slotInfo} 是私有 final 表），
     * 所以这里反射清掉多余的键：清完之后，侧配置里物品这一页只会在「无 ↔ 输入」之间循环。</p>
     *
     * <p>同时要清 {@code containerTypeMapping}：它记着「每个槽登记在哪些 DataType 下」，
     * 而 {@code ISideConfiguration#getActiveDataType} 只有在「该槽的 DataType 数 &lt; 支持的类型数」时才认账。
     * 输入槽原本登记在 INPUT 与 INPUT_OUTPUT 两处，只砍 {@code slotInfo} 的话这个判定不成立，
     * 槽底纹会退回普通灰框——顺带把已被砍掉的类型从映射里剔掉。</p>
     *
     * <p>自动弹出按钮本身仍会显示，但 {@code canEject} 为 {@code false} 时 Mek 会把它置灰并给
     * 「不可弹出」的 tooltip——本机没有物品产物，罐槽留给玩家手动取放。</p>
     */
    private static void restrictItemConfig(ConfigInfo info) {
        info.setCanEject(false);
        try {
            Field slotInfoField = ConfigInfo.class.getDeclaredField("slotInfo");
            slotInfoField.setAccessible(true);
            if (!(slotInfoField.get(info) instanceof Map<?, ?> slotInfo)) {
                return;
            }
            slotInfo.keySet().removeIf(type -> type != DataType.INPUT && type != DataType.NONE);

            Field mappingField = ConfigInfo.class.getDeclaredField("containerTypeMapping");
            mappingField.setAccessible(true);
            if (mappingField.get(info) instanceof Map<?, ?> mapping) {
                for (Object value : mapping.values()) {
                    if (value instanceof List<?> types) {
                        types.removeIf(type -> !slotInfo.containsKey(type));
                    }
                }
            }
        } catch (ReflectiveOperationException ignored) {
            // 拿不到就保持 Mek 的默认项：多出来的「输出 / 输入输出」指向占位槽，实际什么也搬不动
        }
    }

    /** 各列魔源缓存数组（长度 = 列数）；首次访问时按档位补建。 */
    private int[] lanes() {
        int processes = tier == null ? 1 : Math.max(1, tier.processes);
        if (laneSource == null || laneSource.length != processes) {
            int[] resized = new int[processes];
            if (laneSource != null) {
                System.arraycopy(laneSource, 0, resized, 0, Math.min(laneSource.length, processes));
            }
            laneSource = resized;
        }
        return laneSource;
    }

    /** 这个物品能被转化吗（折算值大于 0）。 */
    public static boolean isConvertible(ItemStack stack) {
        return ConverterSourceCache.isConvertible(stack);
    }

    // ------------------------------------------------------------------
    // 方块要求实现的配方查询（本机不走 Mek 的配方缓存）
    // ------------------------------------------------------------------

    @Override
    public boolean isItemValidForSlot(@NotNull ItemStack stack) {
        return isConvertible(stack);
    }

    @Override
    public boolean isValidInputItem(@NotNull ItemStack stack) {
        return isConvertible(stack);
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
        // 分拣按 1 计算：本机每列独立吃料，均分就是按数量平摊
        return 1;
    }

    /** 占位：只需要一个非 null 的配方类型满足接口约定，不会被真正查询。 */
    @NotNull
    @Override
    public IMekanismRecipeTypeProvider<?, ItemStackToItemStackRecipe, ?> getRecipeType() {
        return MekanismRecipeType.SMELTING;
    }

    /** 本机不使用 Mek 的配方缓存，恒返回 {@code null}。 */
    @Nullable
    @Override
    public ItemStackToItemStackRecipe getRecipe(int cacheIndex) {
        return null;
    }

    @NotNull
    @Override
    public CachedRecipe<ItemStackToItemStackRecipe> createNewCachedRecipe(@NotNull ItemStackToItemStackRecipe recipe, int cacheIndex) {
        throw new UnsupportedOperationException("Source converter factory does not use Mekanism recipe caches");
    }

    /** 输入槽能否继续收料：本列的魔源缓存还装得下下一件。 */
    @Override
    public boolean inputProducesOutput(int process, @NotNull ItemStack fallbackInput, @NotNull IInventorySlot outputSlot,
                                       @Nullable IInventorySlot secondaryOutputSlot, boolean updateCache) {
        int value = ConverterSourceCache.get(fallbackInput).source();
        if (value <= 0) {
            return false;
        }
        int[] lanes = lanes();
        int index = process < 0 || process >= lanes.length ? 0 : process;
        return ConverterSourceMath.fits(lanes[index], value, getLaneCapacity());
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
     * <p>各列已推进的进度按比例换算，装卡与卸卡都不清零。</p>
     */
    private void refreshProcessTicks() {
        processTicks.refresh(this, () -> Config.converterProcessTicks, (oldTicks, newTicks) -> {
            for (int i = 0; i < progress.length; i++) {
                double done = oldTicks <= 0 ? 0.0D : progress[i] / (double) oldTicks;
                progress[i] = Mth.clamp((int) Math.round(done * newTicks), 0, newTicks - 1);
            }
        });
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
        // 基类负责：电力槽灌电、分拣、状态记账
        boolean sendUpdatePacket = super.onUpdateServer();
        if (level == null || level.isClientSide) {
            return sendUpdatePacket;
        }
        refreshProcessTicks();
        processLanes();
        handleJar();
        eject();
        return sendUpdatePacket;
    }

    /** 各列逐个推进一次；每个真正运行的列各扣一次单列耗电。 */
    private void processLanes() {
        int[] lanes = lanes();
        int capacity = getLaneCapacity();
        int newFlags = 0;
        boolean anyRunning = false;
        int usedWork = 0;
        long perTick = Math.max(1L, energyContainer.getEnergyPerTick());
        // 红石条件未满足时整机暂停：不推进进度、不耗电，已有进度保留
        boolean redstoneOk = canFunction();

        // 本 tick 的亚刻额度：Mek 的 operationsPerTick 是**每列**的量，每列各领一份、互不抢占。
        // 额度只按本 tick 现算、不跨 tick 攒（Mek 也是这样），否则停机/缺料攒下的额度一恢复就放成一截进度
        int perSlotOps = 0;
        boolean hasWork = false;
        if (redstoneOk) {
            for (int i = 0; i < progress.length; i++) {
                int value = ConverterSourceCache.processValue(inputs[i].getStack());
                if (ConverterSourceMath.fits(lanes[i], value, capacity)) {
                    hasWork = true;
                    break;
                }
            }
            if (hasWork && energyContainer.getEnergy() >= perTick) {
                perSlotOps = SlotOps.perSlot(this, Config.converterProcessTicks);
            }
        }
        // 缺电是「有活干却干不了」，与缺料 / 缓存满同级：缓存连一格电都付不起就直接报。
        // 不能只靠下面的抽电失败来报——额度为 0 时那个循环压根不进，永远报不出来
        boolean outOfEnergy = hasWork && energyContainer.getEnergy() < perTick;

        // 从轮转起点发额度：只影响同一 tick 内谁先扣电，各列额度相同
        for (int n = 0; n < progress.length; n++) {
            int i = Math.floorMod(rotation + n, progress.length);
            boolean running = false;
            int value = ConverterSourceCache.processValue(inputs[i].getStack());
            boolean inputOk = value > 0;
            boolean spaceOk = inputOk && ConverterSourceMath.fits(lanes[i], value, capacity);
            if (inputOk && !spaceOk) {
                newFlags |= FLAG_SOURCE_FULL;
            }
            if (inputOk && spaceOk && redstoneOk) {
                // 一次 tick 内可以连续完成多件（速度卡把耗时压到 1 tick 以下时）。
                // 每轮都要重取折算值并重判缓存余量：输入空了却继续加魔源会变成凭空产源
                int slotBudget = perSlotOps;
                while (slotBudget > 0 && progress[i] < getProcessTicks()) {
                    int current = ConverterSourceCache.processValue(inputs[i].getStack());
                    if (current <= 0 || !ConverterSourceMath.fits(lanes[i], current, capacity)) {
                        break;
                    }
                    long drained = energyContainer.extract(perTick, Action.EXECUTE, AutomationType.INTERNAL);
                    if (drained < perTick) {
                        energyContainer.insert(drained, Action.EXECUTE, AutomationType.INTERNAL);
                        outOfEnergy = true;
                        break;
                    }
                    slotBudget--;
                    usedWork++;
                    running = true;
                    anyRunning = true;
                    if (++progress[i] >= getProcessTicks()) {
                        finishLane(i, current);
                    }
                }
            } else if (!inputOk || !spaceOk) {
                // 缺料或本列装不下：该列进度归零，其余列不受影响
                progress[i] = 0;
            }
            setActiveState(running, i);
        }

        if (outOfEnergy) {
            newFlags |= FLAG_NO_ENERGY;
        }
        rotation = (rotation + 1) % progress.length;
        if (anyRunning) {
            newFlags |= FLAG_RUNNING;
        }
        lastUsage = usedWork * perTick;
        if (newFlags != flags) {
            flags = newFlags;
            setChanged();
        }
        if (getActive() != anyRunning) {
            setActive(anyRunning);
        }
    }

    /** 完成一件转化：扣 1 个输入、把折算值写进该列的魔源缓存。 */
    private void finishLane(int lane, int value) {
        ItemStack input = inputs[lane].getStack();
        if (!input.isEmpty()) {
            // 用 unchecked 写入：余料（例如空桶）不满足输入谓词，但必须能留在槽里；
            // 扣料也必须真正生效，否则会变成「料没少、魔源一直涨」。
            inputs[lane].setStackUnchecked(ConverterSourceValues.afterConsumption(input));
        }
        int[] lanes = lanes();
        lanes[lane] = ConverterSourceMath.addClamped(lanes[lane], value, getLaneCapacity());
        progress[lane] = 0;
        setChanged();
    }

    /** 罐子槽优先：槽里有源罐就先把魔源灌进罐子，剩下的再按输出面推出去。 */
    private void handleJar() {
        int total = getSource();
        if (total <= 0) {
            return;
        }
        int left = jarSlot.fillFrom(total, level.getGameTime());
        if (left != total) {
            drainLanes(total - left);
            setChanged();
        }
    }

    /** 自动弹出：把魔源按输出面推给相邻方块（一 tick 内推完，受目标容量限制）。 */
    private void eject() {
        int total = getSource();
        if (total <= 0) {
            return;
        }
        int left = SourceEjector.push(level, worldPosition, this, total);
        if (left != total) {
            drainLanes(total - left);
            setChanged();
        }
    }

    /**
     * 从各列按顺序扣除 {@code amount} 点魔源（罐槽与自动弹出共用）。
     *
     * <p>先扣排在前面的列，扣完为止；调用方保证 {@code amount <= getSource()}。</p>
     */
    private void drainLanes(int amount) {
        int[] lanes = lanes();
        int remaining = Math.max(0, amount);
        for (int i = 0; i < lanes.length && remaining > 0; i++) {
            int taken = Math.min(lanes[i], remaining);
            lanes[i] -= taken;
            remaining -= taken;
        }
    }

    // ------------------------------------------------------------------
    // 界面读取
    // ------------------------------------------------------------------

    /** 第 {@code lane} 列的魔源量。 */
    public int getLaneSource(int lane) {
        int[] lanes = lanes();
        return lane < 0 || lane >= lanes.length ? 0 : lanes[lane];
    }

    /** 单列魔源上限（客户端与服务端算法一致）。 */
    public int getLaneCapacity() {
        return laneCapacity(tier);
    }

    /** 该列是否已装满（表上叠黄黑警告）。 */
    public boolean isLaneFull(int lane) {
        return getLaneSource(lane) >= getLaneCapacity();
    }

    /** 第 {@code lane} 列的进度百分比（0..1）。 */
    public double getScaledProgress(int lane) {
        int index = lane < 0 || lane >= progress.length ? 0 : lane;
        return progress[index] / (double) getProcessTicks();
    }

    /** 单件转化所需 tick（含速度升级）。 */
    public int getProcessTicks() {
        return processTicks.get();
    }

    /** 状态位（FLAG_*）。 */
    public int getFlags() {
        return flags;
    }

    /** 上一 tick 的实际耗电，供能量页签显示。 */
    @Override
    public long getLastUsage() {
        return lastUsage;
    }

    // ------------------------------------------------------------------
    // 安装器升级的数据迁移
    // ------------------------------------------------------------------

    /**
     * 找到基类在 {@code getInitialInventory} 里建的那个电力槽。
     *
     * <p>电力槽由 {@link TileEntityFactory} 自己创建，字段是包级私有的、本类访问不到，
     * 所以按类型从物品槽列表里捞回来（槽位坐标是版面表里的 (7,13)）。</p>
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
        return new ConverterUpgradeData(provider, redstone, getControlType(), getEnergyContainer(), progress,
                energy, inputSlots, outputSlots, isSorting(), getComponents(), lanes());
    }

    @Override
    public void parseUpgradeData(HolderLookup.Provider provider, @NotNull IUpgradeData upgradeData) {
        // 基类只认 MachineUpgradeData，子类的额外字段要在基类迁移完之后补
        super.parseUpgradeData(provider, upgradeData);
        if (upgradeData instanceof ConverterUpgradeData data) {
            int[] lanes = lanes();
            int capacity = getLaneCapacity();
            for (int i = 0; i < lanes.length; i++) {
                lanes[i] = i < data.source.length ? Mth.clamp(data.source[i], 0, capacity) : 0;
            }
            setChanged();
        }
    }

    // ------------------------------------------------------------------
    // 容器追踪器
    // ------------------------------------------------------------------

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        // 各列魔源：数组整体同步，客户端读哪一列都能拿到服务端的数值
        container.trackArray(lanes());
        container.track(SyncableInt.create(this::getFlags, value -> flags = value));
        container.track(SyncableInt.create(this::getProcessTicks, processTicks::setSynced));
        // 基类的 lastUsage 追踪器同步进的是基类私有字段，读的却是本类覆写后的 getter，这里再注册一份
        container.track(SyncableLong.create(this::getLastUsage, value -> lastUsage = value));
    }

    // ------------------------------------------------------------------
    // 魔源（ISourceCap）
    // ------------------------------------------------------------------

    @Override
    public int getSource() {
        int sum = 0;
        for (int value : lanes()) {
            sum += value;
        }
        return sum;
    }

    @Override
    public int getSourceCapacity() {
        return getLaneCapacity() * Math.max(1, lanes().length);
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
        // 容量由配置与档位决定，不交给调用方改写
        return getSourceCapacity();
    }

    /** 写入总缓存：平均摊进各列，放不下的部分丢弃。 */
    @Override
    public void setSource(int value) {
        int[] lanes = lanes();
        int capacity = getLaneCapacity();
        int remaining = Mth.clamp(value, 0, getSourceCapacity());
        boolean changed = false;
        for (int i = 0; i < lanes.length; i++) {
            int next = Math.min(capacity, remaining);
            remaining -= next;
            if (lanes[i] != next) {
                lanes[i] = next;
                changed = true;
            }
        }
        if (changed) {
            setChanged();
        }
    }

    @Override
    public void setMaxSource(int value) {
        // 只夹紧当前值，不改容量
        if (getSource() > Math.max(0, value)) {
            setSource(Math.max(0, value));
        }
    }

    @Override
    public boolean canAcceptSource(int amount) {
        // 纯产出方：不接受外部灌源
        return false;
    }

    @Override
    public boolean canProvideSource(int amount) {
        return amount > 0 && getSource() > 0;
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

    /** 按列顺序抽取；模拟模式下不改变缓存。 */
    @Override
    public int extractSource(int amount, boolean simulate) {
        if (amount <= 0) {
            return 0;
        }
        int[] lanes = lanes();
        int remaining = Math.min(amount, getSource());
        int taken = 0;
        for (int i = 0; i < lanes.length && remaining > 0; i++) {
            int moved = Math.min(lanes[i], remaining);
            if (moved <= 0) {
                continue;
            }
            taken += moved;
            remaining -= moved;
            if (!simulate) {
                lanes[i] -= moved;
            }
        }
        if (!simulate && taken > 0) {
            setChanged();
        }
        return taken;
    }

    /** 界面的 DUMP 按钮：把各列魔源全部清零。 */
    @Override
    public void dump() {
        int[] lanes = lanes();
        for (int i = 0; i < lanes.length; i++) {
            lanes[i] = 0;
        }
        setChanged();
    }

    // ------------------------------------------------------------------
    // 存档：物品、能量与各列进度由 Mek 基类负责，这里只存业务字段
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
     * 逻辑与单方块魔源提炼机相同；各列魔源同时写进方块存档与物品组件（{@code mekars:machine_state}）。</p>
     */
    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        MachineItemState.collect(builder, this::writeItemState);
    }

    @Override
    protected void applyImplicitComponents(BlockEntity.DataComponentInput input) {
        // 侧配置先按「默认全无」重置，否则玩家设成「无」的面会被构造默认值吃掉
        SideConfigPersistence.resetToNoneBeforeApply(input.get(MekanismDataComponents.SIDE_CONFIG), this);
        super.applyImplicitComponents(input);
        MachineItemState.apply(input.get(ModDataComponents.MACHINE_STATE), this::readItemState);
    }

    private void writeItemState(CompoundTag tag) {
        tag.putIntArray(NBT_SOURCE, lanes());
    }

    private void readItemState(CompoundTag tag) {
        int[] saved = tag.getIntArray(NBT_SOURCE);
        int[] lanes = lanes();
        int capacity = getLaneCapacity();
        for (int i = 0; i < lanes.length; i++) {
            lanes[i] = i < saved.length ? Mth.clamp(saved[i], 0, capacity) : 0;
        }
        processTicks.invalidate();
    }
}
