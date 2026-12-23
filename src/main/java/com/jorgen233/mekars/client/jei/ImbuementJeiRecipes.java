package com.jorgen233.mekars.client.jei;

import com.hollingsworth.arsnouveau.common.crafting.recipes.ImbuementRecipe;
import com.jorgen233.mekars.recipe.ImbuementRecipes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 把客户端的灌注配方整理成 JEI 用的快照列表。
 *
 * <p>数据源是客户端自己的 {@code RecipeManager}——与选择面板用的是同一批配方，因此 JEI 里看到的和游戏里能选的一模一样，
 * 不需要额外的网络包。排序也照选择面板：产物物品 id → 配方 id，翻页顺序保持一致。</p>
 */
final class ImbuementJeiRecipes {

    /** 与选择面板一致的稳定排序。 */
    private static final Comparator<RecipeHolder<ImbuementRecipe>> ORDER =
            JeiRecipeSnapshots.byOutputThenId(
                    holder -> JeiRecipeSnapshots.itemKey(holder.value().getOutput()),
                    RecipeHolder::id);

    /**
     * 收集当前世界的全部灌注配方。
     *
     * <p>主菜单（没有世界）时返回空列表；{@code /reload} 后 JEI 会重新调进来，所以每次都是现查。</p>
     */
    static List<ImbuementJeiRecipe> collect() {
        Level level = JeiRecipeSnapshots.currentLevel();
        if (level == null) {
            return List.of();
        }
        List<RecipeHolder<ImbuementRecipe>> holders =
                level.getRecipeManager().getAllRecipesFor(ImbuementRecipes.recipeType());
        List<RecipeHolder<ImbuementRecipe>> sorted = new ArrayList<>(holders.size());
        for (RecipeHolder<ImbuementRecipe> holder : holders) {
            if (holder.value().getOutput().isEmpty()) {
                continue;
            }
            sorted.add(holder);
        }
        sorted.sort(ORDER);
        List<ImbuementJeiRecipe> recipes = new ArrayList<>(sorted.size());
        for (RecipeHolder<ImbuementRecipe> holder : sorted) {
            ImbuementJeiRecipe snapshot = toSnapshot(holder);
            if (snapshot != null) {
                recipes.add(snapshot);
            }
        }
        return recipes;
    }

    /** @return 配方快照；基座数量超过本机槽位时返回 null */
    @Nullable
    private static ImbuementJeiRecipe toSnapshot(RecipeHolder<ImbuementRecipe> holder) {
        ImbuementRecipe recipe = holder.value();
        List<List<ItemStack>> pedestals = JeiRecipeSnapshots.pedestals(
                recipe.getPedestalItems(), ImbuementJeiRecipe.MAX_PEDESTALS);
        if (pedestals == null) {
            return null;
        }
        return new ImbuementJeiRecipe(holder.id(), JeiRecipeSnapshots.representatives(recipe.getInput()),
                pedestals, recipe.getSource(), recipe.getOutput().copy());
    }

    private ImbuementJeiRecipes() {
    }
}
