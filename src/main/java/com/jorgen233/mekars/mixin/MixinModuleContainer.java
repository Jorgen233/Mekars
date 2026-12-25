package com.jorgen233.mekars.mixin;

import com.jorgen233.mekars.Config;
import com.jorgen233.mekars.registry.ModModules;
import mekanism.api.gear.ModuleData;
import mekanism.common.content.gear.ModuleContainer;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 为动态上限模块补充安装保护，避免配置调低后已超装时写入非法数量。 */
@Mixin(value = ModuleContainer.class, remap = false)
public class MixinModuleContainer {

    @Inject(method = "addModule", at = @At("HEAD"), cancellable = true)
    private void mekars$guardAddModule(HolderLookup.Provider registries, ItemStack stack,
            Holder<ModuleData<?>> typeProvider, int toInstall, CallbackInfoReturnable<Integer> cir) {
        if (toInstall <= 0) {
            cir.setReturnValue(0);
            return;
        }
        ModuleData<?> moduleData = typeProvider.value();
        int limit;
        if (ModModules.MANA_BOOST_UNIT.isBound() && moduleData == ModModules.MANA_BOOST_UNIT.get()) {
            limit = Math.max(1, Math.min(8, Config.manaBoostMaxPerPiece));
        } else if (ModModules.MANA_REGEN_UNIT.isBound() && moduleData == ModModules.MANA_REGEN_UNIT.get()) {
            limit = Math.max(1, Math.min(8, Config.manaRegenMaxPerPiece));
        } else {
            return;
        }
        if (((ModuleContainer) (Object) this).installedCount(moduleData) >= limit) {
            cir.setReturnValue(0);
        }
    }
}
