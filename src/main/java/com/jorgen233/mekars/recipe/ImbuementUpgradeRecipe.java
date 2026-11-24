package com.jorgen233.mekars.recipe;

import com.jorgen233.mekars.block.MekarsMachineBlock;
import com.jorgen233.mekars.machine.imbuement.ImbuementItemSlots;
import com.jorgen233.mekars.registry.ModDataComponents;
import com.jorgen233.mekars.registry.ModRecipeSerializers;
import mekanism.common.attachments.containers.item.AttachedItems;
import mekanism.common.recipe.WrappedShapedRecipe;
import mekanism.common.registries.MekanismDataComponents;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;

import java.util.List;

/**
 * 灌注工厂的「工作台升级」配方：图案与材料照 Mek 灌注工厂，产物是本模组的工厂。
 *
 * <p>Mek 的 {@code mekanism:mek_data} 只搬运它自己认识的数据类型（{@code RecipeUpgradeData.getSupportedTypes}），
 * 而本模组机器的槽位布局与 {@code mekars:machine_state} 都不在它的模型里——照抄会把配方与槽内物品全丢掉。
 * 所以这里自己搬：</p>
 *
 * <ol>
 *   <li>{@code mekars:machine_state}：选中配方、魔源缓存、加工进度；</li>
 *   <li>Mek 的布局无关数据：升级卡、能量、红石、安全、所有者、弹出、侧配置、分拣；</li>
 *   <li>{@code mekanism:items}：按「魔源槽 / 主输入 / 基座 / 产物 / 电力槽」的角色映射到产物的槽位布局，
 *       见 {@link ImbuementItemSlots}（机器 12 格、工厂 {@code processes × 2 + 10} 格，两者顺序不同）；</li>
 *   三样都没有时（全新合成）产物就是干净的一台。</li>
 * </ol>
 */
public class ImbuementUpgradeRecipe extends WrappedShapedRecipe {

    public ImbuementUpgradeRecipe(ShapedRecipe internal) {
        super(internal);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.IMBUEMENT_UPGRADE.get();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider provider) {
        ItemStack result = getResultItem(provider);
        if (result.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack output = result.copy();
        ItemStack source = findSource(input);
        if (source.isEmpty()) {
            // 全新合成：没有可搬的状态
            return output;
        }
        copyMachineState(source, output);
        copyMekComponents(source, output);
        copyContents(source, output);
        return output;
    }

    /** 找出合成格里那台本模组的机器（工厂或单方块灌注机）。 */
    private static ItemStack findSource(CraftingInput input) {
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (!stack.isEmpty() && stack.getItem() instanceof BlockItem blockItem
                    && blockItem.getBlock() instanceof MekarsMachineBlock<?, ?>) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    /** 选中配方 / 魔源 / 进度。 */
    private static void copyMachineState(ItemStack source, ItemStack output) {
        CompoundTag state = source.get(ModDataComponents.MACHINE_STATE);
        if (state != null && !state.isEmpty()) {
            output.set(ModDataComponents.MACHINE_STATE, state.copy());
        }
    }

    /** Mek 自己的、与槽位布局无关的数据，整份照搬（缺哪个就跳过）。 */
    private static void copyMekComponents(ItemStack source, ItemStack output) {
        output.copyFrom(source,
                MekanismDataComponents.UPGRADES,
                MekanismDataComponents.ATTACHED_ENERGY,
                MekanismDataComponents.REDSTONE_CONTROL,
                MekanismDataComponents.OWNER,
                MekanismDataComponents.SECURITY,
                MekanismDataComponents.EJECTOR,
                MekanismDataComponents.SIDE_CONFIG,
                MekanismDataComponents.SORTING);
    }

    /**
     * 槽内物品按角色搬迁。
     *
     * <p>只在新旧布局都能认出时才搬（源必须是本模组机器、产物必须是本模组工厂）；
     * 目标布局里的格子数必须与目标方块实体的槽位数一致，否则装回时 Mek 的
     * {@code applyInventorySlots} 会因长度不等整份丢弃。</p>
     */
    private static void copyContents(ItemStack source, ItemStack output) {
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
