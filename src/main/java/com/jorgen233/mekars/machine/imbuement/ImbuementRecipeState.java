package com.jorgen233.mekars.machine.imbuement;

import com.jorgen233.mekars.recipe.ImbuementRecipes;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.sync.SyncableInt;
import mekanism.common.inventory.slot.BasicInventorySlot;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/**
 * 灌注单机与工厂共用的配方选择状态。
 *
 * <p>保存选中配方 id、运行期快照与同步给界面的派生字段，并统一选择流程、数据包重载后的解析、
 * 配置卡与 NBT 读写。单机与工厂的差异（基座/输入槽位、进度清零、换配方后的收尾）由
 * {@link ImbuementSelectionHost} 提供。</p>
 */
public final class ImbuementRecipeState {

    /** 存档 / 更新包 / 配置卡共用的配方 id 键。 */
    public static final String NBT_SELECTED = IImbuementRecipeHolder.NBT_CONFIG_RECIPE;

    /** 选中配方 id 字符串；空串 = 未选择（持久化）。 */
    private String selectedId = "";
    /** 解析后的配方快照（运行期缓存，不持久化）。 */
    @Nullable
    private SelectedImbuement selected;
    /** 快照对应的配方代际；与 {@link ImbuementRecipes#generation()} 不一致时重新解析。 */
    private int recipeGeneration = -1;
    /** 当前配方的基座数量（服务端计算，客户端由追踪器写入）。 */
    private int pedestalCount;
    /** 选中配方在服务端排序列表中的下标（-1 = 未选择）。 */
    private int selectedIndex = -1;
    /** 配方列表代际（客户端由追踪器写入，用于判定幽灵图标是否还对得上）。 */
    private int catalogGeneration = -1;

    /** 选中配方 id 字符串（空串 = 未选择）。 */
    public String getSelectedId() {
        return selectedId;
    }

