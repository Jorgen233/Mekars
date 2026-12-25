package com.jorgen233.mekars.client.emi.recipe;

import com.jorgen233.mekars.client.emi.EmiRecipeHelper;
import com.jorgen233.mekars.client.recipeviewer.RecipeViewerDrawables;
import com.jorgen233.mekars.client.recipeviewer.RecipeViewerRender;
import com.jorgen233.mekars.client.recipeviewer.SourceEnchantingRecipeLayout;
import com.jorgen233.mekars.client.recipeviewer.SourceEnchantingRecipeSnapshot;
import com.jorgen233.mekars.machine.source.SourceItems;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.TextWidget;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.network.chat.Component;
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
        // 魔源条：只有配方需要魔源时才画
        if (recipe.sourceCost() > 0) {
            widgets.addDrawable(SourceEnchantingRecipeLayout.BAR_X, SourceEnchantingRecipeLayout.BAR_Y,
                    SourceEnchantingRecipeLayout.BAR_WIDTH + 2, SourceEnchantingRecipeLayout.BAR_HEIGHT + 2,
                    (graphics, mouseX, mouseY, delta) -> RecipeViewerRender.drawManaBar(graphics, 0, 0,
                            SourceEnchantingRecipeLayout.BAR_WIDTH + 2,
                            SourceEnchantingRecipeLayout.BAR_HEIGHT + 2));
            widgets.addTooltip((mouseX, mouseY) -> List.of(EmiRecipeHelper.textTooltip(
                            Component.translatable("mekars.jei.enchanting.source",
                                    RecipeViewerDrawables.tooltipNumber(recipe.sourceCost())))),
                    SourceEnchantingRecipeLayout.BAR_X - 2, SourceEnchantingRecipeLayout.BAR_Y,
                    SourceEnchantingRecipeLayout.BAR_WIDTH + 4, SourceEnchantingRecipeLayout.BAR_HEIGHT);
        }
        // 能量条 + 不可交互的电力槽
        widgets.addDrawable(SourceEnchantingRecipeLayout.ENERGY_BAR_X, SourceEnchantingRecipeLayout.ENERGY_BAR_Y,
                SourceEnchantingRecipeLayout.BAR_WIDTH + 2, SourceEnchantingRecipeLayout.BAR_HEIGHT + 2,
                (graphics, mouseX, mouseY, delta) -> RecipeViewerRender.drawEnergyBar(graphics, 0, 0,
                        SourceEnchantingRecipeLayout.BAR_WIDTH + 2, SourceEnchantingRecipeLayout.BAR_HEIGHT + 2));
        int powerX = SourceEnchantingRecipeLayout.POWER_SLOT_X + RecipeViewerDrawables.SLOT_OFFSET;
        int powerY = SourceEnchantingRecipeLayout.POWER_SLOT_Y + RecipeViewerDrawables.SLOT_OFFSET;
        widgets.addDrawable(powerX, powerY, RecipeViewerDrawables.SLOT_SIZE, RecipeViewerDrawables.SLOT_SIZE,
                (graphics, mouseX, mouseY, delta) -> RecipeViewerRender.drawPowerSlot(graphics, 0, 0));
        widgets.addDrawable(SourceEnchantingRecipeLayout.ARROW_X, SourceEnchantingRecipeLayout.ARROW_Y,
                SourceEnchantingRecipeLayout.ARROW_WIDTH, SourceEnchantingRecipeLayout.ARROW_HEIGHT,
                (graphics, mouseX, mouseY, delta) -> RecipeViewerDrawables.drawArrow(graphics,
                        RecipeViewerDrawables.ARROW_RIGHT, 0, 0,
                        SourceEnchantingRecipeLayout.ARROW_WIDTH, SourceEnchantingRecipeLayout.ARROW_HEIGHT,
                        RecipeViewerDrawables.cycleProgress()));

        // 文本：右下「来源」，左上说明（附魔名 / 盔甲阶数）；颜色沿用 JEI 页的固定色号
        Component origin = Component.translatable("mekars.jei.origin", recipe.origin().title());
        widgets.addText(origin, SourceEnchantingRecipeLayout.WIDTH - 6,
                        SourceEnchantingRecipeLayout.ORIGIN_Y, SourceEnchantingRecipeLayout.TEXT_COLOR, false)
                .horizontalAlign(TextWidget.Alignment.END);
        if (recipe.note() != null) {
            widgets.addText(recipe.note(), 3, 3, SourceEnchantingRecipeLayout.NOTE_COLOR, false);
        }

        if (!sourceItems.isEmpty()) {
            EmiRecipeHelper.addSlot(widgets, RecipeViewerDrawables.SLOT_EXTRA,
                            EmiRecipeHelper.ingredient(sourceItems),
                            SourceEnchantingRecipeLayout.SOURCE_SLOT_X,
                            SourceEnchantingRecipeLayout.SOURCE_SLOT_Y)
                    .catalyst(true)
                    .recipeContext(this);
        }
        // 基座：固定画满 8 个槽位，没配方物品的位置只画空槽底
        List<List<ItemStack>> pedestals = recipe.pedestals();
        for (int i = 0; i < SourceEnchantingRecipeSnapshot.MAX_PEDESTALS; i++) {
            int x = SourceEnchantingRecipeLayout.PEDESTAL_XS[i % SourceEnchantingRecipeLayout.PEDESTAL_XS.length];
            int y = SourceEnchantingRecipeLayout.PEDESTAL_YS[i / SourceEnchantingRecipeLayout.PEDESTAL_XS.length];
            EmiRecipeHelper.addSlotBackground(widgets, RecipeViewerDrawables.SLOT_INPUT, x, y);
            if (i < pedestals.size()) {
                EmiIngredient ingredient = EmiRecipeHelper.ingredient(pedestals.get(i));
                if (!ingredient.isEmpty()) {
                    EmiRecipeHelper.addSlotOnly(widgets, ingredient, x, y).recipeContext(this);
                }
            }
        }
        EmiIngredient reagent = EmiRecipeHelper.ingredient(recipe.reagent());
        if (!reagent.isEmpty()) {
            EmiRecipeHelper.addSlot(widgets, RecipeViewerDrawables.SLOT_INPUT_2, reagent,
                            SourceEnchantingRecipeLayout.REAGENT_X, SourceEnchantingRecipeLayout.REAGENT_Y)
                    .recipeContext(this);
        }
        EmiIngredient outputs = EmiRecipeHelper.ingredient(recipe.outputs());
        if (!outputs.isEmpty()) {
            EmiRecipeHelper.addSlot(widgets, RecipeViewerDrawables.SLOT_OUTPUT, outputs,
                            SourceEnchantingRecipeLayout.OUTPUT_X, SourceEnchantingRecipeLayout.OUTPUT_Y)
                    .recipeContext(this);
        }
    }
}
