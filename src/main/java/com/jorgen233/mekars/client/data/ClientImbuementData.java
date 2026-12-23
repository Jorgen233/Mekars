package com.jorgen233.mekars.client.data;

import com.jorgen233.mekars.network.SyncImbuementRecipesPayload;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * 客户端配方索引缓存。
 *
 * <p>只缓存服务端排好序的 {@link SyncImbuementRecipesPayload.RecipeEntry} 列表与它的代际。
 * 选中项、基座数量等"每台机器"的状态由容器追踪器同步，不进本类，避免多台机器互相覆盖。</p>
 *
 * <p>代际不匹配时（例如 {@code /reload} 后列表还没到）一律返回空，界面据此不画幽灵图标。</p>
 *
 * <p><b>只在客户端加载</b>：只能被 {@code client} 包内的类与带 {@code isClient()} 守卫的包处理逻辑引用。</p>
 */
public final class ClientImbuementData {

    /** 服务端排好序的配方索引。 */
    private static List<SyncImbuementRecipesPayload.RecipeEntry> recipes = List.of();

    /** 列表对应的配方代际（-1 = 尚未收到）。 */
    private static int generation = -1;

    private ClientImbuementData() {
    }

    /** 整体替换配方索引（同时记录代际）。 */
    public static void setRecipes(int newGeneration, List<SyncImbuementRecipesPayload.RecipeEntry> list) {
        generation = newGeneration;
        recipes = list == null ? List.of() : List.copyOf(list);
    }

    /** 当前缓存的配方代际（-1 = 尚未收到）。 */
    public static int generation() {
        return generation;
    }

    /** 配方索引（可能为空列表）。 */
    public static List<SyncImbuementRecipesPayload.RecipeEntry> recipes() {
        return recipes;
    }

    /** 指定代际与下标对应的配方条目；对不上返回 null。 */
    public static SyncImbuementRecipesPayload.RecipeEntry entry(int expectedGeneration, int index) {
        if (expectedGeneration < 0 || expectedGeneration != generation) {
            return null;
        }
        if (index < 0 || index >= recipes.size()) {
            return null;
        }
        return recipes.get(index);
    }

    /** 主输入幽灵图标；对不上时返回空栈。 */
    public static ItemStack inputGhost(int expectedGeneration, int index) {
        SyncImbuementRecipesPayload.RecipeEntry entry = entry(expectedGeneration, index);
        return entry == null ? ItemStack.EMPTY : entry.inputGhost();
    }

    /** 基座幽灵图标（下标与基座槽一一对应）；对不上时返回空列表。 */
    public static List<ItemStack> pedestalGhosts(int expectedGeneration, int index) {
        SyncImbuementRecipesPayload.RecipeEntry entry = entry(expectedGeneration, index);
        return entry == null ? List.of() : entry.pedestalGhosts();
    }
}