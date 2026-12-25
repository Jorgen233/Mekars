package com.jorgen233.mekars.client.emi.recipe;

import com.jorgen233.mekars.client.emi.EmiRecipeHelper;
import com.jorgen233.mekars.client.recipeviewer.ImbuementRecipeLayout;
import com.jorgen233.mekars.client.recipeviewer.ImbuementRecipeSnapshot;
import com.jorgen233.mekars.client.recipeviewer.RecipeViewerDrawables;
import com.jorgen233.mekars.client.recipeviewer.RecipeViewerRender;
import com.jorgen233.mekars.machine.source.SourceItems;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * EMI 的「魔源灌注」配方：主输入、魔源槽与基座作为原料，产物作为输出。
 */
public class ImbuementEmiRecipe extends BasicEmiRecipe {

    /** EMI 列表一页要能完整放下两条配方，顶部留白比 JEI 缩短 4px，内容同步上移。 */
    private static final int TOP_TRIM = 8;
    private static final int DISPLAY_HEIGHT = ImbuementRecipeLayout.HEIGHT - TOP_TRIM;

    private final ImbuementRecipeSnapshot recipe;
    private final List<ItemStack> sourceItems;

    public ImbuementEmiRecipe(EmiRecipeCategory category, ResourceLocation id, ImbuementRecipeSnapshot recipe) {
        super(category, id, ImbuementRecipeLayout.WIDTH, DISPLAY_HEIGHT);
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
        // 魔源条、能量条、电力槽与进度箭头：与 JEI 页使用同一套共享绘制
        widgets.addDrawable(ImbuementRecipeLayout.BAR_X, y(ImbuementRecipeLayout.BAR_Y),
                ImbuementRecipeLayout.BAR_WIDTH + 2, ImbuementRecipeLayout.BAR_HEIGHT + 2,
                (graphics, mouseX, mouseY, delta) -> RecipeViewerRender.drawManaBar(graphics, 0, 0,
                        ImbuementRecipeLayout.BAR_WIDTH + 2, ImbuementRecipeLayout.BAR_HEIGHT + 2));
        widgets.addTooltip((mouseX, mouseY) -> recipe.source() > 0
                        ? List.of(EmiRecipeHelper.textTooltip(Component.translatable("mekars.jei.source",
                        RecipeViewerDrawables.tooltipNumber(recipe.source()))))
                        : List.of(),
                ImbuementRecipeLayout.BAR_X - 2, y(ImbuementRecipeLayout.BAR_Y),
                ImbuementRecipeLayout.BAR_WIDTH + 4, ImbuementRecipeLayout.BAR_HEIGHT);
        widgets.addDrawable(ImbuementRecipeLayout.ENERGY_BAR_X, y(ImbuementRecipeLayout.BAR_Y),
                ImbuementRecipeLayout.BAR_WIDTH + 2, ImbuementRecipeLayout.BAR_HEIGHT + 2,
                (graphics, mouseX, mouseY, delta) -> RecipeViewerRender.drawEnergyBar(graphics, 0, 0,
                        ImbuementRecipeLayout.BAR_WIDTH + 2, ImbuementRecipeLayout.BAR_HEIGHT + 2));
        int powerX = ImbuementRecipeLayout.POWER_SLOT_X + RecipeViewerDrawables.SLOT_OFFSET;
        int powerY = y(ImbuementRecipeLayout.SLOT_Y) + RecipeViewerDrawables.SLOT_OFFSET;
        widgets.addDrawable(powerX, powerY, RecipeViewerDrawables.SLOT_SIZE, RecipeViewerDrawables.SLOT_SIZE,
                (graphics, mouseX, mouseY, delta) -> RecipeViewerRender.drawPowerSlot(graphics, 0, 0));
        widgets.addDrawable(ImbuementRecipeLayout.ARROW_X, y(ImbuementRecipeLayout.ARROW_Y),
                ImbuementRecipeLayout.ARROW_WIDTH, ImbuementRecipeLayout.ARROW_HEIGHT,
                (graphics, mouseX, mouseY, delta) -> RecipeViewerDrawables.drawArrow(graphics,
                        RecipeViewerDrawables.ARROW_RIGHT, 0, 0,
                        ImbuementRecipeLayout.ARROW_WIDTH, ImbuementRecipeLayout.ARROW_HEIGHT,
                        RecipeViewerDrawables.cycleProgress()));

        EmiIngredient mainInput = EmiRecipeHelper.ingredient(recipe.inputs());
        if (!mainInput.isEmpty()) {
            EmiRecipeHelper.addSlot(widgets, RecipeViewerDrawables.SLOT_INPUT, mainInput,
                            ImbuementRecipeLayout.INPUT_X, y(ImbuementRecipeLayout.IO_Y))
                    .recipeContext(this);
        }
        if (!sourceItems.isEmpty()) {
            EmiRecipeHelper.addSlot(widgets, RecipeViewerDrawables.SLOT_EXTRA,
                            EmiRecipeHelper.ingredient(sourceItems),
                            ImbuementRecipeLayout.SOURCE_SLOT_X, y(ImbuementRecipeLayout.SLOT_Y))
                    .catalyst(true)
                    .recipeContext(this);
        }
        List<List<ItemStack>> pedestals = recipe.pedestals();
        for (int i = 0; i < Math.min(pedestals.size(), ImbuementRecipeSnapshot.MAX_PEDESTALS); i++) {
            EmiIngredient ingredient = EmiRecipeHelper.ingredient(pedestals.get(i));
            if (ingredient.isEmpty()) {
                continue;
            }
            EmiRecipeHelper.addSlot(widgets, RecipeViewerDrawables.SLOT_NORMAL, ingredient,
                            ImbuementRecipeLayout.PEDESTAL_X + i * ImbuementRecipeLayout.PEDESTAL_STEP,
                            y(ImbuementRecipeLayout.PEDESTAL_Y))
                    .catalyst(true)
                    .recipeContext(this)
                    .appendTooltip(Component.translatable("mekars.jei.not_consumed"));
        }
        if (!recipe.output().isEmpty()) {
            EmiRecipeHelper.addSlot(widgets, RecipeViewerDrawables.SLOT_OUTPUT, EmiStack.of(recipe.output()),
                            ImbuementRecipeLayout.OUTPUT_X, y(ImbuementRecipeLayout.IO_Y))
                    .recipeContext(this);
        }
    }

    private static int y(int layoutY) {
        return layoutY - TOP_TRIM;
    }
}
