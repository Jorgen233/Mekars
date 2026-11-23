package com.jorgen233.mekars.client;

import com.jorgen233.mekars.network.SyncImbuementRecipesPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Optional;

/**
 * 客户端缓存（PLAN-M2 §5.5）。
 *
 * <p>单机单状态（不是 Map）：同一时刻只可能开着一台机器的界面，
 * 避免 Map 泄漏与"旧机器状态覆盖新机器"。</p>
 *
 * <p><b>只在客户端加载</b>：本类只能被 {@code client} 包内的类和
 * {@code ModNetwork} 的 {@code isClient()} 守卫内引用（PLAN-M2 §8.1 / §9.2）。</p>
 *
 * <p>本轮为骨架：字段与 setter/getter 齐全，界面绘制（幽灵槽、网格）由 C 实现。</p>
 */
public final class ClientImbuementData {
    /** 服务端排好序的配方索引（客户端只读，不再排序）。 */
    private static List<SyncImbuementRecipesPayload.RecipeEntry> recipes = List.of();

    /** 最近一次状态包对应的机器位置（null = 没有状态）。 */
    private static BlockPos statePos;

    /** 最近一次状态包的选中配方 id。 */
    private static Optional<ResourceLocation> selectedId = Optional.empty();

    /** 最近一次状态包的主输入幽灵图标。 */
    private static ItemStack inputGhost = ItemStack.EMPTY;

    /** 最近一次状态包的基座幽灵图标（下标与基座槽一一对应）。 */
    private static List<ItemStack> pedestalGhosts = List.of();

    private ClientImbuementData() {
    }

    /** 整体替换配方索引（数据包重载后旧状态可能失效，一并清空）。 */
    public static void setRecipes(List<SyncImbuementRecipesPayload.RecipeEntry> list) {
        recipes = list == null ? List.of() : List.copyOf(list);
        clearState();
    }

    /** 记录最近一次机器状态。 */
    public static void setState(BlockPos pos, Optional<ResourceLocation> recipeId, ItemStack input, List<ItemStack> ghosts) {
        statePos = pos;
        selectedId = recipeId == null ? Optional.empty() : recipeId;
        inputGhost = input == null ? ItemStack.EMPTY : input;
        pedestalGhosts = ghosts == null ? List.of() : List.copyOf(ghosts);
    }

    /** 清空机器状态（不配方表）。 */
    public static void clearState() {
        statePos = null;
        selectedId = Optional.empty();
        inputGhost = ItemStack.EMPTY;
        pedestalGhosts = List.of();
    }

    /** 配方索引（可能为空列表）。 */
    public static List<SyncImbuementRecipesPayload.RecipeEntry> recipes() {
        return recipes;
    }

    /** 最近一次状态对应的机器位置（可能为 null）。 */
    public static BlockPos statePos() {
        return statePos;
    }

    /** 选中配方 id；只有状态位置命中时才有意义。 */
    public static Optional<ResourceLocation> selected() {
        return statePos == null ? Optional.empty() : selectedId;
    }

    /** 指定机器的选中配方 id（位置不匹配时返回空）。 */
    public static Optional<ResourceLocation> selectedFor(BlockPos pos) {
        return pos != null && pos.equals(statePos) ? selectedId : Optional.empty();
    }

    /** 指定机器的主输入幽灵图标（位置不匹配时返回 EMPTY）。 */
    public static ItemStack inputGhostFor(BlockPos pos) {
        return pos != null && pos.equals(statePos) ? inputGhost : ItemStack.EMPTY;
    }

    /** 指定机器的基座幽灵图标（位置不匹配时返回空列表）。 */
    public static List<ItemStack> ghostsFor(BlockPos pos) {
        return pos != null && pos.equals(statePos) ? pedestalGhosts : List.of();
    }
}