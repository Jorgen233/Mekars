package com.jorgen233.mekars.client.jei;

import com.jorgen233.mekars.machine.converter.ConverterSourceValues.Channel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * JEI「魔源提炼」页的一条配方：一件物品折算成多少魔源。
 *
 * <p>本机没有配方表（一件输入固定折一份魔源，值由 {@code ConverterSourceValues} 预先算好），
 * 这里带上输入物品、折算值和胜出渠道；渠道用于在页面上标出火山/菌丝来源。
 * 固定宝石和独立物品只有一条输入；分类分组会把同值的多个物品放进同一个输入槽，
 * 并用 {@code groupTag} 记录所属标签。</p>
 */
public record SourceConversionJeiRecipe(List<ItemStack> inputs, int source, Channel channel,
                                        @Nullable TagKey<Item> groupTag) {

    public SourceConversionJeiRecipe {
        inputs = List.copyOf(inputs);
    }
}
