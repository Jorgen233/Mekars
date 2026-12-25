package com.jorgen233.mekars.client.emi.recipe;

import com.jorgen233.mekars.client.emi.EmiRecipeHelper;
import com.jorgen233.mekars.client.recipeviewer.ImbuementRecipeLayout;
import com.jorgen233.mekars.client.recipeviewer.ImbuementRecipeSnapshot;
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
 * EMI 的「魔源灌注」配方：主输入、魔源槽与基座作为原料，产物作为输出。
 */
public class ImbuementEmiRecipe extends BasicEmiRecipe {

    private final ImbuementRecipeSnapshot recipe;
    private final List<ItemStack> sourceItems;

    public ImbuementEmiRecipe(EmiRecipeCategory category, ResourceLocation id, ImbuementRecipeSnapshot recipe) {
        super(category, id, ImbuementRecipeLayout.WIDTH, ImbuementRecipeLayout.HEIGHT);
        this.recipe = recipe;
        this.sourceItems = SourceItems.representatives();

        List<EmiIngredient> recipeInputs = new ArrayList<>();
        EmiIngredient mainInput = EmiRecipeHelper.ingredient(recipe.inputs());
        if (!mainInput.isEmpty()) {
            recipeInputs.add(mainInput);
        }
        this.inputs = List.copyOf(recipeInputs);

        List<EmiIngredient> recipeCatalysts = new ArrayList<>();
        if (!sourceItems.isEmpty()) {
            recipeCatalysts.add(EmiRecipeHelper.ingredient(sourceItems));
        }
        for (List<ItemStack> pedestal : recipe.pedestals()) {
            EmiIngredient ingredient = EmiRecipeHelper.ingredient(pedestal);
            if (!ingredient.isEmpty()) {
                recipeCatalysts.add(ingredient);
            }
        }
        this.catalysts = List.copyOf(recipeCatalysts);
        this.outputs = recipe.output().isEmpty() ? List.of() : List.of(EmiStack.of(recipe.output()));
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        EmiIngredient mainInput = EmiRecipeHelper.ingredient(recipe.inputs());
        if (!mainInput.isEmpty()) {
            EmiRecipeHelper.addSlot(widgets, mainInput,
                    ImbuementRecipeLayout.INPUT_X, ImbuementRecipeLayout.IO_Y);
        }
        if (!sourceItems.isEmpty()) {
            EmiRecipeHelper.addSlot(widgets, EmiRecipeHelper.ingredient(sourceItems),
                    ImbuementRecipeLayout.SOURCE_SLOT_X, ImbuementRecipeLayout.SLOT_Y).catalyst(true);
        }
        List<List<ItemStack>> pedestals = recipe.pedestals();
        for (int i = 0; i < Math.min(pedestals.size(), ImbuementRecipeSnapshot.MAX_PEDESTALS); i++) {
            EmiIngredient ingredient = EmiRecipeHelper.ingredient(pedestals.get(i));
            if (ingredient.isEmpty()) {
                continue;
            }
            EmiRecipeHelper.addSlot(widgets, ingredient,
                            ImbuementRecipeLayout.PEDESTAL_X + i * ImbuementRecipeLayout.PEDESTAL_STEP,
                            ImbuementRecipeLayout.PEDESTAL_Y)
                    .catalyst(true);
        }
        if (!recipe.output().isEmpty()) {
            EmiRecipeHelper.addSlot(widgets, EmiStack.of(recipe.output()),
                    ImbuementRecipeLayout.OUTPUT_X, ImbuementRecipeLayout.IO_Y);
        }
    }
}
