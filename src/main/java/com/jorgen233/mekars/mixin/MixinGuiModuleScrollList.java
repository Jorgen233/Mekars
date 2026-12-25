package com.jorgen233.mekars.mixin;

import com.jorgen233.mekars.gear.ModuleStackLimits;
import mekanism.api.gear.ModuleData;
import mekanism.client.gui.element.scroll.GuiModuleScrollList;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** 改动台上方已安装列表的 Tooltip：按当前放入的护甲显示实际每件上限。 */
@Mixin(value = GuiModuleScrollList.class, remap = false)
public class MixinGuiModuleScrollList {
    @Shadow
    private ItemStack currentItem;

    @Redirect(method = "updateTooltip",
            at = @At(value = "INVOKE", target = "Lmekanism/api/gear/ModuleData;getMaxStackSize()I"))
    private int mekars$displayMaxStackSize(ModuleData<?> moduleData) {
        return ModuleStackLimits.actualMaxForStack(moduleData, currentItem);
    }
}
