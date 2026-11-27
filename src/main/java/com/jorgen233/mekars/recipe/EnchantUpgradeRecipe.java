package com.jorgen233.mekars.recipe;

import com.jorgen233.mekars.machine.enchanting.EnchantItemSlots;
import com.jorgen233.mekars.registry.ModRecipeSerializers;
import mekanism.common.attachments.containers.item.AttachedItems;
import mekanism.common.registries.MekanismDataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;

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
    protected void copyContents(ItemStack source, ItemStack output) {
        AttachedItems contents = source.get(MekanismDataComponents.ATTACHED_ITEMS);
        if (contents == null || contents.containers().isEmpty()) {
            return;
        }
        EnchantItemSlots from = EnchantItemSlots.forItem(source);
        EnchantItemSlots to = EnchantItemSlots.forItem(output);
        if (from == null || to == null) {
            return;
        }
        List<ItemStack> mapped = to.remap(from, contents.containers());
        if (mapped.stream().anyMatch(stack -> !stack.isEmpty())) {
            output.set(MekanismDataComponents.ATTACHED_ITEMS, new AttachedItems(mapped));
        }
    }
}