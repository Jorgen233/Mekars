package com.jorgen233.mekars.machine.imbuement;

import com.hollingsworth.arsnouveau.common.crafting.recipes.ImbuementRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 选中配方的运行时快照。
 *
 * <p>机器只缓存这个不可变快照，不长期持有 {@link RecipeHolder}：
 * 数据包重载后旧 holder 会失效，而快照里的 {@link Ingredient} / {@link ItemStack} 仍然可用，
 * 界面的幽灵图标也从这里取。</p>
 *
 * <p>注意：只使用 {@code getInput()/getOutput()/getSource()/getPedestalItems()} 四个 getter，
 * 不调用 {@code getSourceCost(...)} / {@code assemble(...)}（它们需要 Ars 的方块实体实例）。</p>
 *
 * @param id        配方 id（稳定标识，用于回传给服务端）
 * @param output    产物副本
 * @param input     主输入原料
 * @param pedestals 基座原料（不可变副本，大小 <= 8）
 * @param source    单次消耗的魔源量
 */
public record SelectedImbuement(
        ResourceLocation id,
        ItemStack output,
        Ingredient input,
        List<Ingredient> pedestals,
        int source) {

    public SelectedImbuement {
        // 防御：配方可能返回 null / 可变列表，统一转成不可变副本
        pedestals = pedestals == null ? List.of() : List.copyOf(pedestals);
        output = output == null ? ItemStack.EMPTY : output;
    }

    /** 需要的基座数量（0..8）。幽灵槽与"启用前 N 个基座槽"的唯一依据。 */
    public int pedestalCount() {
        return pedestals.size();
    }

    /**
     * 每个基座原料的代表栈（幽灵图标用）。
     *
     * <p>tag 型 ingredient 的 {@code getItems()} 可能有多项，取第一项；为空则给 {@link ItemStack#EMPTY}。</p>
     */
    public List<ItemStack> ghosts() {
        List<ItemStack> ghosts = new ArrayList<>(pedestals.size());
        for (Ingredient ingredient : pedestals) {
            ghosts.add(firstStack(ingredient));
        }
        return List.copyOf(ghosts);
    }

    /** 主输入的代表栈（幽灵图标用）。 */
    public ItemStack inputGhost() {
        return firstStack(input);
    }

    /**
     * 从配方 holder 生成快照。
     *
     * @return holder 为 null、不是灌注配方，或需要的基座超过 {@link IImbuementPedestals#PEDESTAL_MAX}
     *         （本机槽位放不下、永远做不出来）时返回 null
     */
    @Nullable
    public static SelectedImbuement of(@Nullable RecipeHolder<?> holder) {
        if (holder == null || !(holder.value() instanceof ImbuementRecipe recipe)) {
            return null;
        }
        List<Ingredient> pedestals = recipe.getPedestalItems();
        if (pedestals.size() > IImbuementPedestals.PEDESTAL_MAX) {
            return null;
        }
        return new SelectedImbuement(
                holder.id(),
                recipe.getOutput().copy(),
                recipe.getInput(),
                pedestals,
                recipe.getSource());
    }

    private static ItemStack firstStack(@Nullable Ingredient ingredient) {
        if (ingredient == null) {
            return ItemStack.EMPTY;
        }
        ItemStack[] stacks = ingredient.getItems();
        if (stacks.length == 0 || stacks[0].isEmpty()) {
            return ItemStack.EMPTY;
        }
        return stacks[0].copyWithCount(1);
    }
}