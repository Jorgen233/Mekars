package com.jorgen233.mekars.recipe;

import com.hollingsworth.arsnouveau.common.crafting.recipes.ApparatusRecipeInput;
import com.hollingsworth.arsnouveau.common.crafting.recipes.EnchantingApparatusRecipe;
import com.jorgen233.mekars.machine.source.SourceJarContents;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;

/**
 * 附魔装置形态的逐档升级配方公共实现。
 *
 * <p>{@link #assemble} 只搬运自定义名称与 {@code ars_nouveau:block_fill_contents}，
 * 并按产物容量截断魔源量；不复制试剂的其它组件。</p>
 */
public abstract class CapacityTransferUpgradeRecipe extends EnchantingApparatusRecipe {

    protected CapacityTransferUpgradeRecipe(Ingredient reagent, ItemStack result, List<Ingredient> pedestalItems,
                                            int sourceCost) {
        // keepNbtOfReagent 固定 false：产物由 assemble 自己组装
        super(reagent, result, pedestalItems, sourceCost, false);
    }

    /** 产物可容纳的魔源上限。 */
    protected abstract int capacityOf(ItemStack stack);

    @Override
    public ItemStack assemble(ApparatusRecipeInput input, HolderLookup.Provider provider) {
        ItemStack output = getResultItem(provider);
        ItemStack reagent = input.catalyst();
        if (output.isEmpty() || reagent.isEmpty()) {
            return output;
        }
        output.copyFrom(reagent, DataComponents.CUSTOM_NAME);
        int capacity = capacityOf(output);
        int amount = Math.min(capacity, SourceJarContents.get(reagent));
        if (amount > 0) {
            SourceJarContents.set(output, amount);
        }
        return output;
    }
}
