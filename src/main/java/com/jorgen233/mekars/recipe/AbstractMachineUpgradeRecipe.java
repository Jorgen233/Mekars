package com.jorgen233.mekars.recipe;

import com.jorgen233.mekars.block.MekarsMachineBlock;
import com.jorgen233.mekars.registry.ModDataComponents;
import mekanism.common.attachments.containers.item.AttachedItems;
import mekanism.common.recipe.WrappedShapedRecipe;
import mekanism.common.registries.MekanismDataComponents;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.ShapedRecipe;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 本模组「工作台升级」配方的公共骨架：合成时把源机器身上的状态搬到产物上。
 *
 * <p>Mek 的 {@code mekanism:mek_data} 只搬运它自己认识的数据类型（{@code RecipeUpgradeData.getSupportedTypes}），
 * 而本模组机器的槽位布局与 {@code mekars:machine_state} 都不在它的模型里——照抄会把状态与槽内物品全丢掉。
 * 所以这里自己搬，分三层：</p>
 *
 * <ol>
 *   <li>{@code mekars:machine_state}：各机器自己的业务字段（选中配方、魔源、进度）；</li>
 *   <li>Mek 的布局无关数据：升级卡、能量、红石、安全、所有者、弹出、侧配置、分拣；</li>
 *   <li>{@code mekanism:items}：按<b>角色</b>映射到产物的槽位布局，由子类的 {@link #copyContents} 决定
 *       （两类机器的格数不同，不能按下标照搬）。</li>
 * </ol>
 *
 * <p>三样都没有时（全新合成）产物就是干净的一台。</p>
 */
public abstract class AbstractMachineUpgradeRecipe extends WrappedShapedRecipe {

    protected AbstractMachineUpgradeRecipe(ShapedRecipe internal) {
        super(internal);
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

    /**
     * 把源机器 {@code mekanism:items} 里的内容按角色搬到产物上。
     *
     * <p>映射结果全是空栈时不写组件；子类只负责按自己的槽位布局映射。</p>
     */
    protected void copyContents(ItemStack source, ItemStack output) {
        AttachedItems contents = source.get(MekanismDataComponents.ATTACHED_ITEMS);
        if (contents == null || contents.containers().isEmpty()) {
            return;
        }
        List<ItemStack> mapped = remapContents(source, output, contents.containers());
        if (mapped != null && mapped.stream().anyMatch(stack -> !stack.isEmpty())) {
            output.set(MekanismDataComponents.ATTACHED_ITEMS, new AttachedItems(mapped));
        }
    }

    /**
     * 按角色映射槽内物品；返回 {@code null} 表示新旧布局无法识别，不搬运内容。
     */
    @Nullable
    protected abstract List<ItemStack> remapContents(ItemStack source, ItemStack output, List<ItemStack> contents);

    /** 找出合成格里那台本模组的机器（工厂或单方块机器）。 */
    protected static ItemStack findSource(CraftingInput input) {
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (!stack.isEmpty() && stack.getItem() instanceof BlockItem blockItem
                    && blockItem.getBlock() instanceof MekarsMachineBlock<?, ?>) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    /** 本模组机器自有的业务字段（{@code mekars:machine_state}）。 */
    protected static void copyMachineState(ItemStack source, ItemStack output) {
        CompoundTag state = source.get(ModDataComponents.MACHINE_STATE);
        if (state != null && !state.isEmpty()) {
            output.set(ModDataComponents.MACHINE_STATE, state.copy());
        }
    }

    /** Mek 自己的、与槽位布局无关的数据，整份照搬（缺哪个就跳过）。 */
    protected static void copyMekComponents(ItemStack source, ItemStack output) {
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
}