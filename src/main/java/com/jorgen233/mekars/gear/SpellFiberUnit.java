package com.jorgen233.mekars.gear;

import com.hollingsworth.arsnouveau.common.items.data.ArmorPerkHolder;
import com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry;
import com.jorgen233.mekars.registry.ModDataComponents;
import mekanism.api.gear.ICustomModule;
import mekanism.api.gear.IModule;
import mekanism.api.gear.IModuleContainer;
import mekanism.common.item.gear.ItemMekaSuitArmor;
import net.minecraft.world.item.ItemStack;

/** 法术纤维单元：为 MekaSuit 维护 {@code ARMOR_PERKS} 与暂存纤维组件。 */
public class SpellFiberUnit implements ICustomModule<SpellFiberUnit> {
    public SpellFiberUnit(IModule<SpellFiberUnit> module) {
    }

    @Override
    public void onAdded(IModule<SpellFiberUnit> module, IModuleContainer container, ItemStack stack, boolean first) {
        if (!first || !(stack.getItem() instanceof ItemMekaSuitArmor)) {
            return;
        }
        if (!FiberSlotRules.supportsFibers(stack)) {
            return;
        }
        if (!stack.has(DataComponentRegistry.ARMOR_PERKS)) {
            ArmorPerkHolder stored = stack.get(ModDataComponents.STORED_THREADS);
            if (stored == null) {
                stored = new ArmorPerkHolder();
            }
            stack.set(DataComponentRegistry.ARMOR_PERKS, stored);
        }
        if (stack.has(ModDataComponents.STORED_THREADS)) {
            stack.remove(ModDataComponents.STORED_THREADS);
        }
    }

    @Override
    public void onRemoved(IModule<SpellFiberUnit> module, IModuleContainer container, ItemStack stack, boolean wasLast) {
        if (!wasLast || !(stack.getItem() instanceof ItemMekaSuitArmor)) {
            return;
        }
        ArmorPerkHolder holder = stack.get(DataComponentRegistry.ARMOR_PERKS);
        if (holder == null) {
            return;
        }
        stack.set(ModDataComponents.STORED_THREADS, holder);
        stack.remove(DataComponentRegistry.ARMOR_PERKS);
    }
}
