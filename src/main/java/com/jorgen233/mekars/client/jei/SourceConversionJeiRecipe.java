package com.jorgen233.mekars.client.jei;

import net.minecraft.world.item.ItemStack;

/**
 * JEI「魔源转化」页的一条配方：一件物品折算成多少魔源。
 *
 * <p>本机没有配方表（一件输入固定折一份魔源，值由 {@code SourceInputSlot#getConversionValue} 给出），
 * 所以这里只带「输入物品 + 折算值」两样。</p>
 */
public record SourceConversionJeiRecipe(ItemStack input, int source) {
}