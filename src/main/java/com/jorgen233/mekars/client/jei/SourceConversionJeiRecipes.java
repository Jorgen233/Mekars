package com.jorgen233.mekars.client.jei;

import com.jorgen233.mekars.machine.source.SourceInputSlot;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * 「魔源转化」页的数据源：硬编码三类可折算的物品（魔源宝石 / 魔源宝石块 / 富集魔源宝石）。
 *
 * <p>折算值直接问 {@link SourceInputSlot#getConversionValue}，所以跟着 {@code Config.sourcePerGem} 走，
 * 与机器里的实际产出永远一致（宝石 1 倍、宝石块 4 倍、富集宝石 8 倍）。</p>
 */
public final class SourceConversionJeiRecipes {

    /** 三类可折算物品的注册键，顺序按折算值从低到高。 */
    private static final List<ResourceLocation> CONVERTIBLES = List.of(
            ResourceLocation.fromNamespaceAndPath("ars_nouveau", "source_gem"),
            ResourceLocation.fromNamespaceAndPath("ars_nouveau", "source_gem_block"),
            ResourceLocation.fromNamespaceAndPath("mekars", "enriched_source_gem"));

    public static List<SourceConversionJeiRecipe> collect() {
        List<SourceConversionJeiRecipe> recipes = new ArrayList<>(CONVERTIBLES.size());
        for (ResourceLocation id : CONVERTIBLES) {
            Item item = BuiltInRegistries.ITEM.get(id);
            if (item == null) {
                continue;
            }
            ItemStack stack = new ItemStack(item);
            int value = SourceInputSlot.getConversionValue(stack);
            if (value > 0) {
                recipes.add(new SourceConversionJeiRecipe(stack, value));
            }
        }
        return recipes;
    }

    private SourceConversionJeiRecipes() {
    }
}