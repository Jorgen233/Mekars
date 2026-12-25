package com.jorgen233.mekars.gear;

import com.jorgen233.mekars.MekArsMod;
import mekanism.api.gear.IModule;
import mekanism.common.item.gear.ItemMekaSuitArmor;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;

/** 魔力提升 / 魔力回复单元共用的属性修饰符添加逻辑。 */
final class ManaUnitAttributes {
    private ManaUnitAttributes() {
    }

    static void addModifier(IModule<?> module, ItemAttributeModifierEvent event, String modifierPrefix,
            Holder<Attribute> attribute, double amountPerUnit, int configuredMaxPerPiece) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof ItemMekaSuitArmor armor)) {
            return;
        }
        int maxPerPiece = Math.max(1, Math.min(8, configuredMaxPerPiece));
        int installed = Math.min(module.getInstalledCount(), maxPerPiece);
        if (installed <= 0) {
            return;
        }
        EquipmentSlot slot = armor.getEquipmentSlot();
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                MekArsMod.MODID, modifierPrefix + "_" + slot.getName());
        event.addModifier(attribute,
                new AttributeModifier(id, amountPerUnit * installed, AttributeModifier.Operation.ADD_VALUE),
                EquipmentSlotGroup.bySlot(slot));
    }
}
