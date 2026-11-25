package com.jorgen233.mekars.recipe;

import com.jorgen233.mekars.machine.converter.ConverterItemSlots;
import com.jorgen233.mekars.registry.ModRecipeSerializers;
import mekanism.common.attachments.containers.item.AttachedItems;
import mekanism.common.registries.MekanismDataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;

import java.util.List;

/**
 * 魔源转化工厂的「工作台升级」配方：转化机 → 基础 → 高级 → 精英 → 终极。
 *
 * <p>状态搬迁的三层见 {@link AbstractMachineUpgradeRecipe}；本类只负责槽内物品的角色映射，
 * 见 {@link ConverterItemSlots}（单方块转化机 3 格、工厂 {@code processes + 2} 格，顺序不同）。</p>
 */
public class ConverterUpgradeRecipe extends AbstractMachineUpgradeRecipe {

    public ConverterUpgradeRecipe(ShapedRecipe internal) {
        super(internal);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.CONVERTER_UPGRADE.get();
    }

    /**
     * 槽内物品按角色搬迁（主输入 / 魔源罐 / 电力）。
     *
     * <p>目标布局的格子数必须与目标方块实体的槽位数一致，否则装回时 Mek 的
     * {@code applyInventorySlots} 会因长度不等整份丢弃。</p>
     */
    @Override
    protected void copyContents(ItemStack source, ItemStack output) {
        AttachedItems contents = source.get(MekanismDataComponents.ATTACHED_ITEMS);
        if (contents == null || contents.containers().isEmpty()) {
            return;
        }
        ConverterItemSlots from = ConverterItemSlots.forItem(source);
        ConverterItemSlots to = ConverterItemSlots.forItem(output);
        if (from == null || to == null) {
            return;
        }
        List<ItemStack> mapped = to.remap(from, contents.containers());
        if (mapped.stream().anyMatch(stack -> !stack.isEmpty())) {
            output.set(MekanismDataComponents.ATTACHED_ITEMS, new AttachedItems(mapped));
        }
    }
}