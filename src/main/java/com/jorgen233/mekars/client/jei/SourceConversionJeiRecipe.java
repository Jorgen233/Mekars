package com.jorgen233.mekars.client.jei;

import com.jorgen233.mekars.machine.converter.ConverterSourceValues.Channel;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * JEI「魔源提炼」页的一条配方：一件物品折算成多少魔源。
 *
 * <p>本机没有配方表（一件输入固定折一份魔源，值由 {@code ConverterSourceValues} 预先算好），
 * 这里带上输入物品、折算值和胜出渠道；渠道用于在页面上标出火山/菌丝来源。
 * 单条物品只有一件输入；同渠道、同魔源值至少两件的物品会放进同一个输入槽，
 * 只有一件的仍保持单条。</p>
 */
public record SourceConversionJeiRecipe(List<ItemStack> inputs, int source, Channel channel) {

    public SourceConversionJeiRecipe {
        inputs = List.copyOf(inputs);
    }
}
