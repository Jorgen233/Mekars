package com.jorgen233.mekars.client.jei;

import com.hollingsworth.arsnouveau.common.crafting.recipes.ImbuementRecipe;
import com.jorgen233.mekars.recipe.ImbuementRecipes;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 把客户端的灌注配方整理成 JEI 用的快照列表。
 *
 * <p>数据源是客户端自己的 {@link RecipeManager}——与选择面板用的是同一批配方，因此 JEI 里看到的和游戏里能选的一模一样，
 * 不需要额外的网络包。排序也照选择面板：产物物品 id → 配方 id，翻页顺序保持一致。</p>
 */
final class ImbuementJeiRecipes {

    /** 与选择面板一致的稳定排序。 */
    private static final Comparator<RecipeHolder<ImbuementRecipe>> ORDER = Comparator
            .comparing((RecipeHolder<ImbuementRecipe> holder) -> itemKey(holder.value().getOutput()))
            .thenComparing(holder -> holder.id().toString());

    /**
     * 收集当前世界的全部灌注配方。
     *
     * <p>主菜单（没有世界）时返回空列表；{@code /reload} 后 JEI 会重新调进来，所以每次都是现查。</p>
     */
    static List<ImbuementJeiRecipe> collect() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return List.of();
        }
        List<RecipeHolder<ImbuementRecipe>> holders =
                minecraft.level.getRecipeManager().getAllRecipesFor(ImbuementRecipes.recipeType());
        List<RecipeHolder<ImbuementRecipe>> sorted = new ArrayList<>(holders.size());
        for (RecipeHolder<ImbuementRecipe> holder : holders) {
            // 防御：基座多于机器槽位的配方做不出来，别画出截断版的假配方
            if (holder.value().getOutput().isEmpty()
                    || holder.value().getPedestalItems().size() > ImbuementJeiRecipe.MAX_PEDESTALS) {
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
        if (recipe.getPedestalItems().size() > ImbuementJeiRecipe.MAX_PEDESTALS) {
            return null;
        }
        List<List<ItemStack>> pedestals = new ArrayList<>();
        for (Ingredient ingredient : recipe.getPedestalItems()) {
            List<ItemStack> stacks = representatives(ingredient);
            if (!stacks.isEmpty()) {
                pedestals.add(stacks);
            }
        }
        return new ImbuementJeiRecipe(holder.id(), representatives(recipe.getInput()),
                pedestals, recipe.getSource(), recipe.getOutput().copy());
    }

    /** ingredient 的全部候选物品，过滤空栈。 */
    private static List<ItemStack> representatives(Ingredient ingredient) {
        if (ingredient == null) {
            return List.of();
        }
        List<ItemStack> stacks = new ArrayList<>();
        for (ItemStack stack : ingredient.getItems()) {
            if (!stack.isEmpty()) {
                stacks.add(stack.copy());
            }
        }
        return stacks;
    }

    private static String itemKey(ItemStack stack) {
        if (stack.isEmpty()) {
            return "";
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id == null ? "" : id.toString();
    }

    private ImbuementJeiRecipes() {
    }
}