package com.jorgen233.mekars.recipe;

import com.jorgen233.mekars.machine.converter.ConverterItemSlots;
import com.jorgen233.mekars.registry.ModRecipeSerializers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 魔源提炼工厂的「工作台升级」配方：提炼机 → 基础 → 高级 → 精英 → 终极。
 *
 * <p>状态搬迁的三层见 {@link AbstractMachineUpgradeRecipe}；本类只负责槽内物品的角色映射，
 * 见 {@link ConverterItemSlots}（单方块提炼机 3 格、工厂 {@code processes + 2} 格，顺序不同）。</p>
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
    @Nullable
    protected List<ItemStack> remapContents(ItemStack source, ItemStack output, List<ItemStack> contents) {
        ConverterItemSlots from = ConverterItemSlots.forItem(source);
        ConverterItemSlots to = ConverterItemSlots.forItem(output);
        return from == null || to == null ? null : to.remap(from, contents);
    }
}