package com.jorgen233.mekars.client.jei;

import com.jorgen233.mekars.machine.converter.ConverterSourceValues.Channel;
import net.minecraft.world.item.ItemStack;

/**
 * JEI「魔源提炼」页的一条配方：一件物品折算成多少魔源。
 *
 * <p>本机没有配方表（一件输入固定折一份魔源，值由 {@code ConverterSourceValues} 预先算好），
 * 这里带上输入物品、折算值和胜出渠道；渠道用于在页面上标出火山/菌丝来源。</p>
 */
public record SourceConversionJeiRecipe(ItemStack input, int source, Channel channel) {
}
