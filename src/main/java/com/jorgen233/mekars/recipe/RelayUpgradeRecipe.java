package com.jorgen233.mekars.recipe;

import com.jorgen233.mekars.registry.ModRecipeSerializers;
import com.jorgen233.mekars.relay.RelayKind;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;

import java.util.List;

/**
 * 魔源中转器的逐档升级配方：新生魔艺的附魔装置形态。
 *
 * <p>中心放上一档同类中转器，基座放四角材料 + 四枚魔源宝石，按 {@code sourceCost} 消耗附近魔源。
 * 产物由基类 {@link CapacityTransferUpgradeRecipe#assemble} 组装：只搬运自定义名称与
 * {@code ars_nouveau:block_fill_contents}，并按新档的容量截断（搬运规则与魔源罐一致）。
 * 本模组的中转器拆下来不带内容物，因此这条逻辑对正常升级链通常什么都不搬，
 * 只在外部物品带组件时生效。</p>
 */
public class RelayUpgradeRecipe extends CapacityTransferUpgradeRecipe {

    public RelayUpgradeRecipe(Ingredient reagent, ItemStack result, List<Ingredient> pedestalItems, int sourceCost) {
        super(reagent, result, pedestalItems, sourceCost);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.RELAY_UPGRADE.get();
    }

    @Override
    protected int capacityOf(ItemStack stack) {
        return RelayKind.capacityOf(stack);
    }
}
