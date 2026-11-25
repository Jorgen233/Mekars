package com.jorgen233.mekars.recipe;

import com.hollingsworth.arsnouveau.common.crafting.recipes.ApparatusRecipeInput;
import com.hollingsworth.arsnouveau.common.crafting.recipes.EnchantingApparatusRecipe;
import com.hollingsworth.arsnouveau.common.items.data.BlockFillContents;
import com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry;
import com.jorgen233.mekars.registry.ModRecipeSerializers;
import com.jorgen233.mekars.relay.RelayKind;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;

import java.util.List;

/**
 * 魔源中转器的逐档升级配方：新生魔艺的附魔装置形态。
 *
 * <p>中心放上一档同类中转器，基座放四角材料 + 四枚魔源宝石，按 {@code sourceCost} 消耗附近魔源。
 * 产物由 {@link #assemble} 组装：只搬运自定义名称与 {@code ars_nouveau:block_fill_contents}，
 * 并按新档的容量截断（搬运规则与魔源罐一致）。本模组的中转器拆下来不带内容物，
 * 因此这条逻辑对正常升级链通常什么都不搬，只在外部物品带组件时生效。</p>
 */
public class RelayUpgradeRecipe extends EnchantingApparatusRecipe {

    public RelayUpgradeRecipe(Ingredient reagent, ItemStack result, List<Ingredient> pedestalItems, int sourceCost) {
        super(reagent, result, pedestalItems, sourceCost, false);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.RELAY_UPGRADE.get();
    }

    @Override
    public ItemStack assemble(ApparatusRecipeInput input, HolderLookup.Provider provider) {
        ItemStack output = getResultItem(provider);
        ItemStack reagent = input.catalyst();
        if (output.isEmpty() || reagent.isEmpty()) {
            return output;
        }
        output.copyFrom(reagent, DataComponents.CUSTOM_NAME);
        int capacity = RelayKind.capacityOf(output);
        int amount = Math.min(capacity, Math.max(0, BlockFillContents.get(reagent)));
        if (amount > 0) {
            output.set(DataComponentRegistry.BLOCK_FILL_CONTENTS, new BlockFillContents(amount));
        }
        return output;
    }
}