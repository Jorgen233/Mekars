package com.jorgen233.mekars.sourcejar;

import com.hollingsworth.arsnouveau.common.items.data.BlockFillContents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * 四档魔源罐的方块物品。
 *
 * <p>魔源储量仍在 {@code ars_nouveau:block_fill_contents} 组件里（与 Ars 源罐一致），
 * 本类只负责按等级显示容量与当前量。容量不在注册期求值，避免 Ars 探测跑在注册表就绪之前。</p>
 */
public class MekarsSourceJarItem extends BlockItem {

    private final SourceJarTier tier;

    public MekarsSourceJarItem(MekarsSourceJarBlock block, Item.Properties properties) {
        super(block, properties);
        this.tier = block.tier();
    }

    /** 本物品对应的等级。 */
    public SourceJarTier tier() {
        return tier;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        int capacity = tier.capacity();
        int amount = Math.min(Math.max(0, BlockFillContents.get(stack)), capacity);
        tooltip.add(Component.translatable("mekars.source_jar.capacity", capacity).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("mekars.source_jar.fullness", amount, capacity,
                capacity <= 0 ? 0 : amount * 100 / capacity).withStyle(ChatFormatting.GRAY));
    }
}