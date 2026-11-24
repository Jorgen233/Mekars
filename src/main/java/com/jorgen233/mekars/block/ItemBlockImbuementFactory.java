package com.jorgen233.mekars.block;

import mekanism.common.block.attribute.Attribute;
import mekanism.common.item.block.ItemBlockTooltip;
import mekanism.common.tier.FactoryTier;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

/**
 * 灌注工厂的方块物品。
 *
 * <p>只做一件事：把方块上的 {@code AttributeTier<FactoryTier>} 交给 Mek 的物品基类，
 * 让物品名按等级着色（基础青绿 / 高级橙红 / 精英青蓝 / 终极品红），与 Mek 自家的工厂一致。</p>
 */
public class ItemBlockImbuementFactory extends ItemBlockTooltip<MekarsMachineBlock<?, ?>> {

    public ItemBlockImbuementFactory(MekarsMachineBlock<?, ?> block, Item.Properties properties) {
        super(block, properties);
    }

    @Nullable
    @Override
    public FactoryTier getTier() {
        return Attribute.getTier(getBlock(), FactoryTier.class);
    }
}