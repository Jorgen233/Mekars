package com.jorgen233.mekars.registry;

import com.jorgen233.mekars.MekArsMod;
import mekanism.api.gear.IModuleHelper;
import mekanism.api.gear.ModuleData;
import mekanism.common.item.ItemModule;
import mekanism.common.registration.impl.ItemDeferredRegister;
import mekanism.common.registration.impl.ItemRegistryObject;
import net.minecraft.core.Holder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

import java.util.function.Supplier;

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
     * 折算 8 倍魔源（{@code SourceSlot#getConversionValue}）。</p>
     */
    public static final ItemRegistryObject<Item> ENRICHED_SOURCE_GEM = ITEMS.register("enriched_source_gem");

    /** 魔力提升单元物品：{@code mekars:module_mana_boost_unit}，模块名为 {@code mana_boost_unit}。 */
    public static final ItemRegistryObject<ItemModule> MANA_BOOST_UNIT =
            registerModuleItem("module_mana_boost_unit", () -> ModModules.asHolder(ModModules.MANA_BOOST_UNIT));

    /** 法术纤维单元物品：{@code mekars:module_spell_fiber_unit}，模块名为 {@code spell_fiber_unit}。 */
    public static final ItemRegistryObject<ItemModule> SPELL_FIBER_UNIT =
            registerModuleItem("module_spell_fiber_unit", () -> ModModules.asHolder(ModModules.SPELL_FIBER_UNIT));

    /** 纤维强化单元物品：{@code mekars:module_fiber_upgrade_unit}，模块名为 {@code fiber_upgrade_unit}。 */
    public static final ItemRegistryObject<ItemModule> FIBER_UPGRADE_UNIT =
            registerModuleItem("module_fiber_upgrade_unit", () -> ModModules.asHolder(ModModules.FIBER_UPGRADE_UNIT));

    /** 魔力回复单元物品：{@code mekars:module_mana_regen_unit}，模块名为 {@code mana_regen_unit}。 */
    public static final ItemRegistryObject<ItemModule> MANA_REGEN_UNIT =
            registerModuleItem("module_mana_regen_unit", () -> ModModules.asHolder(ModModules.MANA_REGEN_UNIT));

    private ModItems() {
    }

    private static ItemRegistryObject<ItemModule> registerModuleItem(
            String name, Supplier<Holder<ModuleData<?>>> moduleData) {
        return ITEMS.register(name, () -> (ItemModule) IModuleHelper.INSTANCE.createModuleItem(
                moduleData, new Item.Properties().rarity(Rarity.UNCOMMON)));
    }
}