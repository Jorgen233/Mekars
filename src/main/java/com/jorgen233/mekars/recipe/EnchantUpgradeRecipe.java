package com.jorgen233.mekars.recipe;

import com.jorgen233.mekars.machine.enchanting.EnchantItemSlots;
import com.jorgen233.mekars.registry.ModRecipeSerializers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 附魔工厂 / 附魔室的「工作台升级」配方。
 *
 * <p>状态搬迁的三层见 {@link AbstractMachineUpgradeRecipe}；本类只负责槽内物品的角色映射：
 * {@code mekanism:items} 按「第几个单元的红格 / 黄格 / 蓝格，再加罐槽与能量槽」搬到产物上，
 * 见 {@link EnchantItemSlots}（单机 12 格、工厂 {@code 10 × 单元数 + 2} 格，两者布局不同）。</p>
 */
public class EnchantUpgradeRecipe extends AbstractMachineUpgradeRecipe {

    public EnchantUpgradeRecipe(ShapedRecipe internal) {
        super(internal);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.ENCHANT_UPGRADE.get();
    }

    /**
     * 槽内物品按角色搬迁。
     *
     * <p>只在新旧布局都能认出时才搬（源与产物都必须是本模组机器）；目标布局的格数必须与目标方块实体的
     * 槽位数一致，否则装回时 Mek 的 {@code applyInventorySlots} 会因长度不等整份丢弃。</p>
     */
    @Override
    @Nullable
    protected List<ItemStack> remapContents(ItemStack source, ItemStack output, List<ItemStack> contents) {
        EnchantItemSlots from = EnchantItemSlots.forItem(source);
        EnchantItemSlots to = EnchantItemSlots.forItem(output);
        return from == null || to == null ? null : to.remap(from, contents);
    }
}