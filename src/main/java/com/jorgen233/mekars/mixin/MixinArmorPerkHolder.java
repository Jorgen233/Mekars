package com.jorgen233.mekars.mixin;

import com.hollingsworth.arsnouveau.api.perk.PerkSlot;
import com.hollingsworth.arsnouveau.common.items.data.ArmorPerkHolder;
import com.jorgen233.mekars.gear.FiberSlotRules;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** 为 MekaSuit 提供按配置与强化数量动态计算的纤维槽位。 */
@Mixin(value = ArmorPerkHolder.class, remap = false)
public class MixinArmorPerkHolder {

    @Inject(method = "getSlotsForTier", at = @At("HEAD"), cancellable = true)
    private void mekars$dynamicSlots(ItemStack stack, CallbackInfoReturnable<List<PerkSlot>> cir) {
        List<PerkSlot> slots = FiberSlotRules.slotsForOrNull(stack);
        if (slots != null) {
            cir.setReturnValue(slots);
        }
    }
}
