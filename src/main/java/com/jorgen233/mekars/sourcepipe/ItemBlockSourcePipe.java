package com.jorgen233.mekars.sourcepipe;

import com.jorgen233.mekars.registry.MekarsLang;
import mekanism.api.text.EnumColor;
import mekanism.common.block.attribute.Attribute;
import mekanism.common.block.transmitter.BlockLargeTransmitter;
import mekanism.common.item.block.ItemBlockTooltip;
import mekanism.common.tier.PipeTier;
import mekanism.common.util.text.TextUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * 魔源管道物品：工具提示列出当前档位的容量与抽取速率。
 */
public class ItemBlockSourcePipe extends ItemBlockTooltip<BlockLargeTransmitter<SourcePipeTile>> {

    public ItemBlockSourcePipe(BlockLargeTransmitter<SourcePipeTile> block, Properties properties) {
        super(block, false, properties);
    }

    @Override
    protected void addStats(
            @NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        super.addStats(stack, context, tooltip, flag);
        PipeTier tier = Attribute.getTier(this.getBlock(), PipeTier.class);
        tooltip.add(MekarsLang.TOOLTIP_SOURCE_PIPE_CAPACITY.translateColored(
                EnumColor.INDIGO, TextUtils.format(tier.getPipeCapacity())));
        tooltip.add(MekarsLang.TOOLTIP_SOURCE_PIPE_PULL.translateColored(
                EnumColor.INDIGO, TextUtils.format(tier.getPipePullAmount())));
    }
}
