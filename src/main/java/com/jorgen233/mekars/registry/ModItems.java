package com.jorgen233.mekars.registry;

import com.jorgen233.mekars.MekArsMod;
import net.minecraft.world.item.BlockItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 物品注册表。
 *
 * <p>本轮只有方块的 BlockItem；后续新增机器时同样在这里注册对应的 BlockItem。</p>
 */
public final class ModItems {
    /** 物品注册表（mekars 命名空间）。 */
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MekArsMod.MODID);

    /** 魔源发电机的物品形态：mekars:source_generator。 */
    public static final DeferredItem<BlockItem> SOURCE_GENERATOR =
            ITEMS.registerSimpleBlockItem("source_generator", ModBlocks.SOURCE_GENERATOR);

    private ModItems() {
    }
}