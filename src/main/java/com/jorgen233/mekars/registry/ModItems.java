package com.jorgen233.mekars.registry;

import com.jorgen233.mekars.MekArsMod;
import net.minecraft.world.item.BlockItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 物品注册表。
 *
 * <p>机器方块的 BlockItem 由 {@link ModBlocks#MACHINES} 的 {@code BlockDeferredRegister} 自动注册
 * （带 Mek 的数据组件），这里只剩尚未迁移的灌注机 BlockItem；灌注机迁到 Mek 注册器后本文件整体删除。</p>
 */
public final class ModItems {
    /** 物品注册表（mekars 命名空间）。 */
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MekArsMod.MODID);

    /** 魔源灌注机的物品形态：mekars:imbuement_machine（迁移后删除）。 */
    public static final DeferredItem<BlockItem> IMBUEMENT_MACHINE =
            ITEMS.registerSimpleBlockItem("imbuement_machine", ModBlocks.IMBUEMENT_MACHINE);

    private ModItems() {
    }
}