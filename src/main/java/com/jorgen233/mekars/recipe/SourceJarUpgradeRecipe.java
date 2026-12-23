package com.jorgen233.mekars.recipe;

import com.jorgen233.mekars.registry.ModRecipeSerializers;
import com.jorgen233.mekars.sourcejar.SourceJarTier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;

import java.util.List;

/**
 * 魔源罐的逐档升级配方：新生魔艺的附魔装置（{@code ars_nouveau:enchanting_apparatus}）形态。
 *
 * <p>中心（reagent）放上一档罐，基座放四角材料 + 四枚魔源宝石，附魔装置按 {@code sourceCost}
 * 消耗附近魔源。与 Ars 自带附魔装置配方的唯一区别是产物：基类
 * {@link CapacityTransferUpgradeRecipe#assemble} 只搬运中心罐的自定义名称与
 * {@code ars_nouveau:block_fill_contents}，并按新罐容量截断——Ars 的
 * {@code keepNbtOfReagent} 会整份复制组件，不受控；这里沿用魔源罐原本的搬运规则
 * （旧的工作台升级配方也是同一套逻辑）。</p>
 *
 * <p>配方类型仍挂在 Ars 的附魔装置配方类型下（父类 {@code getType()}），所以附魔装置方块、
 * JEI / EMI 的附魔装置页都能直接识别。</p>
 */
public class SourceJarUpgradeRecipe extends CapacityTransferUpgradeRecipe {

    public SourceJarUpgradeRecipe(Ingredient reagent, ItemStack result, List<Ingredient> pedestalItems, int sourceCost) {
        super(reagent, result, pedestalItems, sourceCost);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.SOURCE_JAR_UPGRADE.get();
    }

    @Override
    protected int capacityOf(ItemStack stack) {
        return SourceJarTier.capacityOf(stack);
    }
}
