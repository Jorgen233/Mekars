package com.jorgen233.mekars.gear;

import com.hollingsworth.arsnouveau.api.perk.ITickablePerk;
import com.hollingsworth.arsnouveau.api.perk.PerkInstance;
import com.hollingsworth.arsnouveau.api.util.PerkUtil;
import com.hollingsworth.arsnouveau.common.items.data.ArmorPerkHolder;
import com.hollingsworth.arsnouveau.common.perk.RepairingPerk;
import com.jorgen233.mekars.MekArsMod;
import mekanism.common.item.gear.ItemMekaSuitArmor;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** 让已装在 MekaSuit 上的 Ars 魔法纤维生效的宿主事件桥。 */
@EventBusSubscriber(modid = MekArsMod.MODID)
public final class MekasuitFiberEvents {
    private MekasuitFiberEvents() {
    }

    @SubscribeEvent
    public static void onItemAttributes(ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof ItemMekaSuitArmor armor)) {
            return;
        }
        ArmorPerkHolder holder = PerkUtil.getPerkHolder(stack);
        if (holder == null) {
            return;
        }
        EquipmentSlotGroup group = EquipmentSlotGroup.bySlot(armor.getEquipmentSlot());
        ItemAttributeModifiers modifiers = ItemAttributeModifiers.EMPTY;
        for (PerkInstance instance : holder.getPerkInstances(stack)) {
            modifiers = instance.getPerk().applyAttributeModifiers(
                    modifiers, stack, instance.getSlot().value(), group);
        }
        for (ItemAttributeModifiers.Entry entry : modifiers.modifiers()) {
            event.addModifier(entry.attribute(), entry.modifier(), entry.slot());
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        for (ItemStack stack : player.getArmorSlots()) {
            if (!(stack.getItem() instanceof ItemMekaSuitArmor)) {
                continue;
            }
            ArmorPerkHolder holder = PerkUtil.getPerkHolder(stack);
            if (holder == null) {
                continue;
            }
            RepairingPerk.attemptRepair(stack, player);
            for (PerkInstance instance : holder.getPerkInstances(stack)) {
                if (instance.getPerk() instanceof ITickablePerk tickable) {
                    tickable.tick(stack, player.level(), player, instance);
                }
            }
        }
    }
}
