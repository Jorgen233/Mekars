package com.jorgen233.mekars.client.recipeviewer;

import com.jorgen233.mekars.machine.converter.ConverterSourceValues.Channel;
import net.minecraft.world.item.ItemStack;

import java.math.BigInteger;
import java.util.List;

/**
 * 配方查看器「魔源提炼」/「物品转化为魔源」页的一条配方：一件或一组输入物品折算成多少魔源。
 *
 * <p>本模组没有配方表：魔源提炼页的折算值由 {@code ConverterSourceValues} 预先算好，
 * 物品转化为魔源页的折算值来自 {@code SourceSlot#getConversionValueExact}。这里带上输入物品、
 * 未经过 {@code int} 夹紧的真实魔源值和胜出渠道；渠道用于在魔源提炼页标出火山/菌丝来源，
 * 直转页固定用 {@code Channel.FIXED}。
 * 单条物品只有一件输入；同渠道、同魔源值至少两件的物品会放进同一个输入槽，
 * 只有一件的仍保持单条。</p>
 */
public record SourceConversionRecipeSnapshot(List<ItemStack> inputs, BigInteger source, Channel channel) {

    public SourceConversionRecipeSnapshot {
        inputs = List.copyOf(inputs);
    }
}
