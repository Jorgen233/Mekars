package com.jorgen233.mekars.recipe;

import com.jorgen233.mekars.machine.imbuement.ImbuementItemSlots;
import com.jorgen233.mekars.registry.ModRecipeSerializers;
import mekanism.common.attachments.containers.item.AttachedItems;
import mekanism.common.registries.MekanismDataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;

import java.util.List;

/**
 * 灌注工厂的「工作台升级」配方：图案与材料照 Mek 灌注工厂，产物是本模组的工厂。
 *
 * <p>状态搬迁的三层见 {@link AbstractMachineUpgradeRecipe}；本类只负责槽内物品的角色映射：
 * {@code mekanism:items} 按「魔源槽 / 主输入 / 基座 / 产物 / 电力槽」搬到产物上，
 * 见 {@link ImbuementItemSlots}（单方块灌注机 12 格、工厂 {@code processes × 2 + 10} 格，两者顺序不同）。</p>
 */
public class ImbuementUpgradeRecipe extends AbstractMachineUpgradeRecipe {

    public ImbuementUpgradeRecipe(ShapedRecipe internal) {
        super(internal);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.IMBUEMENT_UPGRADE.get();
    }

    /**
     * 槽内物品按角色搬迁。
     *
     * <p>只在新旧布局都能认出时才搬（源必须是本模组机器、产物必须是本模组工厂）；
     * 目标布局里的格子数必须与目标方块实体的槽位数一致，否则装回时 Mek 的
     * {@code applyInventorySlots} 会因长度不等整份丢弃。</p>
     */
    @Override
    protected void copyContents(ItemStack source, ItemStack output) {
        AttachedItems contents = source.get(MekanismDataComponents.ATTACHED_ITEMS);
        if (contents == null || contents.containers().isEmpty()) {
            return;
        }
        ImbuementItemSlots from = ImbuementItemSlots.forItem(source);
        ImbuementItemSlots to = ImbuementItemSlots.forItem(output);
        if (from == null || to == null) {
            return;
        }
        List<ItemStack> mapped = to.remap(from, contents.containers());
        if (mapped.stream().anyMatch(stack -> !stack.isEmpty())) {
            output.set(MekanismDataComponents.ATTACHED_ITEMS, new AttachedItems(mapped));
        }
    }
}