package com.jorgen233.mekars.client.jei;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

/**
 * JEI 配方快照的公共工具：空世界判断、候选栈深拷贝、排序键与基座上限过滤。
 */
final class JeiRecipeSnapshots {

    @Nullable
    static Level currentLevel() {
        return Minecraft.getInstance().level;
    }

    static <T> Comparator<T> byOutputThenId(Function<T, String> outputKey, Function<T, ResourceLocation> id) {
        return Comparator.<T, String>comparing(outputKey).thenComparing(value -> id.apply(value).toString());
    }

    /** ingredient 的全部候选物品，过滤空栈并深拷贝。 */
    static List<ItemStack> representatives(@Nullable Ingredient ingredient) {
        if (ingredient == null || ingredient.isEmpty()) {
            return List.of();
        }
        List<ItemStack> stacks = new ArrayList<>();
        for (ItemStack stack : ingredient.getItems()) {
            if (!stack.isEmpty()) {
                stacks.add(stack.copy());
            }
        }
        return stacks;
    }

    static String itemKey(ItemStack stack) {
        if (stack.isEmpty()) {
            return "";
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id == null ? "" : id.toString();
    }

    static String itemKey(List<ItemStack> stacks) {
        if (stacks.isEmpty()) {
            return "";
        }
        return itemKey(stacks.getFirst());
    }

    /**
     * 把基座原料整理成候选列表；基座数量超过上限时返回 {@code null}。
     *
     * <p>空候选的原料会被跳过；要求基座数量完全一致的调用方自行比较返回列表与原料数。</p>
     */
    @Nullable
    static List<List<ItemStack>> pedestals(List<? extends Ingredient> ingredients, int maxPedestals) {
        if (ingredients.size() > maxPedestals) {
            return null;
        }
        List<List<ItemStack>> pedestals = new ArrayList<>(ingredients.size());
        for (Ingredient ingredient : ingredients) {
            List<ItemStack> stacks = representatives(ingredient);
            if (!stacks.isEmpty()) {
                pedestals.add(stacks);
            }
        }
        return pedestals;
    }

    private JeiRecipeSnapshots() {
    }
}
