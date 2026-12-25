package com.jorgen233.mekars.client.emi.recipe;

import com.jorgen233.mekars.client.emi.EmiRecipeHelper;
import com.jorgen233.mekars.client.recipeviewer.SourceEnchantingRecipeLayout;
import com.jorgen233.mekars.client.recipeviewer.SourceEnchantingRecipeSnapshot;
import com.jorgen233.mekars.machine.source.SourceItems;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * EMI 的「魔源附魔室」配方：基座与中心物品是消耗品（输入），魔源槽是催化剂，产物为输出。
 */
public class SourceEnchantingEmiRecipe extends BasicEmiRecipe {

    private final SourceEnchantingRecipeSnapshot recipe;
    private final List<ItemStack> sourceItems;

    public SourceEnchantingEmiRecipe(EmiRecipeCategory category, ResourceLocation id,
                                     SourceEnchantingRecipeSnapshot recipe) {
        super(category, id, SourceEnchantingRecipeLayout.WIDTH, SourceEnchantingRecipeLayout.HEIGHT);
        this.recipe = recipe;
        this.sourceItems = recipe.sourceCost() > 0 ? SourceItems.representatives() : List.of();

        List<EmiIngredient> recipeInputs = new ArrayList<>();
        for (List<ItemStack> pedestal : recipe.pedestals()) {
            EmiIngredient ingredient = EmiRecipeHelper.ingredient(pedestal);
            if (!ingredient.isEmpty()) {
                recipeInputs.add(ingredient);
            }
        }
        EmiIngredient reagent = EmiRecipeHelper.ingredient(recipe.reagent());
        if (!reagent.isEmpty()) {
            recipeInputs.add(reagent);
        }
        this.inputs = List.copyOf(recipeInputs);

        this.catalysts = sourceItems.isEmpty()
                ? List.of()
                : List.of(EmiRecipeHelper.ingredient(sourceItems));
        this.outputs = EmiRecipeHelper.emiStacks(recipe.outputs());
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        if (!sourceItems.isEmpty()) {
            EmiRecipeHelper.addSlot(widgets, EmiRecipeHelper.ingredient(sourceItems),
                    SourceEnchantingRecipeLayout.SOURCE_SLOT_X,
                    SourceEnchantingRecipeLayout.SOURCE_SLOT_Y).catalyst(true);
        }
        List<List<ItemStack>> pedestals = recipe.pedestals();
        for (int i = 0; i < SourceEnchantingRecipeSnapshot.MAX_PEDESTALS; i++) {
            EmiIngredient ingredient = i < pedestals.size()
                    ? EmiRecipeHelper.ingredient(pedestals.get(i))
                    : EmiStack.EMPTY;
            EmiRecipeHelper.addSlot(widgets, ingredient,
                    SourceEnchantingRecipeLayout.PEDESTAL_XS[i % SourceEnchantingRecipeLayout.PEDESTAL_XS.length],
                    SourceEnchantingRecipeLayout.PEDESTAL_YS[i / SourceEnchantingRecipeLayout.PEDESTAL_XS.length]);
        }
        EmiIngredient reagent = EmiRecipeHelper.ingredient(recipe.reagent());
        if (!reagent.isEmpty()) {
            EmiRecipeHelper.addSlot(widgets, reagent,
                    SourceEnchantingRecipeLayout.REAGENT_X, SourceEnchantingRecipeLayout.REAGENT_Y);
        }
        EmiIngredient outputs = EmiRecipeHelper.ingredient(recipe.outputs());
        if (!outputs.isEmpty()) {
            EmiRecipeHelper.addSlot(widgets, outputs,
                    SourceEnchantingRecipeLayout.OUTPUT_X, SourceEnchantingRecipeLayout.OUTPUT_Y);
        }
    }
}
