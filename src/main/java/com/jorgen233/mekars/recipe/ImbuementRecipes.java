package com.jorgen233.mekars.recipe;

import com.hollingsworth.arsnouveau.common.crafting.recipes.ImbuementRecipe;
import com.hollingsworth.arsnouveau.setup.registry.RecipeRegistry;
import com.jorgen233.mekars.machine.imbuement.SelectedImbuement;
import com.jorgen233.mekars.network.SyncImbuementRecipesPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.RecipeType;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 灌注配方索引工具（PLAN-M2 §2.1 #4 / §5.1）。
 *
 * <p>本轮（B 阶段）只提供空壳：方法体会返回 null / 空列表，
 * 真正的「枚举 + 过滤 + 排序 + 按 id 解析 + 代际计数」由 C 按 PLAN-M2 §5.1 实现。</p>
 *
 * <p>配方类型取 Ars 的 {@code RecipeRegistry.IMBUEMENT_TYPE}（{@code ModRecipeType<ImbuementRecipe>}
 * 实现了 {@code RecipeType}，用双跳强转避免泛型推断纠纷，PLAN-M2 §0.1）。</p>
 */
public final class ImbuementRecipes {
    /** 配方索引代际：数据包重载（{@code /reload}）后 +1，机器据此丢弃缓存快照。 */
    private static final AtomicInteger GENERATION = new AtomicInteger();

    private ImbuementRecipes() {
    }

    /** Ars 的灌注配方类型。 */
    public static RecipeType<ImbuementRecipe> recipeType() {
        return (RecipeType<ImbuementRecipe>) (RecipeType<?>) RecipeRegistry.IMBUEMENT_TYPE.get();
    }

    /** 当前配方索引代际。 */
    public static int generation() {
        return GENERATION.get();
    }

    /** 代际 +1（数据包重载时由 C 调用，让所有机器重新解析选中的配方）。 */
    public static void bumpGeneration() {
        GENERATION.incrementAndGet();
    }

    /**
     * 按 id 解析选中配方。
     *
     * <p>TODO(C, PLAN-M2 §0.2 / §5.1)：用 {@code server.getRecipeManager().byKey(id)}
     * （返回 {@code Optional<RecipeHolder<?>>}）拿 holder，再交给 {@link SelectedImbuement#of}
     * 生成快照；不是灌注配方时返回 null。禁止每 tick 遍历全表。</p>
     *
     * @return 本轮恒为 null（骨架）
     */
    @Nullable
    public static SelectedImbuement resolve(@Nullable MinecraftServer server, @Nullable ResourceLocation id) {
        return null;
    }

    /**
     * 全部灌注配方的展示索引（服务端排序，客户端只读）。
     *
     * <p>TODO(C, PLAN-M2 §5.1)：{@code server.getRecipeManager().getAllRecipesFor(recipeType())}
     * （返回 {@code List<RecipeHolder<ImbuementRecipe>>}）→ 过滤空产物 → 按
     * 「产物 item id, 配方 id」字典序排序 → 转成 {@link SyncImbuementRecipesPayload.RecipeEntry}。</p>
     *
     * @return 本轮恒为空列表（骨架）
     */
    public static List<SyncImbuementRecipesPayload.RecipeEntry> sortedIndex(MinecraftServer server) {
        return List.of();
    }
}