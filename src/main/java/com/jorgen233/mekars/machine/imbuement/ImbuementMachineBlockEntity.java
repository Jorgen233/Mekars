package com.jorgen233.mekars.machine.imbuement;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import com.jorgen233.mekars.Config;
import com.jorgen233.mekars.machine.AbstractMachineBlockEntity;
import com.jorgen233.mekars.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/**
 * 魔源灌注机方块实体：mekars:imbuement_machine（PLAN-M2 §3.2 – §3.7）。
 *
 * <p>本轮（B 阶段）只搭骨架：字段、10 格容器、{@link Container}、{@link ISourceCap} 的 13 个方法、
 * NBT 读写、空 {@code serverTick}。状态机（条件求值 / 进度 / 扣料扣源 / 状态包同步）
 * 由 C 在 {@link #serverTick(Level, BlockPos, BlockState)} 里实现（PLAN-M2 §6.1）。</p>
 *
 * <p>硬性约束：不继承任何 {@code mekanism.common.*}；魔源只依赖 Ars 的
 * {@code api.source.ISourceCap}；AE2 / ArsEng 不做编译期依赖。</p>
 */
public class ImbuementMachineBlockEntity extends AbstractMachineBlockEntity implements ISourceCap, Container {

    // ------------------------------------------------------------------
    // NBT 键（PLAN-M2 §6.4；Energy 由基类负责，勿改名）
    // ------------------------------------------------------------------

    /** NBT 键：魔源缓存。 */
    public static final String NBT_SOURCE = "Source";
    /** NBT 键：加工进度（tick）。 */
    public static final String NBT_PROGRESS = "Progress";
    /** NBT 键：选中配方 id（空串 = 未选择）。 */
    public static final String NBT_SELECTED = "SelectedRecipe";
    /** NBT 键：10 格物品容器。 */
    public static final String NBT_INVENTORY = "Inventory";

    // ------------------------------------------------------------------
    // 槽位常量（与 ImbuementMenu 共用；PLAN-M2 §3.2 / §3.5）
    // ------------------------------------------------------------------

    /** 主输入槽。 */
    public static final int SLOT_INPUT = 0;
    /** 基座槽起始下标（1..8）。 */
    public static final int SLOT_PEDESTAL_START = 1;
    /** 基座槽上限（固定 8 格，按配方启用前 N 个）。 */
    public static final int PEDESTAL_COUNT_MAX = 8;
    /** 输出槽。 */
    public static final int SLOT_OUTPUT = 9;
    /** 容器总槽数。 */
    public static final int SLOT_COUNT = 10;
    /** 预留：升级卡槽起始下标（本轮不启用，SLOT_COUNT 仍为 10，见 PLAN-M2 §3.9）。 */
    public static final int SLOT_UPGRADE_START = 10;

    // ------------------------------------------------------------------
    // getFlags() 位域（PLAN-M2 §3.5，GUI 据此显示停机原因）
    // ------------------------------------------------------------------

    public static final int FLAG_RUNNING = 1;
    public static final int FLAG_HAS_RECIPE = 1 << 1;
    public static final int FLAG_RECIPE_MISSING = 1 << 2;
    public static final int FLAG_MISSING_INPUT = 1 << 3;
    public static final int FLAG_MISSING_PEDESTALS = 1 << 4;
    public static final int FLAG_MISSING_SOURCE = 1 << 5;
    public static final int FLAG_OUTPUT_BLOCKED = 1 << 6;
    public static final int FLAG_NO_ENERGY = 1 << 7;

    // ------------------------------------------------------------------
    // 字段（PLAN-M2 §3.2）
    // ------------------------------------------------------------------

    /** 10 格物品容器（1 输入 + 8 基座 + 1 输出）。 */
    private final Handler inventory = new Handler();

    /** 魔源缓存。 */
    private int source;

    /** 加工进度（tick）。 */
    private int progress;

    /** 选中配方 id 字符串；空串 = 未选择（持久化）。 */
    private String selectedRecipeId = "";

