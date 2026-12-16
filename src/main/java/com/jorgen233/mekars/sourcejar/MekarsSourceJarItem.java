package com.jorgen233.mekars.sourcejar;

import com.hollingsworth.arsnouveau.common.items.data.BlockFillContents;
import mekanism.common.item.block.ItemBlockMekanism;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * 四档魔源罐的方块物品。
 *
 * <p>魔源储量仍在 {@code ars_nouveau:block_fill_contents} 组件里（与 Ars 源罐一致），
 * 物品 tooltip 直接复用 Ars 的「充满程度：x%」文本；容量与具体数值交给 Jade 面板，
 * 避免同一个物品上出现两套口径。</p>
 *
 * <p>物品名由 Mek 的物品基类按档位着色。</p>
 */
public class MekarsSourceJarItem extends ItemBlockMekanism<MekarsSourceJarBlock> {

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
    public SourceJarTier getTier() {
        return tier;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        int capacity = tier.capacity();
        int amount = Math.min(Math.max(0, BlockFillContents.get(stack)), capacity);
        int percent = capacity <= 0 ? 0 : amount * 100 / capacity;
        tooltip.add(Component.translatable("ars_nouveau.source_jar.fullness", percent));
    }
}
