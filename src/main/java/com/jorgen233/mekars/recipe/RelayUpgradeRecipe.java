package com.jorgen233.mekars.recipe;

import com.hollingsworth.arsnouveau.common.items.data.BlockFillContents;
import com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry;
import com.jorgen233.mekars.registry.ModRecipeSerializers;
import com.jorgen233.mekars.relay.RelayKind;
import mekanism.common.recipe.WrappedShapedRecipe;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;

/**
 * 魔源中转器的逐档升级配方：{@code ACA / CPC / ACA}，四角是合金、十字是魔源宝石、中心是上一档中转器。
 *
 * <p>与普通 shaped 配方的区别只有 {@link #assemble}：中心中转器如果带着
 * {@code ars_nouveau:block_fill_contents}，就把它搬到产物上并按产物容量截断，自定义名称也一并保留。
 * 本模组的中转器战利品<b>不</b>复制内容物（拆下来要保持可堆叠的干净物品），所以这条逻辑只对
 * 带组件的外部物品生效——例如整合包里用其他方式写入魔源的中转器。1.21.1 的
 * {@code Ingredient.test} 只看物品、不看组件，因此带组件的转换器同样能匹配 {@code {"item": ...}}。</p>
 */
public class RelayUpgradeRecipe extends WrappedShapedRecipe {

    public RelayUpgradeRecipe(ShapedRecipe internal) {
        super(internal);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.RELAY_UPGRADE.get();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider provider) {
        ItemStack result = getResultItem(provider);
        if (result.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack output = result.copy();
        ItemStack source = findRelay(input);
        if (source.isEmpty()) {
            return output;
        }
        output.copyFrom(source, DataComponents.CUSTOM_NAME);
        int capacity = RelayKind.capacityOf(output);
        int amount = Math.min(capacity, Math.max(0, BlockFillContents.get(source)));
        if (amount > 0) {
            output.set(DataComponentRegistry.BLOCK_FILL_CONTENTS, new BlockFillContents(amount));
        }
        return output;
    }

    /** 合成格里第一个带魔源储量的物品（理论上只会有一个）。 */
    private static ItemStack findRelay(CraftingInput input) {
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (!stack.isEmpty() && stack.has(DataComponentRegistry.BLOCK_FILL_CONTENTS)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }
}