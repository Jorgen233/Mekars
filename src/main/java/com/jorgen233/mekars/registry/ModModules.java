package com.jorgen233.mekars.registry;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.gear.FiberUpgradeUnit;
import com.jorgen233.mekars.gear.ManaBoostUnit;
import com.jorgen233.mekars.gear.ManaRegenUnit;
import com.jorgen233.mekars.gear.SpellFiberUnit;
import mekanism.api.MekanismAPI;
import mekanism.api.gear.ModuleData;
import mekanism.common.registration.impl.ItemRegistryObject;
import net.minecraft.core.Holder;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * MekaSuit 模块注册表。
 *
 * <p>四个魔法升级单元用普通 NeoForge {@link DeferredRegister} 注册到 Mek 的模块注册表，
 * 物品侧由 {@link ModItems} 通过 {@code ItemModule} 延迟引用这里的 Holder。
 * 模块的物品与 {@code ModuleData} 必须共用同一 Holder，不能重复创建。</p>
 */
public final class ModModules {

    /** 模块注册器。 */
    public static final DeferredRegister<ModuleData<?>> MODULES =
            DeferredRegister.create(MekanismAPI.MODULE_REGISTRY_NAME, MekArsMod.MODID);

    /** 魔力提升单元：每件最多 8 个。 */
    public static final DeferredHolder<ModuleData<?>, ModuleData<ManaBoostUnit>> MANA_BOOST_UNIT =
            MODULES.register("mana_boost_unit", () -> new ModuleData<>(
                    ModuleData.ModuleDataBuilder.custom(ManaBoostUnit::new, itemHolder(ModItems.MANA_BOOST_UNIT))
                            .maxStackSize(8)));

    /** 魔力回复单元：每件最多 8 个。 */
    public static final DeferredHolder<ModuleData<?>, ModuleData<ManaRegenUnit>> MANA_REGEN_UNIT =
            MODULES.register("mana_regen_unit", () -> new ModuleData<>(
                    ModuleData.ModuleDataBuilder.custom(ManaRegenUnit::new, itemHolder(ModItems.MANA_REGEN_UNIT))
                            .maxStackSize(8)));

    /** 法术纤维单元：每件最多 1 个，不可在模块 Tweaker 中禁用。 */
    public static final DeferredHolder<ModuleData<?>, ModuleData<SpellFiberUnit>> SPELL_FIBER_UNIT =
            MODULES.register("spell_fiber_unit", () -> new ModuleData<>(
                    ModuleData.ModuleDataBuilder.custom(SpellFiberUnit::new, itemHolder(ModItems.SPELL_FIBER_UNIT))
                            .maxStackSize(1)
                            .noDisable()));

    /** 纤维强化单元：硬上限 9（槽位等级上限 10 减 1），不可在模块 Tweaker 中禁用。 */
    public static final DeferredHolder<ModuleData<?>, ModuleData<FiberUpgradeUnit>> FIBER_UPGRADE_UNIT =
            MODULES.register("fiber_upgrade_unit", () -> new ModuleData<>(
                    ModuleData.ModuleDataBuilder.custom(FiberUpgradeUnit::new, itemHolder(ModItems.FIBER_UPGRADE_UNIT))
                            .maxStackSize(9)
                            .noDisable()));

    private ModModules() {
    }

    /**
     * 把带具体模块类型的 Holder 统一转成 {@code Holder<ModuleData<?>>}，
     * 供 IMC 与 {@code ItemModule} 的物品引用使用。
     */
    @SuppressWarnings("unchecked")
    public static Holder<ModuleData<?>> asHolder(DeferredHolder<ModuleData<?>, ?> holder) {
        return (Holder<ModuleData<?>>) (Holder<?>) holder;
    }

    @SuppressWarnings("unchecked")
    private static Holder<Item> itemHolder(ItemRegistryObject<?> item) {
        return (Holder<Item>) (Holder<?>) item;
    }
}
