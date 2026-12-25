package com.jorgen233.mekars.mixin;

import com.jorgen233.mekars.Config;
import com.jorgen233.mekars.registry.ModModules;
import mekanism.api.gear.ModuleData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 让魔力提升 / 魔力回复单元对外暴露的每件上限跟随配置。 */
@Mixin(value = ModuleData.class, remap = false)
public class MixinModuleData {

    @Inject(method = "getMaxStackSize", at = @At("HEAD"), cancellable = true)
    private void mekars$getMaxStackSize(CallbackInfoReturnable<Integer> cir) {
        Object self = this;
        if (ModModules.MANA_BOOST_UNIT.isBound() && self == ModModules.MANA_BOOST_UNIT.get()) {
            cir.setReturnValue(Math.max(1, Math.min(8, Config.manaBoostMaxPerPiece)));
        } else if (ModModules.MANA_REGEN_UNIT.isBound() && self == ModModules.MANA_REGEN_UNIT.get()) {
            cir.setReturnValue(Math.max(1, Math.min(8, Config.manaRegenMaxPerPiece)));
        }
    }
}
