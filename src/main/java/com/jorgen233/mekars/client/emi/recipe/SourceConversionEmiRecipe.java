package com.jorgen233.mekars.client.emi.recipe;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.client.emi.EmiRecipeHelper;
import com.jorgen233.mekars.client.recipeviewer.SourceConversionRecipeLayout;
import com.jorgen233.mekars.client.recipeviewer.SourceConversionRecipeSnapshot;
import com.jorgen233.mekars.machine.converter.ConverterSourceValues.Channel;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Locale;

/**
 * EMI 的「魔源提炼」/「物品转化为魔源」配方：输入物品折算成魔源，没有物品产物。
 */
public class SourceConversionEmiRecipe extends BasicEmiRecipe {

    private final SourceConversionRecipeSnapshot recipe;
    private final boolean direct;

    public SourceConversionEmiRecipe(EmiRecipeCategory category, ResourceLocation id,
                                     SourceConversionRecipeSnapshot recipe, boolean direct) {
        super(category, id, SourceConversionRecipeLayout.WIDTH, SourceConversionRecipeLayout.HEIGHT);
        this.recipe = recipe;
        this.direct = direct;
        EmiIngredient input = EmiRecipeHelper.ingredient(recipe.inputs());
        this.inputs = input.isEmpty() ? List.of() : List.of(input);
        this.catalysts = List.of();
        this.outputs = List.of();
    }

    /**
     * 合成配方的稳定 id。
     *
     * <p>路径以 {@code /} 开头表示这不是数据包里的真实配方，EMI 不会拿它去配方管理器反查；
     * 种类前缀 + 物品注册 id（或分组渠道与魔源值）保证唯一且跨重载稳定。</p>
     */
    public static ResourceLocation recipeId(SourceConversionRecipeSnapshot recipe, boolean direct) {
        ItemStack first = recipe.inputs().getFirst();
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(first.getItem());
        if (direct) {
            return EmiRecipeHelper.syntheticId("chemical_conversion", itemId);
        }
        if (recipe.inputs().size() < 2 || recipe.channel() == Channel.FIXED) {
            return EmiRecipeHelper.syntheticId("source_conversion", itemId);
        }
        String path = "/source_conversion/group/" + recipe.channel().name().toLowerCase(Locale.ROOT)
                + "/" + recipe.source();
        return ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, path);
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        EmiIngredient input = EmiRecipeHelper.ingredient(recipe.inputs());
        if (!input.isEmpty()) {
            EmiRecipeHelper.addSlot(widgets, input,
                    SourceConversionRecipeLayout.INPUT_X, SourceConversionRecipeLayout.INPUT_Y);
        }
    }

    public boolean direct() {
        return direct;
    }
}