    /** 解析后的配方快照（运行期缓存，不持久化）。 */
    @Nullable
    private SelectedImbuement selectedRecipe;

    /** 与 {@code ImbuementRecipes.generation()} 对比，数据包重载后失效重解析。 */
    private int recipeGeneration = -1;

    /** 上次同步给客户端的基座数量（-1 = 尚未同步）。 */
    private int lastSyncedPedestalCount = -1;

    /** 上次同步给客户端的 flags。 */
    private int lastSyncedFlags = -1;

    /** 由 tick 状态机写入的状态位域（见上面的 FLAG_* 常量）。 */
    private int flags;

    public ImbuementMachineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.IMBUEMENT_MACHINE.get(), pos, state);
    }

    // ------------------------------------------------------------------
    // 基类钩子（PLAN-M2 §3.2 / §3.4）
    // ------------------------------------------------------------------

    /** 耗电机器：接受外部输入能量。 */
    @Override
    public boolean acceptsEnergy() {
        return true;
    }

    /** 耗电机器：不允许外部抽取能量，否则线缆会把缓存抽干（PLAN-M2 §3.4）。 */
    @Override
    public boolean canExtractEnergy() {
        return false;
    }

    /** 能量缓存（FE），Config 驱动。 */
    @Override
    public int getEnergyCapacity() {
        return Math.max(1, Config.imbuementEnergyCapacity);
    }

    /** 不往外送电，单次抽取上限为 0。 */
    @Override
    public int getMaxExtractPerTick() {
        return 0;
    }

    /** 加工时每 tick 的耗电（FE/t），Config 驱动；C 的 tick 状态机使用。 */
    public int getEnergyPerTick() {
        return Math.max(1, Config.imbuementEnergyPerTick);
    }

    /**
     * 服务端每 tick 回调。
     *
     * <p>TODO(C, PLAN-M2 §6.1)：实现「配方解析（generation 对比）→ 条件求值 → 推进/停滞 →
     * 完成时扣 1 个主输入与配方 source、产物入输出槽 → LIT 与状态包同步」。
     * 本轮保持为空，保证骨架可编译、服务端无副作用。</p>
     */
    @Override
    public void serverTick(Level level, BlockPos pos, BlockState state) {
        // 空壳：C 在此实现状态机
    }

    // ------------------------------------------------------------------
    // 容器 / 菜单支持（PLAN-M2 §3.2 / §3.5）
    // ------------------------------------------------------------------

    /** 物品容器（能力注册与菜单共用）。 */
    public Handler getInventory() {
        return inventory;
    }

    /** 当前配方的基座数量；未选配方为 0。 */
    public int getPedestalCount() {
        return selectedRecipe == null ? 0 : Math.min(selectedRecipe.pedestalCount(), PEDESTAL_COUNT_MAX);
    }

    /** 基座槽 0..7 是否启用（index >= 配方基座数时既不可放入也不绘制）。 */
    public boolean isPedestalSlotEnabled(int index) {
        return index >= 0 && index < getPedestalCount();
    }

    /** 加工进度（tick）。 */
    public int getProgress() {
        return progress;
    }

    /** 单次加工需要的总 tick 数（Config 驱动，至少 1）。 */
    public int getProgressTicks() {
        return Math.max(1, Config.imbuementProcessTicks);
    }

    /** 状态位域（FLAG_*）。 */
    public int getFlags() {
        return flags;
    }

    /** 供 tick 状态机写入状态位域（C 使用）。 */
    public void setFlags(int flags) {
        this.flags = flags;
    }

    /** 选中的配方 id 字符串（空串 = 未选择）。 */
    public String getSelectedRecipeId() {
        return selectedRecipeId;
    }

    /** 解析后的配方快照（可能为 null：未选择 / 配方失效）。 */
    @Nullable
    public SelectedImbuement getSelectedRecipe() {
        return selectedRecipe;
    }

    /** 供 C 的解析逻辑写入快照并刷新代际。 */
    public void setSelectedRecipeSnapshot(int generation, @Nullable SelectedImbuement snapshot) {
        this.recipeGeneration = generation;
        this.selectedRecipe = snapshot;
    }

    /** 上次成功同步的基座数量（-1 = 未同步）；C 的状态包推送逻辑使用。 */
    public int getLastSyncedPedestalCount() {
        return lastSyncedPedestalCount;
    }

    /** 记录已同步的基座数量。 */
    public void setLastSyncedPedestalCount(int count) {
        this.lastSyncedPedestalCount = count;
    }

    /** 上次成功同步的 flags（-1 = 未同步）。 */
    public int getLastSyncedFlags() {
        return lastSyncedFlags;
    }

    /** 记录已同步的 flags。 */
    public void setLastSyncedFlags(int flags) {
        this.lastSyncedFlags = flags;
    }

    /**
     * 换配方（服务端调用；PLAN-M2 §5.4 / R8）。
     *
     * <p>TODO(C, PLAN-M2 §5.4/R8)：先清空 1..8 基座槽并把物品退回玩家
     * （{@code setStackInSlot(i, EMPTY)} → {@code player.getInventory().placeItemBackInInventory(...)} /
     * giveOrDrop；player 为 null 时用 {@link Block#popResource}），顺序固定以免复制。
     * 本次只做状态复位。</p>
     */
    public void setSelectedRecipe(@Nullable ResourceLocation recipeId, @Nullable ServerPlayer player) {
        String newId = recipeId == null ? "" : recipeId.toString();
        if (newId.equals(selectedRecipeId)) {
            return;
        }
        selectedRecipeId = newId;
        selectedRecipe = null;
        recipeGeneration = -1;
        progress = 0;
        lastSyncedPedestalCount = -1;
        setChanged();
    }

    /** 破坏时把 10 格内容物全部掉落在方块位置（由 {@code ImbuementMachineBlock#playerWillDestroy} 调用）。 */
    public void dropAllItems() {
        Level level = this.level;
        if (level == null || level.isClientSide) {
            return;
        }
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            Block.popResource(level, worldPosition, stack);
            inventory.setStackInSlot(slot, ItemStack.EMPTY);
        }
        setChanged();
    }

    // ------------------------------------------------------------------
    // ISourceCap（PLAN-M2 §3.3，13 个方法）
    // ------------------------------------------------------------------

    @Override
    public int getSource() {
        return source;
    }

    @Override
    public int getSourceCapacity() {
        return Math.max(1, Config.imbuementSourceCapacity);
    }

    @Override
    public int getMaxSource() {
        // 与 getSourceCapacity() 同一值；容量归 Config，不由调用方决定（PLAN-M2 R1）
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

    /** 只夹紧当前值，不改容量（容量由 Config 决定，见 PLAN-M2 §3.3 / R1）。 */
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
        // 本机是魔源消耗方，不是提供方
        return false;
    }

    @Override
    public int getMaxExtract() {
        return 0;
    }

    @Override
    public int getMaxReceive() {
        return Math.max(0, Config.imbuementSourceMaxReceive);
    }

    /**
     * 同时承担 {@link ISourceCap#canExtract()} 与 {@code IEnergyStorage#canExtract()}：
     * 本机既不放魔源也不放 FE，两者语义一致，故只实现一次。
     */
    @Override
    public boolean canExtract() {
        return canExtractEnergy();
    }

    /**
     * 同时承担 {@link ISourceCap#canReceive()} 与 {@code IEnergyStorage#canReceive()}：
     * 本机既收魔源也收 FE，两者语义一致。
     */
    @Override
    public boolean canReceive() {
        return acceptsEnergy();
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
        // 本机不对外提供魔源
        return 0;
    }

    // ------------------------------------------------------------------
    // Container（菜单的槽位数据源；PLAN-M2 §3.2）
    // ------------------------------------------------------------------

    @Override
    public int getContainerSize() {
        return SLOT_COUNT;
    }

    @Override
    public boolean isEmpty() {
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            if (!inventory.getStackInSlot(slot).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return inventory.getStackInSlot(slot);
    }

    /**
     * 玩家手动取出物品（{@code Slot#remove} 走这里）。
     *
     * <p>必须绕过 {@link Handler#extractItem}：后者对输入/基座槽返回 EMPTY 以阻止自动化抽取，
     * 但玩家自己必须能拿走（PLAN-M2 §3.7）。</p>
     */
    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack taken = takeFromSlot(slot, amount);
        if (!taken.isEmpty()) {
            setChanged();
        }
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack stack = inventory.getStackInSlot(slot);
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        inventory.setStackInSlot(slot, ItemStack.EMPTY);
        return stack;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        inventory.setStackInSlot(slot, stack);
        setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        // 8 格内可操作（与原版容器一致）
        return level != null
                && level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(
                        worldPosition.getX() + 0.5D,
                        worldPosition.getY() + 0.5D,
                        worldPosition.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public void clearContent() {
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            inventory.setStackInSlot(slot, ItemStack.EMPTY);
        }
        setChanged();
    }

    /** 槽位能否放入（{@code Slot#mayPlace} 的默认实现会调到这里，与能力侧的 Handler 规则同源）。 */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return inventory.isItemValid(slot, stack);
    }

    private ItemStack takeFromSlot(int slot, int amount) {
        if (amount <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = inventory.getStackInSlot(slot);
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = stack.split(amount);
        if (stack.isEmpty()) {
            inventory.setStackInSlot(slot, ItemStack.EMPTY);
        }
        return taken;
    }

    // ------------------------------------------------------------------
    // 存档（PLAN-M2 §6.4）
    // ------------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(NBT_SOURCE, source);
        tag.putInt(NBT_PROGRESS, progress);
        tag.putString(NBT_SELECTED, selectedRecipeId);
        tag.put(NBT_INVENTORY, inventory.serializeNBT(registries));
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        setSource(tag.getInt(NBT_SOURCE));
        progress = Mth.clamp(tag.getInt(NBT_PROGRESS), 0, getProgressTicks());
        selectedRecipeId = tag.contains(NBT_SELECTED) ? tag.getString(NBT_SELECTED) : "";
        // 运行时缓存全部失效，交给下一次 tick 重新解析
        selectedRecipe = null;
        recipeGeneration = -1;
        lastSyncedPedestalCount = -1;
        lastSyncedFlags = -1;
        if (tag.contains(NBT_INVENTORY)) {
            inventory.deserializeNBT(registries, tag.getCompound(NBT_INVENTORY));
        }
    }

    // ------------------------------------------------------------------
    // 嵌套物品处理器（PLAN-M2 §3.2 / §3.7）
    // ------------------------------------------------------------------

    /**
     * 10 格物品处理器：1 输入 + 8 基座 + 1 输出。
     *
     * <p>规则（单一事实来源，PLAN-M2 §3.7）：基座与输入「只进玩家手、不出自动化」，
     * 输出槽只出不进。配方相关的合法性判断需要外层方块实体，见方法内 TODO(C)。</p>
     */
    public static class Handler extends ItemStackHandler {
        public Handler() {
            super(SLOT_COUNT);
        }

        @Override
        public int getSlotLimit(int slot) {
            // 基座槽每格最多 1 个，其余 64
            return slot >= SLOT_PEDESTAL_START && slot < SLOT_PEDESTAL_START + PEDESTAL_COUNT_MAX ? 1 : 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot == SLOT_OUTPUT) {
                // 输出槽只出不进
                return false;
            }
            // TODO(C, PLAN-M2 §3.7)：输入槽需在「有选中配方时」用 recipe.input.test(stack) 判断；
            // 基座槽需 index < pedestalCount && ingredient.test(stack)。
            // 若需访问外层方块实体，改为非静态内部类或在构造时传入 ImbuementMachineBlockEntity 引用。
            return true;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != SLOT_OUTPUT) {
                // 输入与基座槽禁止被管道 / AE2 抽走（玩家手动取出走 Container#removeItem）
                return ItemStack.EMPTY;
            }
            return super.extractItem(slot, amount, simulate);
        }
    }
}