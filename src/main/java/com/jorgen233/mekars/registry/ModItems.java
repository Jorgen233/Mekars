package com.jorgen233.mekars.registry;

import com.jorgen233.mekars.MekArsMod;
import mekanism.common.registration.impl.ItemDeferredRegister;
import mekanism.common.registration.impl.ItemRegistryObject;
import net.minecraft.world.item.Item;

/**
 * 物品注册表。
 *
 * <p>机器方块不在这里：它们走 {@link ModBlocks} 的 {@code BlockDeferredRegister}，BlockItem 由 Mek 一起注册。
 * 这里只放「不依附方块的纯物品」，注册器用 Mek 的 {@link ItemDeferredRegister}，
 * 与方块那边保持同一套注册风格（自动生成 {@code item.mekars.<name>} 翻译键与 {@link ItemRegistryObject}）。</p>
 */
public final class ModItems {

    /** 物品注册器。 */
    public static final ItemDeferredRegister ITEMS = new ItemDeferredRegister(MekArsMod.MODID);

    /**
     * 富集魔源宝石：{@code mekars:enriched_source_gem}。
     *
     * <p>由 Mek 的富集配方（{@code mekanism:enriching}）从一枚魔源宝石富集而来，
     * 折算 8 倍魔源（{@code SourceInputSlot#getConversionValue}）。</p>
     */
    public static final ItemRegistryObject<Item> ENRICHED_SOURCE_GEM = ITEMS.register("enriched_source_gem");

    private ModItems() {
    }
}