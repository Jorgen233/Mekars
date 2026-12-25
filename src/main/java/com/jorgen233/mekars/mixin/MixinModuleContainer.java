package com.jorgen233.mekars.mixin;

import com.jorgen233.mekars.Config;
import com.jorgen233.mekars.gear.FiberSlotRules;
import com.jorgen233.mekars.gear.FiberUpgradeUnit;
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

/** 模块安装的动态上限保护：魔力模块按配置上限，纤维强化单元按盔甲部位上限。 */
@Mixin(value = ModuleContainer.class, remap = false)
public class MixinModuleContainer {

    @Inject(method = "canInstall", at = @At("HEAD"), cancellable = true)
    private void mekars$restrictFiberUpgradeInstall(ItemStack stack, Holder<ModuleData<?>> typeProvider,
            CallbackInfoReturnable<Boolean> cir) {
        if (ModModules.FIBER_UPGRADE_UNIT.isBound()
                && typeProvider.value() == ModModules.FIBER_UPGRADE_UNIT.get()) {
            ModuleContainer self = (ModuleContainer) (Object) this;
            if (self.installedCount(typeProvider.value()) >= FiberSlotRules.maxUpgradeUnits(stack)) {
                cir.setReturnValue(false);
            }
        }
    }

    @Inject(method = "addModule", at = @At("HEAD"), cancellable = true)
    private void mekars$guardAddModule(HolderLookup.Provider registries, ItemStack stack,
            Holder<ModuleData<?>> typeProvider, int toInstall, CallbackInfoReturnable<Integer> cir) {
        if (toInstall <= 0) {
            cir.setReturnValue(0);
            return;
        }
        ModuleData<?> moduleData = typeProvider.value();
        ModuleContainer self = (ModuleContainer) (Object) this;
        if (ModModules.FIBER_UPGRADE_UNIT.isBound() && moduleData == ModModules.FIBER_UPGRADE_UNIT.get()) {
            int remaining = FiberSlotRules.maxUpgradeUnits(stack) - self.installedCount(moduleData);
            if (remaining <= 0) {
                cir.setReturnValue(0);
                return;
            }
            if (toInstall > remaining) {
                int added = self.<FiberUpgradeUnit>addModule(registries, stack, typeProvider, remaining);
                cir.setReturnValue(added);
            }
            return;
        }
        int limit;
        if (ModModules.MANA_BOOST_UNIT.isBound() && moduleData == ModModules.MANA_BOOST_UNIT.get()) {
            limit = Math.max(1, Math.min(8, Config.manaBoostMaxPerPiece));
        } else if (ModModules.MANA_REGEN_UNIT.isBound() && moduleData == ModModules.MANA_REGEN_UNIT.get()) {
            limit = Math.max(1, Math.min(8, Config.manaRegenMaxPerPiece));
        } else {
            return;
        }
        if (self.installedCount(moduleData) >= limit) {
            cir.setReturnValue(0);
        }
    }
}
