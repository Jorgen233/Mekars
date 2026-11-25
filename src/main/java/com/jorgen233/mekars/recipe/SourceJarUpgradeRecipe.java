package com.jorgen233.mekars.recipe;

import com.hollingsworth.arsnouveau.common.items.data.BlockFillContents;
import com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry;
import com.jorgen233.mekars.registry.ModRecipeSerializers;
import com.jorgen233.mekars.sourcejar.SourceJarTier;
import mekanism.common.recipe.WrappedShapedRecipe;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;

/**
 * 魔源罐的逐档升级配方：{@code ACA / CPC / ACA}，四角是合金、十字是魔源宝石、中心是上一档罐。
 *
 * <p>与普通 shaped 配方的区别只有 {@link #assemble}：把中心罐上的
 * {@code ars_nouveau:block_fill_contents} 搬到产物上，并按产物容量截断；自定义名称也一并保留。
 * 1.21.1 的 {@code Ingredient.test} 只看物品、不看组件，所以装满与半满的罐子都能匹配
 * {@code {"item": ...}}，不需要特殊 ingredient。</p>
 */
public class SourceJarUpgradeRecipe extends WrappedShapedRecipe {

    public SourceJarUpgradeRecipe(ShapedRecipe internal) {
        super(internal);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.SOURCE_JAR_UPGRADE.get();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider provider) {
        ItemStack result = getResultItem(provider);
        if (result.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack output = result.copy();
        ItemStack source = findJar(input);
        if (source.isEmpty()) {
            return output;
        }
        output.copyFrom(source, DataComponents.CUSTOM_NAME);
        int capacity = SourceJarTier.capacityOf(output);
        int amount = Math.min(capacity, Math.max(0, BlockFillContents.get(source)));
        if (amount > 0) {
            output.set(DataComponentRegistry.BLOCK_FILL_CONTENTS, new BlockFillContents(amount));
        }
        return output;
    }

    /** 合成格里第一个带魔源储量的物品（理论上只会有一个）。 */
    private static ItemStack findJar(CraftingInput input) {
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (!stack.isEmpty() && stack.has(DataComponentRegistry.BLOCK_FILL_CONTENTS)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }
}