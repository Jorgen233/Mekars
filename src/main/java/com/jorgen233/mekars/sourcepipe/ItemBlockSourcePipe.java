package com.jorgen233.mekars.sourcepipe;

import com.jorgen233.mekars.registry.MekarsLang;
import mekanism.api.text.EnumColor;
import mekanism.common.block.attribute.Attribute;
import mekanism.common.block.transmitter.BlockLargeTransmitter;
import mekanism.common.item.block.ItemBlockTooltip;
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
 *
 * <p>物品名由 Mek 的物品基类按档位着色。</p>
 */
public class ItemBlockSourcePipe extends ItemBlockTooltip<BlockLargeTransmitter<SourcePipeTile>> {

    public ItemBlockSourcePipe(BlockLargeTransmitter<SourcePipeTile> block, Properties properties) {
        super(block, false, properties);
    }

    @Override
    public SourcePipeTier getTier() {
        return Attribute.getTier(this.getBlock(), SourcePipeTier.class);
    }

    @Override
    protected void addStats(
            @NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        super.addStats(stack, context, tooltip, flag);
        SourcePipeTier tier = getTier();
        tooltip.add(MekarsLang.TOOLTIP_SOURCE_PIPE_CAPACITY.translateColored(
                EnumColor.INDIGO, TextUtils.format(tier.capacity())));
        tooltip.add(MekarsLang.TOOLTIP_SOURCE_PIPE_PULL.translateColored(
                EnumColor.INDIGO, TextUtils.format(tier.pull())));
    }
}