    /** 当前解析到的配方快照（可能为 null）。 */
    @Nullable
    public SelectedImbuement getSelected() {
        return selected;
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

    /**
     * 换配方：先把基座物品退回玩家，再复位进度并按新配方重算基座数量。
     *
     * <p>若主输入槽里的物品不适用于新配方，也把输入槽的物品一并退回玩家，避免它卡在一个
     * 永远放不进新配方原料的槽里。</p>
     */
    public void select(@Nullable ResourceLocation recipeId, @Nullable ServerPlayer player,
                       ImbuementSelectionHost host) {
        String newId = recipeId == null ? "" : recipeId.toString();
        if (newId.equals(selectedId)) {
            return;
        }
        Level level = host.level();
        MinecraftServer server = level == null ? null : level.getServer();
        SelectedImbuement snapshot = ImbuementRecipes.resolve(server, recipeId);
        if (recipeId != null && snapshot == null) {
            // id 不存在或不是灌注配方：忽略，保持原选择
            return;
        }
        BlockPos pos = host.getBlockPos();
        ImbuementPedestalRules.refund(host.pedestalSlots(), refund -> giveBack(player, level, pos, refund));
        selectedId = newId;
        selected = snapshot;
        recipeGeneration = snapshot == null ? -1 : ImbuementRecipes.generation();
        pedestalCount = ImbuementPedestalRules.clampCount(snapshot);
        selectedIndex = snapshot == null ? -1 : ImbuementRecipes.indexOf(server, recipeId);
        // 用新快照判断输入槽是否还适用；清空选择（无配方）时输入不设限，保持原物
        refundMismatchedInput(player, host, level, pos, snapshot);
        host.clearProgress();
        host.onSelectionChanged();
    }

    /** 主输入槽的物品不适用于当前选中配方时退回玩家；没有配方或仍然适用则原地保留。 */
    private static void refundMismatchedInput(@Nullable ServerPlayer player, ImbuementSelectionHost host,
                                              @Nullable Level level, BlockPos pos,
                                              @Nullable SelectedImbuement snapshot) {
        if (snapshot == null) {
            return;
        }
        for (BasicInventorySlot slot : host.inputSlots()) {
            ItemStack stack = slot.getStack();
            if (stack.isEmpty() || snapshot.input().test(stack)) {
                continue;
            }
            // 新配方确实不认这堆原料：同样先清槽再退还，顺序不能反
            ItemStack refund = stack.copy();
            slot.setStackUnchecked(ItemStack.EMPTY);
            giveBack(player, level, pos, refund);
        }
    }

    /** 把一份物品交给玩家（背包放不下就掉在脚下）；玩家不在时直接掉在方块位置。 */
    public static void giveBack(@Nullable ServerPlayer player, @Nullable Level level, BlockPos pos,
                                ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        if (player != null) {
            // 背包放不下的部分由 placeItemBackInInventory 掉在玩家脚下，不会丢失
            player.getInventory().placeItemBackInInventory(stack);
        } else if (level != null && !level.isClientSide) {
            Block.popResource(level, pos, stack);
        }
    }

    /** 数据包重载后重新解析选中配方。 */
    public void resolveIfNeeded(@Nullable MinecraftServer server) {
        if (selectedId.isEmpty()) {
            selected = null;
            pedestalCount = 0;
            selectedIndex = -1;
            return;
        }
        int generation = ImbuementRecipes.generation();
        if (selected != null && recipeGeneration == generation) {
            return;
        }
        ResourceLocation id = ResourceLocation.tryParse(selectedId);
        selected = ImbuementRecipes.resolve(server, id);
        recipeGeneration = generation;
        pedestalCount = ImbuementPedestalRules.clampCount(selected);
        selectedIndex = selected == null ? -1 : ImbuementRecipes.indexOf(server, id);
    }

    /** 安装器升级迁移后写入配方 id 并清运行期快照；派生字段交给下一 tick 的解析重算。 */
    public void applyUpgradeId(@Nullable String recipeId) {
        selectedId = recipeId == null ? "" : recipeId;
        selected = null;
        recipeGeneration = -1;
    }

    /** 注册基座数量追踪器（放在状态位追踪器之前）。 */
    public void trackPedestalCount(MekanismContainer container) {
        container.track(SyncableInt.create(this::getPedestalCount, value -> pedestalCount = value));
    }

    /** 注册选中下标与配方列表代际追踪器（放在状态位追踪器之后）。 */
    public void trackSelection(MekanismContainer container) {
        container.track(SyncableInt.create(this::getSelectedIndex, value -> selectedIndex = value));
        container.track(SyncableInt.create(ImbuementRecipes::generation, value -> catalogGeneration = value));
    }

    /** 取卡：把选中配方写进配置卡数据。 */
    public void writeConfigCard(CompoundTag data) {
        data.putString(IImbuementRecipeHolder.NBT_CONFIG_RECIPE, selectedId);
    }

    /** 用卡：卡里没有本键时不动配方；空串表示清空选择。 */
    public void applyConfigCard(CompoundTag data, @Nullable ServerPlayer player, ImbuementSelectionHost host) {
        if (!data.contains(IImbuementRecipeHolder.NBT_CONFIG_RECIPE, Tag.TAG_STRING)) {
            return;
        }
        String recipeId = data.getString(IImbuementRecipeHolder.NBT_CONFIG_RECIPE);
        if (recipeId.isEmpty()) {
            select(null, player, host);
            return;
        }
        ResourceLocation id = ResourceLocation.tryParse(recipeId);
        if (id != null) {
            select(id, player, host);
        }
    }

    /** 同步给客户端的精简更新包只带配方 id。 */
    public void writeUpdateTag(CompoundTag tag) {
        tag.putString(NBT_SELECTED, selectedId);
    }

    /** 客户端从精简更新包读回配方 id；旧包没有该键时保持原值。 */
    public void readUpdateTag(CompoundTag tag) {
        if (tag.contains(NBT_SELECTED, Tag.TAG_STRING)) {
            selectedId = tag.getString(NBT_SELECTED);
        }
    }

    /** 把配方 id 写进方块存档与物品组件。 */
    public void writeNbt(CompoundTag tag) {
        tag.putString(NBT_SELECTED, selectedId);
    }

    /** 从存档或物品组件读回配方 id，并让运行期快照与派生字段失效。 */
    public void readNbt(CompoundTag tag) {
        // 空串在旧存档里表示「未选择」，与缺失键同义
        selectedId = tag.getString(NBT_SELECTED);
        selected = null;
        recipeGeneration = -1;
        selectedIndex = -1;
        pedestalCount = 0;
    }
}
